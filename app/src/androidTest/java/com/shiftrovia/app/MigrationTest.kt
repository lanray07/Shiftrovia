package com.shiftrovia.app

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shiftrovia.app.data.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MigrationTest {
    @get:Rule val helper=MigrationTestHelper(InstrumentationRegistry.getInstrumentation(),ShiftroviaDatabase::class.java)
    @Test fun migrationPreservesExistingEmployerAndCreatesPlanningTables() {
        helper.createDatabase("migration-1-2",1).apply {execSQL("INSERT INTO employers(id,name,currency,rate,archived) VALUES('retained','Existing employer','GBP','15.25',0)");close()}
        val migrated=helper.runMigrationsAndValidate("migration-1-2",2,true,MIGRATION_1_2)
        migrated.query("SELECT rate FROM employers WHERE id='retained'").use{assertTrue(it.moveToFirst());assertEquals("15.25",it.getString(0))}
        migrated.execSQL("INSERT INTO leave_policies(employerId,start,endInclusive,entitlementMinutes) VALUES('retained','2026-01-01','2026-12-31',12000)")
        migrated.close()
    }
    @Test fun jobMigrationPreservesExistingPlanningRecords(){
        helper.createDatabase("migration-2-3",2).apply{execSQL("INSERT INTO employers(id,name,currency,rate,archived) VALUES('retained','Existing employer','GBP','15',0)");execSQL("INSERT INTO leave_policies(employerId,start,endInclusive,entitlementMinutes) VALUES('retained','2026-01-01','2026-12-31',12000)");close()}
        val migrated=helper.runMigrationsAndValidate("migration-2-3",3,true,MIGRATION_2_3)
        migrated.query("SELECT entitlementMinutes FROM leave_policies").use{assertTrue(it.moveToFirst());assertEquals(12000L,it.getLong(0))}
        migrated.close()
    }
}
