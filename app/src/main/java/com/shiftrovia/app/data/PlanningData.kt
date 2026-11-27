package com.shiftrovia.app.data

import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Entity(tableName="patterns", foreignKeys=[ForeignKey(entity=EmployerEntity::class,parentColumns=["id"],childColumns=["employerId"],onDelete=ForeignKey.RESTRICT)], indices=[Index("employerId")])
data class PatternEntity(@PrimaryKey val id: String, val employerId: String, val name: String, val anchor: String, val cycleJson: String, val zone: String, val paused: Boolean = false)
@Entity(tableName="skipped_occurrences")
data class SkippedOccurrence(@PrimaryKey val shiftId: String, val patternId: String)
@Entity(tableName="leave_records", foreignKeys=[ForeignKey(entity=EmployerEntity::class,parentColumns=["id"],childColumns=["employerId"],onDelete=ForeignKey.RESTRICT)], indices=[Index("employerId")])
data class LeaveEntity(@PrimaryKey val id: String, val employerId: String, val date: String, val minutes: Long, val approved: Boolean, val notes: String)
@Entity(tableName="leave_policies", foreignKeys=[ForeignKey(entity=EmployerEntity::class,parentColumns=["id"],childColumns=["employerId"],onDelete=ForeignKey.RESTRICT)])
data class LeavePolicy(@PrimaryKey val employerId: String, val start: String, val endInclusive: String, val entitlementMinutes: Long)
@Entity(tableName="pay_configs", foreignKeys=[ForeignKey(entity=EmployerEntity::class,parentColumns=["id"],childColumns=["employerId"],onDelete=ForeignKey.RESTRICT)])
data class PayConfig(@PrimaryKey val employerId: String, val frequency: String, val anchor: String, val payday: String?, val zone: String, val allocation: String)
data class PlanningState(val patterns: List<PatternEntity> = emptyList(), val leave: List<LeaveEntity> = emptyList(), val policies: List<LeavePolicy> = emptyList(), val pay: List<PayConfig> = emptyList())

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE shifts ADD COLUMN patternId TEXT DEFAULT NULL")
        db.execSQL("CREATE TABLE IF NOT EXISTS patterns (id TEXT NOT NULL PRIMARY KEY, employerId TEXT NOT NULL, name TEXT NOT NULL, anchor TEXT NOT NULL, cycleJson TEXT NOT NULL, zone TEXT NOT NULL, paused INTEGER NOT NULL, FOREIGN KEY(employerId) REFERENCES employers(id) ON UPDATE NO ACTION ON DELETE RESTRICT)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_patterns_employerId ON patterns(employerId)")
        db.execSQL("CREATE TABLE IF NOT EXISTS skipped_occurrences (shiftId TEXT NOT NULL PRIMARY KEY, patternId TEXT NOT NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS leave_records (id TEXT NOT NULL PRIMARY KEY, employerId TEXT NOT NULL, date TEXT NOT NULL, minutes INTEGER NOT NULL, approved INTEGER NOT NULL, notes TEXT NOT NULL, FOREIGN KEY(employerId) REFERENCES employers(id) ON UPDATE NO ACTION ON DELETE RESTRICT)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_leave_records_employerId ON leave_records(employerId)")
        db.execSQL("CREATE TABLE IF NOT EXISTS leave_policies (employerId TEXT NOT NULL PRIMARY KEY, start TEXT NOT NULL, endInclusive TEXT NOT NULL, entitlementMinutes INTEGER NOT NULL, FOREIGN KEY(employerId) REFERENCES employers(id) ON UPDATE NO ACTION ON DELETE RESTRICT)")
        db.execSQL("CREATE TABLE IF NOT EXISTS pay_configs (employerId TEXT NOT NULL PRIMARY KEY, frequency TEXT NOT NULL, anchor TEXT NOT NULL, payday TEXT, zone TEXT NOT NULL, allocation TEXT NOT NULL, FOREIGN KEY(employerId) REFERENCES employers(id) ON UPDATE NO ACTION ON DELETE RESTRICT)")
    }
}
