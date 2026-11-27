package com.shiftrovia.app.ui

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import com.shiftrovia.app.R
import com.shiftrovia.app.data.*
import com.shiftrovia.core.*
import org.json.JSONArray
import java.math.BigDecimal
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable fun CalculationTrail(revision:PayslipRevision,expected:Estimate){
    val sources=remember(revision){runCatching{val list=JSONArray(revision.sourceJson);(0 until list.length()).map{Codec.readShift(list.getString(it))}.associateBy{it.id}}.getOrDefault(emptyMap())}
    Panel {
        Text(tr(R.string.calculation_trail),Modifier.testTag("comparison:ledger"),style=MaterialTheme.typography.titleLarge)
        Text(tr(R.string.rounding_note))
        expected.lines.forEach{line->
            val source=sources[line.shiftId]
            val label=when(line.category){Category.REGULAR->R.string.basic_pay;Category.OVERTIME->R.string.overtime_pay;Category.ALLOWANCE->R.string.allowances;Category.BONUS->R.string.bonuses;Category.ADJUSTMENT->R.string.adjustments}
            HorizontalDivider()
            source?.let{Text(it.start.format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM).withLocale(locale()))+" — "+it.end.toLocalTime().format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale())),fontWeight=FontWeight.SemiBold)}
            PairLine(tr(label),formatMoney(expected.policy.round(line.exactAmount),expected.period.currency,locale()))
            if(line.minutes>0)PairLine(tr(R.string.minutes),formatNumber(BigDecimal(line.minutes),locale()))
            line.rate?.let{PairLine(tr(R.string.applied_hourly_rate),formatRate(it,expected.period.currency,locale()))}
            source?.let{PairLine(tr(R.string.clock_basis),tr(if(it.method==ClockMethod.ELAPSED)R.string.actual_elapsed else R.string.contractual_clock))}
        }
        Text("v${EarningsEngine.VERSION}")
        Text(tr(R.string.allocation_used)+" "+tr(when(expected.period.allocation){Allocation.SPLIT->R.string.split_at_boundary;Allocation.START_DATE->R.string.allocate_start;Allocation.END_DATE->R.string.allocate_end}))
    }
}
