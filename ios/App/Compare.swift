import SwiftUI

struct Slips: View {
    @Environment(Store.self) var store
    @Environment(Purchases.self) var access
    @State private var edit = false
    @State private var premium = false
    var body: some View {
        List {
            Scope()
            if let e = store.estimate {
                Section(t("estimated_gross")) {
                    Text(e.job.money(e.totals[.gross])).font(.largeTitle.bold())
                    Trail(estimate:e)
                    Button(t("add_payslip")) {
                        let used = !store.book.history.contains { $0.estimate.period == e.period } && store.book.history.contains { Calendar.current.isDate($0.date,equalTo:.now,toGranularity:.month) }
                        if used && !access.active { premium = true } else { edit = true }
                    }.disabled(e.trail.isEmpty && e.salary == nil).accessibilityIdentifier("compare")
                }
            }
            if let job = store.job, let archive = store.book.androidHistory {
                AndroidHistory(job:job,archive:archive)
            }
            Section(t("review_comparisons")) {
                let history = store.book.history.filter { $0.estimate.job.id == store.job?.id }.reversed()
                if history.isEmpty { Text(t("no_payslips")) }
                ForEach(Array(history)) { item in
                    NavigationLink {
                        Evidence(item:item)
                    } label: {
                        VStack(alignment:.leading) {
                            Text(item.estimate.period.range).font(.headline)
                            Text(t(item.status) + " · #\(item.revision)")
                            if let state = item.reviewState { Text(t(state.rawValue)).font(.caption) }
                            Text(item.estimate.job.money(item.differences[.gross])).monospacedDigit()
                        }
                    }
                }
            }
        }.navigationTitle(t("payslips"))
        .sheet(isPresented:$edit) { if let e = store.estimate { Review(estimate:e) } }
        .sheet(isPresented:$premium) { Paywall() }
    }
}
extension Period {
    var range: String { from.formatted(date:.abbreviated,time:.omitted) + " – " + until.addingTimeInterval(-1).formatted(date:.abbreviated,time:.omitted) }
}
extension Shift {
    var basisTitle: String {
        let rule = basis ?? .shift_details
        return t(rule == .shift_details ? "same_shift" : rule.rawValue)
    }
}
struct Trail: View {
    let estimate: Estimate
    var body: some View {
        if let salary = estimate.salary {
            LabeledContent(t("salary_base"),value:estimate.job.money(salary.base))
            Text(t("salary_scope_note"))
            Text(salary.notes)
        }
        ForEach(estimate.warnings,id:\.self) { Text(t($0)).foregroundStyle(.orange) }
        DisclosureGroup(t("calculation_trail")) {
            ForEach(estimate.trail,id:\.shift.id) { line in
                let s = line.shift
                let extra = line.overtimePaid ?? s.extra
                VStack(alignment:.leading,spacing:6) {
                    Text(s.start.formatted() + " – " + s.end.formatted()).bold()
                    Text(s.zone)
                    if let a = s.plannedStart, let b = s.plannedEnd {
                        Text([t("scheduled"),a.formatted(),b.formatted()].joined(separator:" · "))
                    }
                    if let threshold = s.threshold {
                        Text([s.basisTitle,String(threshold),t("minutes")].joined(separator:" · "))
                    }
                    Text(t("unpaid_break") + " · \(s.unpaid) min")
                    Text(verbatim:"\(t("regular_hours")) · \(s.payable - extra) min × \(estimate.job.money(s.rate)) / 60")
                    Text(verbatim:"\(t("overtime_pay")) · \(extra) min × \(s.factor) × \(estimate.job.money(s.rate)) / 60")
                    if let flat = s.fixedPay { Text(verbatim:"\(t("fixed_shift_payment")) · \(estimate.job.money(flat))") }
                    Text(verbatim:"\(t("allowances")) · \(s.fixed) + \(s.hourly) × \(line.eligibleMinutes ?? s.payable) / 60")
                    ForEach(Field.parts,id:\.self) { key in
                        LabeledContent(t(key.rawValue),value:key.display(line.values[key],estimate.job))
                    }
                }.font(.footnote).padding(.vertical,6)
            }
            Text(t((estimate.allocation ?? .allocate_start).rawValue))
            Text(t((estimate.rounding ?? .round_half_up).rawValue))
            Text(t("rounding_note")).font(.footnote)
        }
    }
}

struct DeltaSummary: View {
    let item: Snapshot
    private var components: [Field] {
        Field.parts.filter { item.differences[$0,default:0] != 0 }
    }
    var body: some View {
        let job = item.estimate.job
        VStack(alignment:.leading,spacing:12) {
            HStack {
                Label(t(item.status),systemImage:item.status == "match" ? "checkmark.seal" : "magnifyingglass")
                    .font(.headline)
                Spacer()
                Text(job.currency).font(.caption.bold())
            }
            Text(job.money(item.differences[.gross]))
                .font(.system(.largeTitle,design:.rounded,weight:.bold))
                .monospacedDigit()
                .accessibilityLabel(Text(t("difference") + ", " + (item.differences[.gross].map { job.money($0) } ?? t("voice_unknown"))))
                .accessibilityIdentifier("grossDelta")
            Divider().overlay(.white.opacity(0.4))
            LabeledContent(t("estimated_gross")) { Text(job.money(item.estimate.totals[.gross])).foregroundStyle(.white) }
            LabeledContent(t("payslip_gross")) { Text(job.money(item.actual[.gross])).foregroundStyle(.white) }
        }.padding(.vertical,8).foregroundStyle(.white)
            .listRowBackground(Color(red:0.09,green:0.17,blue:0.26))
        if !components.isEmpty {
            VStack(alignment:.leading,spacing:8) {
                Text(t("difference")).font(.caption.bold()).foregroundStyle(.secondary)
                ForEach(components,id:\.self) { field in
                    LabeledContent(t(field.rawValue),value:job.money(item.differences[field])).monospacedDigit()
                }
            }
        }
    }
}
struct Evidence: View {
    let item: Snapshot
    @Environment(Purchases.self) var access
    @State private var enquiry = ""
    @State private var revision = false
    @State private var includeNotes = false
    @Environment(Store.self) var store
    var body: some View {
        List {
            Section(item.estimate.job.name + " · #\(item.revision)") {
                Text(item.estimate.period.range)
                DeltaSummary(item:item)
                Text(t("difference_direction"))
                Text(t("review_guidance")).foregroundStyle(.secondary)
                Text(t("no_tax_estimate")).font(.footnote)
                ForEach(item.findings,id:\.self) { Text(t($0)) }
                if let n = item.residual { LabeledContent(t("unexplained"),value:item.estimate.job.money(n)) }
            }
            Section(t("side_by_side")) {
                ForEach(Field.allCases,id:\.self) { key in
                    VStack(alignment:.leading) {
                        Text(t(key.rawValue)).bold()
                        LabeledContent(t("expected"),value:item.estimate.totals[key].map { key.display($0,item.estimate.job) } ?? t("voice_unknown"))
                        LabeledContent(t("payslip"),value:item.actual[key].map { key.display($0,item.estimate.job) } ?? t("voice_unknown"))
                        if let source = item.sources?[key] { SourceBadge(source:source) }
                        LabeledContent(t("difference"),value:item.differences[key].map { key.display($0,item.estimate.job) } ?? t("voice_unknown"))
                            .foregroundStyle(item.differences[key,default:0] == 0 ? Color.secondary : Color.orange)
                    }.monospacedDigit()
                }
            }
            Section {
                Trail(estimate:item.estimate)
                if let state = item.reviewState { Label(t(state.rawValue),systemImage:state == .resolved ? "checkmark.seal" : "clock") }
                Text(item.notes)
                if let parent = item.parentID, let earlier = store.book.history.first(where:{ $0.id == parent }) {
                    NavigationLink("#" + String(earlier.revision)) { Evidence(item:earlier) }
                }
                Text(item.date.formatted() + " · v\(item.version)")
                Button(t("new_revision")) { revision = true }
                Text(t("privacy_exports")).font(.footnote)
                Toggle(t("include_notes"),isOn:$includeNotes)
                ShareLink(item:item.text(includeNotes:includeNotes)) { Text(t("comparison_report")) }
                if access.active { ExportButtons(item:item,includeNotes:includeNotes) }
            }
            Section(t("payroll_enquiry")) {
                TextField(t("notes"),text:$enquiry,axis:.vertical)
                ShareLink(item:enquiry)
            }
        }.navigationTitle(t("comparison_report")).navigationBarTitleDisplayMode(.inline)
        .onAppear { if enquiry.isEmpty { enquiry = item.draft } }
        .sheet(isPresented:$revision) {
            if let estimate = try? Estimate(item.estimate.job,item.estimate.period,store.book.shifts,salary:store.book.salaries?.first { $0.period == item.estimate.period },rounding:item.estimate.rounding ?? .round_half_up,weeklyConfirmed:store.weeklyConfirmed && store.period == item.estimate.period,allocation:item.estimate.allocation ?? .allocate_start) { Review(estimate:estimate,original:item) } else { Text(t("invalid_input")) }
        }
    }
}

