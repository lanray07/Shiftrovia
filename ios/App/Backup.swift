import SwiftUI
import UniformTypeIdentifiers

struct BackupPanel: View {
    @Environment(Store.self) var store
    @State private var output: Output?
    @State private var exporting = false
    @State private var importing = false
    @State private var restored: Book?
    var body: some View {
        Section {
            Button(t("backup_export")) {
                do {
                    output = Output(data:try JSONEncoder().encode(store.book))
                    exporting = true
                } catch { store.message = t("storage_error") }
            }
            Button(t("backup_restore")) { importing = true }
        } footer: { Text("JSON contains private records in plain text. Save only to a secure location. Restore replaces current records.") }
        .fileExporter(isPresented:$exporting,document:output,contentType:.json,defaultFilename:"Shiftrovia-backup") { result in
            if case .failure = result { store.message = t("storage_error") }
        }
        .fileImporter(isPresented:$importing,allowedContentTypes:[.json]) { result in
            guard case .success(let url) = result else { return }
            let scoped = url.startAccessingSecurityScopedResource()
            defer { if scoped { url.stopAccessingSecurityScopedResource() } }
            do {
                guard let size = try url.resourceValues(forKeys:[.fileSizeKey]).fileSize,size < 25000000 else { throw Fault.invalid }
                var book = try JSONDecoder().decode(Book.self,from:Data(contentsOf:url))
                let ids = Set(book.jobs.map(\.id))
                guard book.schema == 1, ids.count == book.jobs.count,
                      Set(book.shifts.map(\.id)).count == book.shifts.count,
                      Set(book.history.map(\.id)).count == book.history.count,
                      book.jobs.allSatisfy({ Locale.commonISOCurrencyCodes.contains($0.currency) }),
                      book.shifts.allSatisfy({ ids.contains($0.job) }) else { throw Fault.invalid }
                for s in book.shifts { try s.validate() }
                for snap in book.history {
                    guard ids.contains(snap.estimate.job.id), snap.version == 1 else { throw Fault.invalid }
                    for line in snap.estimate.trail { try line.shift.validate() }
                    _ = try Snapshot(snap.estimate,slip:snap.estimate.period,actual:snap.actual,confirmed:true)
                }
                if let clock = book.timer { guard ids.contains(clock.job),clock.start <= Date() else { throw Fault.invalid } }
                book.events = [:]
                restored = book
            } catch { store.message = t("invalid_input") }
        }
        .confirmationDialog(t("restore_confirm"),isPresented:Binding(get:{restored != nil},set:{if !$0 { restored = nil }}),presenting:restored) { book in
            Button(t("backup_restore"),role:.destructive) {
                if store.save({ $0 = book }) { store.selected = nil; store.tab = 0 }
            }
        }
    }
}
