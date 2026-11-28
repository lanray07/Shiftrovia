package com.shiftrovia.app.ui

import android.Manifest
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.shiftrovia.app.*
import com.shiftrovia.app.R
import com.shiftrovia.core.*
import java.time.*

@Composable internal fun deviceOptions():SharedPreferences {
    val context=LocalContext.current;val prefs=remember(context){WorkloadOptions.preferences(context)}
    var revision by remember{mutableIntStateOf(0)}
    DisposableEffect(prefs) { val listener=SharedPreferences.OnSharedPreferenceChangeListener{_,_->revision++};prefs.registerOnSharedPreferenceChangeListener(listener);onDispose{prefs.unregisterOnSharedPreferenceChangeListener(listener)} }
    @Suppress("UNUSED_VARIABLE") val observed=revision
    return prefs
}
@Composable fun WorkloadAlertPanel(state:AppState,from:LocalDate=LocalDate.now(),through:LocalDate=from.plusDays(6)) {
    deviceOptions();val context=LocalContext.current;val policy=WorkloadOptions.policy(context)
    if(!policy.enabled)return
    val zone=ZoneId.systemDefault();val alerts=remember(state.shifts,from,through,zone,policy){workloadAlerts(state.shifts,from,through,zone,policy)}
    val formatter=dateFormatter()
    Panel {
        Text(tr(R.string.workload_alerts),style=MaterialTheme.typography.titleLarge)
        Text(tr(R.string.workload_all_jobs));Text(from.format(formatter)+" — "+through.format(formatter)+" · "+zone.id)
        Text(tr(R.string.workload_alert_count).format(locale(),alerts.size))
        if(alerts.isEmpty())Text(tr(R.string.workload_no_alerts))
        alerts.take(12).forEach { a ->
            val label=when(a.kind){WorkloadAlertKind.OVERLAP->R.string.workload_overlap_alert;WorkloadAlertKind.SHORT_REST->R.string.workload_rest_alert;WorkloadAlertKind.CONSECUTIVE_DAYS->R.string.workload_days_alert}
            Text(a.date.format(formatter)+" · "+tr(label).format(locale(),a.observed))
            val names=listOfNotNull(a.first,a.second).mapNotNull{id->state.shifts.find{it.id==id}?.employerId}.distinct().mapNotNull{id->state.employers.find{it.id==id}?.name}
            if(names.isNotEmpty())Text(names.joinToString(" / "),style=MaterialTheme.typography.bodySmall)
        }
        if(alerts.size>12)Text(tr(R.string.workload_more_alerts))
        Text(tr(R.string.workload_note))
    }
}
@Composable fun WorkloadAlertControls() {
    val context=LocalContext.current;val initial=remember{WorkloadOptions.policy(context)};val prefs=remember{WorkloadOptions.preferences(context)}
    var enabled by remember{mutableStateOf(initial.enabled)};var overlap by remember{mutableStateOf(initial.overlaps)}
    var rest by remember{mutableStateOf(initial.minimumRestMinutes.toString())};var days by remember{mutableStateOf(initial.maximumConsecutiveDays.toString())}
    var daily by remember{mutableStateOf(prefs.getBoolean("workload_daily",false))};var hour by remember{mutableStateOf(prefs.getInt("workload_hour",9).toString())}
    var invalid by remember{mutableStateOf(false)};var saved by remember{mutableStateOf(false)};var denied by remember{mutableStateOf(false)}
    var pending by remember{mutableStateOf<Pair<WorkloadPolicy,Int>?>(null)}
    fun persist(p:WorkloadPolicy,h:Int,notify:Boolean){denied=!WorkloadOptions.save(context,p,notify,h) || p.enabled && notify && !context.getSystemService(android.app.NotificationManager::class.java).areNotificationsEnabled();saved=true;invalid=false}
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted->pending?.let{persist(it.first,it.second,granted);daily=granted;denied=!granted};pending=null}
    Panel {
        Text(tr(R.string.workload_alerts),style=MaterialTheme.typography.titleLarge);Text(tr(R.string.workload_all_jobs))
        Toggle(R.string.workload_enable,enabled,{enabled=it;saved=false});Toggle(R.string.workload_overlap_enable,overlap,{overlap=it;saved=false})
        Field(R.string.workload_rest_threshold,rest,{rest=it;saved=false});Field(R.string.workload_days_threshold,days,{days=it;saved=false})
        Text(tr(R.string.workload_threshold_note))
        Toggle(R.string.workload_daily_enable,daily,{daily=it;saved=false});Field(R.string.workload_daily_hour,hour,{hour=it;saved=false})
        Text(tr(R.string.workload_daily_note));Text(tr(R.string.workload_note))
        Action(R.string.save_workload) {
            runCatching {
                val p=WorkloadPolicy(enabled,overlap,rest.toInt(),days.toInt());val h=hour.toInt();require(h in 0..23)
                if(p.enabled && daily && Build.VERSION.SDK_INT>=33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){pending=p to h;permission.launch(Manifest.permission.POST_NOTIFICATIONS)}else persist(p,h,daily)
            }.onFailure{invalid=true;saved=false}
        }
        if(saved)Text(tr(R.string.workload_saved))
        if(invalid)Text(tr(R.string.invalid_input),color=MaterialTheme.colorScheme.error)
        if(denied)Text(tr(R.string.notification_denied),color=MaterialTheme.colorScheme.error)
    }
}
