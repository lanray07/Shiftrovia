import SwiftUI
import VisionKit
import PhotosUI
import UniformTypeIdentifiers

struct Review: View {
    @Environment(Store.self) private var store
    @Environment(\.dismiss) private var dismiss
    @Environment(\.locale) private var locale
    let estimate: Estimate
    var original: Snapshot? = nil
    @State private var entries = [Field:String]()
    @State private var references = [Field:SourceReference]()
    @State private var notes = ""
    @State private var state = ReviewState.outstanding
    @State private var confirmed = false
    @State private var importing = false
    @State private var scanning = false
    @State private var preview = false
    @State private var photo: PhotosPickerItem?
    @State private var busy = false
    @State private var reading: Task<Void,Never>?
    @State private var document: SlipDocument?
    @State private var parsed: Reading?
    @State private var problem: String?
    @State private var result: Snapshot?
    @State private var loaded = false
    @State private var pending: SlipSource?
    @State private var replacement: SlipCandidate?

    var body: some View {
        NavigationStack {
            Form {
                Section(estimate.job.name + " · " + estimate.job.currency) {
                    Text(estimate.period.range)
                    LabeledContent(t("estimated_gross"),value:estimate.job.money(estimate.totals[.gross]))
                    Trail(estimate:estimate)
                }
                importSection
                if let document, let parsed { reviewSection(document,parsed) }
                Section {
                    Text(t("blank_is_unknown"))
                    ForEach(Field.allCases,id:\.self) { key in
                        VStack(alignment:.leading) {
                            Input(key.rawValue,entry(key))
                            if let source = references[key] { SourceBadge(source:source) }
                        }
                    }
                    TextField(t("notes"),text:$notes,axis:.vertical)
                    if original != nil {
                        Picker(t("review_status"),selection:$state) {
                            ForEach(ReviewState.allCases,id:\.self) { Text(t($0.rawValue)).tag($0) }
                        }
                    }
                    Button { confirmed.toggle() } label: {
                        Label(t("confirm_payslip"),systemImage:confirmed ? "checkmark.square.fill" : "square")
                            .frame(maxWidth:.infinity,alignment:.leading)
                            .padding(.vertical,6).contentShape(Rectangle())
                    }.buttonStyle(.borderless)
                    .accessibilityAddTraits(confirmed ? .isSelected : [])
                    .accessibilityIdentifier("confirm")
                    Button(t("save_comparison"),action:save)
                        .disabled(!confirmed || busy || parsed?.conflicts.isEmpty == false)
                        .accessibilityIdentifier("saveComparison")
                }.disabled(busy)
            }
            .scrollDismissesKeyboard(.immediately)
            .interactiveDismissDisabled(busy || entries.values.contains(where:{ !$0.isEmpty }) || !notes.isEmpty)
            .navigationTitle(t("payslip")).navigationBarTitleDisplayMode(.inline)
            .toolbar { Button(t("close")) { dismiss() } }
            .onAppear { prefill() }
            .onChange(of:state) { confirmed = false }
            .onChange(of:notes) { confirmed = false }
            .onDisappear { cancelReading() }
            .sheet(item:$result,onDismiss:{ dismiss() }) { snap in
                NavigationStack { Evidence(item:snap).toolbar { Button(t("close")) { result = nil } } }
            }
            .alert(t("error"),isPresented:Binding(get:{problem != nil},set:{ if !$0 { problem = nil } })) {
                Button("OK") { problem = nil }
            } message: { Text(problem ?? "") }
        }
    }

    private var importSection: some View {
        Section {
            if busy {
                ProgressView(t("reading_document"))
                Button(t("cancel"),action:cancelReading)
            } else {
                Button { importing = true } label: { Label(t("attach_document"),systemImage:"folder") }
                PhotosPicker(selection:$photo,matching:.images) { Label(t("photos"),systemImage:"photo") }
                if VNDocumentCameraViewController.isSupported {
                    Button { scanning = true } label: { Label(t("scan"),systemImage:"doc.viewfinder") }
                }
            }
        } footer: { Text(t("ocr_privacy")) }
        .fileImporter(isPresented:$importing,allowedContentTypes:[.pdf,.jpeg,.png,.heic]) { selection in
            switch selection {
            case .success(let url): propose(.file(url))
            case .failure(let error): if (error as NSError).code != NSUserCancelledError { problem = t("ocr_failed") }
            }
        }
        .onChange(of:photo) {
            if let photo { propose(.photo(photo)); self.photo = nil }
        }
        .sheet(isPresented:$scanning) {
            Scanner { outcome in
                scanning = false
                switch outcome {
                case .success(let data): if let data { propose(.bytes(data)) }
                case .failure(let error): show(error)
                }
            }
        }
        .confirmationDialog(t("replace_values"),isPresented:Binding(get:{pending != nil},set:{if !$0 { pending = nil }}),titleVisibility:.visible,presenting:pending) { source in
            Button(t("read_again"),role:.destructive) { process(source) }
        }
    }

    private func reviewSection(_ doc:SlipDocument,_ parsed:Reading) -> some View {
        Section {
            Button { preview = true } label: { Label(t("attachment_preview"),systemImage:"doc.text.magnifyingglass") }.accessibilityIdentifier("previewDocument")
            DisclosureGroup(t("extracted_text")) { Text(doc.raw).textSelection(.enabled) }
            ForEach(parsed.conflicts.sorted(),id:\.self) { key in
                Label(t(key),systemImage:"exclamationmark.triangle").foregroundStyle(.red)
            }
            if parsed.excluded > 0 { Text(t("ytd_excluded")).font(.footnote) }
            if parsed.candidates.isEmpty { Text(t("no_suggestions")) }
            ForEach(parsed.candidates) { candidate in
                candidateRow(candidate,blocked:!parsed.conflicts.isEmpty)
            }
            Button(t("remove_document"),role:.destructive) {
                for key in references.keys { entries[key] = nil }
                references.removeAll()
                document = nil
                self.parsed = nil
                confirmed = false
            }
        } header: { Text(t("review_draft_slip")) }
        .sheet(isPresented:$preview) { PagePreview(document:doc) { propose(.bytes($0)) } }
        .confirmationDialog(t("replace_value"),isPresented:Binding(get:{replacement != nil},set:{if !$0 { replacement = nil }}),titleVisibility:.visible,presenting:replacement) { candidate in
            Button(t("use_value")) { apply(candidate) }
        }
    }
    private func candidateRow(_ candidate:SlipCandidate,blocked:Bool) -> some View {
        VStack(alignment:.leading,spacing:6) {
            Text(t(candidate.key.rawValue)).font(.headline)
            Text(candidate.line.text).font(.footnote).foregroundStyle(.secondary)
            SourceBadge(source:SourceReference(page:candidate.line.page,confidence:candidate.line.confidence))
            if let issue = candidate.issue {
                Label(t(issue),systemImage:"exclamationmark.triangle").font(.footnote)
            } else if !blocked, let amount = candidate.usable {
                if references[candidate.key] != nil {
                    Label(t("copied"),systemImage:"checkmark.circle")
                } else {
                    Button([t("use_value"),candidate.key.display(amount,estimate.job)].joined(separator:" · ")) {
                        if entries[candidate.key,default:""].isEmpty { apply(candidate) }
                        else { replacement = candidate }
                    }.buttonStyle(.bordered).accessibilityIdentifier("use-" + candidate.key.rawValue)
                }
            }
        }.padding(.vertical,4)
    }
    private func entry(_ key:Field) -> Binding<String> {
        Binding(get:{ entries[key] ?? "" },set:{ value in
            entries[key] = value
            references[key] = nil
            confirmed = false
        })
    }
    private func number(_ value:Decimal) -> String {
        value.formatted(.number.locale(locale).grouping(.never).precision(.fractionLength(0...8)))
    }
    private func prefill() {
        guard !loaded else { return }
        loaded = true
        if let original {
            entries = original.actual.mapValues(number)
            notes = original.notes
            references = original.sources ?? [:]
            state = original.reviewState ?? .outstanding
        }
        #if DEBUG && targetEnvironment(simulator)
        if store.capture == "payslips" || store.capture == "batch" { process(.bytes(SampleSlip.pdf())) }
        #endif
    }
    private func apply(_ candidate:SlipCandidate) {
        guard let n = candidate.usable, parsed?.conflicts.isEmpty == true else { return }
        entries[candidate.key] = number(n)
        references[candidate.key] = SourceReference(page:candidate.line.page,confidence:candidate.line.confidence)
        confirmed = false
    }
    private func propose(_ source:SlipSource) {
        if entries.values.contains(where:{ !$0.isEmpty }) || document != nil { pending = source }
        else { process(source) }
    }
    private func cancelReading() {
        reading?.cancel()
        reading = nil
        busy = false
    }
    private func process(_ source:SlipSource) {
        cancelReading()
        busy = true
        confirmed = false
        let language = locale.identifier.replacingOccurrences(of:"_",with:"-")
        let labels = Dictionary(uniqueKeysWithValues:Field.allCases.map { ($0,t($0.rawValue)) })
        let region = locale, job = estimate.job, period = estimate.period
        reading = Task {
            let worker = Task.detached(priority:.userInitiated) { () throws -> (SlipDocument,Reading) in
                let bytes = try await source.load()
                let doc = try SlipReader.read(bytes,language:language)
                return (doc,Reading(lines:doc.lines,labels:labels,job:job,locale:region,period:period))
            }
            do {
                let output = try await withTaskCancellationHandler(operation:{ try await worker.value },onCancel:{ worker.cancel() })
                guard !Task.isCancelled else { return }
                document = output.0
                parsed = output.1
                entries.removeAll()
                references.removeAll()
                state = .outstanding
            } catch { if !Task.isCancelled { show(error) } }
            if !Task.isCancelled { busy = false }
        }
    }
    private func show(_ error:Error) {
        switch error {
        case ImportError.tooLarge: problem = t("ocr_limit")
        case ImportError.locked: problem = t("ocr_locked")
        default: problem = t("ocr_failed")
        }
    }
    private func save() {
        guard !busy, parsed?.conflicts.isEmpty != false, confirmed, result == nil else { return }
        do {
            var actual = Values()
            for (k,v) in entries { actual[k] = try Decimal.input(v,locale:locale) }
            guard !actual.isEmpty else { throw Fault.invalid }
            let snapshot = try Snapshot(estimate,slip:estimate.period,actual:actual,confirmed:confirmed,notes:notes,
                history:store.book.history,sources:references,state:original == nil ? nil : state,parent:original?.id)
            if store.save({ $0.history.append(snapshot) }) { result = snapshot }
            else { problem = t("storage_error") }
        } catch { problem = t("invalid_input") }
    }
}
