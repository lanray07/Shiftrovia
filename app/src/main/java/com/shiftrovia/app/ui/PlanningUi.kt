package com.shiftrovia.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shiftrovia.app.*
import com.shiftrovia.app.R
import com.shiftrovia.app.data.*
import com.shiftrovia.core.*
import kotlinx.coroutines.launch
import java.time.*
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

@Composable fun PlanningPage(state: AppState, model: AppModel, back: () -> Unit) {
    var employer by rememberSaveable { mutableStateOf(state.employers.firstOrNull()?.id ?: "") }
    var patternEditor by remember { mutableStateOf<PatternEntity?>(null) }; var addPattern by remember { mutableStateOf(false) }
    var leaveEditor by remember { mutableStateOf<LeaveEntity?>(null) }; var addLeave by remember { mutableStateOf(false) }
    var policy by remember { mutableStateOf(false) }; var pay by remember { mutableStateOf(false) }
    var jobEditor by remember{mutableStateOf<JobEntity?>(null)};var addJob by remember{mutableStateOf(false)}
    TextButton(back) { Text(tr(R.string.back)) }
    PageTitle(tr(R.string.planning_title), tr(R.string.planning_intro))
    EmployerChoice(state, employer) { employer = it }
    if(LocalPremiumAccess.current.allows(PremiumFeature.ASSISTANT))AssistantPanel(state,employer,model)else PremiumFeatureNotice(PremiumFeature.ASSISTANT)
    SalaryPanel(state,employer,model)
    Panel {Text(tr(R.string.jobs),style=MaterialTheme.typography.titleLarge);Action(R.string.add_job){addJob=true};state.jobs.filter{it.employerId==employer}.forEach{job->TextButton({jobEditor=job;addJob=true}){Text(job.title+" · "+job.effectiveFrom)}}}
    Panel {
        Text(tr(R.string.pay_settings), style = MaterialTheme.typography.titleLarge)
        state.planning.pay.find { it.employerId == employer }?.let { config ->
            val period = payDates(LocalDate.parse(config.anchor), LocalDate.now(), PayFrequency.valueOf(config.frequency))
            PairLine(tr(R.string.pay_period), "${period.start} — ${period.endInclusive}")
            config.payday?.let { PairLine(tr(R.string.payment_date), it) }
        }
        Action(R.string.configure_pay) { pay = true }
    }
    Panel {
        Text(tr(R.string.rotating_patterns), style = MaterialTheme.typography.titleLarge)
        Action(R.string.add_pattern) { addPattern = true }
        state.planning.patterns.filter { it.employerId == employer }.forEach { value ->
            Text(value.name, fontWeight = FontWeight.Bold)
            Row { TextButton({ patternEditor = value; addPattern = true }) { Text(tr(R.string.preview_generate)) }; TextButton({ model.pausePattern(value) }) { Text(tr(if(value.paused) R.string.resume_pattern else R.string.pause_pattern)) } }
        }
    }
    Panel {
        Text(tr(R.string.annual_leave), style = MaterialTheme.typography.titleLarge)
        val current = state.planning.policies.find { it.employerId == employer }
        if (current != null) {
            val balance = leaveBalance(employer, LocalDate.parse(current.start), LocalDate.parse(current.endInclusive), current.entitlementMinutes,
                state.planning.leave.map { LeaveRecord(it.id, it.employerId, LocalDate.parse(it.date), it.minutes, it.approved) })
            PairLine(tr(R.string.remaining_leave_hours), formatNumber(java.math.BigDecimal(balance.remainingMinutes).divide(java.math.BigDecimal(60), 4, java.math.RoundingMode.HALF_UP), locale()))
            PairLine(tr(R.string.requested_leave_hours), formatNumber(java.math.BigDecimal(balance.requestedMinutes).divide(java.math.BigDecimal(60), 4, java.math.RoundingMode.HALF_UP), locale()))
        }
        Text(tr(R.string.leave_disclaimer))
        Row { TextButton({if(current!=null)policy=true else model.withPremium(PremiumFeature.ADVANCED_LEAVE){policy=true}}) { Text(tr(R.string.leave_entitlement)) }; TextButton({ addLeave = true }) { Text(tr(R.string.record_leave)) } }
        state.planning.leave.filter { it.employerId == employer }.forEach { value ->
            TextButton({ leaveEditor = value; addLeave = true }) { Text("${value.date} · ${formatNumber(java.math.BigDecimal(value.minutes).divide(java.math.BigDecimal(60), 4, java.math.RoundingMode.HALF_UP), locale())} · ${tr(if(value.approved) R.string.leave_approved else R.string.leave_requested)}") }
        }
    }
    TimesheetsPanel(state, employer)
    if (addPattern) PatternDialog(state, employer, patternEditor, model) { addPattern = false; patternEditor = null }
    if (addLeave) LeaveDialog(employer, leaveEditor, model) { addLeave = false; leaveEditor = null }
    if (policy) LeavePolicyDialog(state, employer, model) { policy = false }
    if (pay) PaySettingsDialog(state, employer, model) { pay = false }
    if(addJob)JobDialog(state,employer,jobEditor,model){addJob=false;jobEditor=null}
}

@Composable fun JobDialog(state:AppState,employer:String,previous:JobEntity?,model:AppModel,dismiss:()->Unit){
    var title by rememberSaveable{mutableStateOf(previous?.title ?: "")};var rate by rememberSaveable{mutableStateOf(previous?.rate ?: "")};var from by rememberSaveable{mutableStateOf(previous?.effectiveFrom ?: LocalDate.now().toString())};var archived by rememberSaveable{mutableStateOf(previous?.archived ?: false)};var invalid by remember{mutableStateOf(false)}
    FormDialog(R.string.jobs,dismiss){Field(R.string.job_title,title,{title=it});Field(R.string.hourly_rate,rate,{rate=it});DateField(R.string.effective_date,from){from=it};Toggle(R.string.archived,archived,{archived=it});Text(tr(R.string.job_rate_note));if(invalid)Text(tr(R.string.invalid_input));Action(R.string.save){runCatching{require(title.isNotBlank());LocalDate.parse(from);val amount=rate.takeIf{it.isNotBlank()}?.let(::decimal);amount?.let{validateAmount(it);require(it>=ZERO)};val currency=state.employers.first{it.id==employer}.currency;model.job(JobEntity(previous?.id?:UUID.randomUUID().toString(),employer,title,amount?.toPlainString(),currency,from,archived));dismiss()}.onFailure{invalid=true}}}
}

@Composable fun PatternDialog(state: AppState, employer: String, previous: PatternEntity?, model: AppModel, dismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    val focus=LocalFocusManager.current;val keyboard=LocalSoftwareKeyboardController.current
    var name by rememberSaveable { mutableStateOf(previous?.name ?: "") }
    var anchor by rememberSaveable { mutableStateOf(previous?.anchor ?: LocalDate.now().toString()) }
    var through by rememberSaveable { mutableStateOf(LocalDate.now().plusDays(90).toString()) }
    var on by rememberSaveable { mutableStateOf("4") }; var off by rememberSaveable { mutableStateOf("4") }
    var start by rememberSaveable { mutableStateOf("08:00") }; var minutes by rememberSaveable { mutableStateOf("480") }
    var nights by rememberSaveable { mutableStateOf(false) }; var invalid by remember { mutableStateOf(false) }
    var custom by remember{mutableStateOf<List<PatternDay>?>(null)};var cycleEditor by remember{mutableStateOf(false)}
    var preview by remember { mutableStateOf<Pair<PatternEntity,List<Shift>>?>(null) }; var saving by remember { mutableStateOf(false) }
    val id = remember { previous?.id ?: UUID.randomUUID().toString() }
    FormDialog(R.string.rotating_patterns, dismiss) {
        Field(R.string.pattern_name, name, { name = it; preview = null })
        DateField(R.string.pattern_anchor, anchor) { anchor = it; preview = null }
        DateField(R.string.generate_through, through) { through = it; preview = null }
        if(previous == null) {
            Field(R.string.work_days, on, { on = it; preview = null }); Field(R.string.rest_days, off, { off = it; preview = null })
            Field(R.string.pattern_start_time, start, { start = it; preview = null }, "08:00"); Field(R.string.pattern_duration, minutes, { minutes = it; preview = null })
            Toggle(R.string.two_days_two_nights, nights, { model.withPremium(PremiumFeature.ADVANCED_ROTATIONS){nights = it; preview = null} })
        }
        Button(onClick={model.withPremium(PremiumFeature.ADVANCED_ROTATIONS){focus.clearFocus();keyboard?.hide();cycleEditor=true}},modifier=Modifier.testTag("pattern:edit-cycle")){Text(tr(R.string.edit_cycle))}
        custom?.let{Text(tr(R.string.cycle_day_count).format(locale(),it.size))}
        Text(tr(R.string.pattern_preservation))
        if(invalid) Text(tr(R.string.invalid_input), color=MaterialTheme.colorScheme.error)
        Action(R.string.preview_generate) {
            runCatching {
                require(name.isNotBlank()); val first = LocalDate.parse(anchor); val end = LocalDate.parse(through)
                require(end >= first && java.time.temporal.ChronoUnit.DAYS.between(maxOf(first, LocalDate.now()), end) <= 365)
                val cycle = if(custom!=null) JSONArray(custom!!.map{day->JSONObject().put("start",day.start ?: JSONObject.NULL).put("minutes",day.durationMinutes)}) else if(previous != null) JSONArray(previous.cycleJson) else JSONArray().apply {
                    if(nights) {
                        repeat(2) { put(JSONObject().put("start", "08:00").put("minutes", 720)) }
                        repeat(2) { put(JSONObject().put("start", "20:00").put("minutes", 720)) }
                        repeat(4) { put(JSONObject().put("start", JSONObject.NULL).put("minutes", 0)) }
                    } else {
                        val days = on.toInt(); val rest = off.toInt(); require(days in 1..31 && rest in 0..31)
                        val time = LocalTime.parse(start); val duration = minutes.toLong(); require(duration in 1..2880)
                        repeat(days) { put(JSONObject().put("start", time).put("minutes", duration)) }
                        repeat(rest) { put(JSONObject().put("start", JSONObject.NULL).put("minutes", 0)) }
                    }
                }
                val value = PatternEntity(id, employer, name, anchor, cycle.toString(), previous?.zone ?: ZoneId.systemDefault().id, false)
                val days = (0 until cycle.length()).map { cycle.getJSONObject(it).let { day -> PatternDay(if(day.isNull("start")) null else LocalTime.parse(day.getString("start")), day.getLong("minutes")) } }
                val profile = state.employers.first { it.id == employer }
                val rota = RotatingPattern(id, employer, first, days, ZoneId.of(value.zone))
                val generated = rota.generate(maxOf(first, end.minusDays(365)), end, profile.currency, profile.rate?.let(::decimal), state.shifts.map { it.id }.toSet())
                preview = value to generated
            }.onFailure { invalid = true }
        }
        preview?.let { (value, shifts) ->
            Text(tr(R.string.pattern_preview_count).format(locale(), shifts.size))
            shifts.take(5).forEach { Text("${it.start.toLocalDate()} · ${it.start.toLocalTime()} — ${it.end.toLocalTime()}") }
            Button(enabled=!saving, onClick={ saving=true; scope.launch { runCatching { model.generatePattern(value, LocalDate.parse(through)) }.onSuccess { dismiss() }.onFailure { invalid=true }; saving=false } }) { Text(tr(R.string.confirm_generate)) }
        }
    }
    if(cycleEditor){
        val initial=custom ?: previous?.let{value->JSONArray(value.cycleJson).let{array->(0 until array.length()).map{array.getJSONObject(it).let{day->PatternDay(if(day.isNull("start"))null else LocalTime.parse(day.getString("start")),day.getLong("minutes"))}}}} ?: listOf(PatternDay(LocalTime.of(8,0),480),PatternDay(null))
        CycleDialog(initial,{cycleEditor=false}){custom=it;preview=null;cycleEditor=false}
    }
}

@Composable fun LeaveDialog(employer: String, previous: LeaveEntity?, model: AppModel, dismiss: () -> Unit) {
    var date by rememberSaveable { mutableStateOf(previous?.date ?: LocalDate.now().toString()) }
    var hours by rememberSaveable { mutableStateOf(previous?.let { java.math.BigDecimal(it.minutes).divide(java.math.BigDecimal(60), 4, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString() } ?: "") }
    var approved by rememberSaveable { mutableStateOf(previous?.approved ?: false) }; var notes by rememberSaveable { mutableStateOf(previous?.notes ?: "") }; var invalid by remember { mutableStateOf(false) }
    var delete by remember { mutableStateOf(false) }
    FormDialog(R.string.record_leave, dismiss) {
        DateField(R.string.leave_date, date) { date=it }; Field(R.string.leave_hours, hours, {hours=it}); Toggle(R.string.leave_approved, approved, { approved=it }); Field(R.string.notes, notes, {notes=it}); Text(tr(R.string.leave_disclaimer))
        if(invalid) Text(tr(R.string.invalid_input), color=MaterialTheme.colorScheme.error)
        Action(R.string.save) { runCatching { val minutes=decimal(hours).multiply(java.math.BigDecimal(60)).longValueExact(); require(minutes>0); LocalDate.parse(date); model.leave(LeaveEntity(previous?.id ?: UUID.randomUUID().toString(),employer,date,minutes,approved,notes)); dismiss() }.onFailure { invalid=true } }
        if(previous != null) TextButton({delete=true}) {Text(tr(R.string.delete))}
    }
    if(delete) AlertDialog(onDismissRequest={delete=false},title={Text(tr(R.string.delete_leave))},confirmButton={TextButton({model.deleteLeave(previous!!.id);dismiss()}){Text(tr(R.string.delete))}},dismissButton={TextButton({delete=false}){Text(tr(R.string.cancel))}})
}

@Composable fun LeavePolicyDialog(state: AppState, employer: String, model: AppModel, dismiss: () -> Unit) {
    val old = state.planning.policies.find {it.employerId==employer}
    var start by rememberSaveable {mutableStateOf(old?.start ?: LocalDate.now().withDayOfYear(1).toString())}; var end by rememberSaveable {mutableStateOf(old?.endInclusive ?: LocalDate.now().withMonth(12).withDayOfMonth(31).toString())}
    var hours by rememberSaveable {mutableStateOf(old?.let {java.math.BigDecimal(it.entitlementMinutes).divide(java.math.BigDecimal(60),4,java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()} ?: "")}; var invalid by remember {mutableStateOf(false)}
    FormDialog(R.string.leave_entitlement,dismiss) { DateField(R.string.period_start,start){start=it}; DateField(R.string.period_end,end){end=it}; Field(R.string.leave_hours,hours,{hours=it}); Text(tr(R.string.leave_disclaimer)); if(invalid) Text(tr(R.string.invalid_input)); Action(R.string.save) {runCatching {val minutes=decimal(hours).multiply(java.math.BigDecimal(60)).longValueExact();require(minutes>=0&&LocalDate.parse(end)>=LocalDate.parse(start));model.leavePolicy(LeavePolicy(employer,start,end,minutes));dismiss()}.onFailure {invalid=true}} }
}

@Composable fun PaySettingsDialog(state: AppState, employer: String, model: AppModel, dismiss: () -> Unit) {
    val old=state.planning.pay.find {it.employerId==employer}
    var zone by rememberSaveable{mutableStateOf(old?.zone ?: ZoneId.systemDefault().id)}
    var anchor by rememberSaveable {mutableStateOf(old?.anchor ?: LocalDate.now().withDayOfMonth(1).toString())}; var payday by rememberSaveable {mutableStateOf(old?.payday ?: "")}; var frequency by rememberSaveable {mutableStateOf(old?.frequency ?: PayFrequency.MONTHLY.name)}; var invalid by remember {mutableStateOf(false)}
    FormDialog(R.string.pay_settings,dismiss) {
        Field(R.string.time_zone,zone,{zone=it})
        DateField(R.string.pattern_anchor,anchor){anchor=it}; Field(R.string.payment_date,payday,{payday=it},"YYYY-MM-DD")
        PayFrequency.entries.forEach { choice -> Row {RadioButton(frequency==choice.name,{frequency=choice.name});Text(tr(when(choice){PayFrequency.WEEKLY->R.string.frequency_weekly;PayFrequency.FORTNIGHTLY->R.string.frequency_fortnightly;PayFrequency.FOUR_WEEKLY->R.string.frequency_four_weekly;PayFrequency.MONTHLY->R.string.frequency_monthly}))} }
        if(invalid) Text(tr(R.string.invalid_input)); Action(R.string.save){runCatching{LocalDate.parse(anchor);payday.takeIf{it.isNotBlank()}?.let(LocalDate::parse);model.payConfig(PayConfig(employer,frequency,anchor,payday.takeIf{it.isNotBlank()},ZoneId.of(zone).id,Allocation.SPLIT.name));dismiss()}.onFailure{invalid=true}}
    }
}
