package com.shiftrovia.app.ui

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxWidth
import java.time.*
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import com.shiftrovia.app.R
import androidx.compose.ui.platform.LocalContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun DateField(label: Int, value: String, change: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val parsed = runCatching { LocalDate.parse(value) }.getOrDefault(LocalDate.now())
    OutlinedButton({open=true}, modifier=Modifier.fillMaxWidth()) { Text(tr(label) + " · " + parsed.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale()))) }
    if(open) {
        val picker = rememberDatePickerState(initialSelectedDateMillis=parsed.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(), yearRange=1900..2200)
        DatePickerDialog(onDismissRequest={open=false},confirmButton={TextButton({picker.selectedDateMillis?.let{change(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString())};open=false}){Text(tr(R.string.save))}},dismissButton={TextButton({open=false}){Text(tr(R.string.cancel))}}) { DatePicker(picker) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun DateTimeField(label:Int,value:String,zone:String,change:(String)->Unit) {
    val context=LocalContext.current;val activity=LocalHostActivity.current;val userLocale=locale()
    val parsed=runCatching{OffsetDateTime.parse(value)}.getOrNull()
    val initial=parsed?.toLocalDateTime() ?: LocalDateTime.now().withSecond(0).withNano(0)
    var open by remember{mutableStateOf(false)};var invalid by remember{mutableStateOf(false)}
    var candidate by remember{mutableStateOf<LocalDateTime?>(null)}
    OutlinedButton({open=true},modifier=Modifier.fillMaxWidth()){Text(tr(label)+" · "+(parsed?.format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM).withLocale(userLocale)) ?: "—"))}
    if(open) {
        val picker=rememberDatePickerState(initialSelectedDateMillis=initial.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),yearRange=1900..2200)
        DatePickerDialog(onDismissRequest={open=false},confirmButton={TextButton({
            val date=picker.selectedDateMillis?.let{Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()}
            open=false
            if(date!=null&&activity!=null) {
                val theme=android.view.ContextThemeWrapper(activity,android.R.style.Theme_Material_Light_Dialog_Alert)
                theme.applyOverrideConfiguration(android.content.res.Configuration(context.resources.configuration))
                android.app.TimePickerDialog(theme,{_,hour,minute->candidate=date.atTime(hour,minute)},initial.hour,initial.minute,android.text.format.DateFormat.is24HourFormat(context)).show()
            }
        }){Text(tr(android.R.string.ok))}},dismissButton={TextButton({open=false}){Text(tr(R.string.cancel))}}){DatePicker(picker)}
    }
    candidate?.let { local ->
        val offsets=runCatching{ZoneId.of(zone).rules.getValidOffsets(local)}.getOrDefault(emptyList())
        when(offsets.size) {
            0->{LaunchedEffect(local){candidate=null;invalid=true}}
            1->{LaunchedEffect(local){change(OffsetDateTime.of(local,offsets[0]).toString());candidate=null}}
            else->AlertDialog(onDismissRequest={candidate=null},title={Text(tr(R.string.time_zone))},text={androidx.compose.foundation.layout.Column{offsets.forEach{offset->TextButton({change(OffsetDateTime.of(local,offset).toString());candidate=null}){Text(local.format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM).withLocale(userLocale))+" · "+offset.id)}}}},confirmButton={},dismissButton={TextButton({candidate=null}){Text(tr(R.string.cancel))}})
        }
    }
    if(invalid) Text(tr(R.string.invalid_input),color=MaterialTheme.colorScheme.error)
}
