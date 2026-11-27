package com.shiftrovia.app

import android.app.Application
import android.net.Uri
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.shiftrovia.app.data.*
import com.shiftrovia.core.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.time.Instant
import java.time.ZonedDateTime
import java.util.UUID

private val Application.preferences by preferencesDataStore("settings")
data class AppState(val employers: List<EmployerEntity> = emptyList(), val shifts: List<Shift> = emptyList(), val revisions: List<PayslipRevision> = emptyList(), val timer: TimerEntity? = null, val loaded: Boolean = false)
class AppModel(app: Application) : AndroidViewModel(app) {
    val database = ShiftroviaDatabase.open(app)
    private val dao = database.records()
    private val vault = DocumentVault(app)
    val error = MutableStateFlow(false)
    val state = combine(dao.employers(), dao.shifts(), dao.revisions(), dao.timer()) { employers, shifts, revisions, timer ->
        AppState(employers, shifts.map { Codec.readShift(it.payload) }, revisions, timer, true)
    }.catch { error.value = true }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppState())
    val settings = app.preferences.data.catch { emit(emptyPreferences()) }.map { it[stringPreferencesKey("locale")] ?: "" }.stateIn(viewModelScope, SharingStarted.Eagerly, "")
    fun run(action: suspend () -> Unit) { viewModelScope.launch { try { action() } catch (_: Exception) { error.value = true } } }
    fun locale(tag: String) = run { getApplication<Application>().preferences.edit { it[stringPreferencesKey("locale")] = tag } }
    fun employer(value: EmployerEntity) = run { dao.saveEmployer(value) }
    fun shift(value: Shift) = run { dao.saveShift(ShiftEntity(value.id, value.employerId, Codec.shift(value))) }
    fun finishTimer(value: Shift) = run { database.withTransaction { dao.saveShift(ShiftEntity(value.id, value.employerId, Codec.shift(value))); dao.clearTimer() } }
    fun deleteShift(id: String) = run { dao.deleteShift(id) }
    suspend fun saveComparison(slip: Payslip, estimate: Estimate, sources: List<Shift>, attachment: Uri?, existingAttachment: String?): PayslipRevision = withContext(Dispatchers.IO) {
        val file = attachment?.let { vault.import(it) }
        try {
            database.withTransaction {
                file?.let { dao.insertAttachment(it) }
                val value = PayslipRevision(UUID.randomUUID().toString(), slip.id, dao.latestRevision(slip.id) + 1, slip.employerId,
                    Instant.now().toString(), Codec.payslip(slip), Codec.estimate(estimate), JSONArray(sources.map(Codec::shift)).toString(), Codec.comparison(ComparisonEngine.compare(estimate, slip)), file?.id ?: existingAttachment)
                dao.insertRevision(value)
                value
            }
        } catch (e: Exception) { file?.let { vault.remove(it.id) }; throw e }
    }
    suspend fun attachment(id: String) = withContext(Dispatchers.IO) { dao.attachment(id)!! to vault.bytes(id) }
    fun startTimer(employer: String) = run { if (state.value.timer == null) dao.saveTimer(TimerEntity(employerId = employer, start = Instant.now().toString(), breakStart = null, breaksJson = "[]")) }
    fun toggleBreak() = run {
        state.value.timer?.let { timer ->
            if (timer.breakStart == null) dao.saveTimer(timer.copy(breakStart = Instant.now().toString()))
            else {
                val start = Instant.parse(timer.breakStart); val end = Instant.now()
                // Timer keeps exact timestamps; minute conversion occurs on explicit shift confirmation.
                val list = JSONArray(timer.breaksJson).apply { put(org.json.JSONObject().put("start", start).put("end", end).put("paid", false)) }
                dao.saveTimer(timer.copy(breakStart = null, breaksJson = list.toString()))
            }
        }
    }
    fun clearTimer() = run { dao.clearTimer() }
    fun erase() = run { database.withTransaction { dao.eraseRecords() }; withContext(Dispatchers.IO) { vault.erase() } }
    override fun onCleared() { database.close() }
}
