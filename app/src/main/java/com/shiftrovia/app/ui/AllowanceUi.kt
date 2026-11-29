package com.shiftrovia.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shiftrovia.app.R
import com.shiftrovia.core.*
import java.time.*
import java.util.UUID

internal fun allowanceKindLabel(kind:AllowanceKind)=when(kind){AllowanceKind.FIXED_SHIFT->R.string.fixed_allowance;AllowanceKind.PER_HOUR->R.string.hourly_allowance;AllowanceKind.PERCENT_BASE->R.string.percentage_allowance}
@Composable fun AllowanceControls(values:List<Allowance>,change:(List<Allowance>)->Unit)=AllowanceControls(values,true,change)
@Composable fun AllowanceControls(values:List<Allowance>,canAdd:Boolean,change:(List<Allowance>)->Unit) {
    val language=locale()
    var open by remember{mutableStateOf(false)};var edited by remember{mutableStateOf<Allowance?>(null)};var remove by remember{mutableStateOf<Allowance?>(null)}
    Panel {
        Text(tr(R.string.allowance_editor),style=MaterialTheme.typography.titleLarge);Text(tr(R.string.allowance_editor_note))
        values.forEachIndexed { index,a ->
            val entry=formatNumber(decimal((index+1).toString()),language)+" · "+a.label.ifBlank{tr(allowanceKindLabel(a.kind))}
            val editLabel=tr(R.string.edit)+", "+entry
            val duplicateLabel=tr(R.string.duplicate)+", "+entry
            val deleteLabel=tr(R.string.delete)+", "+entry
            HorizontalDivider();Text(a.label.ifBlank{tr(allowanceKindLabel(a.kind))},fontWeight=FontWeight.SemiBold)
            Text(tr(allowanceKindLabel(a.kind))+" · "+formatNumber(a.value,locale()))
            Text(if(a.startTime==null)tr(R.string.allowance_whole_day)else "${a.startTime} — ${a.endTime}")
            Text(a.days.sortedBy{it.value}.joinToString(" · "){it.getDisplayName(java.time.format.TextStyle.SHORT,language)})
            Text(tr(if(a.includeOvertime)R.string.allowance_ot_included else R.string.allowance_ot_excluded))
            ActionGroup {
                TextButton({edited=a;open=true},modifier=Modifier.testTag("allowance:edit:$index").semantics{contentDescription=editLabel}){Text(tr(R.string.edit),Modifier.clearAndSetSemantics{})}
                TextButton(enabled=canAdd,onClick={change(values+ a.copy(id=UUID.randomUUID().toString()))},modifier=Modifier.testTag("allowance:duplicate:$index").semantics{contentDescription=duplicateLabel}){Text(tr(R.string.duplicate),Modifier.clearAndSetSemantics{})}
                TextButton({remove=a},modifier=Modifier.testTag("allowance:delete:$index").semantics{contentDescription=deleteLabel}){Text(tr(R.string.delete),Modifier.clearAndSetSemantics{})}
            }
        }
        Button(enabled=canAdd,onClick={edited=null;open=true},modifier=Modifier.testTag("allowance:add")){Text(tr(R.string.add_allowance))}
        if(!canAdd)PremiumFeatureNotice(PremiumFeature.CUSTOM_ALLOWANCES)
        Text(tr(R.string.allowance_save_shift_note))
    }
    if(open)AllowanceDialog(edited,{open=false}) { value -> change(if(values.any{it.id==value.id})values.map{if(it.id==value.id)value else it}else values+value);open=false }
    remove?.let { a -> AlertDialog(onDismissRequest={remove=null},title={Text(tr(R.string.delete_allowance))},text={Text(a.label.ifBlank{tr(allowanceKindLabel(a.kind))})},confirmButton={TextButton({change(values.filterNot{it.id==a.id});remove=null},modifier=Modifier.testTag("allowance:confirm-delete")){Text(tr(R.string.delete))}},dismissButton={TextButton({remove=null}){Text(tr(R.string.cancel))}}) }
}
@OptIn(ExperimentalLayoutApi::class)
@Composable fun AllowanceDialog(old:Allowance?,dismiss:()->Unit,save:(Allowance)->Unit) {
    val id=remember{old?.id ?: UUID.randomUUID().toString()}
    var label by rememberSaveable{mutableStateOf(old?.label ?: "")};var kind by rememberSaveable{mutableStateOf(old?.kind ?: AllowanceKind.FIXED_SHIFT)};var value by rememberSaveable{mutableStateOf(old?.value?.toPlainString() ?: "")}
    var first by rememberSaveable{mutableStateOf(old?.startTime?.toString() ?: "")};var last by rememberSaveable{mutableStateOf(old?.endTime?.toString() ?: "")};var days by remember{mutableStateOf(old?.days ?: DayOfWeek.entries.toSet())};var overtime by rememberSaveable{mutableStateOf(old?.includeOvertime ?: true)};var invalid by remember{mutableStateOf(false)}
    FormDialog(R.string.allowance_editor,dismiss) {
        Field(R.string.allowance_label,label,{label=it.take(120)})
        AllowanceKind.entries.forEach { option -> FilterChip(kind==option,{kind=option},label={Text(tr(allowanceKindLabel(option)))},modifier=Modifier.testTag("allowance:kind:${option.name}")) }
        Field(R.string.allowance_value,value,{value=it});Field(R.string.night_window_start,first,{first=it},"22:00");Field(R.string.night_window_end,last,{last=it},"06:00")
        Text(tr(R.string.allowance_window_note))
        FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){DayOfWeek.entries.forEach{day->
            val fullDay=day.getDisplayName(java.time.format.TextStyle.FULL,locale())
            FilterChip(day in days,{days=if(day in days)days-day else days+day},label={Text(day.getDisplayName(java.time.format.TextStyle.SHORT,locale()),Modifier.clearAndSetSemantics{})},modifier=Modifier.testTag("allowance:day:${day.name}").semantics{contentDescription=fullDay})
        }}
        Toggle(R.string.allowance_include_ot,overtime,{overtime=it})
        if(invalid)InputError()
        Button({runCatching{require(first.isBlank()==last.isBlank());require(days.isNotEmpty());save(Allowance(id,kind,decimal(value),first.takeIf{it.isNotBlank()}?.let(LocalTime::parse),last.takeIf{it.isNotBlank()}?.let(LocalTime::parse),days,overtime,label.trim()))}.onFailure{invalid=true}},modifier=Modifier.testTag("allowance:save")){Text(tr(R.string.save_allowance))}
    }
}
