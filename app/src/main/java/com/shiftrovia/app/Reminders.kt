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

object Reminders {
    private const val CHANNEL="private_shift_reminders"
    fun enabled(context:Context)=context.getSharedPreferences("device_options",Context.MODE_PRIVATE).getBoolean("reminders",false)
    fun setEnabled(context:Context,value:Boolean){context.getSharedPreferences("device_options",Context.MODE_PRIVATE).edit().putBoolean("reminders",value).apply()}
    private fun alarmIntent(context:Context,id:String)=PendingIntent.getBroadcast(context,0,Intent(context,ShiftReminderReceiver::class.java).setAction("com.shiftrovia.REMIND").setData(android.net.Uri.parse("shiftrovia://reminder/$id")),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    fun schedule(context:Context,shift:Shift):Boolean=runCatching{
        cancel(context,shift.id)
        if(!enabled(context)||shift.status!=ShiftStatus.SCHEDULED)return@runCatching
        val at=shift.start.toInstant().minusSeconds(30*60)
        if(at<=Instant.now())return@runCatching
        context.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at.toEpochMilli(),alarmIntent(context,shift.id))
    }.isSuccess
    fun cancel(context:Context,id:String){context.getSystemService(AlarmManager::class.java).cancel(alarmIntent(context,id))}
    fun post(context:Context){
        if(!enabled(context))return
        if(Build.VERSION.SDK_INT>=33&&context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return
        val tag=context.getSharedPreferences("device_options",Context.MODE_PRIVATE).getString("locale","")!!
        val strings=if(tag.isEmpty())context else context.createConfigurationContext(android.content.res.Configuration(context.resources.configuration).apply{setLocale(java.util.Locale.forLanguageTag(tag))})
        val manager=context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL,strings.getString(R.string.reminder_channel),NotificationManager.IMPORTANCE_DEFAULT).apply{lockscreenVisibility=Notification.VISIBILITY_PRIVATE})
        val open=PendingIntent.getActivity(context,0,Intent(context,MainActivity::class.java),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        manager.notify(701,Notification.Builder(context,CHANNEL).setSmallIcon(R.drawable.ic_monochrome).setContentTitle(strings.getString(R.string.reminder_title)).setContentText(strings.getString(R.string.reminder_body)).setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(open).setAutoCancel(true).build())
    }
    suspend fun reschedule(context:Context){val db=ShiftroviaDatabase.open(context);try{db.records().shifts().first().map{Codec.readShift(it.payload)}.forEach{schedule(context,it)}}finally{db.close()}}
}
class ShiftReminderReceiver:BroadcastReceiver(){override fun onReceive(context:Context,intent:Intent){Reminders.post(context)}}
class RestoreRemindersReceiver:BroadcastReceiver(){override fun onReceive(context:Context,intent:Intent){if(intent.action!=Intent.ACTION_BOOT_COMPLETED)return;val pending=goAsync();CoroutineScope(Dispatchers.IO).launch{try{Reminders.reschedule(context)}finally{pending.finish()}}}}
