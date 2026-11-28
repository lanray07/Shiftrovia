package com.shiftrovia.app.ui

import android.app.Activity
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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
    var request by rememberSaveable{mutableStateOf("")};var parsed by remember{mutableStateOf<ShiftDraft?>(null)};var review by remember{mutableStateOf<Shift?>(null)};var invalid by remember{mutableStateOf(false)};var voiceNotice by remember{mutableStateOf(false)};var voiceError by remember{mutableStateOf(false)}
    val spoken=remember(activity){activity?.let(::SpokenFeedback)};DisposableEffect(spoken){onDispose{spoken?.close()}}
    val recognition=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()){result->
        if(result.resultCode==Activity.RESULT_OK){result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let{request=it.take(1024);parsed=null} ?: run{voiceError=true}}else voiceError=true
    }
    Panel{
        Text(tr(R.string.local_assistant),style=MaterialTheme.typography.titleLarge);Text(tr(R.string.local_assistant_note))
        val dates=ReportingPeriod(state,employer);val profile=state.employers.first{it.id==employer};val currency=CurrencyChoice(state,employer,profile.currency)
        val period=PayPeriod(employer,dates.start,dates.endInclusive,state.payZone(employer),currency)
        val facts=remember(state,period){runCatching{LocalAssistant.summarize(period,state.shifts.filter{it.currency==currency},state.salaries,Instant.now())}.getOrNull()}
        val summary=if(facts==null)tr(R.string.assistant_period_limit) else tr(R.string.assistant_summary).format(language,facts.completed,facts.scheduled)+" · "+tr(R.string.estimated_gross)+": "+formatMoney(facts.estimate.displayGross,currency,language)
        Text(summary)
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
        Field(R.string.assistant_request,request,{request=it.take(1024);parsed=null});Text(tr(R.string.assistant_draft_help))
        Action(R.string.preview_shift_draft){focus.clearFocus();keyboard?.hide();runCatching{parsed=LocalAssistant.draft(request,LocalDate.now(),ZoneId.systemDefault(),language.language);invalid=false}.onFailure{invalid=true;parsed=null}}
        OutlinedButton({voiceNotice=true}){Text(tr(R.string.dictate_request))}
        if(invalid)Text(tr(R.string.assistant_clarify),color=MaterialTheme.colorScheme.error)
        if(voiceError)Text(tr(R.string.voice_fallback),color=MaterialTheme.colorScheme.error)
        parsed?.let{draft->
            Text(draft.request);Text("${draft.start} — ${draft.end}");if(draft.overnight)Text(tr(R.string.assistant_overnight))
            Text(tr(R.string.assistant_review_note));Action(R.string.review_draft){focus.clearFocus();keyboard?.hide();review=Shift(UUID.randomUUID().toString(),employer,draft.start,draft.end,currency,profile.rate?.let(::decimal),ShiftStatus.SCHEDULED)}
        }
    }
    review?.let{draft->ShiftDialog(state,employer,draft,{review=null}){model.shift(it);review=null;parsed=null;request=""}}
    if(voiceNotice)AlertDialog(onDismissRequest={voiceNotice=false},title={Text(tr(R.string.dictate_request))},text={Text(tr(R.string.voice_privacy))},confirmButton={TextButton({voiceNotice=false;if(activity!=null&&canRecognize(activity))runCatching{recognition.launch(voiceIntent(speechLanguage))}.onFailure{voiceError=true}else voiceError=true}){Text(tr(R.string.start_listening))}},dismissButton={TextButton({voiceNotice=false}){Text(tr(R.string.cancel))}})
}
