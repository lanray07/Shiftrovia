package com.shiftrovia.app
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shiftrovia.app.data.*
import com.shiftrovia.core.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.time.*
import org.json.JSONArray

@RunWith(AndroidJUnit4::class)
class AllowanceAssistantUiTest {
    @get:Rule val compose=createEmptyComposeRule()
    private val c get()=InstrumentationRegistry.getInstrumentation().targetContext
    private fun field(key:String,value:String){compose.onNodeWithTag("field:$key").performScrollTo().performTextReplacement(value)}
    private fun act(node:SemanticsNodeInteraction,scroll:Boolean=true){val target=if(scroll)node.performScrollTo()else node;target.assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick){action->assertTrue(action())}}
    private fun click(id:Int)=act(compose.onNodeWithText(c.getString(id)))
    private fun nav(index:Int)=act(compose.onNodeWithTag("nav:$index"),false)
    @After fun cleanup(){WorkloadReminders.clear(c);WorkloadOptions.preferences(c).edit().clear().commit()}
    @Test fun allAllowanceEntriesAreEditableAndHistoricalCurrencyAndSnapshotsSurvive() {
        WorkloadOptions.preferences(c).edit().clear().commit()
        val db=ShiftroviaDatabase.open(c);val date=LocalDate.now().withDayOfMonth(1).with(java.time.temporal.TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));val start=date.atTime(22,0).atZone(ZoneId.systemDefault())
        val old=Shift("allowance-shift","allowance-e",start,start.plusHours(8),"USD",decimal("20"),allowances=listOf(Allowance("meal",AllowanceKind.FIXED_SHIFT,decimal("10"),label="Meal"),Allowance("travel",AllowanceKind.FIXED_SHIFT,decimal("5"),label="Travel")))
        val estimate=EarningsEngine.calculate(PayPeriod(old.employerId,date,date.plusDays(1),start.zone,"USD"),listOf(old));val slip=Payslip("old-slip",old.employerId,date,date.plusDays(1),"USD",null,gross=decimal("175"))
        runBlocking {db.records().eraseRecords();db.records().saveEmployer(EmployerEntity(old.employerId,"Fictional allowance employer","GBP","20"));db.records().saveShift(ShiftEntity(old.id,old.employerId,Codec.shift(old)));db.records().insertRevision(PayslipRevision("old-r",slip.id,1,old.employerId,Instant.now().toString(),Codec.payslip(slip),Codec.estimate(estimate),JSONArray(listOf(Codec.shift(old))).toString(),Codec.comparison(ComparisonEngine.compare(estimate,slip))))}
        try { ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity{ViewModelProvider(it)[AppModel::class.java].locale("en-GB")}
            compose.waitUntil(20000){compose.onAllNodesWithText("Your work, at a glance").fetchSemanticsNodes().isNotEmpty()}
            nav(1);click(R.string.edit)
            act(compose.onNodeWithTag("allowance:edit:0"));field("allowance_value","20");act(compose.onNodeWithTag("allowance:save"))
            act(compose.onNodeWithTag("allowance:add"));field("allowance_label","Monday night");act(compose.onNodeWithTag("allowance:kind:PERCENT_BASE"));field("allowance_value","10");field("night_window_start","22:00");field("night_window_end","00:00")
            DayOfWeek.entries.filter{it!=date.dayOfWeek}.forEach{act(compose.onNodeWithTag("allowance:day:${it.name}"))}
            act(compose.onNodeWithTag("toggle:allowance_include_ot"));act(compose.onNodeWithTag("allowance:save"))
            act(compose.onNodeWithTag("allowance:duplicate:2"));act(compose.onNodeWithTag("allowance:delete:1"));act(compose.onNodeWithTag("allowance:confirm-delete"),false);click(R.string.save)
            compose.waitUntil(10000){runBlocking{Codec.readShift(db.records().shifts().first().single().payload).allowances.size==3}}
            val updated=runBlocking{Codec.readShift(db.records().shifts().first().single().payload)}
            assertEquals("USD",updated.currency);assertEquals(3,updated.allowances.map{it.id}.distinct().size);assertEquals(decimal("20"),updated.allowances.first{it.id=="meal"}.value)
            val entries=updated.allowances.filter{it.kind==AllowanceKind.PERCENT_BASE};assertEquals(2,entries.size);assertTrue(entries.all{it.days==setOf(date.dayOfWeek)&&it.startTime==LocalTime.of(22,0)&&it.endTime==LocalTime.MIDNIGHT&&!it.includeOvertime})
            assertEquals(decimal("188.00"),EarningsEngine.calculate(estimate.period,listOf(updated)).gross)
            assertEquals(decimal("175.00"),Codec.readEstimate(runBlocking{db.records().revisions().first().single().estimateJson}).gross)
            click(R.string.edit);act(compose.onNodeWithTag("allowance:edit:0"));field("allowance_value","99");act(compose.onNodeWithTag("allowance:save"));act(compose.onNodeWithContentDescription(c.getString(R.string.close)).assertIsDisplayed(),false)
            assertEquals(decimal("20"),runBlocking{Codec.readShift(db.records().shifts().first().single().payload)}.allowances.first{it.id=="meal"}.value)
        }}finally{db.close()}
    }
    @Test fun richAssistantDraftIsReviewedAndSavedWithoutInventingEmployerOrCurrency() {
        WorkloadOptions.preferences(c).edit().clear().commit();val db=ShiftroviaDatabase.open(c)
        runBlocking{db.records().eraseRecords();listOf(EmployerEntity("day","Day job","GBP","15"),EmployerEntity("night","Night clinic","USD","20"),EmployerEntity("dup1","Duplicated","GBP","10"),EmployerEntity("dup2","Duplicated","GBP","10")).forEach{db.records().saveEmployer(it)}}
        try { ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity{ViewModelProvider(it)[AppModel::class.java].locale("en-GB")}
            compose.waitUntil(20000){compose.onAllNodesWithText("Your work, at a glance").fetchSemanticsNodes().isNotEmpty()};nav(4);click(R.string.planning_title)
            val date=LocalDate.now().plusDays(1)
            field("assistant_request","$date 22:00 06:00; break=01:00/30/unpaid; rate=18.75; overtime=60/1.5; employer=\"Night clinic\"; zone=UTC");click(R.string.assistant_run_command)
            compose.onNodeWithText(c.getString(R.string.review_draft)).assertExists();assertTrue(runBlocking{db.records().shifts().first().isEmpty()})
            click(R.string.review_draft);compose.onNodeWithTag("field:hourly_rate").assertTextContains("18.75");compose.onNodeWithTag("field:break_minutes").performScrollTo().assertTextContains("30");act(compose.onNodeWithTag("toggle:completed"));click(R.string.save)
            compose.waitUntil(10000){runBlocking{db.records().shifts().first().size==1}}
            val saved=runBlocking{Codec.readShift(db.records().shifts().first().single().payload)};assertEquals("night",saved.employerId);assertEquals("USD",saved.currency);assertEquals(ShiftStatus.COMPLETED,saved.status);assertEquals(60L,saved.manualOvertimeMinutes);assertEquals(1,saved.breaks.size)
            assertEquals(decimal("150.01"),EarningsEngine.calculate(PayPeriod("night",date,date.plusDays(1),ZoneId.of("UTC"),"USD"),listOf(saved)).gross)
            field("assistant_request","summary");click(R.string.assistant_run_command);compose.onNodeWithTag("assistant:query-result").assertExists()
            field("assistant_request","$date 09:00 17:00; employer=\"Duplicated\"");click(R.string.assistant_run_command);compose.onNodeWithText(c.getString(R.string.review_draft)).assertDoesNotExist();assertEquals(1,runBlocking{db.records().shifts().first().size})
        }}finally{db.close()}
    }
}
