import SwiftUI
import Charts
import AppIntents

@main struct ShiftroviaApp: App {
    #if DEBUG && targetEnvironment(simulator)
    init() {
        if ProcessInfo.processInfo.arguments.contains("-reduceMotionForUITests") {
            UIView.setAnimationsEnabled(false)
        }
    }
    #endif
    @State private var store = Store()
    @State private var access = Purchases()
    @Environment(\.scenePhase) var phase
    @AppStorage("language") var code = ""
    @Environment(\.colorScheme) var scheme
    var body: some Scene {
        WindowGroup {
            Group {
                if !store.ready { Text(t("storage_error")) }
                else if !store.unlocked { Button(t("unlock")) { Task { await store.authenticate() } }.disabled(store.gate.pending != nil) }
                else if store.job == nil { NavigationStack { Employer() } }
                else {
                    #if DEBUG && targetEnvironment(simulator)
                    if store.capture == "batch" { CaptureBatch() }
                    else if let screen = store.capture { CaptureRoute(screen:screen) }
                    else { Shell() }
                    #else
                    Shell()
                    #endif
                }
            }
            .id(code)
            .environment(store).environment(access)
            .environment(\.locale,code.isEmpty ? .current : Locale(identifier:code))
            .environment(\.layoutDirection,code == "ar" || (code.isEmpty && Locale.current.language.characterDirection == .rightToLeft) ? .rightToLeft : .leftToRight)
            .tint(scheme == .dark ? Color.mint : Color(red:0.07,green:0.42,blue:0.36))
            .overlay { if phase != .active { Color(uiColor:.systemBackground).ignoresSafeArea() } }
            .onChange(of:phase) {
                if phase == .background { store.background() }
                if phase == .active { store.tab = Route.pending ?? store.tab; Route.pending = nil }
            }
            #if SHIFTROVIA_DEVICE_CHECKS && !targetEnvironment(simulator)
            .task(id: phase) { if phase == .active { await DeviceChecks.run() } }
            #endif
            .task { await access.listen() }
            .alert(t("error"),isPresented:Binding(get:{store.message != nil},set:{_ in store.message = nil})) {} message: { Text(store.message ?? "") }
        }
    }
}
struct Shell: View {
    @Environment(Store.self) var store
    var body: some View {
        @Bindable var data = store
        TabView(selection:$data.tab) {
            NavigationStack { Home() }.tabItem { Label(t("nav_dashboard"),systemImage:"house") }.tag(0)
            NavigationStack { Schedule() }.tabItem { Label(t("calendar"),systemImage:"calendar") }.tag(1)
            NavigationStack { Earnings() }.tabItem { Label(t("earnings"),systemImage:"chart.bar") }.tag(2)
            NavigationStack { Slips() }.tabItem { Label(t("payslips"),systemImage:"doc.text.magnifyingglass") }.tag(3)
            NavigationStack { More() }.tabItem { Label(t("more"),systemImage:"ellipsis") }.tag(4)
        }.onReceive(NotificationCenter.default.publisher(for:.openSlip)) { _ in store.tab = 3 }
    }
}
struct Language: View {
    @AppStorage("language") var code = ""
    var body: some View {
        Picker(t("language"),selection:$code) {
            Text(t("device_language")).tag("")
            ForEach(languages,id:\.self) { lang in
                Text(Locale(identifier:lang).localizedString(forIdentifier:lang) ?? lang).tag(lang)
            }
        }
    }
}
struct Employer: View {
    @Environment(Store.self) var store
    @Environment(\.dismiss) var dismiss
    @Environment(\.dynamicTypeSize) private var typeSize
    @State private var name = ""
    @State private var currency = Locale.current.currency?.identifier ?? "GBP"
    @State private var rate = ""
    @State private var invalid = false
    var body: some View {
        Form {
            if store.job == nil {
                Section {
                    if !typeSize.isAccessibilitySize {
                        Image("workers").resizable().scaledToFit().frame(maxHeight:210).accessibilityHidden(true)
                    }
                    Text(t("welcome")).font(.title2.bold())
                        .fixedSize(horizontal:false,vertical:true)
                        .accessibilityAddTraits(.isHeader).accessibilityIdentifier("setupWelcome")
                    Text(t("tagline")).fixedSize(horizontal:false,vertical:true)
                    Text(t("local_first")).fixedSize(horizontal:false,vertical:true)
                    Language()
                }
            }
            Section(t("add_employer")) {
                TextField(t("employer_name"),text:$name)
                    .accessibilityLabel(Text(t("employer_name"))).accessibilityIdentifier("employerName")
                Picker(t("currency"),selection:$currency) {
                    ForEach(Locale.commonISOCurrencyCodes.sorted(),id:\.self) { Text($0).tag($0) }
                }
                Input("hourly_rate",$rate)
                if invalid { Text(t("invalid_input")).foregroundStyle(.red) }
                Button(t("save")) {
                    do {
                        let n = try Decimal.input(rate,locale:.payroll)
                        guard (n ?? 0) >= 0, (n ?? 0) <= 999999999 else { throw Fault.invalid }
                        let job = Job(name:name,currency:currency,rate:n)
                        if store.save({ $0.jobs.append(job) }) { store.selected = job.id; dismiss() }
                    } catch { invalid = true }
                }.disabled(name.trimmingCharacters(in:.whitespaces).isEmpty).accessibilityIdentifier("saveEmployer")
            }
        }.navigationTitle("Shiftrovia")
    }
}
struct Scope: View {
    @Environment(Store.self) var store
    var dates = true
    var body: some View {
        @Bindable var model = store
        Section {
            Picker(t("employer"),selection:Binding(get:{ store.job?.id },set:{ store.selected = $0 })) {
                ForEach(store.book.jobs) { j in Text(j.name + " · " + j.currency).tag(Optional(j.id)) }
            }
            if dates {
                DatePicker(t("period_start"),selection:$model.from,in: ...Calendar.current.date(byAdding:.day,value:-1,to:store.until)!,displayedComponents:.date)
                DatePicker(t("period_end"),selection:Binding(get:{Calendar.current.date(byAdding:.day,value:-1,to:store.until)!},set:{store.until = Calendar.current.date(byAdding:.day,value:1,to:Calendar.current.startOfDay(for:$0))!}),in:store.from...,displayedComponents:.date)
                Text(t(store.allocation.rawValue)).font(.caption).foregroundStyle(.secondary)
                DisclosureGroup(t("pay_settings")) {
                    Picker(t("boundary_allocation"),selection:$model.allocation) {
                        ForEach(Allocation.allCases,id:\.self) { rule in Text(t(rule.rawValue)).tag(rule) }
                    }
                    Picker(t("payroll_rounding"),selection:$model.rounding) {
                        ForEach(Rounding.allCases,id:\.self) { rule in Text(t(rule.rawValue)).tag(rule) }
                    }
                    ForEach([7,14,28],id:\.self) { days in
                        Button(t(days == 7 ? "frequency_weekly" : days == 14 ? "frequency_fortnightly" : "frequency_four_weekly")) {
                            store.until = Calendar.current.date(byAdding:.day,value:days,to:store.from) ?? store.until
                        }
                    }
                    Button(t("period_month")) {
                        if let range = Calendar.current.dateInterval(of:.month,for:.now) { store.from = range.start; store.until = range.end }
                    }
                }
                if store.shifts.contains(where:{ $0.basis == .weekly && $0.threshold != nil && $0.end >= store.from && $0.start < store.until }) {
                    Toggle(t("weekly_context_confirmed"),isOn:$model.weeklyConfirmed)
                }
            }
        }
    }
}
struct Home: View {
    @Environment(Store.self) var store
    @State private var draft: Shift?
    var body: some View {
        List {
            if let e = store.estimate {
                VStack(alignment:.leading,spacing:12) {
                    Label(e.job.name,systemImage:"building.2").font(.headline)
                    Text(e.period.range).foregroundStyle(.white.opacity(0.85))
                    Text(t("estimated_gross")).font(.subheadline)
                    Text(e.job.money(e.totals[.gross])).font(.system(.largeTitle,design:.rounded,weight:.bold)).monospacedDigit()
                    Divider().overlay(.white.opacity(0.4))
                    LabeledContent(t("regular_hours"),value:Field.regular_hours.display(e.totals[.regular_hours],e.job))
                    LabeledContent(t("overtime_hours"),value:Field.overtime_hours.display(e.totals[.overtime_hours],e.job))
                }.foregroundStyle(.white).padding(.vertical,10).listRowBackground(Color(red:0.09,green:0.17,blue:0.26))
                ForEach(e.warnings,id:\.self) { Text(t($0)).font(.footnote) }
                Button { store.tab = 3 } label: { Label(t("add_payslip"),systemImage:"doc.text.magnifyingglass") }.accessibilityIdentifier("homeCompare")
                Section(t("next_shift")) {
                    if let s = store.next { NavigationLink { Upcoming() } label: { ShiftRow(shift:s) } } else { Text(t("no_next_shift")) }
                    Button { draft = Shift(job:e.job.id,start:.now,end:Date.now.addingTimeInterval(28800),rate:e.job.rate) } label: {
                        Label(t("add_shift"),systemImage:"plus.circle.fill")
                    }.accessibilityIdentifier("addShift")
                }
                TimerPanel()
                if let last = store.book.history.last(where:{ $0.estimate.job.id == e.job.id }) {
                    NavigationLink(t(last.status)) { Evidence(item:last) }
                }
                Scope(dates:false)
            } else { Text(t("invalid_input")); Scope() }
        }.navigationTitle("Shiftrovia").sheet(item:$draft) { ShiftEditor(original:$0) }
    }
}
struct Earnings: View {
    @Environment(Store.self) var store
    var body: some View {
        List {
            Scope()
            if let e = store.estimate {
                NavigationLink(t("salary_workflow")) { SalaryForm(estimate:e) }
                Section(t("estimated_gross")) {
                    Text(e.job.money(e.totals[.gross])).font(.largeTitle.bold())
                    if !e.trail.isEmpty {
                        Chart(e.trail,id:\.shift.id) { line in
                            BarMark(x:.value(t("calendar"),line.shift.start,unit:.day),y:.value(t("minutes"),line.shift.payable))
                                .foregroundStyle(.teal)
                                .accessibilityLabel(Text(line.shift.start.formatted(date:.complete,time:.shortened)))
                                .accessibilityValue(Text(line.shift.payable.formatted() + " " + t("minutes")))
                        }.frame(height:160).accessibilityLabel(t("minutes"))
                    }
                    ForEach([Field.regular_hours,.overtime_hours] + Field.parts,id:\.self) { key in
                        LabeledContent(t(key.rawValue),value:key.display(e.totals[key],e.job))
                    }
                    Trail(estimate:e)
                }
                WorkSummary(estimate:e,shifts:store.shifts)
            }
        }.navigationTitle(t("earnings"))
    }
}
