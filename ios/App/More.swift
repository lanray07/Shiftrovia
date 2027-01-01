import SwiftUI
import Speech
import AVFoundation
import UserNotifications

struct More: View {
    @Environment(Store.self) var store
    @Environment(Purchases.self) var access
    @AppStorage("lock") var lock = false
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
            Toggle(t("app_lock_enable"),isOn:$lock)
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
        timeout?.cancel()
        task?.cancel()
        task = nil
        if tapped {
            engine.stop()
            engine.inputNode.removeTap(onBus:0)
            tapped = false
            try? AVAudioSession.sharedInstance().setActive(false,options:.notifyOthersOnDeactivation)
        }
        listening = false
    }
    func start() async {
        error = false
        let status = await withCheckedContinuation { c in SFSpeechRecognizer.requestAuthorization { c.resume(returning:$0) } }
        guard status == .authorized, await AVAudioApplication.requestRecordPermission(),
              let recognizer = SFSpeechRecognizer(locale:locale), recognizer.isAvailable, recognizer.supportsOnDeviceRecognition else { error = true; return }
        guard !Task.isCancelled, !listening else { return }
        do {
            let session = AVAudioSession.sharedInstance()
            try session.setCategory(.record,mode:.measurement)
            try session.setActive(true)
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
                    guard let self, self.listening else { return }
                    if let result { self.text = result.bestTranscription.formattedString }
                    if err != nil || result?.isFinal == true { self.stop() }
                }
            }
            timeout = Task { try? await Task.sleep(for:.seconds(12)); if !Task.isCancelled { stop() } }
        } catch { stop(); self.error = true }
    }
    func speak() {
        let utterance = AVSpeechUtterance(string:text)
        guard let voice = AVSpeechSynthesisVoice(language:locale.identifier.replacingOccurrences(of:"_",with:"-")) else { error = true; return }
        try? AVAudioSession.sharedInstance().setCategory(.playback)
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
    var body: some View {
        Form {
            Text(t("voice_commands"))
            Text(t("voice_privacy"))
            Toggle(t("spoken_feedback"),isOn:$speak)
            TextField(t("voice"),text:$voice.text)
            Button(t(voice.listening ? "cancel" : "start_listening")) {
                if voice.listening { voice.stop() } else { recording?.cancel(); recording = Task { await voice.start() } }
            }
            Button(t("voice_done")) {
                voice.stop()
                let options = ["nav_dashboard","calendar","earnings","payslips","more"].map(t)
                if let index = options.firstIndex(where:{ $0.localizedCaseInsensitiveCompare(voice.text.trimmingCharacters(in:.punctuationCharacters.union(.whitespacesAndNewlines))) == .orderedSame }) {
                    if speak { voice.speak() }
                    store.tab = index
                } else { voice.error = true }
            }
            Section(t("assistant_request")) {
                Text(t("assistant_draft_help"))
                Text(t("assistant_review_note"))
                Button(t("add_shift")) {
                    voice.stop()
                    let words = ["en":"tomorrow","fr":"demain","es":"mañana","de":"morgen","it":"domani","pt":"amanhã","nl":"morgen","pl":"jutro","sv":"imorgon","ar":"غدًا","ja":"明日","ko":"내일","tr":"yarın","id":"besok","zh":"明天"]
                    let word = words[voice.locale.language.languageCode?.identifier ?? "en"] ?? "tomorrow"
                    if let job = store.job {
                        do {
                            draft = try Assistant.draft(voice.text,job:job,zone:.current,today:.now,tomorrow:word)
                            unclear = false
                        } catch { unclear = true }
                    }
                }
                if unclear { Text(t("assistant_clarify")) }
            }
            if voice.error { Text(t("voice_fallback")) }
        }.sheet(item:$draft) { ShiftEditor(original:$0) }
        .onDisappear { recording?.cancel(); voice.stop() }
    }
}
