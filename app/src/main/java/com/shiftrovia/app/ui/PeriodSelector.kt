package com.shiftrovia.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.runtime.saveable.rememberSaveable
import com.shiftrovia.app.AppState
import com.shiftrovia.app.R
import com.shiftrovia.core.*
import java.time.*
import java.time.format.*

@Composable fun ReportingPeriod(state:AppState,employer:String):PeriodDates {
    val config=state.planning.pay.find{it.employerId==employer}
    val today=LocalDate.now(config?.let{ZoneId.of(it.zone)} ?: ZoneId.systemDefault())
    val monthly=PeriodDates(today.withDayOfMonth(1),today.withDayOfMonth(today.lengthOfMonth()))
    val current=config?.let{payDates(LocalDate.parse(it.anchor),today,PayFrequency.valueOf(it.frequency))} ?: monthly
    var mode by rememberSaveable{mutableStateOf(if(config==null)"month" else "current")}
    var first by rememberSaveable{mutableStateOf(current.start.toString())};var last by rememberSaveable{mutableStateOf(current.endInclusive.toString())};var open by remember{mutableStateOf(false)}
    val selected=when(mode){"today"->PeriodDates(today,today);"week"->{val start=today.with(java.time.temporal.TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));PeriodDates(start,start.plusDays(6))};"current"->current;"previous"->config?.let{payDates(LocalDate.parse(it.anchor),current.start.minusDays(1),PayFrequency.valueOf(it.frequency))} ?: PeriodDates(monthly.start.minusMonths(1),monthly.start.minusDays(1));"custom"->PeriodDates(LocalDate.parse(first),LocalDate.parse(last));else->monthly}
    OutlinedButton({open=true}){Text(selected.start.format(dateFormatter(FormatStyle.MEDIUM))+" — "+selected.endInclusive.format(dateFormatter(FormatStyle.MEDIUM)))}
    if(mode=="custom"){DateField(R.string.period_start,first){first=it;if(LocalDate.parse(last)<LocalDate.parse(it))last=it};DateField(R.string.period_end,last){last=it;if(LocalDate.parse(first)>LocalDate.parse(it))first=it}}
    if(open)AlertDialog(onDismissRequest={open=false},title={Text(tr(R.string.choose_period))},text={Column{listOf("today" to R.string.period_today,"week" to R.string.period_week,"month" to R.string.period_month,"current" to R.string.period_current,"previous" to R.string.period_previous,"custom" to R.string.period_custom).forEach{(value,label)->TextButton({mode=value;open=false}){Text(tr(label))}}}},confirmButton={})
    return selected
}

@Composable fun CurrencyChoice(state:AppState,employer:String,initial:String):String {
    var selected by rememberSaveable(employer){mutableStateOf(initial)};var open by remember{mutableStateOf(false)}
    val currencies=(state.shifts.filter{it.employerId==employer}.map{it.currency}+state.salaries.filter{it.employerId==employer}.map{it.currency}+initial).distinct().sorted()
    if(currencies.size>1){OutlinedButton({open=true}){Text(tr(R.string.currency_display)+" · "+selected)};DropdownMenu(open,{open=false},modifier=Modifier.dismissOnEscape{open=false}){currencies.forEach{currency->DropdownMenuItem({Text(currency)},{selected=currency;open=false})}}}
    return selected
}
