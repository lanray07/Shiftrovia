package com.shiftrovia.app.ui

import android.app.Activity
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import com.shiftrovia.app.*
import com.shiftrovia.app.R
import com.shiftrovia.app.data.Codec
import com.shiftrovia.core.*
import java.time.*
import java.util.UUID

@Composable fun AssistantPanel(state:AppState,employer:String,model:AppModel){
    val context=LocalContext.current;val language=locale();val speechLanguage=context.resources.configuration.locales[0];val activity=LocalHostActivity.current
    val focus=LocalFocusManager.current;val keyboard=LocalSoftwareKeyboardController.current
    var request by rememberSaveable{mutableStateOf("")};var parsed by remember{mutableStateOf<ShiftDraft?>(null)};var candidate by remember{mutableStateOf<Shift?>(null)};var query by remember{mutableStateOf<AssistantQuery?>(null)};var review by remember{mutableStateOf<Shift?>(null)};var invalid by remember{mutableStateOf(false)};var voiceNotice by remember{mutableStateOf(false)};var voiceError by remember{mutableStateOf(false)}
    val spoken=remember(activity){activity?.let(::SpokenFeedback)};DisposableEffect(spoken){onDispose{spoken?.close()}}
    val recognition=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()){result->
        if(result.resultCode==Activity.RESULT_OK){result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let{request=it.take(1024);parsed=null;candidate=null;query=null} ?: run{voiceError=true}}else voiceError=true
    }
    Panel{
        Text(tr(R.string.local_assistant),style=MaterialTheme.typography.titleLarge);Text(tr(R.string.local_assistant_note))
        val dates=ReportingPeriod(state,employer);val profile=state.employers.first{it.id==employer};val currency=CurrencyChoice(state,employer,profile.currency)
        val period=PayPeriod(employer,dates.start,dates.endInclusive,state.payZone(employer),currency)
        val facts=remember(state,period){runCatching{LocalAssistant.summarize(period,state.shifts.filter{it.currency==currency},state.salaries,Instant.now())}.getOrNull()}
        val summary=if(facts==null)tr(R.string.assistant_period_limit) else tr(R.string.assistant_summary).format(language,facts.completed,facts.scheduled)+" · "+tr(R.string.estimated_gross)+": "+formatMoney(facts.estimate.displayGross,currency,language)
        Text(summary)
        query?.let { q -> Panel {
            Text(tr(assistantQueryLabel(q)),modifier=Modifier.testTag("assistant:query-result"),style=MaterialTheme.typography.titleMedium)
            if(facts==null)Text(tr(R.string.assistant_period_limit))else when(q) {
                AssistantQuery.SUMMARY -> Text(summary)
                AssistantQuery.NEXT_SHIFT -> Text(facts?.nextShift?.let{it.start.toString()+" · "+it.currency} ?: tr(R.string.no_next_shift))
                AssistantQuery.MISSING_RATES -> { Text(tr(R.string.assistant_missing_rates).format(language,facts?.missingRates?.size ?: 0));facts?.missingRates?.forEach{id->state.shifts.find{it.id==id}?.let{Text(it.start.toString())}} }
                AssistantQuery.WORKLOAD -> { Text(tr(R.string.overlap_count).format(language,facts?.workload?.overlaps?.size ?: 0));Text(tr(R.string.consecutive_days).format(language,facts?.workload?.longestConsecutiveDays ?: 0));Text(tr(R.string.workload_note)) }
                AssistantQuery.COMPARISON -> { val saved=state.revisions.firstOrNull{it.employerId==employer&&Codec.readPayslip(it.slipJson).let{s->s.currency==currency&&s.periodStart==dates.start&&s.periodEnd==dates.endInclusive}};if(saved==null)Text(tr(R.string.no_payslips))else{Text(tr(R.string.assistant_comparison_note));PairLine(tr(R.string.difference),formatMoney(Codec.readComparison(saved.comparisonJson).grossDifference,currency,language));Text(tr(R.string.difference_direction));Text(tr(R.string.review_guidance))} }
            }
        } }
        facts?.let{f->
            PairLine(tr(R.string.regular_hours),formatNumber(java.math.BigDecimal(f.estimate.regularMinutes).divide(java.math.BigDecimal(60),4,java.math.RoundingMode.HALF_UP),language))
            PairLine(tr(R.string.overtime_hours),formatNumber(java.math.BigDecimal(f.estimate.overtimeMinutes).divide(java.math.BigDecimal(60),4,java.math.RoundingMode.HALF_UP),language))
            Text(tr(R.string.assistant_missing_rates).format(language,f.missingRates.size));Text(tr(R.string.overlap_count).format(language,f.workload.overlaps.size))
            f.nextShift?.let{Text(tr(R.string.next_shift)+" · "+it.start.toString())}
            if(!f.estimate.complete)Text(tr(R.string.incomplete_estimate),color=MaterialTheme.colorScheme.error)
            f.estimate.salary?.let{Text(tr(R.string.salary_scope_note))}
        }
        state.revisions.firstOrNull{it.employerId==employer&&Codec.readPayslip(it.slipJson).let{s->s.currency==currency&&s.periodStart==dates.start&&s.periodEnd==dates.endInclusive}}?.let{revision->
            val comparison=Codec.readComparison(revision.comparisonJson)
            Text(tr(R.string.assistant_comparison_note));PairLine(tr(R.string.difference),formatMoney(comparison.grossDifference,currency,language))
            Text(tr(R.string.difference_direction))
            comparison.rows.filter{it.key in setOf("basic_pay","overtime_pay","allowances","bonuses","adjustments") && it.difference?.compareTo(ZERO)!=0 && it.difference!=null}.forEach{row->
                val key=when(row.key){"basic_pay"->R.string.basic_pay;"overtime_pay"->R.string.overtime_pay;"allowances"->R.string.allowances;"bonuses"->R.string.bonuses;else->R.string.adjustments}
                PairLine(tr(key),formatMoney(row.difference,currency,language))
            }
            PairLine(tr(R.string.unexplained),formatMoney(comparison.unexplainedDifference,currency,language))
            Text(tr(R.string.review_guidance))
            EnquiryAction(Codec.readPayslip(revision.slipJson),Codec.readEstimate(revision.estimateJson))
        }
        Text(tr(R.string.assistant_speech_note));OutlinedButton({if(spoken?.say(summary,speechLanguage,offlineOnly=true)!=true)voiceError=true}){Text(tr(R.string.read_summary))}
        Field(R.string.assistant_request,request,{request=it.take(1024);parsed=null;candidate=null;query=null});Text(tr(R.string.assistant_commands_note))
        Text(tr(R.string.assistant_options_note))
        Text("break=01:00/30/unpaid; rate=18.75; overtime=60/1.5; zone=Europe/London; employer=\"Night clinic\"")
        AssistantQuery.entries.forEach{q->TextButton({request=AssistantCommands.canonical(q);query=null;parsed=null;candidate=null}){Text(tr(assistantQueryLabel(q)))}}
        TextButton({request="${LocalDate.now()} 22:00 to 06:00; break=01:00/30/unpaid; rate=18.75; overtime=60/1.5";query=null;parsed=null;candidate=null}){Text(tr(R.string.assistant_insert_example))}
        Action(R.string.assistant_run_command){focus.clearFocus();keyboard?.hide();runCatching{
            when(val command=AssistantCommands.parse(request,LocalDate.now(),ZoneId.systemDefault(),speechLanguage.language)) {
                is AssistantCommand.Query -> {query=command.value;parsed=null;candidate=null}
                is AssistantCommand.Draft -> {
                    val d=command.value;val target=if(d.employerName==null)profile else state.employers.filter{!it.archived&&it.name.equals(d.employerName,ignoreCase=true)}.single()
                    val draftCurrency=if(d.employerName==null)currency else target.currency
                    candidate=Shift(UUID.randomUUID().toString(),target.id,d.start,d.end,draftCurrency,d.rate ?: target.rate?.let(::decimal),ShiftStatus.SCHEDULED,breaks=d.breaks,manualOvertimeMinutes=d.overtimeMinutes,overtimeMultiplier=d.multiplier)
                    parsed=d;query=null
                }
            };invalid=false
        }.onFailure{invalid=true;parsed=null;candidate=null;query=null}}
        OutlinedButton({voiceNotice=true}){Text(tr(R.string.dictate_request))}
        if(invalid)Text(tr(R.string.invalid_input),color=MaterialTheme.colorScheme.error)
        if(voiceError)Text(tr(R.string.voice_fallback),color=MaterialTheme.colorScheme.error)
        parsed?.let{draft->
            Text(draft.request);candidate?.let{c->Text((state.employers.find{it.id==c.employerId}?.name ?: "")+" · "+c.currency);c.hourlyRate?.let{PairLine(tr(R.string.hourly_rate),formatRate(it,c.currency,language))};Text(tr(R.string.overtime_minutes)+" · ${c.manualOvertimeMinutes} · ×${c.overtimeMultiplier}");c.breaks.forEach{b->Text(b.start.atZone(c.start.zone).toString()+" · "+java.time.Duration.between(b.start,b.end).toMinutes()+" · "+tr(if(b.paid)R.string.paid_break else R.string.unpaid_break))}}
            Text("${draft.start} — ${draft.end}");if(draft.overnight)Text(tr(R.string.assistant_overnight))
            Text(tr(R.string.assistant_review_note));Action(R.string.review_draft){focus.clearFocus();keyboard?.hide();review=candidate}
        }
    }
    review?.let{draft->ShiftDialog(state,employer,draft,{review=null}){model.shift(it);review=null;parsed=null;candidate=null;request=""}}
    if(voiceNotice)AlertDialog(onDismissRequest={voiceNotice=false},title={Text(tr(R.string.dictate_request))},text={Text(tr(R.string.voice_privacy))},confirmButton={TextButton({voiceNotice=false;if(activity!=null&&canRecognize(activity))runCatching{recognition.launch(voiceIntent(speechLanguage))}.onFailure{voiceError=true}else voiceError=true}){Text(tr(R.string.start_listening))}},dismissButton={TextButton({voiceNotice=false}){Text(tr(R.string.cancel))}})
}

internal fun assistantQueryLabel(q:AssistantQuery)=when(q){AssistantQuery.SUMMARY->R.string.assistant_query_summary;AssistantQuery.NEXT_SHIFT->R.string.next_shift;AssistantQuery.MISSING_RATES->R.string.assistant_query_missing;AssistantQuery.WORKLOAD->R.string.workload;AssistantQuery.COMPARISON->R.string.assistant_query_comparison}
