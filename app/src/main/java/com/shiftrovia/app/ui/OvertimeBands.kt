package com.shiftrovia.app.ui

import androidx.compose.material3.*
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.shiftrovia.app.R
import com.shiftrovia.core.*
import java.util.UUID

internal fun thresholdLabel(value:Threshold)=when(value){Threshold.DAILY->R.string.daily;Threshold.WEEKLY->R.string.weekly;Threshold.PAY_PERIOD->R.string.pay_period}

@Composable internal fun OvertimeBandDialog(previous:OvertimeRule?,dismiss:()->Unit,save:(OvertimeRule)->Unit){
    var threshold by rememberSaveable{mutableStateOf(previous?.threshold ?: Threshold.DAILY)}
    var minutes by rememberSaveable{mutableStateOf(previous?.afterMinutes?.toString() ?: "480")}
    var multiplier by rememberSaveable{mutableStateOf(previous?.multiplier?.toPlainString() ?: "1.5")}
    var priority by rememberSaveable{mutableStateOf(previous?.priority?.toString() ?: "0")}
    var invalid by remember{mutableStateOf(false)}
    FormDialog(R.string.overtime_bands,dismiss){
        Threshold.entries.forEach{choice->Row{RadioButton(threshold==choice,{threshold=choice});Text(tr(thresholdLabel(choice)))}}
        Field(R.string.threshold_minutes,minutes,{minutes=it});Field(R.string.overtime_multiplier,multiplier,{multiplier=it});Field(R.string.band_priority,priority,{priority=it});Text(tr(R.string.band_priority_note))
        if(invalid)Text(tr(R.string.invalid_input),color=MaterialTheme.colorScheme.error)
        Action(R.string.save){runCatching{save(OvertimeRule(previous?.id ?: UUID.randomUUID().toString(),threshold,minutes.toLong(),decimal(multiplier),priority.toInt()))}.onFailure{invalid=true}}
    }
}
