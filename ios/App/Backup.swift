import SwiftUI
import UniformTypeIdentifiers
import UserNotifications

struct BackupPanel: View {
    @Environment(Store.self) var store
    @State private var password = ""
    @State private var repeated = ""
    @State private var output: Output?
    @State private var exporting = false
    @State private var importing = false
    @State private var restored: Book?
    var body: some View {
        Section {
            SecureField(t("backup_password"),text:$password)
            SecureField(t("backup_password_repeat"),text:$repeated)
            Button(t("backup_export")) {
                do {
                    guard password == repeated else { throw Fault.invalid }
                    output = Output(data:try Vault.seal(JSONEncoder().encode(store.book),password:password))
                    exporting = true
                } catch { store.message = t("storage_error") }
            }
            Button(t("backup_restore")) { importing = true }
        } footer: { Text(t("restore_scope")) }
        .fileExporter(isPresented:$exporting,document:output,contentType:.data,defaultFilename:"Shiftrovia-backup") { result in
            if case .failure = result { store.message = t("storage_error") }
        }
        .fileImporter(isPresented:$importing,allowedContentTypes:[.data]) { result in
            guard case .success(let url) = result else { return }
            readBackup(url)
        }
        .confirmationDialog(t("restore_confirm"),isPresented:Binding(get:{restored != nil},set:{if !$0 { restored = nil }}),presenting:restored) { book in
            Button(t("backup_restore"),role:.destructive) {
                if store.save({ $0 = book }) {
                    UNUserNotificationCenter.current().removeAllPendingNotificationRequests()
                    UNUserNotificationCenter.current().removeAllDeliveredNotifications()
                    store.selected = nil
                    store.tab = 0
                }
            }
        } message: { book in
            Text(preview(book))
        }
    }

    private func preview(_ book: Book) -> String {
        let employers = book.jobs.prefix(3).map { $0.name + " · " + $0.currency }.joined(separator:", ")
        let count = book.history.count + (book.androidHistory?.count ?? 0)
        let shifts = t("calendar") + " · " + book.shifts.count.formatted()
        let payslips = t("payslips") + " · " + count.formatted()
        return [t("restore_preview"),employers,shifts,payslips].joined(separator:"\n")
    }

    private func readBackup(_ url: URL) {
        let scoped = url.startAccessingSecurityScopedResource()
        defer { if scoped { url.stopAccessingSecurityScopedResource() } }
        do {
            guard let size = try url.resourceValues(forKeys:[.fileSizeKey]).fileSize,size < 33554433 else { throw Fault.invalid }
            var book = try Vault.open(Data(contentsOf:url),password:password)
            let ids = Set(book.jobs.map(\.id))
            guard book.schema == 1, ids.count == book.jobs.count,
                  Set(book.shifts.map(\.id)).count == book.shifts.count,
                  Set(book.history.map(\.id)).count == book.history.count,
                  book.jobs.allSatisfy({ Locale.commonISOCurrencyCodes.contains($0.currency) }),
                  book.shifts.allSatisfy({ ids.contains($0.job) }) else { throw Fault.invalid }
            for s in book.shifts {
                try s.validate()
                if let window = s.window { _ = try window.eligible(s) }
            }
            let templates = book.templates ?? []
            guard Set(templates.map(\.id)).count == templates.count else { throw Fault.duplicate }
            for template in templates {
                guard ids.contains(template.example.job) else { throw Fault.invalid }
                try template.example.validate()
            }
            try AndroidExport.validate(book.androidHistory ?? [],book.jobs)
            var periods = Set<String>()
            for salary in book.salaries ?? [] {
                guard periods.insert("\(salary.period.job):\(salary.period.from.timeIntervalSince1970):\(salary.period.until.timeIntervalSince1970)").inserted,
                      let job = book.jobs.first(where:{ $0.id == salary.period.job }) else { throw Fault.invalid }
                _ = try Estimate(job,salary.period,[],salary:salary)
            }
            for snap in book.history {
                guard ids.contains(snap.estimate.job.id), snap.version == 1 else { throw Fault.invalid }
                for line in snap.estimate.trail { try line.shift.validate() }
                let check = try Snapshot(snap.estimate,slip:snap.estimate.period,actual:snap.actual,confirmed:true,sources:snap.sources ?? [:])
                guard check.differences == snap.differences, check.status == snap.status,
                      check.residual == snap.residual, check.findings == snap.findings else { throw Fault.invalid }
                if let parent = snap.parentID {
                    guard book.history.contains(where:{ $0.id == parent && $0.revision < snap.revision && $0.estimate.period == snap.estimate.period }) else { throw Fault.invalid }
                }
            }
            if let clock = book.timer {
                guard ids.contains(clock.job) else { throw Fault.invalid }
                try clock.validateHistory(at: .now)
            }
            book.events = [:]
            restored = book
        } catch { store.message = t("invalid_input") }
    }
}
