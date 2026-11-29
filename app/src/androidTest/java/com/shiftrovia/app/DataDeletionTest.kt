package com.shiftrovia.app

import android.app.Application
import android.app.NotificationManager
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shiftrovia.app.data.*
import com.shiftrovia.core.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.security.KeyStore
import java.time.ZonedDateTime

/** Destructive fixture: must never run against the owner's primary application. */
@RunWith(AndroidJUnit4::class)
class DataDeletionTest {
    @Test fun eraseWithoutUiCollectorRemovesRecordsVaultProofNotificationsAndAlarms() {
        val instrumentation=InstrumentationRegistry.getInstrumentation()
        val context=instrumentation.targetContext
        check(context.packageName=="com.shiftrovia.app.sandbox")
        val app=context.applicationContext as Application
        val store=ViewModelStore()
        lateinit var model:AppModel
        instrumentation.runOnMainSync {
            model=ViewModelProvider(store,ViewModelProvider.AndroidViewModelFactory(app))[AppModel::class.java]
        }
        val dao=model.database.records()
        val prefs=WorkloadOptions.preferences(context)
        val notifications=context.getSystemService(NotificationManager::class.java)
        val proofs=context.getSharedPreferences("verified_entitlements",0)
        val vault=DocumentVault(context)
        fun await(description:String,predicate:()->Boolean) {
            val deadline=System.currentTimeMillis()+15000
            while(!predicate() && System.currentTimeMillis()<deadline)Thread.sleep(50)
            assertTrue(description,predicate())
        }
        fun scheduledFixture():Boolean=instrumentation.getUiAutomation(android.app.UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES).executeShellCommand("dumpsys alarm").use {
            android.os.ParcelFileDescriptor.AutoCloseInputStream(it).bufferedReader().use { reader ->
                Regex("Alarm\\{[^}\\n]* ${Regex.escape(context.packageName)}\\}").containsMatchIn(reader.readText())
            }
        }
        try {
            runBlocking { dao.eraseRecords() }
            notifications.cancelAll();prefs.edit().clear().commit()
            val start=ZonedDateTime.now().plusDays(2).withSecond(0).withNano(0)
            val shift=Shift("erase-fixture","erase-employer",start,start.plusHours(8),"GBP",decimal("15"),ShiftStatus.SCHEDULED)
            val doc=vault.seal("%PDF-1.4\nFictional deletion fixture".toByteArray(),"application/pdf")
            runBlocking {
                dao.saveEmployer(EmployerEntity("erase-employer","Fictional deletion employer","GBP","15"))
                dao.saveShift(ShiftEntity(shift.id,shift.employerId,Codec.shift(shift)))
                dao.insertAttachment(doc)
                dao.saveTimer(TimerEntity(employerId=shift.employerId,start=start.toInstant().toString(),breakStart=null,breaksJson="[]"))
            }
            proofs.edit().putString("receipt","fictional-not-a-paid-proof").commit()
            Reminders.setEnabled(context,true)
            assertTrue(Reminders.schedule(context,shift))
            assertTrue("Fixture alarm is actually scheduled",scheduledFixture())
            listOf("shift","payday","timesheet").forEach { Reminders.post(context,it) }
            WorkloadOptions.save(context,WorkloadPolicy(true),true,9)
            WorkloadReminders.post(context)
            await("All four fixture notifications are posted"){notifications.activeNotifications.size==4}
            assertFalse("No UI collector has loaded the model",model.state.value.loaded)
            instrumentation.runOnMainSync { model.erase() }
            await("Database erased"){runBlocking{dao.employers().first().isEmpty()}}
            await("Local receipt proof cleared"){proofs.all.isEmpty()}
            assertFalse(model.error.value)
            assertTrue(runBlocking{dao.shifts().first().isEmpty()})
            assertNull(runBlocking{dao.timer().first()})
            assertNull(runBlocking{dao.attachment(doc.id)})
            assertTrue(File(context.filesDir,"documents").listFiles().orEmpty().isEmpty())
            assertFalse(KeyStore.getInstance("AndroidKeyStore").apply{load(null)}.containsAlias("shiftrovia_documents"))
            assertFalse(WorkloadOptions.policy(context).enabled)
            await("Deletion removes posted shift, pay and workload notifications"){notifications.activeNotifications.isEmpty()}
            assertFalse("Deletion cancels alarms even without a UI state collector",scheduledFixture())
            // Device preferences are retained; deletion is not a factory reset or store refund.
            assertTrue(Reminders.enabled(context))
        } finally {
            Reminders.cancel(context,"erase-fixture");WorkloadReminders.clear(context)
            notifications.cancelAll();proofs.edit().clear().commit();prefs.edit().clear().commit()
            instrumentation.runOnMainSync{store.clear()}
        }
    }
}
