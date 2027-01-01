import SwiftUI

struct TemplateList: View {
    @Environment(Store.self) var store
    let day: Date
    @Binding var draft: Shift?
    var body: some View {
        let templates = (store.book.templates ?? []).filter { $0.example.job == store.job?.id }
        if !templates.isEmpty {
            DisclosureGroup(t("templates")) {
                ForEach(templates) { template in
                    Button(template.name) {
                        do { draft = try template.occurrence(on:day) }
                        catch { store.message = t("assistant_clarify") }
                    }.swipeActions {
                        Button(t("delete"),role:.destructive) {
                            store.save { $0.templates?.removeAll { $0.id == template.id } }
                        }
                    }
                }
            }
        }
    }
}

struct WorkSummary: View {
    let estimate: Estimate
    let shifts: [Shift]
    @AppStorage("restThreshold") private var rest = 660
    private func duration(_ minutes:Int) -> String {
        String(format:"%d:%02d",minutes/60,minutes%60)
    }
    var body: some View {
        let summary = Workload(estimate:estimate,shifts:shifts)
        Section(t("workload")) {
            LabeledContent(t("completed"),value:duration(summary.worked))
            LabeledContent(t("scheduled_hours"),value:duration(summary.scheduled))
            if let overtime = summary.overtime { LabeledContent(t("overtime_hours"),value:duration(overtime)) }
            LabeledContent(t("weekends"),value:summary.weekend.formatted())
            LabeledContent(t("streak"),value:summary.run.formatted())
            if let gap = summary.rest {
                LabeledContent(t("shortest_gap"),value:duration(gap))
                    .foregroundStyle(gap < rest ? Color.orange : Color.primary)
                Stepper(t("workload_rest_threshold") + " · " + String(rest),value:$rest,in:0...1440,step:15)
            }
            Text(t("workload_note")).font(.caption)
        }
        Section(t("timesheet")) {
            Text(t("privacy_exports")).font(.caption)
            ShareLink(item:timesheet) { Label(t("timesheet"),systemImage:"square.and.arrow.up") }
        }
    }
    private var timesheet:String {
        var lines = ["Shiftrovia",estimate.job.name,estimate.period.range,t((estimate.allocation ?? .allocate_start).rawValue)]
        for line in estimate.trail {
            let s = line.shift
            lines.append([s.start.formatted(),s.end.formatted(),s.zone].joined(separator:" – "))
            lines.append([t("unpaid_break"),duration(s.unpaid),t("completed"),duration(s.payable)].joined(separator:" · "))
            lines.append([t("overtime_hours"),Field.overtime_hours.display(line.values[.overtime_hours],estimate.job)].joined(separator:" · "))
        }
        lines.append(contentsOf:estimate.warnings.map(t))
        lines.append(t("estimated_gross") + " · " + estimate.job.money(estimate.totals[.gross]))
        lines.append(t("review_guidance"))
        return lines.joined(separator:"\n")
    }
}

struct RateEditor: View {
    @Environment(Store.self) var store
    @Environment(\.dismiss) var dismiss
    let job:Job
    @State private var rate = ""
    @State private var name = ""
    @State private var invalid = false
    var body: some View {
        Form {
            TextField(t("employer_name"),text:$name)
            Text(job.currency)
            Input("hourly_rate",$rate)
            Text(t("rate_snapshot"))
            Button(t("save")) {
                do {
                    let n = try Decimal.input(rate,locale:.payroll)
                    guard (n ?? 0) >= 0,(n ?? 0) <= 999999999,
                          !name.trimmingCharacters(in:.whitespacesAndNewlines).isEmpty,
                          let index = store.book.jobs.firstIndex(where:{ $0.id == job.id }) else { throw Fault.invalid }
                    if store.save({ $0.jobs[index].name = name; $0.jobs[index].rate = n }) { dismiss() }
                } catch { invalid = true }
            }
        }.navigationTitle(t("edit"))
        .onAppear {
            name = job.name
            rate = job.rate?.formatted(.number.locale(.payroll).grouping(.never).precision(.fractionLength(0...8))) ?? ""
        }.alert(t("invalid_input"),isPresented:$invalid) {}
    }
}
