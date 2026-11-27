package com.shiftrovia.app.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "employers")
data class EmployerEntity(@PrimaryKey val id: String, val name: String, val currency: String, val rate: String?, val archived: Boolean = false)
@Entity(tableName = "shifts", foreignKeys = [ForeignKey(entity = EmployerEntity::class, parentColumns = ["id"], childColumns = ["employerId"], onDelete = ForeignKey.RESTRICT)], indices = [Index("employerId")])
data class ShiftEntity(@PrimaryKey val id: String, val employerId: String, val payload: String)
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
    @Transaction suspend fun eraseRecords() { clearTimer(); deleteRevisions(); deleteAttachments(); deleteShifts(); deleteEmployers() }
}
@Database(entities = [EmployerEntity::class, ShiftEntity::class, PayslipRevision::class, AttachmentEntity::class, TimerEntity::class], version = 1, exportSchema = true)
abstract class ShiftroviaDatabase : RoomDatabase() {
    abstract fun records(): RecordsDao
    companion object {
        fun open(context: Context) = Room.databaseBuilder(context, ShiftroviaDatabase::class.java, "shiftrovia.db").build()
    }
}
