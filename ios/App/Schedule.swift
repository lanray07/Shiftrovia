import SwiftUI

struct ShiftRow: View {
    let shift: Shift
    var body: some View {
        VStack(alignment:.leading,spacing:4) {
            Text(shift.start.formatted() + " – " + shift.end.formatted()).bold()
            Label(t(shift.completed ? "completed" : "scheduled") + " · \(shift.payable) min",systemImage:shift.completed ? "checkmark.circle" : "clock").font(.caption)
            if !shift.notes.isEmpty { Text(shift.notes).font(.footnote) }
        }
    }
}
struct Upcoming: View {
    @AppStorage("leadMinutes") var lead = 15
    @Environment(Store.self) var store
    var body: some View {
        List {
            Stepper(t("reminder_lead") + " · " + String(lead),value:$lead,in:0...10080,step:5)
            ForEach(store.shifts.filter { !$0.completed && $0.start > Date() }) { shift in
                Section {
                    ShiftRow(shift:shift)
                    Button { Task { await store.calendar(shift) } } label: {
                        Label(t("export_calendar"),systemImage:"calendar.badge.plus")
                    }
                    Button { Task { await store.remind(shift,lead:lead) } } label: {
                        Label(t("reminders") + " · −\(lead) min",systemImage:"bell")
                    }.disabled(shift.start.timeIntervalSinceNow <= Double(lead*60))
                }
            }
        }.navigationTitle(t("next_shift"))
    }
}
struct Schedule: View {
    @Environment(Store.self) var store
    @State private var day: Date
    init(day: Date = Date()) { _day = State(initialValue:day) }
    @State private var all = true
    @State private var draft: Shift?
    @State private var remove: Shift?
    @State private var query = ""
    @State private var removeEvent: Shift?
    @AppStorage("leadMinutes") var lead = 15
    var body: some View {
        List {
            Scope(dates:false)
            DatePicker(t("calendar"),selection:$day,displayedComponents:.date).datePickerStyle(.graphical).onChange(of:day) { all = false }
            TemplateList(day:day,draft:$draft)
            Toggle(t("all_records"),isOn:$all)
            let list = store.shifts.filter { (all || Calendar.current.isDate($0.start,inSameDayAs:day)) && (query.isEmpty || $0.notes.localizedCaseInsensitiveContains(query)) }
            if list.isEmpty { Text(t("no_data")) }
            ForEach(list) { s in
                Button { draft = s } label: { ShiftRow(shift:s) }
                    .swipeActions {
                        Button(t("delete"),role:.destructive) { remove = s }
                        Button(t("duplicate")) {
                            var copy = s
                            copy.id = UUID()
                            copy.completed = false
                            copy.start = Calendar.current.date(byAdding:.day,value:1,to:s.start)!
                            copy.end = Calendar.current.date(byAdding:.day,value:1,to:s.end)!
                            draft = copy
                        }
                    }
                    .contextMenu {
                        Button(t("export_calendar")) { Task { await store.calendar(s) } }
                        if store.book.events[s.id.uuidString] != nil {
                            Button(t("remove_event"),role:.destructive) { removeEvent = s }
                        }
                        if !s.completed {
                            Button(t("reminders")) { Task { await store.remind(s,lead:lead) } }
                            Button(t("remove_reminder")) { store.clearReminder(s.id) }
                        }
                    }
            }
        }.searchable(text:$query).navigationTitle(t("calendar"))
        .toolbar { Button(t("add_shift")) {
            if let j = store.job { draft = Shift(job:j.id,start:day,end:day.addingTimeInterval(28800),rate:j.rate) }
        } }
        .sheet(item:$draft) { ShiftEditor(original:$0) }
        .confirmationDialog(t("remove_event"),isPresented:Binding(get:{removeEvent != nil},set:{if !$0 { removeEvent = nil }}),presenting:removeEvent) { s in
            Button(t("remove_event"),role:.destructive) { Task { await store.removeExport(s) } }
        }
        .confirmationDialog(t("delete_shift"),isPresented:Binding(get:{remove != nil},set:{if !$0 { remove = nil }}),presenting:remove) { s in
            Button(t("delete"),role:.destructive) { store.removeShift(s) }
        }
    }
}
struct TimerPanel: View {
    @Environment(Store.self) var store
    @State private var finished: Shift?
    @State private var discard = false
    var body: some View {
        Section(t("work_timer")) {
            if let clock = store.book.timer {
                Text(store.book.jobs.first { $0.id == clock.job }?.name ?? "")
                TimelineView(.periodic(from: .now, by: 1)) { context in
                    if let worked = try? clock.workedSeconds(at: context.date) {
                        LabeledContent(t("work_timer")) {
                            Text(Duration.seconds(Int(worked)).formatted(.time(pattern: .hourMinuteSecond)))
                                .font(.title.monospacedDigit())
                        }
                        if let pause = clock.paused {
                            LabeledContent(t("break_running")) { Text(pause,style:.timer).monospacedDigit() }
                        }
                    } else {
                        Text(t("invalid_input"))
                    }
                }
                Button(t(clock.paused == nil ? "start_break" : "end_break")) {
                    var updated = clock
                    do { try updated.toggle(.now); store.save { $0.timer = updated } }
                    catch { store.message = t("invalid_input") }
                }
                Button(t("discard_timer"),role:.destructive) { discard = true }
                    .confirmationDialog(t("discard_timer"),isPresented:$discard) {
                        Button(t("discard_timer"),role:.destructive) { store.save { $0.timer = nil } }
                    }
                Button(t("end_work")) {
                    do { finished = try clock.finish(.now,rate:store.book.jobs.first { $0.id == clock.job }?.rate) }
                    catch { store.message = t("invalid_input") }
                }
            } else if let j = store.job {
                Button(t("start_work")) { store.save { $0.timer = ClockRecord(job:j.id,start:.now) } }
            }
        }.sheet(item:$finished) { ShiftEditor(original:$0,timer:true) }
    }
}
struct ShiftEditor: View {
    @Environment(Store.self) var store
    @Environment(\.dismiss) var dismiss
    @State var shift: Shift
    let timer: Bool
    @State var fields: [String:String]
    @State private var window: PremiumWindow
    @State private var timed: Bool
    @State private var basis: ThresholdBasis
    let original: Shift
    @State private var onDays = 1
    @State private var offDays = 0
    @State private var cycles = 1
    @State private var pending = [Shift]()
    @State private var template = ""
    @State private var invalid = false
    @State private var warning = false
    init(original s: Shift,timer:Bool = false) {
        self.timer = timer
        self.original = s
        _basis = State(initialValue:s.basis ?? .shift_details)
        let window = s.window ?? PremiumWindow()
        _window = State(initialValue:window)
        _timed = State(initialValue:s.window != nil)
        _shift = State(initialValue:s)
        let values: [String:Decimal?] = ["hourly_rate":s.rate,"unpaid_break":Decimal(s.unpaid),"paid_break":Decimal(s.paid),"overtime_minutes":Decimal(s.overtime),"threshold_minutes":s.threshold.map { Decimal($0) },"overtime_multiplier":s.factor,"fixed_allowance":s.fixed,"hourly_allowance":s.hourly,"bonuses":s.bonus,"adjustments":s.adjustment,"fixed_shift_payment":s.fixedPay]
        var inputs = values.compactMapValues { $0?.formatted(.number.locale(.payroll).grouping(.never).precision(.fractionLength(0...8))) }
        inputs["night_window_start"] = PremiumWindow.time(window.start)
        inputs["night_window_end"] = PremiumWindow.time(window.end)
        inputs["offset"] = (window.unpaidOffset ?? s.breakOffset).map(String.init)
        _fields = State(initialValue:inputs)
    }
    var body: some View {
        NavigationStack {
            Form {
                Section {
                    NavigationLink {
                        ScrollView {
                            DatePicker(t("start_time"),selection:$shift.start).datePickerStyle(.graphical).padding()
                        }.navigationTitle(t("start_time"))
                    } label: {
                        LabeledContent(t("start_time")) {
                            Text(shift.start,format:.dateTime.day().month().year().hour().minute())
                                .fixedSize(horizontal:false,vertical:true)
                        }
                    }
                    NavigationLink {
                        ScrollView {
                            DatePicker(t("end_time"),selection:$shift.end).datePickerStyle(.graphical).padding()
                        }.navigationTitle(t("end_time"))
                    } label: {
                        LabeledContent(t("end_time")) {
                            Text(shift.end,format:.dateTime.day().month().year().hour().minute())
                                .fixedSize(horizontal:false,vertical:true)
                        }
                    }
                    Toggle(t("completed"),isOn:$shift.completed)
                    TextField(t("notes"),text:$shift.notes)
                }
                Section(t("templates")) {
                    TextField(t("pattern_name"),text:$template)
                }
                Section(t("minutes")) {
                    Input("unpaid_break",entry("unpaid_break"))
                    Input("paid_break",entry("paid_break"))
                    if timed || basis == .daily || basis == .weekly {
                        TextField(t("break_offset"),text:entry("offset")).keyboardType(.numberPad)
                    }
                }
                Section {
                    ForEach(["hourly_rate","overtime_minutes","threshold_minutes","overtime_multiplier","fixed_allowance","hourly_allowance","bonuses","adjustments","fixed_shift_payment"],id:\.self) { key in
                        Input(key,entry(key))
                        if key == "threshold_minutes" {
                            Picker(t("overtime_bands"),selection:$basis) {
                                ForEach(ThresholdBasis.allCases,id:\.self) { type in Text(t(type == .shift_details ? "same_shift" : type.rawValue)).tag(type) }
                            }
                            Text(t("threshold_note")).font(.caption)
                        }
                    }
                }
                Section(t("hourly_allowance")) {
                    Toggle(t("night_window_start"),isOn:$timed)
                    if timed {
                        Input("night_window_start",entry("night_window_start"))
                        Input("night_window_end",entry("night_window_end"))
                        Toggle(t("allowance_include_ot"),isOn:$window.includeOvertime)
                        ForEach(1...7,id:\.self) { day in
                            Toggle(Calendar.current.weekdaySymbols[day-1],isOn:Binding(get:{window.weekdays.contains(day)},set:{ selected in
                                if selected { window.weekdays.insert(day) } else { window.weekdays.remove(day) }
                            }))
                        }
                    }
                }
                if !shift.completed && !timer && !store.book.shifts.contains(where:{$0.id == shift.id}) {
                    Section(t("rotating_patterns")) {
                        Stepper(t("work_days") + " · \(onDays)",value:$onDays,in:1...14)
                        Stepper(t("rest_days") + " · \(offDays)",value:$offDays,in:0...14)
                        Stepper("× \(cycles)",value:$cycles,in:1...26)
                    }
                }
            }.navigationTitle(t("shift_details")).navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement:.cancellationAction) { Button(t("cancel")) { dismiss() }.accessibilityIdentifier("cancelDraft") }
                ToolbarItem(placement:.confirmationAction) { Button(t("save"),action:prepare).accessibilityIdentifier("saveShift") }
            }
            .alert(t("invalid_input"),isPresented:$invalid) {}
            .confirmationDialog(t("review"),isPresented:$warning) {
                Button(t("save")) { commit() }
            } message: { Text(summary) }
        }
    }
    func entry(_ key:String) -> Binding<String> {
        Binding(get:{ fields[key] ?? "" },set:{ fields[key] = $0 })
    }
    var summary: String {
        let title: String = conflicts ? t("overlapping_work") : t("rotating_patterns")
        let last: String = pending.last?.start.formatted() ?? ""
        return [title,String(pending.count),last].joined(separator:" · ")
    }
    var conflicts: Bool {
        pending.contains { s in store.book.shifts.contains(where:s.overlaps) } || zip(pending,pending.dropFirst()).contains { $0.overlaps($1) }
    }
    func prepare() {
        do {
            func number(_ key:String) throws -> Decimal? { try Decimal.input(fields[key] ?? "",locale:.payroll) }
            func minutes(_ key:String) throws -> Int? {
                guard let n = try number(key) else { return nil }
                guard n >= 0, n <= (key == "threshold_minutes" ? 1000000 : 10080), n == n.rounded(0) else { throw Fault.invalid }
                return NSDecimalNumber(decimal:n).intValue
            }
            var s = shift
            s.rate = try number("hourly_rate")
            s.fixedPay = try number("fixed_shift_payment")
            s.unpaid = try minutes("unpaid_break") ?? 0
            s.paid = try minutes("paid_break") ?? 0
            s.overtime = try minutes("overtime_minutes") ?? 0
            s.threshold = try minutes("threshold_minutes")
            s.basis = basis
            s.breakOffset = try minutes("offset")
            if !original.completed && s.completed && store.book.shifts.contains(where:{ $0.id == original.id }) {
                s.plannedStart = original.start
                s.plannedEnd = original.end
            }
            if !s.completed { s.plannedStart = nil; s.plannedEnd = nil }
            s.factor = try number("overtime_multiplier") ?? 1.5
            s.fixed = try number("fixed_allowance") ?? 0
            s.hourly = try number("hourly_allowance") ?? 0
            s.bonus = try number("bonuses") ?? 0
            s.adjustment = try number("adjustments") ?? 0
            try s.validate()
            if timed {
                window.start = try PremiumWindow.minutes(fields["night_window_start"] ?? "")
                window.end = try PremiumWindow.minutes(fields["night_window_end"] ?? "")
                window.unpaidOffset = try minutes("offset")
                _ = try window.eligible(s)
                s.window = window
            } else { s.window = nil }
            guard !s.completed || s.end <= .now else { throw Fault.invalid }
            pending = s.completed ? [s] : try s.rotation(on:onDays,off:offDays,cycles:cycles,calendar:.current)
            if pending.count > 1 && pending.contains(where:{ p in store.book.shifts.contains { $0.job == p.job && $0.start == p.start && $0.end == p.end } }) { throw Fault.duplicate }
            if conflicts || pending.count > 1 { warning = true } else { commit() }
        } catch { invalid = true }
    }
    func commit() {
        if store.save({ book in
            book.shifts.removeAll { $0.id == shift.id }
            book.shifts += pending
            let name = template.trimmingCharacters(in:.whitespacesAndNewlines)
            if !name.isEmpty, var example = pending.first {
                example.notes = ""
                example.adjustment = 0
                example.bonus = 0
                example.plannedStart = nil
                example.plannedEnd = nil
                book.templates = (book.templates ?? []) + [ShiftTemplate(name:name,example:example)]
            }
            if timer { book.timer = nil }
        }) {
            if let edited = pending.first, edited.id == original.id, edited != original { Task { await store.updateReminder(edited) } }
            dismiss()
        }
    }
}
