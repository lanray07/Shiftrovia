package com.shiftrovia.app.ui

import android.Manifest
import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.shiftrovia.app.R
import com.shiftrovia.app.Reminders
import com.shiftrovia.app.AppState

@Composable fun ReminderControls(state:AppState) {
    val context=LocalContext.current
    var enabled by remember{mutableStateOf(Reminders.enabled(context))};var denied by remember{mutableStateOf(false)}
    var lead by remember{mutableStateOf(Reminders.leadMinutes(context).toString())};var invalid by remember{mutableStateOf(false)}
    var payday by remember{mutableStateOf(Reminders.option(context,"payday"))};var timesheet by remember{mutableStateOf(Reminders.option(context,"timesheet"))}
    fun refresh(){state.shifts.forEach{if(!Reminders.schedule(context,it))denied=true};state.planning.pay.forEach{if(!Reminders.schedulePay(context,it))denied=true}}
    fun apply(value:Boolean){enabled=value;Reminders.setEnabled(context,value);refresh()}
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted->if(granted)apply(true)else denied=true}
    Panel {
        Text(tr(R.string.reminders),style=MaterialTheme.typography.titleLarge)
        Toggle(R.string.reminder_enable,enabled){value->if(value&&Build.VERSION.SDK_INT>=33)permission.launch(Manifest.permission.POST_NOTIFICATIONS)else apply(value)}
        Field(R.string.reminder_lead,lead,{lead=it})
        Action(R.string.save){runCatching{Reminders.setLeadMinutes(context,lead.toInt());refresh();invalid=false}.onFailure{invalid=true}}
        Toggle(R.string.payday_reminders,payday){payday=it;Reminders.setOption(context,"payday",it);refresh()}
        Toggle(R.string.timesheet_reminders,timesheet){timesheet=it;Reminders.setOption(context,"timesheet",it);refresh()}
        Text(tr(R.string.reminder_cadence_note));Text(tr(R.string.reminder_note))
        if(invalid)Text(tr(R.string.invalid_input),color=MaterialTheme.colorScheme.error)
        if(denied)Text(tr(R.string.notification_denied),color=MaterialTheme.colorScheme.error)
    }
}

@Composable fun AppLockControls() {
    val context=LocalContext.current
    val preferences=remember{context.getSharedPreferences("device_options",Context.MODE_PRIVATE)}
    var enabled by remember{mutableStateOf(preferences.getBoolean("lock",false))};var unavailable by remember{mutableStateOf(false)}
    val launcher=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()){result->if(result.resultCode==android.app.Activity.RESULT_OK){enabled=!enabled;preferences.edit().putBoolean("lock",enabled).apply()}}
    val title=tr(R.string.app_lock)
    Panel {Text(title,style=MaterialTheme.typography.titleLarge);Toggle(R.string.app_lock_enable,enabled){
        val manager=context.getSystemService(KeyguardManager::class.java)
        val intent=manager.createConfirmDeviceCredentialIntent(title,null)
        if(!manager.isDeviceSecure||intent==null)unavailable=true else launcher.launch(intent)
    };Text(tr(R.string.lock_note));if(unavailable)Text(tr(R.string.lock_unavailable),color=MaterialTheme.colorScheme.error)}
}
