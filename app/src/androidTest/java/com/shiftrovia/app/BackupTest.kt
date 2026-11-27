package com.shiftrovia.app

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shiftrovia.app.data.*
import com.shiftrovia.core.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.time.*

@RunWith(AndroidJUnit4::class)
class BackupTest {
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    @Test fun versionThreeBackupUpgradesWithoutInventingSalary():Unit=runBlocking{
        val db=Room.inMemoryDatabaseBuilder(context,ShiftroviaDatabase::class.java).build()
        try{
            db.records().saveEmployer(EmployerEntity("legacy","Retained","GBP","15"))
            val password="legacy-backup-password".toCharArray();val store=BackupStore(db,DocumentVault(context))
            val plain=EncryptedBackup.decrypt(store.export(password),password)
            val body=org.json.JSONObject(plain.toString(Charsets.UTF_8));body.put("version",3);body.getJSONObject("tables").remove("salary_payments");plain.fill(0)
            store.restore(EncryptedBackup.encrypt(body.toString().toByteArray(Charsets.UTF_8),password),password)
            assertEquals("legacy",db.records().employers().first().single().id);assertTrue(db.records().salaries().first().isEmpty())
        }finally{db.close()}
    }
    @Test fun encryptedRestorePreservesFinancialSnapshotsAndRekeysDocuments():Unit=runBlocking {
        val db=Room.inMemoryDatabaseBuilder(context,ShiftroviaDatabase::class.java).build()
        val vault=DocumentVault(context);val created=mutableSetOf<String>()
        try {
            val dao=db.records();dao.saveEmployer(EmployerEntity("backup","Private fixture","GBP","15"))
            val start=ZonedDateTime.parse("2026-11-02T09:00Z[Europe/London]");val shift=Shift("source","backup",start,start.plusHours(8),"GBP",decimal("15"))
            dao.saveShift(ShiftEntity(shift.id,shift.employerId,Codec.shift(shift)))
            val document="%PDF-1.4\nPrivate fixture".toByteArray();val original=vault.seal(document,"application/pdf");created+=original.id;dao.insertAttachment(original)
            val period=PayPeriod("backup",LocalDate.parse("2026-11-01"),LocalDate.parse("2026-11-30"),start.zone,"GBP");val e=EarningsEngine.calculate(period,listOf(shift));val slip=Payslip("p","backup",period.start,period.endInclusive,"GBP",null,gross=decimal("110"))
            dao.insertRevision(PayslipRevision("revision","p",1,"backup",Instant.now().toString(),Codec.payslip(slip),Codec.estimate(e),"[]",Codec.comparison(ComparisonEngine.compare(e,slip)),original.id))
            dao.saveLeavePolicy(LeavePolicy("backup","2026-01-01","2026-12-31",12000))
            val salary=SalaryPayment("salary","backup",period.start,period.endInclusive,"GBP",decimal("3000"),true)
            dao.saveSalary(SalaryEntity(salary.id,salary.employerId,Codec.salary(salary)))
            val store=BackupStore(db,vault);val password="a-long-backup-password".toCharArray();val encrypted=store.export(password)
            dao.saveShift(ShiftEntity(shift.id,shift.employerId,Codec.shift(shift.copy(hourlyRate=decimal("20")))))
            store.restore(encrypted,password)
            val restored=dao.revisions().first().single();created+=restored.attachmentId!!
            assertNotEquals(original.id,restored.attachmentId)
            assertArrayEquals(document,vault.bytes(restored.attachmentId))
            assertEquals(shift,Codec.readShift(dao.shifts().first().single().payload))
            assertEquals(Codec.estimate(e),restored.estimateJson)
            assertEquals(12000L,dao.policies().first().single().entitlementMinutes)
            assertEquals(salary,Codec.readSalary(dao.salaries().first().single().payload))
        } finally {db.close();created.forEach{vault.remove(it)}}
    }
    @Test fun wrongPasswordLeavesExistingRecordsUntouched():Unit=runBlocking {
        val db=Room.inMemoryDatabaseBuilder(context,ShiftroviaDatabase::class.java).build()
        try{db.records().saveEmployer(EmployerEntity("retained","Retained","GBP","15"));val store=BackupStore(db,DocumentVault(context));val encrypted=store.export("original-password".toCharArray());assertTrue(runCatching{store.restore(encrypted,"incorrect-password".toCharArray())}.isFailure);assertEquals("retained",db.records().employers().first().single().id)}finally{db.close()}
    }
}
