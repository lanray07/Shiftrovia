package com.shiftrovia.app.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "employers")
data class EmployerEntity(@PrimaryKey val id: String, val name: String, val currency: String, val rate: String?, val archived: Boolean = false)
@Entity(tableName = "shifts", foreignKeys = [ForeignKey(entity = EmployerEntity::class, parentColumns = ["id"], childColumns = ["employerId"], onDelete = ForeignKey.RESTRICT)], indices = [Index("employerId")])
data class ShiftEntity(@PrimaryKey val id: String, val employerId: String, val payload: String, @ColumnInfo(defaultValue="NULL") val patternId: String? = null)
@Entity(tableName = "payslip_revisions", foreignKeys = [ForeignKey(entity = EmployerEntity::class, parentColumns = ["id"], childColumns = ["employerId"], onDelete = ForeignKey.RESTRICT)], indices = [Index("employerId"), Index(value = ["payslipId", "revision"], unique = true)])
data class PayslipRevision(@PrimaryKey val id: String, val payslipId: String, val revision: Int, val employerId: String,
    val createdAt: String, val slipJson: String, val estimateJson: String, val sourceJson: String, val comparisonJson: String,
    val attachmentId: String? = null)
@Entity(tableName = "attachments")
data class AttachmentEntity(@PrimaryKey val id: String, val mimeType: String, val byteCount: Long)
@Entity(tableName = "timers", foreignKeys = [ForeignKey(entity = EmployerEntity::class, parentColumns = ["id"], childColumns = ["employerId"], onDelete = ForeignKey.RESTRICT)], indices = [Index("employerId")])
data class TimerEntity(@PrimaryKey val id: Int = 1, val employerId: String, val start: String, val breakStart: String?, val breaksJson: String)

@Dao
interface RecordsDao {
    @Query("SELECT * FROM employers") suspend fun employerRecords():List<EmployerEntity>
    @Query("SELECT * FROM patterns") suspend fun patternRecords():List<PatternEntity>
    @Query("SELECT * FROM leave_policies") suspend fun policyRecords():List<LeavePolicy>
    @Query("SELECT * FROM salary_payments ORDER BY id") fun salaries():Flow<List<SalaryEntity>>
    @Query("SELECT * FROM salary_payments") suspend fun salaryRecords():List<SalaryEntity>
    @Upsert suspend fun saveSalary(value:SalaryEntity)
    @Query("DELETE FROM salary_payments WHERE id=:id") suspend fun deleteSalary(id:String)
    @Query("DELETE FROM salary_payments") suspend fun deleteSalaries()
    @Query("SELECT * FROM jobs ORDER BY title,effectiveFrom DESC") fun jobs():Flow<List<JobEntity>>
    @Upsert suspend fun saveJob(value:JobEntity)
    @Query("DELETE FROM jobs") suspend fun deleteJobs()
    @Query("SELECT * FROM patterns ORDER BY name") fun patterns(): Flow<List<PatternEntity>>
    @Query("SELECT * FROM leave_records ORDER BY date DESC") fun leave(): Flow<List<LeaveEntity>>
    @Query("SELECT * FROM leave_policies") fun policies(): Flow<List<LeavePolicy>>
    @Query("SELECT * FROM pay_configs") fun payConfigs(): Flow<List<PayConfig>>
    @Query("SELECT * FROM shifts WHERE id = :id") suspend fun findShift(id: String): ShiftEntity?
    @Query("SELECT shiftId FROM skipped_occurrences") suspend fun skippedIds(): List<String>
    @Query("SELECT id FROM shifts") suspend fun shiftIds(): List<String>
    @Upsert suspend fun savePattern(value: PatternEntity)
    @Upsert suspend fun saveLeave(value: LeaveEntity)
    @Upsert suspend fun saveLeavePolicy(value: LeavePolicy)
    @Upsert suspend fun savePayConfig(value: PayConfig)
    @Upsert suspend fun skip(value: SkippedOccurrence)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun generate(values: List<ShiftEntity>): List<Long>
    @Query("DELETE FROM leave_records WHERE id = :id") suspend fun deleteLeave(id: String)
    @Query("DELETE FROM patterns") suspend fun deletePatterns()
    @Query("DELETE FROM skipped_occurrences") suspend fun deleteSkips()
    @Query("DELETE FROM leave_records") suspend fun deleteLeaveRecords()
    @Query("DELETE FROM leave_policies") suspend fun deleteLeavePolicies()
    @Query("DELETE FROM pay_configs") suspend fun deletePayConfigs()
    @Query("SELECT * FROM employers ORDER BY archived, name") fun employers(): Flow<List<EmployerEntity>>
    @Query("SELECT * FROM shifts ORDER BY id") fun shifts(): Flow<List<ShiftEntity>>
    @Query("SELECT * FROM payslip_revisions ORDER BY createdAt DESC, revision DESC") fun revisions(): Flow<List<PayslipRevision>>
    @Query("SELECT * FROM timers WHERE id = 1") fun timer(): Flow<TimerEntity?>
    @Upsert suspend fun saveEmployer(value: EmployerEntity)
    @Upsert suspend fun saveShift(value: ShiftEntity)
    @Insert suspend fun insertRevision(value: PayslipRevision)
    @Insert suspend fun insertAttachment(value: AttachmentEntity)
    @Upsert suspend fun saveTimer(value: TimerEntity)
    @Query("DELETE FROM timers") suspend fun clearTimer()
    @Query("DELETE FROM shifts WHERE id = :id") suspend fun deleteShift(id: String)
    @Query("SELECT COALESCE(MAX(revision), 0) FROM payslip_revisions WHERE payslipId = :id") suspend fun latestRevision(id: String): Int
    @Query("SELECT * FROM attachments WHERE id = :id") suspend fun attachment(id: String): AttachmentEntity?
    @Query("DELETE FROM payslip_revisions") suspend fun deleteRevisions()
    @Query("DELETE FROM attachments") suspend fun deleteAttachments()
    @Query("DELETE FROM shifts") suspend fun deleteShifts()
    @Query("DELETE FROM employers") suspend fun deleteEmployers()
    @Transaction suspend fun eraseRecords() { clearTimer(); deleteRevisions(); deleteAttachments(); deleteShifts(); deleteSkips(); deletePatterns(); deleteLeaveRecords(); deleteLeavePolicies(); deletePayConfigs(); deleteSalaries(); deleteJobs(); deleteEmployers() }
}
@Database(entities = [EmployerEntity::class, ShiftEntity::class, PayslipRevision::class, AttachmentEntity::class, TimerEntity::class, PatternEntity::class, SkippedOccurrence::class, LeaveEntity::class, LeavePolicy::class, PayConfig::class, JobEntity::class,SalaryEntity::class], version = 4, exportSchema = true)
abstract class ShiftroviaDatabase : RoomDatabase() {
    abstract fun records(): RecordsDao
    companion object {
        fun open(context: Context) = Room.databaseBuilder(context, ShiftroviaDatabase::class.java, "shiftrovia.db").addMigrations(MIGRATION_1_2,MIGRATION_2_3,MIGRATION_3_4).build()
    }
}
