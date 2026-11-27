package com.shiftrovia.app.ui

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.shiftrovia.app.*
import com.shiftrovia.app.R
import com.shiftrovia.core.*
import kotlinx.coroutines.launch
import java.time.*
import java.util.UUID

@Composable fun SalaryPanel(state:AppState,employer:String,model:AppModel){
    var edit by remember{mutableStateOf<SalaryPayment?>(null)};var open by remember{mutableStateOf(false)};var remove by remember{mutableStateOf<SalaryPayment?>(null)}
    Panel{
        Text(tr(R.string.salary_workflow),style=MaterialTheme.typography.titleLarge);Text(tr(R.string.salary_scope_note))
        Action(R.string.prepare_salary){edit=null;open=true}
        state.salaries.filter{it.employerId==employer}.sortedByDescending{it.start}.forEach{s->
            Text("${s.start} — ${s.endInclusive} · "+formatMoney(s.basePay,s.currency,locale()))
            Text(tr(if(s.confirmed)R.string.salary_confirmed else R.string.salary_unconfirmed))
            TextButton({edit=s;open=true}){Text(tr(R.string.edit))};TextButton({remove=s}){Text(tr(R.string.delete))}
        }
    }
    if(open)SalaryDialog(state,employer,edit,model){open=false}
    remove?.let{s->AlertDialog(onDismissRequest={remove=null},title={Text(tr(R.string.delete_salary))},text={Text(tr(R.string.salary_history_note))},confirmButton={TextButton({model.deleteSalary(s.id);remove=null}){Text(tr(R.string.delete))}},dismissButton={TextButton({remove=null}){Text(tr(R.string.cancel))}})}
}
@Composable fun SalaryDialog(state:AppState,employer:String,old:SalaryPayment?,model:AppModel,dismiss:()->Unit){
    val profile=state.employers.first{it.id==employer};val config=state.planning.pay.find{it.employerId==employer}
    val currency=old?.currency ?: profile.currency
    val today=LocalDate.now(config?.let{ZoneId.of(it.zone)} ?: ZoneId.systemDefault())
    val dates=config?.let{payDates(LocalDate.parse(it.anchor),today,PayFrequency.valueOf(it.frequency))} ?: PeriodDates(today.withDayOfMonth(1),today.withDayOfMonth(today.lengthOfMonth()))
    var first by rememberSaveable{mutableStateOf((old?.start ?: dates.start).toString())};var last by rememberSaveable{mutableStateOf((old?.endInclusive ?: dates.endInclusive).toString())}
    var amount by rememberSaveable{mutableStateOf(old?.basePay?.toPlainString() ?: "")};var annual by rememberSaveable{mutableStateOf(old?.annualAmount?.toPlainString() ?: "")};var payments by rememberSaveable{mutableStateOf(old?.paymentsPerYear?.toString() ?: "")}
    var notes by rememberSaveable{mutableStateOf(old?.notes ?: "")};var confirmed by rememberSaveable{mutableStateOf(old?.confirmed ?: false)};var extras by rememberSaveable{mutableStateOf(old?.includeExtras ?: false)}
    var bonus by rememberSaveable{mutableStateOf(old?.bonus?.toPlainString() ?: "0")};var adjustment by rememberSaveable{mutableStateOf(old?.adjustment?.toPlainString() ?: "0")}
    var requireNext by rememberSaveable{mutableStateOf(old?.requiresNextPeriod ?: true)}
    var error by remember{mutableStateOf(false)};var busy by remember{mutableStateOf(false)};val scope=rememberCoroutineScope()
    FormDialog(R.string.salary_workflow,dismiss){
        DateField(R.string.period_start,first){first=it;confirmed=false};DateField(R.string.period_end,last){last=it;confirmed=false}
        Text(currency);Field(R.string.annual_salary,annual,{annual=it;confirmed=false});Field(R.string.salary_payment_count,payments,{payments=it;confirmed=false})
        Action(R.string.calculate_salary){runCatching{amount=annualPeriodPay(decimal(annual),payments.toInt(),currency).toPlainString();confirmed=false;error=false}.onFailure{error=true}}
        Field(R.string.salary_base,amount,{amount=it;confirmed=false});Field(R.string.salary_adjustment_note,notes,{notes=it})
        Field(R.string.bonuses,bonus,{bonus=it;confirmed=false});Field(R.string.adjustments,adjustment,{adjustment=it;confirmed=false})
        Text(tr(R.string.salary_calculator_note));Toggle(R.string.salary_extras,extras,{extras=it;confirmed=false});Text(tr(R.string.salary_extras_note))
        Toggle(R.string.salary_require_next,requireNext,{requireNext=it;confirmed=false})
        Toggle(R.string.confirm_salary,confirmed,{confirmed=it});Text(tr(R.string.salary_history_note))
        if(error)Text(tr(R.string.salary_invalid),color=MaterialTheme.colorScheme.error)
        Button(enabled=!busy,onClick={
            val value=runCatching{SalaryPayment(old?.id ?: UUID.randomUUID().toString(),employer,LocalDate.parse(first),LocalDate.parse(last),currency,decimal(amount),confirmed,extras,annual.takeIf{it.isNotBlank()}?.let(::decimal),if(annual.isBlank())null else payments.toInt(),notes,decimal(bonus),decimal(adjustment),requireNext)}.getOrNull()
            if(value==null)error=true else{busy=true;scope.launch{runCatching{model.saveSalary(value)}.onSuccess{dismiss()}.onFailure{error=true};busy=false}}
        }){Text(tr(R.string.save))}
    }
}
