import SwiftUI
import Speech
import AVFoundation
import UserNotifications

struct More: View {
    @Environment(Store.self) var store
    @Environment(Purchases.self) var access
    @State private var deleting = false
    @State private var pay = false
    var body: some View {
        List {
            Scope(dates:false)
            if let job = store.job {
                NavigationLink(t("edit") + " · " + job.name) { RateEditor(job:job) }
            }
            if access.active { NavigationLink(t("add_employer")) { Employer() } }
            else { Button(t("add_employer")) { pay = true } }
            NavigationLink(t("voice")) { VoicePanel() }
            Language()
            Button(t("premium")) { pay = true }
            Toggle(t("app_lock_enable"), isOn: Binding(
                get: { store.gate.enabled },
                set: { target in Task { await store.authenticate(target: target) } }
            )).disabled(store.gate.pending != nil)
            Text(t("local_first"))
            BackupPanel()
            Button(t("delete_all"),role:.destructive) { deleting = true }
        }.navigationTitle(t("more"))
        .sheet(isPresented:$pay) { Paywall() }
        .confirmationDialog(t("delete_all"),isPresented:$deleting) {
            Button(t("delete_all"),role:.destructive) {
                if store.save({ $0 = Book() }) {
                    UNUserNotificationCenter.current().removeAllPendingNotificationRequests()
                    UNUserNotificationCenter.current().removeAllDeliveredNotifications()
                    store.selected = nil
                    store.tab = 0
                }
            }
        } message: { Text(t("delete_all_note")) }
    }
}
@MainActor @Observable final class Voice {
    var text = ""
    var error = false
    var denied = false
    private var sessionID = UUID()
    private var sessionActive = false
    var supported: Bool {
        guard let recognizer = SFSpeechRecognizer(locale:locale) else { return false }
        return recognizer.isAvailable && recognizer.supportsOnDeviceRecognition
    }
    var listening = false
    private let engine = AVAudioEngine()
    private let speaker = AVSpeechSynthesizer()
    private var task: SFSpeechRecognitionTask?
    private var tapped = false
    private var timeout: Task<Void,Never>?
    var locale: Locale {
        let code = UserDefaults.standard.string(forKey:"language") ?? ""
        return code.isEmpty ? .current : Locale(identifier:code)
    }
    func stop() {
        sessionID = UUID()
        timeout?.cancel()
        task?.cancel()
        task = nil
        if tapped {
            engine.stop()
            engine.inputNode.removeTap(onBus:0)
            tapped = false
        }
        if sessionActive {
            sessionActive = false
            try? AVAudioSession.sharedInstance().setActive(false,options:.notifyOthersOnDeactivation)
        }
        listening = false
    }
    func start() async {
        stop()
        speaker.stopSpeaking(at:.immediate)
        error = false
        denied = false
        let token = sessionID
        guard supported else { error = true; return }
        let status = await withCheckedContinuation { c in SFSpeechRecognizer.requestAuthorization { c.resume(returning:$0) } }
        guard !Task.isCancelled, token == sessionID else { return }
        guard status == .authorized, await AVAudioApplication.requestRecordPermission() else { denied = true; return }
        guard !Task.isCancelled, token == sessionID, let recognizer = SFSpeechRecognizer(locale:locale), recognizer.isAvailable, recognizer.supportsOnDeviceRecognition else { error = true; return }
        guard !Task.isCancelled, !listening else { return }
        do {
            let session = AVAudioSession.sharedInstance()
            try session.setCategory(.record,mode:.measurement)
            try session.setActive(true)
            sessionActive = true
            text = ""
            let request = SFSpeechAudioBufferRecognitionRequest()
            request.requiresOnDeviceRecognition = true
            let node = engine.inputNode
            let format = node.outputFormat(forBus:0)
            guard format.sampleRate > 0, format.channelCount > 0 else { throw Fault.invalid }
            node.installTap(onBus:0,bufferSize:1024,format:format) { buffer,_ in request.append(buffer) }
            tapped = true
            try engine.start()
            listening = true
            task = recognizer.recognitionTask(with:request) { [weak self] result,err in
                Task { @MainActor in
                    guard let self, self.sessionID == token, self.listening else { return }
                    if let result { self.text = result.bestTranscription.formattedString }
                    if err != nil { self.error = true }
                    if err != nil || result?.isFinal == true { self.stop() }
                }
            }
            timeout = Task { try? await Task.sleep(for:.seconds(12)); if !Task.isCancelled { stop() } }
        } catch { stop(); self.error = true }
    }
    func silence() { speaker.stopSpeaking(at:.immediate) }
    func speak(_ answer:String) {
        stop()
        silence()
        let utterance = AVSpeechUtterance(string:answer)
        guard let voice = AVSpeechSynthesisVoice(language:locale.identifier.replacingOccurrences(of:"_",with:"-")) else { error = true; return }
        speaker.usesApplicationAudioSession = false
        utterance.voice = voice
        speaker.speak(utterance)
    }
}
struct VoicePanel: View {
    @Environment(Store.self) var store
    @State var voice = Voice()
    @State private var draft: Shift?
    @State private var unclear = false
    @AppStorage("speak") var speak = false
    @State private var recording: Task<Void,Never>?
    @Environment(\.scenePhase) private var phase
    @State private var answer = ""
    @State private var answeredText = ""
    @State private var timer = false
    @State private var unresolved = false
    var body: some View {
        Form {
            Text(t("voice_commands"))
            Text(t("voice_privacy"))
            Toggle(t("spoken_feedback"),isOn:$speak)
            TextField(t("voice"),text:$voice.text).accessibilityLabel(Text(t("voice"))).accessibilityIdentifier("voiceTranscript")
                .textInputAutocapitalization(.never).autocorrectionDisabled()
                .onChange(of:voice.text) { if voice.text != answeredText { answer = ""; unclear = false } }
                .onSubmit { execute() }
            if let job = store.job { Text(job.name + " · " + job.currency).font(.caption) }
            Text(t(voice.listening ? "voice_listening" : voice.supported ? "voice_ready" : "voice_unavailable"))
                .font(.footnote).accessibilityIdentifier("speechStatus")
            if voice.denied { Text(t("voice_permission")) }
            Button(t(voice.listening ? "cancel" : "start_listening")) {
                if voice.listening { recording?.cancel(); voice.stop() } else { recording?.cancel(); recording = Task { await voice.start() } }
            }
            Button(t("voice_execute"),action:execute).accessibilityIdentifier("runCommand")
            if !answer.isEmpty {
                Text(answer).font(.headline).accessibilityIdentifier("voiceAnswer")
                if speak { Button(t("voice_read")) { voice.speak(answer) } }
            }
            DisclosureGroup(t("voice_examples")) {
                let example = Assistant.tomorrow(in:voice.locale) + " 20:00–08:00"
                Button(example) { recording?.cancel(); voice.stop(); voice.text = example }
                ForEach(VoiceQuery.keys,id:\.self) { key in
                    Button(t(key)) { recording?.cancel(); voice.stop(); voice.text = t(key) }
                }
            }
            Section(t("assistant_request")) {
                Text(t("assistant_draft_help"))
                Text(t("assistant_review_note"))
                Button(t("add_shift"), action: reviewDraft)
                if unclear { Text(t("assistant_clarify")) }
            }
            if voice.error { Text(t("voice_fallback")) }
        }.sheet(item:$draft) { ShiftEditor(original:$0) }
        .sheet(isPresented:$timer) { NavigationStack { List { TimerPanel() } } }
        .sheet(isPresented:$unresolved) {
            NavigationStack {
                List {
                    let items = VoiceQuery.open(store.book.history,job:store.job?.id)
                    if items.isEmpty { Text(t("no_data")) }
                    ForEach(items) { item in
                        NavigationLink(item.estimate.period.range) { Evidence(item:item) }
                    }
                }.navigationTitle(t("voice_open"))
            }
        }
        .onReceive(NotificationCenter.default.publisher(for:AVAudioSession.interruptionNotification)) { note in
            guard let type = note.userInfo?[AVAudioSessionInterruptionTypeKey] as? UInt,
                  type == AVAudioSession.InterruptionType.began.rawValue else { return }
            if voice.listening { voice.error = true }
            recording?.cancel()
            voice.stop()
            voice.silence()
        }
        .onAppear { leaving = false }
        .onChange(of:speak) { if !speak { voice.silence() } }
        .onChange(of:phase) { if phase != .active { voice.silence() }
            if phase == .background || (phase != .active && voice.listening) { recording?.cancel(); voice.stop() } }
        .onDisappear { recording?.cancel(); voice.stop(); if !leaving { voice.silence() } }
    }
    @State private var leaving = false
    private func reviewDraft() {
        recording?.cancel()
        voice.stop()
        voice.silence()
        guard let job = store.job else { unclear = true; return }
        do {
            draft = try Assistant.draft(voice.text,job:job,zone:.current,today:.now,
                                         tomorrow:Assistant.tomorrow(in:voice.locale))
            unclear = false
        } catch { unclear = true }
    }

    private func execute() {
        recording?.cancel()
        voice.stop()
        voice.error = false
        voice.silence()
        answer = ""
        answeredText = voice.text
        guard let key = VoiceQuery.resolve(voice.text,labels:VoiceQuery.keys.map(t),locale:voice.locale) else { reviewDraft(); return }
        unclear = false
        if let index = VoiceQuery.tabs.firstIndex(of:key) {
            leaving = true
            if speak { voice.speak(t(key)) }
            store.tab = index
        } else if key == "voice_next" {
            answer = t(key) + " · " + (store.next?.start.formatted(.dateTime.weekday(.wide).day().month().year().hour().minute().locale(.payroll)) ?? t("no_data"))
        } else if key == "voice_open" {
            unresolved = true
        } else if key == "work_timer" {
            timer = true
        } else if let job = store.job {
            do {
                let summary = try VoiceQuery.summary(job:job,book:store.book.shifts,salaries:store.book.salaries ?? [],
                    month:key == "voice_month",now:.now,rounding:store.rounding,allocation:store.allocation)
                let value = key == "voice_month" ? job.money(summary.totals[.gross]) :
                    summary.trail.reduce(0) { $0 + $1.shift.payable }.formatted() + " " + t("minutes")
                answer = [t(key),summary.period.range,value == "—" ? t("voice_unknown") : value] .joined(separator:" · ")
                for warning in summary.warnings { answer += "\n" + t(warning) }
            } catch { unclear = true }
        }
    }
}
