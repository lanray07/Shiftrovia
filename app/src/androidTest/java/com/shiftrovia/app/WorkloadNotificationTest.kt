package com.shiftrovia.app
import android.app.NotificationManager
import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shiftrovia.app.data.*
import com.shiftrovia.core.*
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.time.*
@RunWith(AndroidJUnit4::class)
class WorkloadNotificationTest {
    @Test fun receiverPostsGenericAlertAndDisablingCancelsIt() {
        val c=InstrumentationRegistry.getInstrumentation().targetContext;val db=ShiftroviaDatabase.open(c);val manager=c.getSystemService(NotificationManager::class.java);val prefs=WorkloadOptions.preferences(c)
        fun awaitCleared(){val until=System.currentTimeMillis()+5000;while(manager.activeNotifications.any{it.id==9071}&&System.currentTimeMillis()<until)Thread.sleep(50);assertTrue(manager.activeNotifications.none{it.id==9071})}
        try {
            manager.cancelAll();prefs.edit().clear().commit()
            val start=LocalDate.now().plusDays(1).atTime(8,0).atZone(ZoneId.systemDefault())
            runBlocking {db.records().eraseRecords();db.records().saveEmployer(EmployerEntity("alert-a","Private employer name","GBP","15"));db.records().saveEmployer(EmployerEntity("alert-b","Other private employer","GBP","15"));listOf(Shift("a","alert-a",start,start.plusHours(8),"GBP",decimal("15"),ShiftStatus.SCHEDULED),Shift("b","alert-b",start.plusHours(1),start.plusHours(9),"GBP",decimal("15"),ShiftStatus.SCHEDULED)).forEach{db.records().saveShift(ShiftEntity(it.id,it.employerId,Codec.shift(it)))} }
            WorkloadOptions.save(c,WorkloadPolicy(true,true,0,0),true,9)
            c.sendBroadcast(Intent(c,WorkloadReminderReceiver::class.java))
            val deadline=System.currentTimeMillis()+15000
            while(manager.activeNotifications.none{it.id==9071}&&System.currentTimeMillis()<deadline)Thread.sleep(100)
            val n=manager.activeNotifications.single{it.id==9071}.notification
            assertEquals(c.getString(R.string.workload_notification),n.extras.getCharSequence("android.text").toString());assertFalse(n.extras.toString().contains("Private employer"))
            runBlocking{db.records().deleteShift("b")}
            assertFalse(runBlocking{WorkloadReminders.check(c)})
            awaitCleared()
            WorkloadOptions.save(c,WorkloadPolicy(false),false,9)
            assertFalse(runBlocking{WorkloadReminders.check(c)})
            awaitCleared()
        }finally{WorkloadReminders.clear(c);prefs.edit().clear().commit();db.close()}
    }
}
