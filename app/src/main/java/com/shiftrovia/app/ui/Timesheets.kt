package com.shiftrovia.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import com.shiftrovia.app.*
import com.shiftrovia.app.R
import com.shiftrovia.core.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.*
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.math.BigDecimal

@Composable fun TimesheetsPanel(state: AppState, employer: String) {
    val model=LocalPremiumModel.current;val access=LocalPremiumAccess.current
    val context=LocalContext.current;val scope=rememberCoroutineScope();val locale=locale()
    var start by rememberSaveable{mutableStateOf(LocalDate.now().withDayOfMonth(1).toString())};var end by rememberSaveable{mutableStateOf(LocalDate.now().withDayOfMonth(LocalDate.now().lengthOfMonth()).toString())}
    var worker by rememberSaveable{mutableStateOf("")};var notes by rememberSaveable{mutableStateOf("")};var financial by rememberSaveable{mutableStateOf(false)}
    var confirm by remember{mutableStateOf<String?>(null)};var failure by remember{mutableStateOf(false)};var completed by remember{mutableStateOf(false)}
    val employerRecord=state.employers.find{it.id==employer}
    val zone=state.payZone(employer)
    val estimate=remember(start,end,state.shifts,state.salaries,employer,zone,employerRecord?.currency){runCatching { PayEngine.calculate(PayPeriod(employer,LocalDate.parse(start),LocalDate.parse(end),zone,employerRecord?.currency ?: "GBP"),state.shifts,state.salaries) }.getOrNull()}
    val selected=state.shifts.filter{it.employerId==employer && it.id in (estimate?.sourceShiftIds ?: emptyList())}
    fun textReport():String=buildString{
        val e=estimate!!
        appendLine("SHIFTROVIA · "+context.getString(R.string.timesheet));appendLine(worker);appendLine(employerRecord?.name ?: "");appendLine("$start — $end");appendLine(context.getString(R.string.timesheet_note));appendLine(java.time.ZonedDateTime.now().format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM).withLocale(locale)));appendLine()
        selected.forEach{s->
            appendLine(s.start.format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM).withLocale(locale))+" — "+s.end.format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT).withLocale(locale)))
            state.jobs.find{it.id==s.jobId}?.let{appendLine(it.title)}
            val one=EarningsEngine.calculate(e.period,listOf(s))
            appendLine(context.getString(R.string.paid_break)+": "+one.paidBreakMinutes+" min · "+context.getString(R.string.unpaid_break)+": "+one.unpaidMinutes+" min")
            val lines=e.lines.filter{it.shiftId==s.id}
            if(e.salaryAmountsUnknown)appendLine(context.getString(R.string.incomplete_estimate))else if(lines.any{!e.lineAmountKnown(it)})appendLine(context.getString(R.string.missing_rate))else{
                appendLine(context.getString(R.string.regular_hours)+": "+lines.filter{it.category==Category.REGULAR}.sumOf{it.minutes}+" min · "+context.getString(R.string.overtime_hours)+": "+lines.filter{it.category==Category.OVERTIME}.sumOf{it.minutes}+" min")
                if(financial)appendLine(context.getString(R.string.estimated_gross)+": "+formatMoney(e.policy.round(lines.fold(ZERO){a,b->a+b.exactAmount}),e.period.currency,locale))
            }
            appendLine()
        }
        appendLine(context.getString(R.string.regular_hours)+": "+e.regularMinutes+" min");appendLine(context.getString(R.string.overtime_hours)+": "+e.overtimeMinutes+" min")
        if(financial){e.salary?.let{appendLine(context.getString(R.string.salary_base)+": "+formatMoney(it.basePay,it.currency,locale));appendLine(context.getString(R.string.salary_scope_note))};appendLine(context.getString(R.string.estimated_gross)+": "+formatMoney(e.displayGross,e.period.currency,locale));appendLine(context.getString(R.string.gross_not_net))}
        if(!e.complete)appendLine(context.getString(R.string.incomplete_estimate));appendLine(notes)
    }
    fun salaryRows():List<List<String>> {
        if(!financial)return emptyList()
        val e=estimate ?: return emptyList();val salary=e.salary ?: return emptyList()
        fun row(label:Int,amount:BigDecimal)=listOf(worker,employerRecord?.name ?: "",context.getString(label),start,end,"","","","",context.getString(R.string.salary_scope_note),e.period.currency,e.policy.round(amount).toPlainString())
        return buildList{add(row(R.string.salary_base,salary.basePay));if(salary.bonus.compareTo(ZERO)!=0)add(row(R.string.bonuses,salary.bonus));if(salary.adjustment.compareTo(ZERO)!=0)add(row(R.string.adjustments,salary.adjustment))}
    }
    fun write(uri:android.net.Uri?,kind:String) {if(uri==null)return;scope.launch{runCatching{withContext(Dispatchers.IO){
        context.contentResolver.openOutputStream(uri)!!.use{stream->
            when(kind){
                "pdf"->{model?.requirePremium(PremiumFeature.PDF_TIMESHEETS);writePdf(stream,textReport())}
                "csv"->{model?.requirePremium(PremiumFeature.CSV_EXPORT);val e=estimate!!;val columns=listOf(R.string.worker_name,R.string.employer,R.string.job_title,R.string.start_time,R.string.end_time,R.string.regular_hours,R.string.overtime_hours,R.string.paid_break,R.string.unpaid_break,R.string.notes).map{key->context.getString(key)+(if(key in listOf(R.string.regular_hours,R.string.overtime_hours,R.string.paid_break,R.string.unpaid_break))" ("+context.getString(R.string.minutes)+")" else "")}+(if(financial)listOf(context.getString(R.string.currency),context.getString(R.string.estimated_gross))else emptyList());val data=listOf(columns)+selected.map{s->val lines=e.lines.filter{it.shiftId==s.id};val one=EarningsEngine.calculate(e.period,listOf(s));val known=lines.all{e.lineAmountKnown(it)}&&!e.salaryAmountsUnknown;val hoursKnown=lines.any{it.category==Category.REGULAR||it.category==Category.OVERTIME};listOf(worker,employerRecord?.name ?: "",state.jobs.find{it.id==s.jobId}?.title ?: "",s.start.toOffsetDateTime().toString(),s.end.toOffsetDateTime().toString(),if(hoursKnown)lines.filter{it.category==Category.REGULAR}.sumOf{it.minutes}.toString()else "",if(hoursKnown)lines.filter{it.category==Category.OVERTIME}.sumOf{it.minutes}.toString()else "",one.paidBreakMinutes.toString(),one.unpaidMinutes.toString(),notes)+(if(financial)listOf(s.currency,if(known)e.policy.round(lines.fold(ZERO){a,b->a+b.exactAmount}).toPlainString()else "")else emptyList())}+salaryRows();stream.bufferedWriter().use{writer->writer.write(data.joinToString("\r\n"){row->row.joinToString(","){csvCell(it)}})}}
                else->{val first=LocalDate.parse(start);val last=LocalDate.parse(end);val shifts=state.shifts.filter{it.employerId==employer&&it.status!=ShiftStatus.CANCELLED&&it.start.toLocalDate()<=last&&it.end.toLocalDate()>=first};stream.bufferedWriter().use{it.write(calendarIcs(shifts,context.getString(R.string.calendar)))}}
            }
        }
    }}.onSuccess{completed=true}.onFailure{failure=true}}}
    val pdf=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")){write(it,"pdf")}
    val csv=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")){write(it,"csv")}
    val ics=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/calendar")){write(it,"ics")}
    Panel{Text(tr(R.string.timesheets_exports),style=MaterialTheme.typography.titleLarge);Field(R.string.worker_name,worker,{worker=it});DateField(R.string.period_start,start){start=it};DateField(R.string.period_end,end){end=it};Field(R.string.notes,notes,{notes=it});Toggle(R.string.include_financial,financial,{financial=it});Text(tr(R.string.timesheet_note));Text(tr(R.string.timesheet_minutes));Button(onClick={if(access.allows(PremiumFeature.PDF_TIMESHEETS))confirm="pdf" else model?.premiumRequest?.value=PremiumFeature.PDF_TIMESHEETS},enabled=estimate!=null){Text(tr(R.string.export_pdf))};OutlinedButton(onClick={if(access.allows(PremiumFeature.CSV_EXPORT))confirm="csv" else model?.premiumRequest?.value=PremiumFeature.CSV_EXPORT},enabled=estimate!=null){Text(tr(R.string.export_csv))};OutlinedButton(onClick={confirm="ics"},enabled=estimate!=null){Text(tr(R.string.export_calendar))};OutlinedButton(onClick={confirm="text"},enabled=estimate!=null){Text(tr(R.string.copy_summary))};if(completed)Text(tr(R.string.export_complete));if(failure)Text(tr(R.string.storage_error),color=MaterialTheme.colorScheme.error)}
    if(confirm!=null)AlertDialog(onDismissRequest={confirm=null},title={Text(tr(R.string.export_notice_title))},text={Text(tr(R.string.export_notice))},confirmButton={TextButton({val kind=confirm;confirm=null;when(kind){"pdf"->pdf.launch("Shiftrovia-timesheet-$start.pdf");"csv"->csv.launch("Shiftrovia-timesheet-$start.csv");"text"->{(context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("Shiftrovia",textReport()));completed=true};else->ics.launch("Shiftrovia-calendar-$start.ics")}}){Text(tr(R.string.export))}},dismissButton={TextButton({confirm=null}){Text(tr(R.string.cancel))}})
}
