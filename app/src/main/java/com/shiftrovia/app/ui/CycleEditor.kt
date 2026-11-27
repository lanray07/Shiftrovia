package com.shiftrovia.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.shiftrovia.app.R
import com.shiftrovia.core.PatternDay
import java.time.LocalTime

@Composable internal fun CycleDialog(initial:List<PatternDay>,dismiss:()->Unit,save:(List<PatternDay>)->Unit){
    var days by remember{mutableStateOf(initial)};var edit by remember{mutableStateOf<Int?>(null)}
    FormDialog(R.string.edit_cycle,dismiss){
        Text(tr(R.string.cycle_edit_note))
        days.forEachIndexed{index,day->Row{
            TextButton({edit=index},Modifier.weight(1f)){Text("${index+1} · "+(day.start?.let{"$it · ${day.durationMinutes} min"} ?: tr(R.string.rest_day)))}
            TextButton({days=days.filterIndexed{i,_->i!=index}}){Text(tr(R.string.delete))}
        }}
        Button(onClick={days=days+PatternDay(LocalTime.of(8,0),480)},enabled=days.size<366){Text(tr(R.string.add_work_day))}
        Button(onClick={days=days+PatternDay(null)},enabled=days.size<366,modifier=Modifier.testTag("cycle:add-rest")){Text(tr(R.string.add_rest_day))}
        Button(onClick={save(days)},enabled=days.isNotEmpty(),modifier=Modifier.testTag("cycle:save")){Text(tr(R.string.save))}
    }
    edit?.let{index->CycleDayDialog(days[index],{edit=null}){day->days=days.mapIndexed{i,old->if(i==index)day else old};edit=null}}
}
@Composable private fun CycleDayDialog(day:PatternDay,dismiss:()->Unit,save:(PatternDay)->Unit){
    var rest by rememberSaveable{mutableStateOf(day.start==null)};var start by rememberSaveable{mutableStateOf(day.start?.toString() ?: "08:00")};var duration by rememberSaveable{mutableStateOf(day.durationMinutes.takeIf{it>0}?.toString() ?: "480")};var invalid by remember{mutableStateOf(false)}
    FormDialog(R.string.edit_cycle,dismiss){Toggle(R.string.rest_day,rest,{rest=it});if(!rest){Field(R.string.pattern_start_time,start,{start=it});Field(R.string.pattern_duration,duration,{duration=it})};if(invalid)Text(tr(R.string.invalid_input));Action(R.string.save){runCatching{save(if(rest)PatternDay(null)else PatternDay(LocalTime.parse(start),duration.toLong()))}.onFailure{invalid=true}}}
}
