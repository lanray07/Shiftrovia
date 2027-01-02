#if SHIFTROVIA_DEVICE_CHECKS && os(iOS) && !targetEnvironment(simulator)
import UIKit
import PDFKit
import VisionKit
import StoreKit
import AVFoundation

// Only compiled into the encrypted development IPA. No payroll, receipt or audio is exported.
@MainActor enum DeviceChecks {
    private static var running = false
    private static var scan: String?

    static func run() async {
        guard !running else { return }
        running = true
        defer { running = false }
        let voice = Voice()
        let locale = voice.locale
        let commands = VoiceQuery.keys.map(t)
        let recognized = zip(VoiceQuery.keys, commands).allSatisfy { key, label in
            VoiceQuery.resolve(label, labels: commands, locale: locale) == key
        }
        var results = [
            "build": Bundle.main.infoDictionary?["CFBundleVersion"] as? String ?? "unknown",
            "commands": String(recognized),
            "offlineSpeechAvailable": String(voice.supported),
            "synthesisVoiceAvailable": String(AVSpeechSynthesisVoice(language: locale.identifier.replacingOccurrences(of: "_", with: "-")) != nil),
            "documentCameraSupported": String(VNDocumentCameraViewController.isSupported),
            "voiceOverRunning": String(UIAccessibility.isVoiceOverRunning)
        ]
        let file = URL.documentsDirectory.appendingPathComponent("ShiftroviaDeviceChecks.json")
        func save() {
            try? JSONEncoder().encode(results).write(to: file, options: [.atomic, .completeFileProtection])
        }
        save()
        if scan == nil {
            let image = sample()
            scan = await Task.detached { compare(image) }.value
        }
        results["scan"] = scan
        save()
        let store = Purchases()
        await store.load()
        results["lifetimeProduct"] = String(store.product != nil)
        results["price"] = store.product?.displayPrice ?? "unavailable"
        save()
        await store.refresh()
        results["premiumActive"] = String(store.active)
        switch await StoreKit.Transaction.latest(for: store.sku) {
        case .verified(let transaction):
            results["transaction"] = transaction.environment == .sandbox ? "verifiedSandbox" : "otherEnvironment"
            results["revoked"] = String(transaction.revocationDate != nil)
        case .unverified: results["transaction"] = "unverified"
        case nil: results["transaction"] = "none"
        }
        save()
    }

    private static func sample() -> Data {
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        format.opaque = true
        let renderer = UIGraphicsImageRenderer(size: CGSize(width: 1200, height: 900), format: format)
        let image = renderer.image { context in
            UIColor.white.setFill()
            context.fill(CGRect(x: 0, y: 0, width: 1200, height: 900))
            let rows = ["Harbour Studio", "Current period", "Basic pay: 1600.00", "Overtime pay: 30.00",
                        "Allowances: 160.00", "Gross pay: 1790.00", "Year to date", "Gross pay: 9600.00"]
            for (index, row) in rows.enumerated() {
                (row as NSString).draw(at: CGPoint(x: 90, y: 50 + index * 98),
                    withAttributes: [.font: UIFont.systemFont(ofSize: 45), .foregroundColor: UIColor.black])
            }
        }
        let document = PDFDocument()
        guard let page = PDFPage(image: image) else { return Data() }
        document.insert(page, at: 0)
        return document.dataRepresentation() ?? Data()
    }

    nonisolated private static func compare(_ data: Data) -> String {
        do {
            let doc = try SlipReader.read(data, language: "en-US")
            guard doc.lines.contains(where: { $0.confidence != nil }) else { return "noVisionLines" }
            let job = Job(name: "Harbour Studio", currency: "GBP", rate: 20)
            let reading = Reading(lines: doc.lines, labels: [:], job: job, locale: Locale(identifier: "en_GB"))
            let actual = reading.suggestions
            guard actual[.gross] == 1790, reading.excluded > 0 else { return "grossOrYTD" }
            guard actual[.basic_pay] == 1600, actual[.overtime_pay] == 30, actual[.allowances] == 160,
                  actual[.net] == nil else { return "breakdown" }
            let day = Date(timeIntervalSince1970: 1704139200)
            let period = Period(job: job.id, currency: job.currency, from: day, until: day.addingTimeInterval(86400))
            var shift = Shift(job: job.id, start: day, end: day.addingTimeInterval(28800), rate: nil, completed: true)
            shift.fixedPay = 1850
            let estimate = try Estimate(job, period, [shift])
            let snapshot = try Snapshot(estimate, slip: period, actual: actual, confirmed: true)
            return snapshot.differences[.gross] == 60 ? "passed" : "comparison"
        } catch { return "readerOrCalculationError" }
    }
}
#endif
