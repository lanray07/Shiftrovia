package com.shiftrovia.app

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import com.shiftrovia.app.data.*
import com.shiftrovia.core.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import java.time.*

object WorkloadOptions {
    fun preferences(c:Context)=c.getSharedPreferences("device_options",Context.MODE_PRIVATE)
    fun policy(c:Context)=preferences(c).let { WorkloadPolicy(it.getBoolean("workload_enabled",false),it.getBoolean("workload_overlap",true),it.getInt("workload_rest",660),it.getInt("workload_days",6)) }
    fun save(c:Context,p:WorkloadPolicy,daily:Boolean,hour:Int):Boolean {
        require(hour in 0..23)
        preferences(c).edit().putBoolean("workload_enabled",p.enabled).putBoolean("workload_overlap",p.overlaps).putInt("workload_rest",p.minimumRestMinutes).putInt("workload_days",p.maximumConsecutiveDays).putBoolean("workload_daily",daily).putInt("workload_hour",hour).apply()
        return WorkloadReminders.schedule(c)
    }
}
object WorkloadReminders {
    private const val ID=9071
    private const val CHANNEL="workload_schedule_review"
    private fun intent(c:Context)=PendingIntent.getBroadcast(c,0,Intent(c,WorkloadReminderReceiver::class.java).setAction("com.shiftrovia.WORKLOAD"),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    fun schedule(c:Context):Boolean=runCatching {
        val alarms=c.getSystemService(AlarmManager::class.java);alarms.cancel(intent(c))
        if(!WorkloadOptions.policy(c).enabled || !WorkloadOptions.preferences(c).getBoolean("workload_daily",false)) { c.getSystemService(NotificationManager::class.java).cancel(ID);return@runCatching }
        val now=ZonedDateTime.now();var next=now.toLocalDate().atTime(WorkloadOptions.preferences(c).getInt("workload_hour",9),0).atZone(now.zone)
        if(next<=now)next=next.plusDays(1)
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next.toInstant().toEpochMilli(),intent(c))
    }.isSuccess
    fun clear(c:Context) { WorkloadOptions.preferences(c).edit().putBoolean("workload_enabled",false).putBoolean("workload_daily",false).apply();schedule(c) }
    fun post(c:Context) {
        if(!WorkloadOptions.policy(c).enabled || !WorkloadOptions.preferences(c).getBoolean("workload_daily",false))return
        if(Build.VERSION.SDK_INT>=33 && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return
        val manager=c.getSystemService(NotificationManager::class.java);if(!manager.areNotificationsEnabled())return
        val tag=WorkloadOptions.preferences(c).getString("locale","")!!
        val strings=if(tag.isBlank())c else c.createConfigurationContext(android.content.res.Configuration(c.resources.configuration).apply{setLocale(java.util.Locale.forLanguageTag(tag))})
        manager.createNotificationChannel(NotificationChannel(CHANNEL,strings.getString(R.string.workload_alerts),NotificationManager.IMPORTANCE_DEFAULT).apply{lockscreenVisibility=Notification.VISIBILITY_PRIVATE})
        val open=PendingIntent.getActivity(c,ID,Intent(c,MainActivity::class.java),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        manager.notify(ID,Notification.Builder(c,CHANNEL).setSmallIcon(R.drawable.ic_monochrome).setContentTitle(strings.getString(R.string.workload_alerts)).setContentText(strings.getString(R.string.workload_notification)).setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(open).setAutoCancel(true).build())
    }
    suspend fun check(c:Context):Boolean {
        if(!WorkloadOptions.policy(c).enabled || !WorkloadOptions.preferences(c).getBoolean("workload_daily",false))return false
        val db=ShiftroviaDatabase.open(c)
        return try {
            val today=LocalDate.now();val alerts=workloadAlerts(db.records().shifts().first().map{Codec.readShift(it.payload)},today,today.plusDays(6),ZoneId.systemDefault(),WorkloadOptions.policy(c))
            if(alerts.isNotEmpty())post(c) else c.getSystemService(NotificationManager::class.java).cancel(ID)
            alerts.isNotEmpty()
        }finally{db.close()}
    }
}
class WorkloadReminderReceiver:BroadcastReceiver() {
    override fun onReceive(context:Context,intent:Intent) {
        val pending=goAsync();CoroutineScope(Dispatchers.IO).launch {
            try { runCatching { WorkloadReminders.check(context) } } finally { WorkloadReminders.schedule(context);pending.finish() }
        }
    }
}
