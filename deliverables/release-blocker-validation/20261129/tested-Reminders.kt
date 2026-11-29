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
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

object Reminders {
    private const val CHANNEL="private_shift_reminders"
    fun enabled(context:Context)=context.getSharedPreferences("device_options",Context.MODE_PRIVATE).getBoolean("reminders",false)
    fun setEnabled(context:Context,value:Boolean){context.getSharedPreferences("device_options",Context.MODE_PRIVATE).edit().putBoolean("reminders",value).apply()}
    fun option(context:Context,key:String)=context.getSharedPreferences("device_options",Context.MODE_PRIVATE).getBoolean(key,false)
    fun setOption(context:Context,key:String,value:Boolean){context.getSharedPreferences("device_options",Context.MODE_PRIVATE).edit().putBoolean(key,value).apply()}
    fun leadMinutes(context:Context)=context.getSharedPreferences("device_options",Context.MODE_PRIVATE).getInt("reminder_minutes",30)
    fun setLeadMinutes(context:Context,value:Int){require(value in 0..10080);context.getSharedPreferences("device_options",Context.MODE_PRIVATE).edit().putInt("reminder_minutes",value).apply()}
    private fun alarmIntent(context:Context,id:String)=PendingIntent.getBroadcast(context,0,Intent(context,ShiftReminderReceiver::class.java).setAction("com.shiftrovia.REMIND").setData(android.net.Uri.parse("shiftrovia://reminder/$id")),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    fun schedule(context:Context,shift:Shift):Boolean=runCatching{
        cancel(context,shift.id)
        if(!enabled(context)||shift.status!=ShiftStatus.SCHEDULED)return@runCatching
        val at=shift.start.toInstant().minusSeconds(leadMinutes(context)*60L)
        if(at<=Instant.now())return@runCatching
        context.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at.toEpochMilli(),alarmIntent(context,shift.id))
    }.isSuccess
    fun cancel(context:Context,id:String){context.getSystemService(AlarmManager::class.java).cancel(alarmIntent(context,id))}
    private fun payIntent(context:Context,id:String,kind:String)=PendingIntent.getBroadcast(context,0,Intent(context,ShiftReminderReceiver::class.java).setAction("com.shiftrovia.REMIND").setData(android.net.Uri.parse("shiftrovia://$kind/$id")).putExtra("kind",kind).putExtra("employer",id),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    fun cancelPay(context:Context,id:String){listOf("payday","timesheet").forEach{context.getSystemService(AlarmManager::class.java).cancel(payIntent(context,id,it))}}
    fun clearPosted(context:Context){
        val manager=context.getSystemService(NotificationManager::class.java)
        listOf("shift","payday","timesheet").forEach{manager.cancel(701+it.hashCode())}
    }
    fun schedulePay(context:Context,value:PayConfig):Boolean=runCatching{
        cancelPay(context,value.employerId)
        if(!enabled(context))return@runCatching
        val now=java.time.ZonedDateTime.now(ZoneId.of(value.zone));val frequency=PayFrequency.valueOf(value.frequency)
        fun at(kind:String,date:java.time.ZonedDateTime){context.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,date.toInstant().toEpochMilli(),payIntent(context,value.employerId,kind))}
        if(option(context,"payday")&&value.payday!=null)at("payday",nextCadenceReminder(LocalDate.parse(value.payday),frequency,now))
        if(option(context,"timesheet"))at("timesheet",payDates(LocalDate.parse(value.anchor),now.toLocalDate(),frequency).endInclusive.plusDays(1).atTime(9,0).atZone(now.zone))
    }.isSuccess
    fun post(context:Context,kind:String="shift"){
        if(!enabled(context))return
        if(Build.VERSION.SDK_INT>=33&&context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return
        val tag=context.getSharedPreferences("device_options",Context.MODE_PRIVATE).getString("locale","")!!
        val strings=if(tag.isEmpty())context else context.createConfigurationContext(android.content.res.Configuration(context.resources.configuration).apply{setLocale(java.util.Locale.forLanguageTag(tag))})
        val manager=context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL,strings.getString(R.string.reminder_channel),NotificationManager.IMPORTANCE_DEFAULT).apply{lockscreenVisibility=Notification.VISIBILITY_PRIVATE})
        val open=PendingIntent.getActivity(context,0,Intent(context,MainActivity::class.java),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val body=when(kind){"payday"->R.string.payday_reminder_body;"timesheet"->R.string.timesheet_reminder_body;else->R.string.reminder_body}
        manager.notify(701+kind.hashCode(),Notification.Builder(context,CHANNEL).setSmallIcon(R.drawable.ic_monochrome).setContentTitle(strings.getString(R.string.reminder_title)).setContentText(strings.getString(body)).setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(open).setAutoCancel(true).build())
    }
    suspend fun reschedule(context:Context){WorkloadReminders.schedule(context);val db=ShiftroviaDatabase.open(context);try{db.records().shifts().first().map{Codec.readShift(it.payload)}.forEach{schedule(context,it)};db.records().payConfigs().first().forEach{schedulePay(context,it)}}finally{db.close()}}
}
class ShiftReminderReceiver:BroadcastReceiver(){override fun onReceive(context:Context,intent:Intent){
    val pending=goAsync();CoroutineScope(Dispatchers.IO).launch{val db=ShiftroviaDatabase.open(context);try{
        val kind=intent.getStringExtra("kind") ?: "shift"
        if(kind=="shift"){
            intent.data?.lastPathSegment?.let{db.records().findShift(it)}?.let{Codec.readShift(it.payload)}?.takeIf{it.status==ShiftStatus.SCHEDULED}?.let{Reminders.post(context)}
        }else if(kind in listOf("payday","timesheet")&&Reminders.option(context,kind)){
            db.records().payConfigs().first().find{it.employerId==intent.getStringExtra("employer")}?.let{Reminders.post(context,kind);Reminders.schedulePay(context,it)}
        }
    }finally{db.close();pending.finish()}}
}}
class RestoreRemindersReceiver:BroadcastReceiver(){override fun onReceive(context:Context,intent:Intent){if(intent.action !in listOf(Intent.ACTION_BOOT_COMPLETED,Intent.ACTION_TIMEZONE_CHANGED,Intent.ACTION_TIME_CHANGED))return;val pending=goAsync();CoroutineScope(Dispatchers.IO).launch{try{Reminders.reschedule(context)}finally{pending.finish()}}}}
