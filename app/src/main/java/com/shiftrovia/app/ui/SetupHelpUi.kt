package com.shiftrovia.app.ui

import android.text.format.DateFormat
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.shiftrovia.app.*
import com.shiftrovia.app.R
import java.time.format.*
import java.util.Locale

internal val LocalDisplayPreferences=staticCompositionLocalOf{DisplayPreferences()}
internal fun readDisplay(p:android.content.SharedPreferences)=DisplayPreferences(p.getString("display_region","")!!,p.getString("display_currency","GBP")!!,p.getBoolean("display_iso",false),p.getString("display_clock","device")!!)
@Composable internal fun dateFormatter(style:FormatStyle=FormatStyle.MEDIUM)=LocalDisplayPreferences.current.dateFormatter(locale(),style)
@Composable internal fun timeFormatter()=LocalDisplayPreferences.current.timeFormatter(locale(),DateFormat.is24HourFormat(LocalContext.current))
@Composable internal fun dateTimeFormatter(style:FormatStyle=FormatStyle.MEDIUM):DateTimeFormatter=DateTimeFormatterBuilder().append(dateFormatter(style)).appendLiteral(" · ").append(timeFormatter()).toFormatter(locale())

@OptIn(ExperimentalLayoutApi::class)
@Composable fun DisplayControls(tag:String,language:(String)->Unit) {
    val context=LocalContext.current;val options=LocalDisplayPreferences.current
    var region by rememberSaveable{mutableStateOf(options.region)};var currency by rememberSaveable{mutableStateOf(options.currency)}
    var iso by rememberSaveable{mutableStateOf(options.isoDates)};var clock by rememberSaveable{mutableStateOf(options.clock)}
    var invalid by remember{mutableStateOf(false)};var saved by remember{mutableStateOf(false)}
    Panel {
        Text(tr(R.string.setup_preferences),style=MaterialTheme.typography.titleLarge);LanguagePicker(tag,language)
        Field(R.string.setup_region,region,{region=it.uppercase(Locale.ROOT);saved=false},"GB")
        Field(R.string.currency,currency,{currency=it.uppercase(Locale.ROOT);saved=false},"GBP")
        Text(tr(R.string.setup_region_note));Toggle(R.string.setup_iso,iso,{iso=it;saved=false})
        FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) { listOf("device" to R.string.setup_clock_device,"12" to R.string.setup_clock_12,"24" to R.string.setup_clock_24).forEach{(key,label)->FilterChip(clock==key,{clock=key;saved=false},label={Text(tr(label))})} }
        Action(R.string.save_preferences) {
            runCatching { val v=DisplayPreferences(region.trim(),currency.trim(),iso,clock);WorkloadOptions.preferences(context).edit().putString("display_region",v.region).putString("display_currency",v.currency).putBoolean("display_iso",v.isoDates).putString("display_clock",v.clock).apply();invalid=false;saved=true }.onFailure{invalid=true;saved=false}
        }
        if(invalid)Text(tr(R.string.invalid_input),color=MaterialTheme.colorScheme.error)
        if(saved)Text(tr(R.string.preferences_saved))
        Text(tr(R.string.setup_format_note))
    }
}
@Composable fun SetupPage(state:AppState,model:AppModel,tag:String,finish:()->Unit) {
    var step by rememberSaveable{mutableIntStateOf(0)};var employer by rememberSaveable{mutableStateOf(state.employers.firstOrNull()?.id ?: "")}
    var profile by remember{mutableStateOf(false)};var pay by remember{mutableStateOf(false)};var salary by remember{mutableStateOf(false)};var shift by remember{mutableStateOf(false)}
    val selected=state.employers.find{it.id==employer} ?: state.employers.firstOrNull()
    PageTitle(tr(R.string.setup_title),tr(R.string.setup_intro));Text(tr(R.string.setup_step).format(locale(),step+1,5),modifier=Modifier.testTag("setup:step"))
    LinearProgressIndicator(progress={ (step+1)/5f },modifier=Modifier.fillMaxWidth())
    when(step) {
        0 -> { Image(painterResource(R.drawable.onboarding_workers),null,Modifier.fillMaxWidth().heightIn(max=220.dp));DisplayControls(tag,model::locale) }
        1 -> Panel { Text(tr(R.string.setup_employer_note));Action(R.string.add_employer){profile=true};selected?.let{Text(it.name)} }
        2 -> { Panel {Text(tr(R.string.setup_pay_note));if(selected!=null){EmployerChoice(state,selected.id){employer=it};Action(R.string.configure_pay){pay=true};Action(R.string.prepare_salary){salary=true}}else Text(tr(R.string.setup_needs_employer))} }
        3 -> Panel { Text(tr(R.string.setup_shift_note));if(selected!=null){EmployerChoice(state,selected.id){employer=it};Action(R.string.add_shift){shift=true};Text(tr(R.string.setup_shift_count).format(locale(),state.shifts.count{it.employerId==selected.id}))}else Text(tr(R.string.setup_needs_employer)) }
        4 -> { Panel{Text(tr(R.string.local_first));Text(tr(R.string.privacy_detail));Text(tr(R.string.voice_privacy));Text(tr(R.string.setup_privacy_note))};ReminderControls(state);WorkloadAlertControls();AppLockControls() }
    }
    Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        if(step>0)TextButton({step--}){Text(tr(R.string.back))}
        if(step<4)Button({step++},modifier=Modifier.testTag("setup:next")){Text(tr(R.string.next))}else Button(finish,modifier=Modifier.testTag("setup:finish")){Text(tr(R.string.setup_finish))}
        TextButton(finish,modifier=Modifier.testTag("setup:skip")){Text(tr(R.string.setup_skip))}
    }
    Text(tr(R.string.setup_resume_note))
    if(profile)EmployerDialog(null,{profile=false}){model.employer(it);employer=it.id;profile=false}
    if(pay&&selected!=null)PaySettingsDialog(state,selected.id,model){pay=false}
    if(salary&&selected!=null)SalaryDialog(state,selected.id,null,model){salary=false}
    if(shift&&selected!=null)ShiftDialog(state,selected.id,null,{shift=false}){model.shift(it);shift=false}
}
@Composable fun HelpPage(back:()->Unit) {
    var query by rememberSaveable{mutableStateOf("")};var expanded by rememberSaveable{mutableStateOf(-1)}
    TextButton(back){Text(tr(R.string.back))};PageTitle(tr(R.string.help_title),tr(R.string.help_intro))
    Field(R.string.help_search,query,{query=it.take(200)})
    val topics=listOf(R.string.help_start to R.string.help_start_body,R.string.help_pay to R.string.help_pay_body,R.string.help_comparison to R.string.help_comparison_body,R.string.help_workload to R.string.help_workload_body,R.string.help_assistant to R.string.help_assistant_body,R.string.help_privacy to R.string.help_privacy_body)
    val needle=query.trim().lowercase(locale());var count=0
    topics.forEachIndexed { i,(title,body)->
        val heading=tr(title);val text=tr(body)
        if(needle.isEmpty() || needle in (heading+" "+text).lowercase(locale())){count++;Panel{TextButton({expanded=if(expanded==i)-1 else i},modifier=Modifier.testTag("help:topic:$i")){Text(heading,style=MaterialTheme.typography.titleMedium)};if(expanded==i || needle.isNotEmpty())Text(text,modifier=Modifier.testTag("help:body:$i"))}}
    }
    if(count==0)Text(tr(R.string.help_no_results))
}
