import SwiftUI

struct AndroidHistory: View {
    let job: Job
    let archive: [AndroidRevision]
    var body: some View {
        let records = archive.filter { $0.period.job == job.id }.sorted {
            $0.dates == $1.dates ? $0.revision > $1.revision : $0.dates > $1.dates
        }
        if !records.isEmpty {
            Section(t("android_history")) {
                ForEach(records) { item in
                    NavigationLink {
                        List {
                            Text(job.name + " · " + job.currency)
                            Text(item.dates)
                            LabeledContent(t("difference"),value:item.difference.map { job.money($0) } ?? t("voice_unknown"))
                            if !item.notes.isEmpty { Text(item.notes) }
                            ForEach(Field.allCases,id:\.self) { field in
                                Section(t(field.rawValue)) {
                                    LabeledContent(t("expected"),value:item.expected[field].map { field.display($0,job) } ?? t("voice_unknown"))
                                    LabeledContent(t("payslip"),value:item.actual[field].map { field.display($0,job) } ?? t("voice_unknown"))
                                }
                            }
                        }.navigationTitle(t("android_history"))
                    } label: {
                        Text(item.dates + " · #" + item.revision.formatted())
                    }
                }
            }
        }
    }
}
