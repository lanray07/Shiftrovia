package com.shiftrovia.app.ui
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.shiftrovia.app.*
import com.shiftrovia.app.R
import com.shiftrovia.core.*
import java.time.*
import java.time.format.*

@Composable internal fun WorkloadPanel(state:AppState,employer:String,from:LocalDate,through:LocalDate){
    val records=state.shifts.filter{it.employerId==employer};val facts=remember(records,from,through){workload(records,from,through,ZoneId.systemDefault())};val currentLocale=locale()
    Panel{
        Text(tr(R.string.workload),style=MaterialTheme.typography.titleLarge)
        Text(tr(R.string.workload_note))
        Text(tr(R.string.consecutive_days).format(locale(),facts.longestConsecutiveDays))
        Text(tr(R.string.overlap_count).format(locale(),facts.overlaps.size))
        fun label(id:String)=records.first{it.id==id}.start.format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT).withLocale(currentLocale))
        facts.overlaps.take(5).forEach{Text(label(it.first)+" / "+label(it.second)+" · "+tr(R.string.overlap_minutes).format(locale(),it.minutes))}
        facts.gaps.take(5).forEach{Text(label(it.next)+" · "+tr(R.string.rest_minutes).format(locale(),it.minutes))}
        facts.restDays.firstOrNull{it>=LocalDate.now()}?.let{PairLine(tr(R.string.next_rest_day),it.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale())))}
    }
}
