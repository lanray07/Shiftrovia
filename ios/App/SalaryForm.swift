import SwiftUI
struct SalaryForm: View {
    @Environment(Store.self) var store
    @Environment(\.dismiss) var dismiss
    let estimate: Estimate
    @State var annual = ""
    @State var count = "12"
    @State var base = ""
    @State var extras = false
    @State var confirmed = false
    @State var notes = ""
    @State var problem = false
    var body: some View {
        Form {
            Section(estimate.period.range) {
                Text(estimate.job.name + " · " + estimate.job.currency)
                Text(t("salary_scope_note"))
                Text(t("salary_calculator_note"))
                Input("annual_salary",$annual)
                Input("salary_payment_count",$count)
                Button(t("calculate_salary")) {
                    do {
                        guard let n = try Decimal.input(annual,locale:.payroll),let payments = Int(count) else { throw Fault.invalid }
                        base = try Salary.allocation(n,payments:payments,job:estimate.job).formatted(.number.locale(.payroll).grouping(.never).precision(.fractionLength(estimate.job.digits)))
                    } catch { problem = true }
                }
            }
            Section {
                Input("salary_base",$base)
                Toggle(t("salary_extras"),isOn:$extras)
                TextField(t("salary_adjustment_note"),text:$notes,axis:.vertical)
                Toggle(t("salary_confirmed"),isOn:$confirmed)
                Button(t("save")) {
                    do {
                        guard let value = try Decimal.input(base,locale:.payroll) else { throw Fault.invalid }
                        let salary = Salary(period:estimate.period,base:value,extras:extras,notes:notes)
                        _ = try Estimate(estimate.job,estimate.period,store.book.shifts,salary:salary)
                        replace(salary)
                    } catch { problem = true }
                }.disabled(!confirmed)
                if estimate.salary != nil {
                    Button(t("delete_salary"),role:.destructive) { replace(nil) }
                }
            }
        }.navigationTitle(t("salary_workflow")).alert(t("invalid_input"),isPresented:$problem) {}
        .onChange(of:base) { confirmed = false }.onChange(of:extras) { confirmed = false }
        .onAppear {
            if let salary = estimate.salary {
                base = salary.base.formatted(.number.locale(.payroll).grouping(.never).precision(.fractionLength(estimate.job.digits)))
                notes = salary.notes
                extras = salary.extras
            }
        }
    }
    func replace(_ salary:Salary?) {
        if store.save({ book in
            var salaries = (book.salaries ?? []).filter { $0.period != estimate.period }
            if let salary { salaries.append(salary) }
            book.salaries = salaries
        }) { dismiss() }
    }
}
