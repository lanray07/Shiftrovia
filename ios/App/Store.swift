import SwiftUI
import LocalAuthentication
import WidgetKit
import ActivityKit

struct Book: Codable {
    var schema = 1
    var templates: [ShiftTemplate]?
    var jobs = [Job]()
    var shifts = [Shift]()
    var history = [Snapshot]()
    var timer: ClockRecord?
    var salaries: [Salary]?
    var androidHistory: [AndroidRevision]?
    var events = [String:String]()
}
@MainActor @Observable final class Store {
    private(set) var book = Book()
    var selected: UUID? { didSet { weeklyConfirmed = false } }
    var allocation = Allocation.allocate_start { didSet { weeklyConfirmed = false } }
    var weeklyConfirmed = false
    var rounding = Rounding.round_half_up
    var from = Calendar.current.dateInterval(of:.month,for:.now)!.start { didSet { weeklyConfirmed = false } }
    var until = Calendar.current.dateInterval(of:.month,for:.now)!.end { didSet { weeklyConfirmed = false } }
    var message: String?
    var tab = 0
    var ready = false
    private(set) var gate = AccessGate(enabled: UserDefaults.standard.bool(forKey: "lock"))
    var unlocked: Bool { gate.isUnlocked }
    @ObservationIgnored private var authentication: LAContext?
    var job: Job? { book.jobs.first { $0.id == selected } ?? book.jobs.first }
    var period: Period? { job.map { Period(job:$0.id,currency:$0.currency,from:from,until:until) } }
    var estimate: Estimate? {
        guard let job, let period else { return nil }
        return try? Estimate(job,period,book.shifts,salary:book.salaries?.first { $0.period == period },rounding:rounding,weeklyConfirmed:weeklyConfirmed,allocation:allocation)
    }
    var shifts: [Shift] { book.shifts.filter { $0.job == job?.id }.sorted { $0.start < $1.start } }
    var next: Shift? { shifts.first { !$0.completed && $0.start >= .now } }
    var file: URL {
        #if DEBUG && targetEnvironment(simulator)
        if fixture { return URL.temporaryDirectory.appending(path:"Fictional.json") }
        #endif
        return URL.applicationSupportDirectory.appending(path:"Shiftrovia-v1.json")
    }
    init() {
        if gate.enabled { refreshApple(Book(), old: nil) }
        do {
            try FileManager.default.createDirectory(at:URL.applicationSupportDirectory,withIntermediateDirectories:true)
            #if DEBUG && targetEnvironment(simulator)
            if fixture {
                ready = true
                gate = AccessGate(enabled: false)
                if !ProcessInfo.processInfo.arguments.contains("-emptySetup") { seed() }
                return
            }
            #endif
            if FileManager.default.fileExists(atPath:file.path) {
                book = try JSONDecoder().decode(Book.self,from:Data(contentsOf:file))
                guard book.schema == 1 else { throw Fault.invalid }
            }
            ready = true
        } catch { message = t("storage_error") }
    }
    @discardableResult func save(_ change: (inout Book) -> Void) -> Bool {
        guard ready && unlocked else { return false }
        var copy = book
        change(&copy)
        do {
            var directory = file.deletingLastPathComponent()
            var flags = URLResourceValues()
            flags.isExcludedFromBackup = true
            if directory.standardizedFileURL == URL.applicationSupportDirectory.standardizedFileURL { try directory.setResourceValues(flags) }
            try JSONEncoder().encode(copy).write(to:file,options:[.atomic,.completeFileProtection])
            let old = book.timer
            if book.shifts != copy.shifts { weeklyConfirmed = false }
            book = copy
            refreshApple(copy,old:old)
            return true
        } catch { message = t("storage_error"); return false }
    }
    func background() {
        gate.background()
        authentication?.invalidate()
        authentication = nil
    }

    func authenticate(target: Bool? = nil) async {
        guard ready, let token = gate.begin(target: target) else { return }
        let context = LAContext()
        authentication = context
        var granted = false
        if context.canEvaluatePolicy(.deviceOwnerAuthentication, error: nil) {
            let reason = t(target == true ? "app_lock_enable" : "unlock")
            granted = (try? await context.evaluatePolicy(.deviceOwnerAuthentication, localizedReason: reason)) == true
        }
        guard gate.pending == token else { return }
        authentication = nil
        guard gate.complete(token, granted: granted) else {
            message = t("lock_unavailable")
            return
        }
        if target != nil {
            UserDefaults.standard.set(gate.enabled, forKey: "lock")
            refreshApple(book, old: nil)
        }
    }
}
extension Locale {
    static var payroll: Locale {
        let code = UserDefaults.standard.string(forKey:"language") ?? ""
        return code.isEmpty ? .current : Locale(identifier:code)
    }
}
extension Job {
    func money(_ amount: Decimal?) -> String {
        amount?.formatted(.currency(code:currency).locale(.payroll).precision(.fractionLength(digits))) ?? "—"
    }
}
extension Field {
    func display(_ value: Decimal?, _ job: Job) -> String {
        hours ? value?.formatted(.number.locale(.payroll).precision(.fractionLength(0...8))) ?? "—" : job.money(value)
    }
}
struct Input: View {
    let key: String
    @Binding var value: String
    init(_ key: String,_ value: Binding<String>) { self.key = key; _value = value }
    var body: some View {
        VStack(alignment:.leading) {
            Text(t(key)).font(.caption).foregroundStyle(.secondary).accessibilityHidden(true)
            TextField(t(key),text:$value).keyboardType(.numbersAndPunctuation).accessibilityLabel(Text(t(key))).accessibilityIdentifier(key)
        }
    }
}
