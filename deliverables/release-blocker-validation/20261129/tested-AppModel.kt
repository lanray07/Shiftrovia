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
data class AppState(val employers: List<EmployerEntity> = emptyList(), val shifts: List<Shift> = emptyList(), val revisions: List<PayslipRevision> = emptyList(), val timer: TimerEntity? = null, val loaded: Boolean = false, val planning: PlanningState = PlanningState(),val jobs:List<JobEntity> = emptyList(),val salaries:List<SalaryPayment> = emptyList())
class AppModel(app: Application) : AndroidViewModel(app) {
    val billing=com.shiftrovia.app.billing.AmazonBilling(app,viewModelScope)
    val database = ShiftroviaDatabase.open(app)
    private val dao = database.records()
    private val vault = DocumentVault(app)
    val error = MutableStateFlow(false)
    val premiumRequest=MutableStateFlow<PremiumFeature?>(null)
    fun premiumAccess()=PremiumAccess(BuildConfig.AMAZON_SKU.isNotBlank(),billing.state.value.active)
    fun withPremium(feature:PremiumFeature,action:()->Unit){if(premiumAccess().allows(feature))action() else premiumRequest.value=feature}
    fun requirePremium(feature:PremiumFeature){if(!premiumAccess().allows(feature)){premiumRequest.value=feature;throw PremiumRequired()}}
    private class PremiumRequired:IllegalStateException()
    private val planning = combine(dao.patterns(), dao.leave(), dao.policies(), dao.payConfigs()) { patterns, leave, policies, pay -> PlanningState(patterns, leave, policies, pay) }
    val state = combine(combine(dao.employers(), dao.shifts(), dao.revisions(), dao.timer()) { employers, shifts, revisions, timer ->
        AppState(employers, shifts.map { Codec.readShift(it.payload) }, revisions, timer, true)
    }, planning,dao.jobs(),dao.salaries()) { base, planning,jobs,salaries -> base.copy(planning = planning,jobs=jobs,salaries=salaries.map{Codec.readSalary(it.payload)}) }.catch { error.value = true }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppState())
    val settings = app.preferences.data.catch { emit(emptyPreferences()) }.map { it[stringPreferencesKey("locale")] ?: "" }.stateIn(viewModelScope, SharingStarted.Eagerly, "")
    fun run(action: suspend () -> Unit) { viewModelScope.launch { try { action() } catch (_: PremiumRequired) { /* Paywall already requested. */ } catch (_: Exception) { error.value = true } } }
    fun locale(tag: String) = run { getApplication<Application>().preferences.edit { it[stringPreferencesKey("locale")] = tag };getApplication<Application>().getSharedPreferences("device_options",android.content.Context.MODE_PRIVATE).edit().putString("locale",tag).apply() }
    fun employer(value: EmployerEntity) = run { database.withTransaction {
        val existing=dao.employerRecords()
        if(existing.none{it.id==value.id}&&!premiumAccess().canAddEmployer(existing.size))requirePremium(PremiumFeature.MULTIPLE_EMPLOYERS)
        dao.saveEmployer(value)
    } }
    suspend fun saveSalary(value:SalaryPayment)=withContext(Dispatchers.IO){database.withTransaction{
        require(dao.salaryRecords().map{Codec.readSalary(it.payload)}.none{it.id!=value.id&&it.employerId==value.employerId&&it.currency==value.currency&&it.start<=value.endInclusive&&it.endInclusive>=value.start}){"Overlapping salary periods"}
        dao.saveSalary(SalaryEntity(value.id,value.employerId,Codec.salary(value)))
    }}
    fun deleteSalary(id:String)=run{dao.deleteSalary(id)}
    fun job(value:JobEntity)=run{require(value.title.isNotBlank());java.time.LocalDate.parse(value.effectiveFrom);MoneyPolicy(value.currency);value.rate?.let{val amount=decimal(it);validateAmount(amount);require(amount>=ZERO)};dao.saveJob(value)}
    private suspend fun checkShift(value:Shift){val old=dao.findShift(value.id)?.let{Codec.readShift(it.payload)};if(!premiumAccess().canSaveShift(old,value))requirePremium(if(value.rules.any{r->old?.rules.orEmpty().none{it.id==r.id}})PremiumFeature.OVERTIME_RULES else PremiumFeature.CUSTOM_ALLOWANCES)}
    fun shift(value: Shift) = run { val previous = dao.findShift(value.id); checkShift(value);dao.saveShift(ShiftEntity(value.id, value.employerId, Codec.shift(value), previous?.patternId)); Reminders.schedule(getApplication(),value) }
    fun finishTimer(value: Shift) = run { database.withTransaction { checkShift(value);dao.saveShift(ShiftEntity(value.id, value.employerId, Codec.shift(value))); dao.clearTimer() } }
    fun deleteShift(id: String) = run { database.withTransaction { dao.findShift(id)?.patternId?.let { dao.skip(SkippedOccurrence(id, it)) }; dao.deleteShift(id) }; Reminders.cancel(getApplication(),id) }
    fun leave(value: LeaveEntity) = run { require(value.minutes > 0); java.time.LocalDate.parse(value.date); dao.saveLeave(value) }
    fun leavePolicy(value: LeavePolicy) = run { if(dao.policyRecords().none{it.employerId==value.employerId})requirePremium(PremiumFeature.ADVANCED_LEAVE);require(value.entitlementMinutes >= 0 && java.time.LocalDate.parse(value.endInclusive) >= java.time.LocalDate.parse(value.start)); dao.saveLeavePolicy(value) }
    fun deleteLeave(id: String) = run { dao.deleteLeave(id) }
    fun payConfig(value: PayConfig) = run { java.time.LocalDate.parse(value.anchor); value.payday?.let(java.time.LocalDate::parse); java.time.ZoneId.of(value.zone); PayFrequency.valueOf(value.frequency); dao.savePayConfig(value);Reminders.schedulePay(getApplication(),value) }
    fun pausePattern(value: PatternEntity) = run { dao.savePattern(value.copy(paused = !value.paused)) }
    suspend fun generatePattern(value: PatternEntity, through: java.time.LocalDate): Int = withContext(Dispatchers.IO) {
        database.withTransaction {
            require(!value.paused)
            val employer = state.value.employers.first { it.id == value.employerId }
            val cycle = JSONArray(value.cycleJson).let { array -> (0 until array.length()).map { i -> val j = array.getJSONObject(i); PatternDay(if (j.isNull("start")) null else java.time.LocalTime.parse(j.getString("start")), j.getLong("minutes")) } }
            if(!premiumAccess().basicCycle(cycle)&&dao.patternRecords().none{it.id==value.id})requirePremium(PremiumFeature.ADVANCED_ROTATIONS)
            val pattern = RotatingPattern(value.id, value.employerId, java.time.LocalDate.parse(value.anchor), cycle, java.time.ZoneId.of(value.zone))
            val from = maxOf(pattern.anchor, through.minusDays(365))
            val generated = pattern.generate(from, through, employer.currency, employer.rate?.let(::decimal), (dao.shiftIds() + dao.skippedIds()).toSet())
            dao.savePattern(value)
            val inserted=dao.generate(generated.map { ShiftEntity(it.id, it.employerId, Codec.shift(it), value.id) })
            generated.zip(inserted).filter{it.second != -1L}.forEach{Reminders.schedule(getApplication(),it.first)}
            inserted.count { it != -1L }
        }
    }
    suspend fun saveComparison(slip: Payslip, estimate: Estimate, sources: List<Shift>, attachment: Uri?, existingAttachment: String?): PayslipRevision = withContext(Dispatchers.IO) {
        if(attachment!=null)requirePremium(PremiumFeature.PAYSLIP_DOCUMENTS)
        val file = attachment?.let { vault.import(it) }
        try {
            database.withTransaction {
                file?.let { dao.insertAttachment(it) }
                val value = PayslipRevision(UUID.randomUUID().toString(), slip.id, dao.latestRevision(slip.id) + 1, slip.employerId,
                    Instant.now().toString(), Codec.payslip(slip), Codec.estimate(estimate), JSONArray(sources.map(Codec::shift)).toString(), org.json.JSONObject(Codec.comparison(ComparisonEngine.compare(estimate, slip))).put("premiumDetails",premiumAccess().allows(PremiumFeature.DETAILED_COMPARISON)).toString(), file?.id ?: existingAttachment)
                dao.insertRevision(value)
                value
            }
        } catch (e: Exception) { file?.let { vault.remove(it.id) }; throw e }
    }
    suspend fun attachment(id: String) = withContext(Dispatchers.IO) { dao.attachment(id)!! to vault.bytes(id) }
    suspend fun backup(password:CharArray):ByteArray=withContext(Dispatchers.IO){requirePremium(PremiumFeature.ENCRYPTED_BACKUP);BackupStore(database,vault).export(password)}
    suspend fun restoreBackup(uri:Uri,password:CharArray)=withContext(Dispatchers.IO){
        val bytes=getApplication<Application>().contentResolver.openInputStream(uri)!!.use{input->val out=java.io.ByteArrayOutputStream();val buffer=ByteArray(8192);while(true){val count=input.read(buffer);if(count<0)break;require(out.size()+count<=EncryptedBackup.MAX_BYTES);out.write(buffer,0,count)};out.toByteArray()}
        val previous=state.value.shifts.map{it.id}
        val previousPay=state.value.planning.pay.map{it.employerId}
        BackupStore(database,vault).restore(bytes,password)
        previous.forEach{Reminders.cancel(getApplication(),it)}
        previousPay.forEach{Reminders.cancelPay(getApplication(),it)}
        Reminders.reschedule(getApplication())
    }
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
    fun erase() = run {
        val app=getApplication<Application>()
        WorkloadReminders.clear(app)
        // Query persisted identities: the UI state can be empty or no longer subscribed.
        database.withTransaction {
            dao.shiftIds().forEach{Reminders.cancel(app,it)}
            dao.payConfigs().first().forEach{Reminders.cancelPay(app,it.employerId)}
            dao.eraseRecords()
        }
        Reminders.clearPosted(app)
        withContext(Dispatchers.IO) { vault.erase() }
        billing.clearLocalProof()
    }
    override fun onCleared() { database.close() }
}
