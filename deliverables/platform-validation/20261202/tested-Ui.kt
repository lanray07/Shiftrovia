package com.shiftrovia.app.ui

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape


import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.semantics.*
import androidx.compose.ui.state.ToggleableState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.shiftrovia.app.*
import com.shiftrovia.app.R
import com.shiftrovia.app.data.*
import com.shiftrovia.core.*
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.*
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import java.util.UUID

internal val LocalHostActivity = staticCompositionLocalOf<Activity?> { null }
internal val LocalLanguageContext = staticCompositionLocalOf<Context?> { null }

// Android-backed popups create their own view context. Keep the chosen app
// language independent of that window's device-language context.
@Composable internal fun languageContext():Context = LocalLanguageContext.current ?: LocalContext.current
@Composable fun tr(id: Int) = languageContext().getString(id)
@Composable internal fun AppLanguageContent(content:@Composable ()->Unit){
    val context=languageContext()
    CompositionLocalProvider(LocalContext provides context,LocalConfiguration provides context.resources.configuration,LocalLayoutDirection provides if(context.resources.configuration.layoutDirection==1)LayoutDirection.Rtl else LayoutDirection.Ltr,content=content)
}
private val rowLabels = mapOf("regular_hours" to R.string.regular_hours, "overtime_hours" to R.string.overtime_hours,
    "basic_pay" to R.string.basic_pay, "overtime_pay" to R.string.overtime_pay, "allowances" to R.string.allowances,
    "bonuses" to R.string.bonuses, "adjustments" to R.string.adjustments, "gross" to R.string.gross,
    "deductions" to R.string.deductions, "net" to R.string.net)
private val issueLabels = mapOf(Issue.MISSING_RATE to R.string.missing_rate, Issue.UNCONFIRMED_SHIFT to R.string.unconfirmed_shift,
    Issue.NO_COMPLETED_WORK to R.string.no_completed_work, Issue.OVERLAPPING_WORK to R.string.overlapping_work,
    Issue.CONTEXT_REQUIRED to R.string.context_required, Issue.CURRENCY_MISMATCH to R.string.currency_mismatch, Issue.UNCONFIRMED_SALARY to R.string.salary_unconfirmed, Issue.SALARY_PERIOD_MISMATCH to R.string.salary_period_mismatch, Issue.SALARY_CONFLICT to R.string.salary_conflict, Issue.MISSING_SALARY_PERIOD to R.string.salary_missing_period)
private val findingLabels = mapOf(Finding.EMPLOYER_MISMATCH to R.string.employer_mismatch, Finding.CURRENCY_MISMATCH to R.string.currency_mismatch,
    Finding.PERIOD_MISMATCH to R.string.period_mismatch, Finding.UNCONFIRMED_PAYSLIP to R.string.unconfirmed_payslip,
    Finding.MISSING_GROSS to R.string.missing_gross, Finding.INCOMPLETE_WORK to R.string.incomplete_work,
    Finding.MISSING_BREAKDOWN to R.string.missing_breakdown, Finding.COMPONENTS_DO_NOT_EQUAL_GROSS to R.string.components_mismatch,
    Finding.NET_DOES_NOT_RECONCILE to R.string.net_mismatch, Finding.GROSS_DIFFERENCE to R.string.gross_difference,
    Finding.HOURS_DIFFERENCE to R.string.hours_difference, Finding.COMPONENT_DIFFERENCE to R.string.component_difference)
private val statusLabels = mapOf(ComparisonStatus.MATCH to R.string.match, ComparisonStatus.REVIEW to R.string.review,
    ComparisonStatus.INCOMPLETE to R.string.incomplete, ComparisonStatus.BLOCKED to R.string.blocked)
@Composable fun locale(): Locale = LocalDisplayPreferences.current.regionalLocale(languageContext().resources.configuration.locales[0])
@Composable fun PageTitle(title: String, subtitle: String? = null) { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { Text(title, modifier=Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold); subtitle?.let { Text(it, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant) } } }
@Composable fun Panel(content: @Composable ColumnScope.() -> Unit) { Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) { Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp), content = content) } }
@Composable fun Action(id: Int, action: () -> Unit) { Button(onClick = action, modifier = Modifier.heightIn(min = 48.dp)) { Text(tr(id)) } }
@Composable fun Field(id: Int, value: String, change: (String) -> Unit, hint: String? = null) { val key=LocalContext.current.resources.getResourceEntryName(id); val focus=LocalFocusManager.current; OutlinedTextField(value, change, label = { Text(tr(id)) }, placeholder = hint?.let { { Text(it) } }, singleLine = true, keyboardOptions=KeyboardOptions(imeAction=ImeAction.Next),keyboardActions=KeyboardActions(onNext={focus.moveFocus(FocusDirection.Next)}),modifier = Modifier.fillMaxWidth().testTag("field:$key")) }
@Composable fun Toggle(id: Int, value: Boolean, change: (Boolean) -> Unit) {
    val key=LocalContext.current.resources.getResourceEntryName(id);val label=tr(id)
    Row(Modifier.fillMaxWidth().testTag("toggle:$key").keyboardFocusOutline().spaceActivate{change(!value)}.toggleable(value=value,role=Role.Checkbox,onValueChange=change).clearAndSetSemantics{contentDescription=label;role=Role.Checkbox;toggleableState=if(value)ToggleableState.On else ToggleableState.Off}.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(value,null,Modifier.clearAndSetSemantics{});Text(label,Modifier.weight(1f).clearAndSetSemantics{})
    }
}
@Composable fun PairLine(label: String, value: String,valueTag:String?=null) {
    val scale=LocalDensity.current.fontScale
    val spoken=if(value=="—")tr(R.string.unknown_value)else value
    // Tagged values remain individual nodes, with their label included for assistive services.
    val valueModifier=if(valueTag==null)Modifier else Modifier.testTag(valueTag).semantics { contentDescription="$label, $spoken" }
    val labelModifier=if(valueTag==null)Modifier else Modifier.clearAndSetSemantics{}
    val group=if(valueTag==null)Modifier.semantics(mergeDescendants=true) { contentDescription="$label, $spoken" } else Modifier
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val valueWidth=maxWidth/2
        if(maxWidth<400.dp || scale>1.3f) Column(group.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(4.dp)) {
            Text(label,labelModifier.fillMaxWidth())
            Text(value,valueModifier.fillMaxWidth(),fontWeight=FontWeight.SemiBold)
        } else Row(group.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(16.dp)) {
            Text(label,labelModifier.weight(1f))
            Text(value,valueModifier.widthIn(max=valueWidth),fontWeight=FontWeight.SemiBold)
        }
    }
}
@Composable fun EmployerChoice(state: AppState, selected: String, change: (String) -> Unit) { var expanded by remember { mutableStateOf(false) }; Box { OutlinedButton({ expanded = true }) { Text(state.employers.find { it.id == selected }?.name ?: tr(R.string.employer)) }; DropdownMenu(expanded, { expanded = false },modifier=Modifier.dismissOnEscape{expanded=false}) { state.employers.forEach { e -> DropdownMenuItem({ Text(e.name) }, { change(e.id); expanded = false }) } } } }

@Composable fun Shiftrovia(model: AppModel) {
    val state by model.state.collectAsState()
    val tag by model.settings.collectAsState()
    val store by model.billing.state.collectAsState()
    val devicePreferences=deviceOptions()
    val original = LocalContext.current
    LaunchedEffect(Unit){WorkloadReminders.schedule(original)}
    val configuration=Configuration(LocalConfiguration.current)
    val context = remember(original, tag, configuration) { if (tag.isEmpty()) original else original.createConfigurationContext(Configuration(configuration).apply { setLocale(Locale.forLanguageTag(tag)); setLayoutDirection(Locale.forLanguageTag(tag)) }) }
    val activity = remember(original) { generateSequence(original) { (it as? android.content.ContextWrapper)?.baseContext }.filterIsInstance<Activity>().firstOrNull() }
    CompositionLocalProvider(LocalPremiumModel provides model,LocalPremiumAccess provides PremiumAccess(BuildConfig.AMAZON_SKU.isNotBlank(),store.active),LocalLanguageContext provides context,LocalConfiguration provides context.resources.configuration,LocalDisplayPreferences provides readDisplay(devicePreferences), LocalHostActivity provides activity, LocalActivityResultRegistryOwner provides checkNotNull(activity as? ActivityResultRegistryOwner), LocalContext provides context, LocalLayoutDirection provides if (context.resources.configuration.layoutDirection == 1) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        ShiftroviaTheme {
            val tabs = listOf(R.string.nav_dashboard, R.string.nav_calendar, R.string.nav_earnings, R.string.nav_payslips, R.string.nav_more)
            val icons = listOf(AppIcons.SpaceDashboard, AppIcons.CalendarMonth, AppIcons.Insights, AppIcons.ReceiptLong, AppIcons.Tune)
            var tab by rememberSaveable { mutableIntStateOf(0) }
            var selectedEmployer by rememberSaveable { mutableStateOf("") }
            val employer = selectedEmployer.takeIf { id -> state.employers.any { it.id == id } } ?: state.employers.firstOrNull()?.id ?: ""
            var shiftEditor by remember { mutableStateOf<Shift?>(null) }
            var addShift by rememberSaveable { mutableStateOf(false) }
            var finishingTimer by rememberSaveable { mutableStateOf(false) }
            var employerEditor by remember { mutableStateOf<EmployerEntity?>(null) }
            var addEmployer by rememberSaveable { mutableStateOf(false) }
            var slipEditor by remember { mutableStateOf<PayslipRevision?>(null) }
            var addSlip by rememberSaveable { mutableStateOf(false) }
            var detail by remember { mutableStateOf<PayslipRevision?>(null) }
            var confirmDelete by remember { mutableStateOf<Shift?>(null) }
            var planning by rememberSaveable { mutableStateOf(false) }
            var setup by rememberSaveable { mutableStateOf(false) };var help by rememberSaveable{mutableStateOf(false)}
            LaunchedEffect(state.loaded){if(state.loaded && state.employers.isEmpty() && !devicePreferences.getBoolean("setup_complete",false))setup=true}
            fun finishSetup(){devicePreferences.edit().putBoolean("setup_complete",true).apply();setup=false}

            BackHandler(enabled=setup || help || planning || detail!=null || tab!=0) {
                when {
                    setup -> setup=false
                    help -> help=false
                    planning -> planning=false
                    detail!=null -> detail=null
                    else -> tab=0
                }
            }

            val pageScroll=rememberScrollState()
            LaunchedEffect(tab,detail?.id,planning,tag,setup,help){pageScroll.scrollTo(0)}
            val error by model.error.collectAsState()
            val pageName=tr(when { setup->R.string.setup_title;help->R.string.help_title;planning->R.string.planning_title;detail!=null->R.string.side_by_side;else->tabs[tab] })
            BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                val scale=LocalDensity.current.fontScale
                val tablet = maxWidth >= 760.dp && scale<=1.15f && maxHeight >= (440*scale).dp
                val menuNavigation=!tablet && (scale>1.15f || maxHeight<480.dp)
                Scaffold(modifier=Modifier.testTag("locale:$tag"), bottomBar = { if(menuNavigation) NavigationMenu(tabs,tab){tab=it;detail=null;planning=false} else if (!tablet) NavigationBar { tabs.forEachIndexed { i, label -> NavigationBarItem(tab == i, { tab = i; detail = null; planning = false }, { Icon(icons[i], null) }, modifier=Modifier.testTag("nav:$i"), label = { Text(tr(label), maxLines = 2) }) } } }) { padding ->
                    Row(Modifier.fillMaxSize().padding(padding)) {
                        if (tablet) NavigationRail(modifier=Modifier.verticalScroll(rememberScrollState())) { Spacer(Modifier.height(24.dp)); Icon(AppIcons.CalendarMonth, tr(R.string.app_name), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp)); Spacer(Modifier.height(32.dp)); tabs.forEachIndexed { i, label -> NavigationRailItem(tab == i, { tab = i; detail = null; planning = false }, { Icon(icons[i], null) }, modifier=Modifier.testTag("nav:$i"), label = { Text(tr(label),modifier=Modifier.widthIn(max=76.dp),fontSize=12.sp,textAlign=androidx.compose.ui.text.style.TextAlign.Center) }) } }
                        Column(Modifier.weight(1f).testTag("page:scroll").semantics{paneTitle=pageName;isTraversalGroup=true}.verticalScroll(pageScroll).padding(if (tablet) 36.dp else 20.dp).widthIn(max = 1200.dp), verticalArrangement = Arrangement.spacedBy(22.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Text("SHIFTROVIA", modifier=Modifier.weight(1f), fontWeight = FontWeight.Black, letterSpacing = 3.sp, color = MaterialTheme.colorScheme.primary); VoiceButton { tab = it; detail = null } }
                            if (locale().language != "en") Text(tr(R.string.translation_preview), color = MaterialTheme.colorScheme.error)
                            when {
                                !state.loaded -> CircularProgressIndicator()
                                setup -> SetupPage(state,model,tag,::finishSetup)
                                help -> HelpPage{help=false}
                                state.employers.isEmpty() -> { PageTitle(tr(R.string.welcome), tr(R.string.tagline)); Image(painterResource(R.drawable.onboarding_workers), null, Modifier.fillMaxWidth().heightIn(max = 320.dp), contentScale = ContentScale.Crop); Panel { Text(tr(R.string.local_first)); Action(R.string.add_employer) { addEmployer = true }; Action(R.string.setup_title){setup=true};Action(R.string.help_title){help=true};LanguagePicker(tag, model::locale) } }
                                planning -> PlanningPage(state, model) { planning = false }
                                detail != null -> ComparisonDetail(detail!!, state, model, { detail = null }, { slipEditor = detail; addSlip = true })
                                else -> {
                                    if (tab != 4) EmployerChoice(state, employer) { selectedEmployer = it }
                                    val selected = state.employers.find { it.id == employer }
                                    when (tab) {
                                        0 -> Dashboard(state, employer, { addShift = true }, { addSlip = true }, { tab = 3 }, model) { draft -> shiftEditor = draft; finishingTimer = true; addShift = true }
                                        1 -> CalendarPage(state, employer, { addShift = true }, { shiftEditor = it; addShift = true }, { s -> shiftEditor = s.copy(id = UUID.randomUUID().toString()); addShift = true }, { confirmDelete = it })
                                        2 -> EarningsPage(state, selected)
                                        3 -> { PageTitle(tr(R.string.payslips), tr(R.string.payslip_intro)); Action(R.string.add_payslip) { addSlip = true }; if (state.revisions.none { it.employerId == employer }) Panel { Text(tr(R.string.no_payslips)) }; state.revisions.filter { it.employerId == employer }.forEach { r ->
                                            val slip = Codec.readPayslip(r.slipJson); val comparison = Codec.readComparison(r.comparisonJson)
                                            Card(onClick = { detail = r }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) { Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Text("${slip.periodStart} — ${slip.periodEnd}", fontWeight = FontWeight.Bold); Text(tr(statusLabels.getValue(comparison.status))); Text(tr(R.string.revision_number).format(locale(), r.revision)); Text(formatMoney(comparison.grossDifference, slip.currency, locale())) } }
                                        } }
                                        4 -> { Action(R.string.planning_title) { planning = true }; SettingsPage(state, model, tag, { employerEditor = it; addEmployer = true }, { addEmployer = true },{setup=true},{help=true}) }
                                    }
                                }
                            }
                            Spacer(Modifier.height(24.dp))
                        }
                    }
                }
            }
            LaunchedEffect(addEmployer,employerEditor,state.employers.size){if(addEmployer&&employerEditor==null&&!model.premiumAccess().canAddEmployer(state.employers.size)){addEmployer=false;model.premiumRequest.value=PremiumFeature.MULTIPLE_EMPLOYERS}}
            PremiumRequestDialog(model)
            if (addEmployer && (employerEditor!=null || model.premiumAccess().canAddEmployer(state.employers.size))) EmployerDialog(employerEditor, { addEmployer = false; employerEditor = null }) { model.employer(it); addEmployer = false; employerEditor = null }
            if (addShift && employer.isNotEmpty()) ShiftDialog(state, employer, shiftEditor, { addShift = false; shiftEditor = null; finishingTimer = false }) { if (finishingTimer) model.finishTimer(it) else model.shift(it); addShift = false; shiftEditor = null; finishingTimer = false }
            if (addSlip && employer.isNotEmpty()) PayslipDialog(state, employer, slipEditor, model, { addSlip = false; slipEditor = null }) { detail = it; addSlip = false; slipEditor = null }
            if (confirmDelete != null) AlertDialog(onDismissRequest = { confirmDelete = null }, title = { Text(tr(R.string.delete_shift)) }, text = { Text(tr(R.string.delete_shift_note)) }, confirmButton = { TextButton({ model.deleteShift(confirmDelete!!.id); confirmDelete = null }) { Text(tr(R.string.delete)) } }, dismissButton = { TextButton({ confirmDelete = null }) { Text(tr(R.string.cancel)) } })
            if (error) AlertDialog(onDismissRequest = { model.error.value = false }, title = { Text(tr(R.string.error)) }, text = { Text(tr(R.string.storage_error)) }, confirmButton = { TextButton({ model.error.value = false }) { Text(tr(R.string.close)) } })
        }
    }
}

@Composable fun Dashboard(state: AppState, employer: String, addShift: () -> Unit, addSlip: () -> Unit, payslips: () -> Unit, model: AppModel, finish: (Shift) -> Unit) {
    PageTitle(tr(R.string.command_centre), tr(R.string.tagline))
    val selected = state.employers.first { it.id == employer }
    val today = LocalDate.now(); val zone = ZoneId.systemDefault();val payZone=state.payZone(employer)
    val dates=ReportingPeriod(state,employer);val currency=CurrencyChoice(state,employer,selected.currency)
    var rounding by rememberSaveable{mutableStateOf(java.math.RoundingMode.HALF_UP)};RoundingSelector(rounding){rounding=it}
    val estimate = remember(state.shifts, state.salaries, employer, dates,currency,rounding,payZone) { PayEngine.calculate(PayPeriod(employer, dates.start, dates.endInclusive, payZone, currency,rounding=rounding), state.shifts.filter{it.currency==currency},state.salaries) }
    Card(colors = CardDefaults.cardColors(containerColor = Navy), shape = RoundedCornerShape(26.dp), modifier = Modifier.fillMaxWidth()) { Column(Modifier.padding(28.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) { Text(tr(R.string.estimated_gross), color = androidx.compose.ui.graphics.Color(0xFF83D7C3)); Text(formatMoney(estimate.displayGross, currency, locale()), color = androidx.compose.ui.graphics.Color.White, fontSize = 42.sp, fontWeight = FontWeight.Bold); Text(tr(if (estimate.complete) R.string.estimated_gross else R.string.incomplete_estimate), color = androidx.compose.ui.graphics.Color.White); Text(tr(R.string.gross_not_net), color = androidx.compose.ui.graphics.Color.White) } }
    ActionGroup { Action(R.string.add_shift, addShift); OutlinedButton(addSlip) { Text(tr(R.string.add_payslip)) } }
    Panel { Text(tr(R.string.your_work), style = MaterialTheme.typography.titleLarge); PairLine(tr(R.string.regular_hours), formatNumber(BigDecimal(estimate.regularMinutes).divide(BigDecimal(60), 2, java.math.RoundingMode.HALF_UP), locale())); PairLine(tr(R.string.overtime_hours), formatNumber(BigDecimal(estimate.overtimeMinutes).divide(BigDecimal(60), 2, java.math.RoundingMode.HALF_UP), locale())); PairLine(tr(R.string.allowances), formatMoney(estimate.displayTotal(Category.ALLOWANCE), currency, locale())); estimate.issues.forEach { Text(tr(issueLabels.getValue(it)), color = MaterialTheme.colorScheme.error) } }
    val next = state.shifts.filter { it.employerId == employer && it.status == ShiftStatus.SCHEDULED && it.end.toInstant() > Instant.now() }.minByOrNull { it.start.toInstant() }
    Panel { Text(tr(R.string.next_shift), style = MaterialTheme.typography.titleLarge); Text(next?.let { it.start.format(dateTimeFormatter(FormatStyle.MEDIUM)) } ?: tr(R.string.no_next_shift)) }
    Panel { Text(tr(R.string.payslip_spotlight), style = MaterialTheme.typography.titleLarge); Text(tr(R.string.payslip_intro)); Action(R.string.review_comparisons, payslips) }
    WorkloadAlertPanel(state)
    Panel { Text(tr(R.string.work_timer), style = MaterialTheme.typography.titleLarge)
        val timer = state.timer
        if (timer == null) Action(R.string.start_work) { model.startTimer(employer) }
        else { Text(Instant.parse(timer.start).atZone(zone).format(dateTimeFormatter(FormatStyle.SHORT))); Text(tr(if (timer.breakStart == null) R.string.timer_running else R.string.break_running)); Action(if (timer.breakStart == null) R.string.start_break else R.string.end_break) { model.toggleBreak() }; Text(tr(R.string.timer_note)); Action(R.string.end_work) {
            runCatching {
                val end = Instant.now().truncatedTo(java.time.temporal.ChronoUnit.MINUTES)
                val start = Instant.parse(timer.start).truncatedTo(java.time.temporal.ChronoUnit.MINUTES)
                require(end > start)
                val raw = org.json.JSONArray(timer.breaksJson)
                if (timer.breakStart != null) raw.put(org.json.JSONObject().put("start", timer.breakStart).put("end", Instant.now().toString()).put("paid", false))
                val breaks = (0 until raw.length()).mapNotNull { i -> val b = raw.getJSONObject(i); val bs = Instant.parse(b.getString("start")).truncatedTo(java.time.temporal.ChronoUnit.MINUTES); val be = Instant.parse(b.getString("end")).truncatedTo(java.time.temporal.ChronoUnit.MINUTES); if (be > bs) Break(bs, be) else null }
                val job = state.employers.first { it.id == timer.employerId }
                finish(Shift(UUID.randomUUID().toString(), job.id, start.atZone(zone), end.atZone(zone), job.currency, job.rate?.let(::decimal), breaks = breaks))
            }.onFailure { model.error.value = true }
        }; Action(R.string.discard_timer) { model.clearTimer() } }
    }
}

@Composable fun CalendarPage(state: AppState, employer: String, add: () -> Unit, edit: (Shift) -> Unit, duplicate: (Shift) -> Unit, delete: (Shift) -> Unit) {
    var monthString by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }; val month = YearMonth.parse(monthString)
    var selectedDay by rememberSaveable{mutableStateOf(LocalDate.now().toString())};var view by rememberSaveable{mutableStateOf("month")};var filter by rememberSaveable{mutableStateOf("all")}
    PageTitle(tr(R.string.calendar)); Action(R.string.add_shift, add)
    Panel {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { IconButton({ monthString = month.minusMonths(1).toString();selectedDay=YearMonth.parse(monthString).atDay(1).toString() }) { Icon(AppIcons.ChevronLeft, tr(R.string.previous)) }; Text(month.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale())),modifier=Modifier.weight(1f),textAlign=androidx.compose.ui.text.style.TextAlign.Center, fontWeight = FontWeight.Bold); IconButton({ monthString = month.plusMonths(1).toString();selectedDay=YearMonth.parse(monthString).atDay(1).toString() }) { Icon(AppIcons.ChevronRight, tr(R.string.next)) } }
        val leading = month.atDay(1).dayOfWeek.value - 1
        val shifts = state.shifts.filter { it.employerId == employer && YearMonth.from(it.start) == month }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val gridWidth=maxOf(maxWidth,336.dp)
            val horizontal=rememberScrollState()
            Column(if(maxWidth<336.dp)Modifier.horizontalScroll(horizontal)else Modifier) {
                Column(Modifier.width(gridWidth)) {
                    (0 until (leading+month.lengthOfMonth()+6)/7).forEach { week -> Row(Modifier.fillMaxWidth()) {
                        (0..6).forEach { day ->
                            val number=week*7+day-leading+1
                            val valid=number in 1..month.lengthOfMonth()
                            val date=if(valid)month.atDay(number)else null
                            val recorded=valid && shifts.any { it.start.dayOfMonth==number }
                            val description=date?.format(dateFormatter(FormatStyle.FULL)).orEmpty()+(if(recorded)" · "+tr(R.string.shift_recorded)else "")
                            Column(Modifier.weight(1f).heightIn(min=56.dp).then(if(valid)Modifier.keyboardFocusOutline().spaceActivate{selectedDay=date.toString();view="day"}.selectable(selected=view=="day"&&selectedDay==date.toString(),role=Role.Button,onClick={selectedDay=date.toString();view="day"}).semantics{contentDescription=description}.testTag("calendar:day:$number")else Modifier),horizontalAlignment=Alignment.CenterHorizontally) {
                                if(valid){Text(formatNumber(BigDecimal(number),locale()),Modifier.clearAndSetSemantics{});if(recorded)Icon(AppIcons.Circle,null,Modifier.size(9.dp),tint=MaterialTheme.colorScheme.primary)}
                            }
                        }
                    } }
                }
            }
        }
    }
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf("month" to R.string.period_month,"week" to R.string.period_week,"day" to R.string.schedule_day).forEach{(key,label)->FilterChip(view==key,{view=key},label={Text(tr(label))})}}
    if(view!="month")DateField(R.string.schedule_date,selectedDay){selectedDay=it;monthString=YearMonth.from(LocalDate.parse(it)).toString()}
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf("all" to R.string.all_records,"scheduled" to R.string.scheduled,"completed" to R.string.completed,"overtime" to R.string.overtime_hours,"leave" to R.string.annual_leave).forEach{(key,label)->FilterChip(filter==key,{filter=key},label={Text(tr(label))})}}
    val date=LocalDate.parse(selectedDay);val from=when(view){"day"->date;"week"->date.with(java.time.temporal.TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));else->month.atDay(1)};val through=when(view){"day"->date;"week"->from.plusDays(6);else->month.atEndOfMonth()}
    val visible = state.shifts.filter { it.employerId == employer && it.start.toLocalDate()<=through && it.end.minusNanos(1).toLocalDate()>=from && when(filter){"scheduled"->it.status==ShiftStatus.SCHEDULED;"completed"->it.status==ShiftStatus.COMPLETED;"overtime"->it.manualOvertimeMinutes>0||it.rules.isNotEmpty();"leave"->false;else->true} }.sortedBy { it.start.toInstant() }
    WorkloadAlertPanel(state,from,through)
    WorkloadPanel(state,employer,from,through)
    if(filter=="all"||filter=="leave")state.planning.leave.filter{it.employerId==employer&&LocalDate.parse(it.date)>=from&&LocalDate.parse(it.date)<=through}.forEach{Panel{Text(tr(R.string.annual_leave)+" · "+it.date);Text(tr(if(it.approved)R.string.leave_approved else R.string.leave_requested));Text("${it.minutes} "+tr(R.string.minutes))}}
    if (visible.isEmpty()) Text(tr(R.string.no_shifts))
    visible.forEach { s -> Panel { Text(s.start.format(dateTimeFormatter(FormatStyle.MEDIUM)), fontWeight = FontWeight.Bold); Text(s.end.format(dateTimeFormatter(FormatStyle.MEDIUM))); Text(tr(when (s.status) { ShiftStatus.SCHEDULED -> R.string.scheduled; ShiftStatus.COMPLETED -> R.string.completed; else -> R.string.cancelled })); ActionGroup { TextButton({ edit(s) }) { Text(tr(R.string.edit)) }; TextButton({ duplicate(s) }) { Text(tr(R.string.duplicate)) }; TextButton({ delete(s) }) { Text(tr(R.string.delete)) } } } }
}

@Composable fun EarningsPage(state: AppState, employer: EmployerEntity?) {
    PageTitle(tr(R.string.earnings), tr(R.string.gross_not_net)); if (employer == null) return
    val dates=ReportingPeriod(state,employer.id);val currency=CurrencyChoice(state,employer.id,employer.currency)
    var rounding by rememberSaveable{mutableStateOf(java.math.RoundingMode.HALF_UP)};RoundingSelector(rounding){rounding=it}
    val e=PayEngine.calculate(PayPeriod(employer.id,dates.start,dates.endInclusive,state.payZone(employer.id),currency,rounding=rounding),state.shifts.filter{it.currency==currency},state.salaries)
    Panel { Category.entries.forEach { category -> PairLine(tr(when (category) { Category.REGULAR -> R.string.basic_pay; Category.OVERTIME -> R.string.overtime_pay; Category.ALLOWANCE -> R.string.allowances; Category.BONUS -> R.string.bonuses; Category.ADJUSTMENT -> R.string.adjustments }), formatMoney(e.displayTotal(category), currency, locale())) }; HorizontalDivider(); PairLine(tr(R.string.estimated_gross), formatMoney(e.displayGross, currency, locale())); e.issues.forEach { Text(tr(issueLabels.getValue(it))) } }
    if(LocalPremiumAccess.current.allows(PremiumFeature.ANALYTICS)) Panel { Text(tr(R.string.calculation_trail), style = MaterialTheme.typography.titleLarge); Text(tr(R.string.rounding_note)); e.lines.forEach { line -> PairLine("${line.shiftId.take(8)} · ${tr(when(line.category) { Category.REGULAR -> R.string.basic_pay; Category.OVERTIME -> R.string.overtime_pay; else -> R.string.allowances })}", formatMoney(if(e.lineAmountKnown(line))e.policy.round(line.exactAmount)else null, currency, locale())) } }
}

@Composable fun FormDialog(title: Int, dismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val pane=tr(title)
    Dialog(onDismissRequest=dismiss,properties=DialogProperties(usePlatformDefaultWidth=false)) {
        AppLanguageContent {
            BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(16.dp),contentAlignment=Alignment.Center) {
                Surface(Modifier.widthIn(max=650.dp).fillMaxWidth().heightIn(max=maxHeight),shape=RoundedCornerShape(24.dp)) {
                    Column(Modifier.semantics { paneTitle=pane; isTraversalGroup=true }.dismissOnEscape(dismiss)) {
                        Row(Modifier.fillMaxWidth().padding(horizontal=20.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically) {
                            Text(tr(title),Modifier.weight(1f).semantics { heading() },style=MaterialTheme.typography.titleLarge)
                            IconButton(dismiss){Icon(AppIcons.Close,tr(R.string.close))}
                        }
                        Column(Modifier.weight(1f,fill=false).verticalScroll(rememberScrollState()).padding(horizontal=24.dp,vertical=16.dp),verticalArrangement=Arrangement.spacedBy(14.dp),content=content)
                    }
                }
            }
        }
    }
}
@Composable fun EmployerDialog(existing: EmployerEntity?, dismiss: () -> Unit, save: (EmployerEntity) -> Unit) {
    val defaultCurrency=LocalDisplayPreferences.current.currency
    var name by rememberSaveable { mutableStateOf(existing?.name ?: "") }; var rate by rememberSaveable { mutableStateOf(existing?.rate ?: "") }; var currency by rememberSaveable { mutableStateOf(existing?.currency ?: defaultCurrency) }; var archived by rememberSaveable { mutableStateOf(existing?.archived ?: false) }; var invalid by remember { mutableStateOf(false) }
    FormDialog(R.string.add_employer, dismiss) { Field(R.string.employer_name, name, { name = it }); Field(R.string.currency, currency, { currency = it.uppercase(Locale.ROOT) }, "GBP"); Field(R.string.hourly_rate, rate, { rate = it }, "15.00"); Text(tr(R.string.rate_snapshot)); Toggle(R.string.archived, archived, { archived = it }); if (invalid) InputError(); Action(R.string.save) { runCatching { require(name.isNotBlank()); MoneyPolicy(currency); val amount = rate.takeIf { it.isNotBlank() }?.let(::decimal); require(amount == null || amount >= ZERO); amount?.let(::validateAmount); save(EmployerEntity(existing?.id ?: UUID.randomUUID().toString(), name.trim(), currency, amount?.toPlainString(), archived)) }.onFailure { invalid = true } } }
}

@Composable fun ShiftDialog(state: AppState, employerId: String, existing: Shift?, dismiss: () -> Unit, save: (Shift) -> Unit) {
    var employer by rememberSaveable { mutableStateOf(existing?.employerId ?: employerId) }
    val e = state.employers.first { it.id == employer }
    var shiftCurrency by rememberSaveable{mutableStateOf(existing?.currency ?: e.currency)}
    var selectedJob by rememberSaveable { mutableStateOf(existing?.jobId) }
    var jobMenu by remember { mutableStateOf(false) }
    val default = ZonedDateTime.now().withHour(9).withMinute(0).withSecond(0).withNano(0)
    var start by rememberSaveable { mutableStateOf((existing?.start ?: default).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)) }
    var end by rememberSaveable { mutableStateOf((existing?.end ?: default.plusHours(8)).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)) }
    var zone by rememberSaveable { mutableStateOf(existing?.start?.zone?.id ?: ZoneId.systemDefault().id) }
    var rate by rememberSaveable { mutableStateOf(existing?.hourlyRate?.toPlainString() ?: e.rate ?: "") }
    var fixedPay by rememberSaveable{mutableStateOf(existing?.fixedPayment?.toPlainString() ?: "")}
    var useFixedPay by rememberSaveable{mutableStateOf(existing?.fixedPayment!=null)}
    var overtime by rememberSaveable { mutableStateOf(existing?.manualOvertimeMinutes?.toString() ?: "0") }
    var multiplier by rememberSaveable { mutableStateOf(existing?.overtimeMultiplier?.toPlainString() ?: "1.0") }
    var breakStart by rememberSaveable { mutableStateOf(existing?.breaks?.firstOrNull()?.start?.atZone(existing.start.zone)?.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME) ?: "") }
    var breakMinutes by rememberSaveable { mutableStateOf(existing?.breaks?.firstOrNull()?.let { Duration.between(it.start, it.end).toMinutes().toString() } ?: "0") }
    var paid by rememberSaveable { mutableStateOf(existing?.breaks?.firstOrNull()?.paid ?: false) }
    var extraBreaks by remember { mutableStateOf(existing?.breaks?.drop(1) ?: emptyList<Break>()) }
    var allowances by remember { mutableStateOf(existing?.allowances ?: emptyList<Allowance>()) }
    var rules by remember { mutableStateOf(existing?.rules ?: emptyList<OvertimeRule>()) }
    var ruleEditor by remember { mutableStateOf<OvertimeRule?>(null) }
    var addRule by remember { mutableStateOf(false) }
    var completed by rememberSaveable { mutableStateOf(existing?.status == ShiftStatus.COMPLETED) }
    var cancelled by rememberSaveable { mutableStateOf(existing?.status == ShiftStatus.CANCELLED) }
    var contractual by rememberSaveable { mutableStateOf(existing?.method == ClockMethod.CONTRACTUAL_CLOCK) }
    var invalid by remember { mutableStateOf(false) }
    FormDialog(R.string.shift_details, dismiss) {
        EmployerChoice(state, employer) { employer = it; selectedJob=null; shiftCurrency=state.employers.first{e->e.id==it}.currency; rate = state.employers.first { e -> e.id == it }.rate ?: "" }
        Box { OutlinedButton({jobMenu=true}) { Text(state.jobs.find{it.id==selectedJob}?.title ?: tr(R.string.jobs)) }; DropdownMenu(jobMenu,{jobMenu=false},modifier=Modifier.dismissOnEscape{jobMenu=false}) {
            state.jobs.filter{it.employerId==employer && !it.archived && it.currency==shiftCurrency}.forEach{job->DropdownMenuItem({Text(job.title+" · "+job.effectiveFrom)},{
                val date=runCatching{OffsetDateTime.parse(start).toLocalDate()}.getOrNull()
                if(date!=null && date>=LocalDate.parse(job.effectiveFrom)){selectedJob=job.id;rate=job.rate ?: ""}else invalid=true
                jobMenu=false
            })}
        } }
        DateTimeField(R.string.start_time, start, zone) { start = it }; DateTimeField(R.string.end_time, end, zone) { end = it }; Field(R.string.time_zone, zone, { zone = it }, "Europe/London")
        Text(tr(R.string.currency)+" · "+shiftCurrency)
        Toggle(R.string.use_fixed_payment,useFixedPay,{useFixedPay=it})
        if(useFixedPay){Field(R.string.fixed_shift_payment,fixedPay,{fixedPay=it});Text(tr(R.string.fixed_payment_note))}else Field(R.string.hourly_rate, rate, { rate = it })
        Toggle(R.string.completed, completed, { completed = it; if(it)cancelled=false }); Toggle(R.string.cancelled,cancelled,{cancelled=it;if(it)completed=false}); Toggle(R.string.contractual_clock, contractual, { contractual = it })
        DateTimeField(R.string.break_start, breakStart, zone) { breakStart = it }; Field(R.string.break_minutes, breakMinutes, { breakMinutes = it }); Toggle(R.string.paid_break, paid, { paid = it })
        extraBreaks.forEach { b -> Row { Text(b.start.atZone(ZoneId.of(zone)).format(dateTimeFormatter(FormatStyle.SHORT)), Modifier.weight(1f)); TextButton({ extraBreaks = extraBreaks - b }) { Text(tr(R.string.delete)) } } }
        Action(R.string.add_break) { runCatching { val beginning=OffsetDateTime.parse(breakStart).toInstant(); val length=breakMinutes.toLong(); require(length>0); extraBreaks=extraBreaks+Break(beginning,beginning.plusSeconds(length*60),paid); breakStart=""; breakMinutes="0" }.onFailure { invalid=true } }
        Field(R.string.overtime_minutes, overtime, { overtime = it }); Field(R.string.overtime_multiplier, multiplier, { multiplier = it })
        AllowanceControls(allowances,canAdd=LocalPremiumAccess.current.allows(PremiumFeature.CUSTOM_ALLOWANCES)){allowances=it}
        Text(tr(R.string.rate_precision))
        Text(tr(R.string.threshold_note)); Text(tr(R.string.band_priority_note))
        rules.forEach { rule -> Row(verticalAlignment=Alignment.CenterVertically) {
            TextButton({ruleEditor=rule;addRule=true},Modifier.weight(1f)){Text("${tr(thresholdLabel(rule.threshold))} · ${rule.afterMinutes} min · ×${rule.multiplier.toPlainString()} · ${rule.priority}")}
            TextButton({rules=rules.filterNot{it.id==rule.id}}){Text(tr(R.string.delete))}
        } }
        if(LocalPremiumAccess.current.allows(PremiumFeature.OVERTIME_RULES))Action(R.string.add_overtime_band){ruleEditor=null;addRule=true}else PremiumFeatureNotice(PremiumFeature.OVERTIME_RULES)
        if (invalid) InputError()
        Action(R.string.save) {
            runCatching {
                val zoneId = ZoneId.of(zone)
                fun parse(value: String): ZonedDateTime { val t = OffsetDateTime.parse(value); return ZonedDateTime.ofStrict(t.toLocalDateTime(), t.offset, zoneId) }
                val s = parse(start); val f = parse(end)
                val b = breakMinutes.toLong(); require(b >= 0)
                val breaks = (if (b == 0L) emptyList() else listOf(Break(parse(breakStart).toInstant(), parse(breakStart).toInstant().plusSeconds(b * 60), paid))) + extraBreaks
                require(!useFixedPay || (overtime.toLong()==0L && rules.isEmpty()))
                val value = Shift(existing?.id ?: UUID.randomUUID().toString(), employer, s, f, shiftCurrency, if(useFixedPay)null else rate.takeIf { it.isNotBlank() }?.let(::decimal), if(cancelled)ShiftStatus.CANCELLED else if (completed) ShiftStatus.COMPLETED else ShiftStatus.SCHEDULED,
                    breaks, overtime.toLong(), decimal(multiplier), rules, allowances, if (contractual) ClockMethod.CONTRACTUAL_CLOCK else ClockMethod.ELAPSED, selectedJob,if(useFixedPay)decimal(fixedPay)else null)
                EarningsEngine.calculate(PayPeriod(employer, s.toLocalDate(), f.toLocalDate(), zoneId, shiftCurrency), listOf(value))
                save(value)
            }.onFailure { invalid = true }
        }
    }
    if(addRule) OvertimeBandDialog(ruleEditor,{addRule=false}){value->rules=rules.filterNot{it.id==value.id}+value;addRule=false}
}

@Composable fun PayslipDialog(state: AppState, employerId: String, previous: PayslipRevision?, model: AppModel, dismiss: () -> Unit, saved: (PayslipRevision) -> Unit) {
    val original = remember(previous) { previous?.let { Codec.readPayslip(it.slipJson) } }
    val scope = rememberCoroutineScope()
    var employer by rememberSaveable { mutableStateOf(original?.employerId ?: employerId) }
    val e = state.employers.first { it.id == employer }
    val today = LocalDate.now(state.payZone(employer))
    var start by rememberSaveable { mutableStateOf(original?.periodStart?.toString() ?: today.withDayOfMonth(1).toString()) }
    var end by rememberSaveable { mutableStateOf(original?.periodEnd?.toString() ?: today.withDayOfMonth(today.lengthOfMonth()).toString()) }
    var payment by rememberSaveable { mutableStateOf(original?.paymentDate?.toString() ?: "") }
    var zone by rememberSaveable { mutableStateOf(previous?.let { Codec.readEstimate(it.estimateJson).period.zone.id } ?: state.payZone(employer).id) }
    var allocation by rememberSaveable { mutableStateOf(previous?.let { Codec.readEstimate(it.estimateJson).period.allocation.name } ?: Allocation.SPLIT.name) }
    var confirmed by rememberSaveable { mutableStateOf(original?.confirmed ?: false) }
    var breakdown by rememberSaveable { mutableStateOf(original?.breakdownComplete ?: false) }
    var context by rememberSaveable { mutableStateOf(false) }
    var notes by rememberSaveable { mutableStateOf(original?.notes ?: "") }
    var currency by rememberSaveable { mutableStateOf(original?.currency ?: e.currency) }
    var rounding by rememberSaveable{mutableStateOf(previous?.let{Codec.readEstimate(it.estimateJson).period.rounding} ?: java.math.RoundingMode.HALF_UP)}
    var values by rememberSaveable { mutableStateOf(listOf(original?.regularHours, original?.overtimeHours, original?.basicPay, original?.overtimePay, original?.allowances, original?.bonuses, original?.adjustments, original?.gross, original?.deductions, original?.net).map { it?.toPlainString() ?: "" }) }
    var attachment by remember { mutableStateOf<android.net.Uri?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { attachment = it }
    var invalid by remember { mutableStateOf(false) }; var saving by remember { mutableStateOf(false) }
    val estimate = remember(state.shifts,state.salaries, employer, start, end, zone, allocation, context, currency,rounding) { runCatching { PayEngine.calculate(PayPeriod(employer, LocalDate.parse(start), LocalDate.parse(end), ZoneId.of(zone), currency, Allocation.valueOf(allocation),rounding), state.shifts.filter{it.currency==currency},state.salaries, context) }.getOrNull() }
    FormDialog(if (previous == null) R.string.add_payslip else R.string.new_revision, dismiss) {
        EmployerChoice(state, employer) { employer = it }
        RoundingSelector(rounding){rounding=it}
        Field(R.string.currency,currency,{currency=it.uppercase(Locale.ROOT)}); Text(tr(R.string.manual_entry_note)); Field(R.string.period_start, start, { start = it }, "2026-11-01"); Field(R.string.period_end, end, { end = it }, "2026-11-30"); Field(R.string.payment_date, payment, { payment = it }); Field(R.string.time_zone, zone, { zone = it })
        Text(tr(R.string.boundary_allocation)); Allocation.entries.forEach { option ->
            val label=tr(when(option){Allocation.SPLIT->R.string.split_at_boundary;Allocation.START_DATE->R.string.allocate_start;Allocation.END_DATE->R.string.allocate_end})
            Row(Modifier.fillMaxWidth().heightIn(min=48.dp).keyboardFocusOutline().spaceActivate{allocation=option.name}.selectable(selected=allocation==option.name,role=Role.RadioButton,onClick={allocation=option.name}).clearAndSetSemantics{contentDescription=label;role=Role.RadioButton;selected=allocation==option.name},verticalAlignment=Alignment.CenterVertically) {
                RadioButton(allocation==option.name,null,Modifier.clearAndSetSemantics{});Text(label,Modifier.clearAndSetSemantics{})
            }
        }
        Toggle(R.string.weekly_context_confirmed, context, { context = it })
        estimate?.let { if(it.salary!=null)Text(tr(R.string.salary_scope_note));Panel { PairLine(tr(R.string.estimated_gross), formatMoney(it.displayGross, currency, locale()),"payslip:preview-gross"); it.issues.forEach { issue -> Text(tr(issueLabels.getValue(issue))) } } }
        Text(tr(R.string.blank_is_unknown), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        val labels = listOf(R.string.regular_hours, R.string.overtime_hours, R.string.basic_pay, R.string.overtime_pay, R.string.allowances, R.string.bonuses, R.string.adjustments, R.string.gross, R.string.deductions, R.string.net)
        labels.forEachIndexed { index, label -> Field(label, values[index], { v -> values = values.toMutableList().apply { this[index] = v } }) }
        Field(R.string.notes, notes, { notes = it }); Toggle(R.string.confirm_payslip, confirmed, { confirmed = it }); Toggle(R.string.complete_breakdown, breakdown, { breakdown = it })
        OutlinedButton({ model.withPremium(PremiumFeature.PAYSLIP_DOCUMENTS){picker.launch(arrayOf("application/pdf", "image/jpeg", "image/png"))} }) { Text(tr(if (attachment != null || previous?.attachmentId != null) R.string.attachment_selected else R.string.attach_document)) }
        Text(tr(R.string.attachment_notice)); if (invalid) InputError()
        Button(enabled = !saving && estimate != null, onClick = {
            val valid = runCatching {
                val amounts = values.map { it.takeIf(String::isNotBlank)?.let(::decimal) }
                Payslip(original?.id ?: UUID.randomUUID().toString(), employer, LocalDate.parse(start), LocalDate.parse(end), currency, payment.takeIf(String::isNotBlank)?.let(LocalDate::parse),
                    amounts[0], amounts[1], amounts[2], amounts[3], amounts[4], amounts[5], amounts[6], amounts[7], amounts[8], amounts[9], confirmed, breakdown, notes)
            }.getOrNull()
            if (valid == null) invalid = true else { saving = true; scope.launch { runCatching { model.saveComparison(valid, estimate!!, state.shifts.filter { it.employerId == employer }, attachment, previous?.attachmentId) }.onSuccess(saved).onFailure { invalid = true }; saving = false } }
        }) { Text(tr(if (saving) R.string.saving else R.string.save_comparison)) }
    }
}

@Composable fun ComparisonDetail(revision: PayslipRevision, state: AppState, model: AppModel, back: () -> Unit, edit: () -> Unit) {
    val slip = remember(revision) { Codec.readPayslip(revision.slipJson) }; val expected = remember(revision) { Codec.readEstimate(revision.estimateJson) }; val result = remember(revision) { Codec.readComparison(revision.comparisonJson) }
    val context = LocalContext.current; val locale = locale(); val scope = rememberCoroutineScope()
    val report = buildString {
        appendLine(context.getString(R.string.comparison_report)); appendLine("${slip.periodStart} — ${slip.periodEnd} · ${slip.currency}"); appendLine(context.getString(R.string.revision_number).format(locale, revision.revision)); appendLine(context.getString(R.string.gross_not_net)); appendLine()
        result.rows.forEach { row -> appendLine("${context.getString(rowLabels.getValue(row.key))}: ${row.expected?.toPlainString() ?: "—"} | ${row.actual?.toPlainString() ?: "—"} | ${row.difference?.toPlainString() ?: "—"}") }
        appendLine(context.getString(R.string.review_guidance)); result.findings.forEach { appendLine(context.getString(findingLabels.getValue(it))) }; expected.issues.forEach { appendLine(context.getString(issueLabels.getValue(it))) }
        expected.salary?.let{s->appendLine(context.getString(R.string.salary_base)+": "+s.basePay.toPlainString()+" "+s.currency);appendLine(context.getString(R.string.salary_scope_note));s.annualAmount?.let{appendLine(context.getString(R.string.annual_salary)+": "+it.toPlainString());appendLine(context.getString(R.string.salary_payment_count)+": "+s.paymentsPerYear)};appendLine(s.notes)}
        appendLine("Engine ${result.engineVersion}"); expected.assumptions.forEach(::appendLine)
    }
    var exportKind by remember { mutableStateOf("pdf") }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri -> if (uri != null) model.run { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { context.contentResolver.openOutputStream(uri)!!.use { writePdf(it, report) } } } }
    val csv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri -> if (uri != null) model.run { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { val headers = listOf(R.string.item, R.string.expected, R.string.payslip, R.string.difference).map(context::getString); context.contentResolver.openOutputStream(uri)!!.bufferedWriter().use { it.write(comparisonCsv(result, headers) { key -> context.getString(rowLabels.getValue(key)) }) } } } }
    var exportConfirm by remember { mutableStateOf(false) }; var image by remember { mutableStateOf<Bitmap?>(null) }
    TextButton(back) { Icon(AppIcons.ArrowBack, null); Text(tr(R.string.back)) }
    PageTitle(tr(R.string.comparison_report), "${slip.periodStart} — ${slip.periodEnd}")
    Panel {
        Text(tr(statusLabels.getValue(result.status)), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        PairLine(tr(R.string.estimated_gross), formatMoney(expected.displayGross, slip.currency, locale),"comparison:expected-gross"); PairLine(tr(R.string.payslip_gross), formatMoney(slip.gross, slip.currency, locale)); HorizontalDivider()
        Text(formatMoney(result.grossDifference, slip.currency, locale), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
        Text(tr(R.string.difference_direction)); Text(tr(R.string.review_guidance)); Text(tr(R.string.revision_number).format(locale, revision.revision)); Text(tr(R.string.snapshot_notice))
    }
    Panel { Text(tr(R.string.side_by_side), modifier=Modifier.testTag("comparison:table").semantics { heading() }, style = MaterialTheme.typography.titleLarge)
    ComparisonValues(result.rows,slip.currency,rowLabels)
    result.unexplainedDifference?.let { PairLine(tr(R.string.unexplained), formatMoney(it, slip.currency, locale)) } }
    Panel { Text(tr(R.string.review_checklist), style = MaterialTheme.typography.titleLarge); result.findings.forEach { Text("• ${tr(findingLabels.getValue(it))}") }; expected.issues.forEach { Text("• ${tr(issueLabels.getValue(it))}") }; Text(tr(R.string.possible_causes)); Text(tr(R.string.no_tax_estimate)) }
    if(LocalPremiumAccess.current.allows(PremiumFeature.DETAILED_COMPARISON)||org.json.JSONObject(revision.comparisonJson).optBoolean("premiumDetails",true))CalculationTrail(revision,expected) else PremiumFeatureNotice(PremiumFeature.DETAILED_COMPARISON)
    ActionGroup { Action(R.string.new_revision, edit); OutlinedButton({ if(org.json.JSONObject(revision.comparisonJson).optBoolean("premiumDetails",true)){exportKind = "pdf"; exportConfirm = true}else model.withPremium(PremiumFeature.PDF_TIMESHEETS){exportKind = "pdf"; exportConfirm = true} }) { Text(tr(R.string.export_pdf)) } }
    OutlinedButton({ if(org.json.JSONObject(revision.comparisonJson).optBoolean("premiumDetails",true)){exportKind = "csv"; exportConfirm = true}else model.withPremium(PremiumFeature.CSV_EXPORT){exportKind = "csv"; exportConfirm = true} }) { Text(tr(R.string.export_csv)) }
    if(LocalPremiumAccess.current.allows(PremiumFeature.ASSISTANT))EnquiryAction(slip,expected)else PremiumFeatureNotice(PremiumFeature.ASSISTANT)
    if (revision.attachmentId != null) OutlinedButton({ scope.launch { runCatching {
        val (info, bytes) = model.attachment(revision.attachmentId)
        image = if (info.mimeType == "application/pdf") {
            val temp = java.io.File(context.cacheDir, "document-preview.pdf")
            try { temp.writeBytes(bytes); ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { fd -> PdfRenderer(fd).use { renderer -> renderer.openPage(0).use { page -> val scale = minOf(2f, 1400f / page.width, 1800f / page.height); Bitmap.createBitmap((page.width * scale).toInt().coerceAtLeast(1), (page.height * scale).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888).also { bitmap -> bitmap.eraseColor(android.graphics.Color.WHITE); page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY) } } } } } finally { temp.delete() }
        } else {
            val options = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
            require(options.outWidth in 1..20000 && options.outHeight in 1..20000 && options.outWidth.toLong() * options.outHeight <= 100000000)
            options.inJustDecodeBounds = false; options.inSampleSize = 1
            while (options.outWidth / options.inSampleSize > 1600 || options.outHeight / options.inSampleSize > 2000) options.inSampleSize *= 2
            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        }
    }.onFailure { model.error.value = true } } }) { Text(tr(R.string.view_attachment)) }
    if (image != null) Dialog(onDismissRequest = { image = null }) { Surface { Column { Text(tr(R.string.first_page_only)); Image(image!!.asImageBitmap(), tr(R.string.attachment_preview), Modifier.fillMaxWidth().heightIn(max = 650.dp)); TextButton({ image = null }) { Text(tr(R.string.close)) } } } }
    if (exportConfirm) AlertDialog(onDismissRequest = { exportConfirm = false }, title = { Text(tr(R.string.export_notice_title)) }, text = { Text(tr(R.string.export_notice)) }, confirmButton = { TextButton({ exportConfirm = false; if (exportKind == "pdf") export.launch("Shiftrovia-${slip.periodStart}.pdf") else csv.launch("Shiftrovia-${slip.periodStart}.csv") }) { Text(tr(R.string.export)) } }, dismissButton = { TextButton({ exportConfirm = false }) { Text(tr(R.string.cancel)) } })
}

@Composable fun LanguagePicker(tag: String, change: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val languages = linkedMapOf("" to tr(R.string.device_language), "en-GB" to "English (UK)", "en-US" to "English (US)", "en-AU" to "English (Australia)", "fr" to "Français", "fr-CA" to "Français (Canada)", "es" to "Español", "es-419" to "Español (Latinoamérica)", "de" to "Deutsch", "it" to "Italiano", "pt-BR" to "Português (Brasil)", "pt-PT" to "Português (Portugal)", "nl" to "Nederlands", "pl" to "Polski", "sv" to "Svenska", "ar" to "العربية", "hi" to "हिन्दी", "ja" to "日本語", "ko" to "한국어", "zh-CN" to "简体中文", "zh-TW" to "繁體中文", "tr" to "Türkçe", "id" to "Bahasa Indonesia")
    Box { OutlinedButton({ expanded = true }) { Icon(AppIcons.Language, null); Text(languages[tag] ?: tr(R.string.device_language)) }; DropdownMenu(expanded, { expanded = false },modifier=Modifier.dismissOnEscape{expanded=false}) { languages.forEach { (key, value) -> DropdownMenuItem({ Text(value) }, { change(key); expanded = false }) } } }
}
@Composable fun SettingsPage(state: AppState, model: AppModel, tag: String, edit: (EmployerEntity) -> Unit, add: () -> Unit,setup:()->Unit,help:()->Unit) {
    var erase by remember { mutableStateOf(false) }
    PageTitle(tr(R.string.more))
    Panel {Action(R.string.setup_title,setup);Action(R.string.help_title,help)}
    DisplayControls(tag,model::locale)
    ReminderControls(state)
    WorkloadAlertControls()
    AppLockControls()
    BackupControls(model)
    Panel { Text(tr(R.string.employers), style = MaterialTheme.typography.titleLarge); Action(R.string.add_employer, add); state.employers.forEach { e -> TextButton({ edit(e) }) { Text(e.name + if (e.archived) " · ${tr(R.string.archived)}" else "") } } }
    Panel { Text(tr(R.string.privacy), style = MaterialTheme.typography.titleLarge); Text(tr(R.string.local_first)); Text(tr(R.string.privacy_detail)); Text(tr(R.string.voice_privacy)); TextButton({ erase = true }) { Text(tr(R.string.delete_all), color = MaterialTheme.colorScheme.error) } }
    PremiumPanel(model)
    if (erase) AlertDialog(onDismissRequest = { erase = false }, title = { Text(tr(R.string.delete_all)) }, text = { Text(tr(R.string.delete_all_note)) }, confirmButton = { TextButton({ model.erase(); erase = false }) { Text(tr(R.string.delete)) } }, dismissButton = { TextButton({ erase = false }) { Text(tr(R.string.cancel)) } })
}

@Composable fun VoiceButton(navigate: (Int) -> Unit) {
    val context = LocalContext.current; val activity = LocalHostActivity.current
    var notice by remember { mutableStateOf(false) }; var unsupported by remember { mutableStateOf(false) }; var spoken by rememberSaveable { mutableStateOf(false) }; val locale = context.resources.configuration.locales[0]
    val feedback = remember(activity) { activity?.let(::SpokenFeedback) }; DisposableEffect(feedback) { onDispose { feedback?.close() } }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val text = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.lowercase(locale)
        val aliases = context.resources.getStringArray(R.array.voice_commands)
        val index = text?.let { input -> aliases.indexOfFirst { row -> row.split('|').any { input.trim() == it.trim() } } } ?: -1
        if (result.resultCode == Activity.RESULT_OK && index >= 0) { navigate(index); if (spoken && feedback?.say(context.getString(R.string.voice_done), locale) != true) unsupported = true } else unsupported = true
    }
    IconButton({ notice = true }) { Icon(AppIcons.MicNone, tr(R.string.voice)) }
    if (notice) AlertDialog(onDismissRequest = { notice = false }, title = { Text(tr(R.string.voice)) }, text = { Column { Text(tr(R.string.voice_privacy)); Text(tr(R.string.voice_commands)); Toggle(R.string.spoken_feedback, spoken, { spoken = it }) } }, confirmButton = { TextButton({ notice = false; if (activity != null && canRecognize(activity)) runCatching { launcher.launch(voiceIntent(locale)) }.onFailure { unsupported = true } else unsupported = true }) { Text(tr(R.string.start_listening)) } }, dismissButton = { TextButton({ notice = false }) { Text(tr(R.string.cancel)) } })
    if (unsupported) AlertDialog(onDismissRequest = { unsupported = false }, title = { Text(tr(R.string.voice_unavailable)) }, text = { Text(tr(R.string.voice_fallback)) }, confirmButton = { TextButton({ unsupported = false }) { Text(tr(R.string.close)) } })
}

