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
    val context=LocalContext.current;val scope=rememberCoroutineScope();val locale=locale()
    var start by rememberSaveable{mutableStateOf(LocalDate.now().withDayOfMonth(1).toString())};var end by rememberSaveable{mutableStateOf(LocalDate.now().withDayOfMonth(LocalDate.now().lengthOfMonth()).toString())}
    var confirm by remember{mutableStateOf<String?>(null)};var failure by remember{mutableStateOf(false)};var completed by remember{mutableStateOf(false)}
    val employerRecord=state.employers.find{it.id==employer}
    val estimate=remember(start,end,state.shifts,employer){runCatching { EarningsEngine.calculate(PayPeriod(employer,LocalDate.parse(start),LocalDate.parse(end),ZoneId.systemDefault(),employerRecord?.currency ?: "GBP"),state.shifts) }.getOrNull()}
    val selected=state.shifts.filter{it.employerId==employer && it.id in (estimate?.sourceShiftIds ?: emptyList())}
    fun write(uri:android.net.Uri?,kind:String) {if(uri==null)return;scope.launch{runCatching{withContext(Dispatchers.IO){
        context.contentResolver.openOutputStream(uri)!!.use{stream->
            when(kind){
                "pdf"->{val e=estimate!!;val body=buildString{appendLine(context.getString(R.string.timesheet));appendLine(employerRecord?.name ?: "");appendLine("$start — $end");appendLine(context.getString(R.string.gross_not_net));appendLine();selected.forEach{s->appendLine(s.start.format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM).withLocale(locale))+" — "+s.end.format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT).withLocale(locale)));appendLine(context.getString(R.string.hourly_rate)+": "+(s.hourlyRate?.toPlainString()?:"—")+" "+s.currency);appendLine()};appendLine(context.getString(R.string.estimated_gross)+": "+formatMoney(e.gross,e.period.currency,locale));if(!e.complete)appendLine(context.getString(R.string.incomplete_estimate))};writePdf(stream,body)}
                "csv"->{val columns=listOf(context.getString(R.string.start_time),context.getString(R.string.end_time),context.getString(R.string.currency),context.getString(R.string.hourly_rate),context.getString(R.string.estimated_gross));val data=listOf(columns)+selected.map{s->listOf(s.start.toOffsetDateTime().toString(),s.end.toOffsetDateTime().toString(),s.currency,s.hourlyRate?.toPlainString()?:"",estimate!!.policy.round(estimate.lines.filter{it.shiftId==s.id}.fold(ZERO){a,b->a+b.exactAmount}).toPlainString())};stream.bufferedWriter().use{writer->writer.write(data.joinToString("\r\n"){row->row.joinToString(","){csvCell(it)}})}}
                else->{val first=LocalDate.parse(start);val last=LocalDate.parse(end);val shifts=state.shifts.filter{it.employerId==employer&&it.status!=ShiftStatus.CANCELLED&&it.start.toLocalDate()<=last&&it.end.toLocalDate()>=first};stream.bufferedWriter().use{it.write(calendarIcs(shifts,context.getString(R.string.calendar)))}}
            }
        }
    }}.onSuccess{completed=true}.onFailure{failure=true}}}
    val pdf=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")){write(it,"pdf")}
    val csv=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")){write(it,"csv")}
    val ics=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/calendar")){write(it,"ics")}
    Panel{Text(tr(R.string.timesheets_exports),style=MaterialTheme.typography.titleLarge);DateField(R.string.period_start,start){start=it};DateField(R.string.period_end,end){end=it};Text(tr(R.string.timesheet_note));Button(onClick={confirm="pdf"},enabled=estimate!=null){Text(tr(R.string.export_pdf))};OutlinedButton(onClick={confirm="csv"},enabled=estimate!=null){Text(tr(R.string.export_csv))};OutlinedButton(onClick={confirm="ics"},enabled=estimate!=null){Text(tr(R.string.export_calendar))};if(completed)Text(tr(R.string.export_complete));if(failure)Text(tr(R.string.storage_error),color=MaterialTheme.colorScheme.error)}
    if(confirm!=null)AlertDialog(onDismissRequest={confirm=null},title={Text(tr(R.string.export_notice_title))},text={Text(tr(R.string.export_notice))},confirmButton={TextButton({val kind=confirm;confirm=null;when(kind){"pdf"->pdf.launch("Shiftrovia-timesheet-$start.pdf");"csv"->csv.launch("Shiftrovia-timesheet-$start.csv");else->ics.launch("Shiftrovia-calendar-$start.ics")}}){Text(tr(R.string.export))}},dismissButton={TextButton({confirm=null}){Text(tr(R.string.cancel))}})
}
