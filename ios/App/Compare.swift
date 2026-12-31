import SwiftUI
import UniformTypeIdentifiers
import Vision
import PDFKit
import VisionKit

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
                        let used = store.book.history.contains { Calendar.current.isDate($0.date,equalTo:.now,toGranularity:.month) && $0.estimate.period != e.period }
                        if used && !access.active { premium = true } else { edit = true }
                    }.disabled(e.trail.isEmpty && e.salary == nil).accessibilityIdentifier("compare")
                }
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
                VStack(alignment:.leading,spacing:6) {
                    Text(s.start.formatted() + " – " + s.end.formatted()).bold()
                    Text(s.zone)
                    Text(t("unpaid_break") + " · \(s.unpaid) min")
                    Text(verbatim:"\(t("regular_hours")) · \(s.payable - s.extra) min × \(estimate.job.money(s.rate)) / 60")
                    Text(verbatim:"\(t("overtime_pay")) · \(s.extra) min × \(s.factor) × \(estimate.job.money(s.rate)) / 60")
                    if let flat = s.fixedPay { Text(verbatim:"\(t("fixed_shift_payment")) · \(estimate.job.money(flat))") }
                    Text(verbatim:"\(t("allowances")) · \(s.fixed) + \(s.hourly) × \(line.eligibleMinutes ?? s.payable) / 60")
                    ForEach(Field.parts,id:\.self) { key in
                        LabeledContent(t(key.rawValue),value:key.display(line.values[key],estimate.job))
                    }
                }.font(.footnote).padding(.vertical,6)
            }
            Text(t("rounding_note")).font(.footnote)
        }
    }
}

struct Review: View {
    @Environment(Store.self) var store
    @Environment(\.dismiss) var dismiss
    let estimate: Estimate
    @State private var entries = [Field:String]()
    @State private var notes = ""
    @State private var confirmed = false
    @State private var importing = false
    @State private var scanning = false
    @State private var busy = false
    @State private var reading: Task<Void,Never>?
    @State private var raw = ""
    @State private var suggestions = Values()
    @State private var problem = false
    @State private var result: Snapshot?
    var body: some View {
        NavigationStack {
            Form {
                Section(estimate.job.name + " · " + estimate.job.currency) {
                    Text(estimate.period.range)
                    LabeledContent(t("estimated_gross"),value:estimate.job.money(estimate.totals[.gross]))
                    Trail(estimate:estimate)
                }
                Section {
                    Button(t("attach_document")) { importing = true }
                    if VNDocumentCameraViewController.isSupported {
                        Button("Scan") { scanning = true }.disabled(busy)
                    }
                    if busy { ProgressView() }
                    if !raw.isEmpty {
                        DisclosureGroup(t("attachment_preview")) { Text(raw).textSelection(.enabled) }
                        ForEach(Field.allCases,id:\.self) { key in
                            if let n = suggestions[key] {
                                Button([t(key.rawValue),n.formatted()].joined(separator:" · ")) {
                                    entries[key] = n.formatted(.number.grouping(.never).precision(.fractionLength(0...8)))
                                    suggestions[key] = nil
                                }
                            }
                        }
                    }
                } footer: { Text("Check the current period and currency. Tap a suggestion to copy it. The document is not saved.") }
                Section {
                    Text(t("blank_is_unknown"))
                    ForEach(Field.allCases,id:\.self) { key in Input(key.rawValue,Binding(get:{entries[key] ?? ""},set:{entries[key] = $0})) }
                    TextField(t("notes"),text:$notes,axis:.vertical)
                    Toggle(t("confirm_payslip"),isOn:$confirmed).accessibilityIdentifier("confirm")
                    Button(t("save_comparison"),action:save).disabled(!confirmed || busy).accessibilityIdentifier("saveComparison")
                }
            }.navigationTitle(t("payslip")).navigationBarTitleDisplayMode(.inline)
            .toolbar { Button(t("close")) { dismiss() } }
            .onChange(of:entries) { confirmed = false }
            .fileImporter(isPresented:$importing,allowedContentTypes:[.pdf,.jpeg,.png,.heic]) { selection in
                if case .success(let url) = selection { process { try Document.text(url) } }
            }
            .sheet(isPresented:$scanning) {
                Scanner { data in
                    scanning = false
                    if let data { process { try Document.pages(data) } } else { problem = true }
                }
            }
            .alert(t("error"),isPresented:$problem) { Button("OK") {} } message: { Text(t("invalid_input")) }
            .sheet(item:$result,onDismiss:{ dismiss() }) { snap in NavigationStack { Evidence(item:snap).toolbar { Button(t("close")) { result = nil } } } }
            .onDisappear { reading?.cancel() }
        }
    }
    func process(_ read: @escaping @Sendable () throws -> String) {
        reading?.cancel()
        busy = true
        raw = ""
        suggestions = [:]
        confirmed = false
        reading = Task {
            let task = Task.detached(priority:.userInitiated) { try read() }
            do {
                let text = try await withTaskCancellationHandler(operation:{ try await task.value },onCancel:{ task.cancel() })
                guard !Task.isCancelled else { return }
                raw = text
                let labels = Dictionary(uniqueKeysWithValues:Field.allCases.map { ($0,t($0.rawValue)) })
                suggestions = Reading.suggestions(text,labels:labels,locale:.current)
            } catch { if !Task.isCancelled { problem = true } }
            if !Task.isCancelled { busy = false }
        }
    }
    func save() {
        do {
            var actual = Values()
            for (k,v) in entries { actual[k] = try Decimal.input(v) }
            guard !actual.isEmpty else { throw Fault.invalid }
            let snapshot = try Snapshot(estimate,slip:estimate.period,actual:actual,confirmed:confirmed,notes:notes,history:store.book.history)
            if store.save({ $0.history.append(snapshot) }) { result = snapshot }
            else { problem = true }
        } catch { problem = true }
    }
}

struct Evidence: View {
    let item: Snapshot
    @Environment(Purchases.self) var access
    @State private var enquiry = ""
    @State private var revision = false
    @Environment(Store.self) var store
    var body: some View {
        List {
            Section(item.estimate.job.name + " · #\(item.revision)") {
                Text(item.estimate.period.range)
                Text(t(item.status)).font(.headline)
                Text(item.estimate.job.money(item.differences[.gross])).font(.largeTitle.bold()).accessibilityIdentifier("grossDelta")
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
                        LabeledContent(t("expected"),value:key.display(item.estimate.totals[key],item.estimate.job))
                        LabeledContent(t("payslip"),value:key.display(item.actual[key],item.estimate.job))
                        LabeledContent(t("difference"),value:key.display(item.differences[key],item.estimate.job))
                            .foregroundStyle(item.differences[key,default:0] == 0 ? Color.secondary : Color.orange)
                    }.monospacedDigit()
                }
            }
            Section {
                Trail(estimate:item.estimate)
                Text(item.notes)
                Text(item.date.formatted() + " · v\(item.version)")
                Button(t("new_revision")) { revision = true }
                ShareLink(item:item.report) { Text(t("comparison_report")) }
                if access.active { ExportButtons(item:item) }
            }
            Section(t("payroll_enquiry")) {
                TextField(t("notes"),text:$enquiry,axis:.vertical)
                ShareLink(item:enquiry)
            }
        }.navigationTitle(t("comparison_report")).navigationBarTitleDisplayMode(.inline)
        .onAppear { if enquiry.isEmpty { enquiry = item.draft } }
        .sheet(isPresented:$revision) {
            if let estimate = try? Estimate(item.estimate.job,item.estimate.period,store.book.shifts,salary:store.book.salaries?.first { $0.period == item.estimate.period }) { Review(estimate:estimate) }
        }
    }
}
