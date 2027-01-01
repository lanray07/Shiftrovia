import Foundation

enum Fault: Error { case invalid, duplicate, mismatch, unconfirmed }
enum Field: String, Codable, CaseIterable {
    case regular_hours, overtime_hours, basic_pay, overtime_pay, allowances, bonuses, adjustments, gross, deductions, net
    var hours: Bool { self == .regular_hours || self == .overtime_hours }
    static let parts: [Field] = [.basic_pay,.overtime_pay,.allowances,.bonuses,.adjustments]
}
typealias Values = [Field: Decimal]
extension Decimal {
    func rounded(_ digits: Int, _ mode: Decimal.RoundingMode = .plain) -> Decimal {
        var copy = self, result = Decimal()
        NSDecimalRound(&result, &copy, digits, mode)
        return result
    }
    static func input(_ text: String, locale: Locale = .current) throws -> Decimal? {
        let raw = text.trimmingCharacters(in: .whitespacesAndNewlines)
        if raw.isEmpty { return nil }
        let separator = locale.decimalSeparator ?? "."
        guard raw.allSatisfy({ String($0) == separator || $0 == "-" ||
            ($0.unicodeScalars.count == 1 && $0.unicodeScalars.allSatisfy(CharacterSet.decimalDigits.contains)) }) else { throw Fault.invalid }
        let normalized = raw.map { c in c.wholeNumberValue.map(String.init) ?? String(c) }.joined()
            .replacingOccurrences(of: locale.decimalSeparator ?? ".", with: ".")
        guard normalized.range(of: #"^-?[0-9]{1,12}(\.[0-9]{1,8})?$"#, options: .regularExpression) != nil,
              let number = Decimal(string: normalized, locale: Locale(identifier: "en_US_POSIX")) else { throw Fault.invalid }
        return number
    }
}
struct Job: Identifiable, Codable, Equatable {
    var id = UUID()
    var name: String
    var currency: String
    var rate: Decimal?
    var digits: Int {
        // Some Foundation implementations cache the locale's default precision.
        switch currency {
        case "JPY","KRW","CLP","VND","ISK","XAF","XOF","XPF","BIF","DJF","GNF","KMF","PYG","RWF","UGX","VUV": return 0
        case "BHD","KWD","OMR","TND","JOD","LYD","IQD": return 3
        case "CLF","UYW": return 4
        default: return 2
        }
    }
}
struct Period: Codable, Equatable {
    var job: UUID
    var currency: String
    var from, until: Date // end exclusive, whole shift assigned by start
}
struct Shift: Identifiable, Codable, Equatable {
    var id = UUID()
    var job: UUID
    var start, end: Date
    var rate: Decimal?
    var zone = TimeZone.current.identifier
    var completed = false
    var unpaid = 0, paid = 0, overtime = 0
    var threshold: Int?
    var basis: ThresholdBasis?
    var breakOffset: Int?
    var plannedStart: Date?
    var plannedEnd: Date?
    var factor: Decimal = 1.5
    var fixed: Decimal = 0, hourly: Decimal = 0, bonus: Decimal = 0, adjustment: Decimal = 0
    var window: PremiumWindow?
    var fixedPay: Decimal?
    var notes = ""
    var duration: Int { Int(end.timeIntervalSince(start) / 60) }
    var payable: Int { duration - unpaid }
    var extra: Int { overtime > 0 ? overtime : max(0, payable - (threshold ?? payable)) }
    func validate() throws {
        guard end > start, end.timeIntervalSince(start) <= 604800, TimeZone(identifier: zone) != nil,
              (0...1000000).contains(threshold ?? 0),
              [paid,unpaid,overtime].allSatisfy({ (0...10080).contains($0) }),
              payable > 0, paid <= payable, extra <= payable, (0...max(0,payable)).contains(breakOffset ?? 0),
              [rate ?? 0, fixedPay ?? 0, fixed,hourly,bonus,factor].allSatisfy({ $0 >= 0 && $0 <= 999999999 }),
              abs(adjustment) <= 999999999, factor > 0, factor <= 100,
              fixedPay == nil || (overtime == 0 && threshold == nil) else { throw Fault.invalid }
    }
    func overlaps(_ other: Shift) -> Bool {
        id != other.id && start < other.end && other.start < end
    }
    func rotation(on: Int, off: Int, cycles: Int, calendar: Calendar) throws -> [Shift] {
        guard !completed, (1...90).contains(on), (0...90).contains(off), (1...52).contains(cycles) else { throw Fault.invalid }
        return try (0..<(on * cycles)).map { i in
            let days = i / on * (on + off) + i % on
            guard let a = calendar.date(byAdding: .day,value: days,to: start),
                  let b = calendar.date(byAdding: .day,value: days,to: end) else { throw Fault.invalid }
            var copy = self
            if i > 0 { copy.id = UUID() }
            copy.start = a
            copy.end = b
            try copy.validate()
            return copy
        }
    }
}
struct Line: Codable {
    let shift: Shift
    let eligibleMinutes: Int?
    var overtimePaid: Int?
    var priorWork: [UUID]?
    let values: Values
}
struct Salary: Codable {
    let period: Period
    let base: Decimal
    let extras: Bool
    let notes: String
    static func allocation(_ annual: Decimal, payments: Int, job: Job) throws -> Decimal {
        guard annual > 0, annual <= 999999999, (1...366).contains(payments) else { throw Fault.invalid }
        return (annual / Decimal(payments)).rounded(job.digits)
    }
}
enum Allocation: String,Codable,CaseIterable {
    case allocate_start, allocate_end
    func contains(_ shift:Shift,period:Period) -> Bool {
        guard shift.job == period.job else { return false }
        switch self {
        case .allocate_start: return shift.start >= period.from && shift.start < period.until
        case .allocate_end: return shift.end > period.from && shift.end <= period.until
        }
    }
}
struct Estimate: Codable {
    let allocation: Allocation?
    let rounding: Rounding?
    let weeklyConfirmed: Bool?
    let salary: Salary?
    let job: Job
    let period: Period
    let trail: [Line]
    let totals: Values
    let warnings: [String]

    init(_ job: Job, _ period: Period, _ shifts: [Shift], now: Date = .now, salary: Salary? = nil, rounding: Rounding = .round_half_up, weeklyConfirmed: Bool = false, allocation: Allocation = .allocate_start) throws {
        guard period.from < period.until, job.id == period.job, job.currency == period.currency,
              Locale.commonISOCurrencyCodes.contains(job.currency) else { throw Fault.mismatch }
        guard Set(shifts.map(\.id)).count == shifts.count else { throw Fault.duplicate }
        if let salary {
            guard salary.period == period, salary.base >= 0, salary.base <= 999999999,
                  salary.base == salary.base.rounded(job.digits) else { throw Fault.mismatch }
        }
        self.allocation = allocation
        self.rounding = rounding
        self.weeklyConfirmed = weeklyConfirmed
        self.salary = salary
        self.job = job
        self.period = period
        let scoped = shifts.filter { allocation.contains($0,period:period) }
        let work = scoped.filter(\.completed).sorted { $0.start < $1.start }
        var issues = [String]()
        if work.isEmpty && salary == nil { issues.append("no_completed_work") }
        if scoped.contains(where: { !$0.completed && $0.end <= now }) { issues.append("unconfirmed_shift") }
        if zip(work,work.dropFirst()).contains(where: { $0.overlaps($1) }) { issues.append("overlapping_work") }
        var lines = [Line]()
        var unknown = Set<Field>()
        var sums = Values()
        var periodPaid = 0
        let calendarRules = work.contains { $0.threshold != nil && $0.overtime == 0 && ($0.basis == .daily || $0.basis == .weekly) }
        let context = calendarRules ? shifts.filter { $0.job == job.id && $0.end > period.from.addingTimeInterval(-15*86400) && $0.start < period.until }.sorted { $0.start < $1.start } : []
        if !weeklyConfirmed && work.contains(where:{ $0.threshold != nil && $0.overtime == 0 && $0.basis == .weekly }) {
            issues.append("context_required")
        }
        for s in work {
            try s.validate()
            guard s.end <= now else { throw Fault.invalid }
            let allocation = try OvertimeAllocation.calculate(s,earlier:context,periodPaid:periodPaid)
            periodPaid += s.payable
            if allocation.uncertain && !issues.contains("incomplete_work") { issues.append("incomplete_work") }
            let base = Decimal(s.payable - allocation.count), ot = Decimal(allocation.count)
            let eligible = try s.window?.eligible(s,allocation:allocation) ?? s.payable
            var v: Values = [.regular_hours:base, .overtime_hours:ot, .allowances:s.fixed * 60 + s.hourly * Decimal(eligible),
                             .bonuses:s.bonus, .adjustments:s.adjustment]
            if salary != nil { v[.basic_pay] = 0 }
            else if let flat = s.fixedPay { v[.basic_pay] = flat * 60 }
            else if base == 0 || s.rate != nil { v[.basic_pay] = base * (s.rate ?? 0) }
            if ot == 0 || s.rate != nil { v[.overtime_pay] = ot * (s.rate ?? 0) * s.factor }
            if salary?.extras == false {
                v[.overtime_pay] = 0
                v[.allowances] = 0
            }
            for key in Field.parts + [.regular_hours,.overtime_hours] {
                if let amount = v[key] { sums[key,default:0] += amount }
                else { unknown.insert(key) }
            }
            let shown = v.mapValuesWithKey { k,n in
                k == .bonuses || k == .adjustments ? n : (n / 60).rounded(8)
            }
            lines.append(Line(shift:s,eligibleMinutes:eligible,overtimePaid:allocation.count,priorWork:allocation.prior,values:shown))
        }
        if let salary {
            for k in Field.parts where sums[k] == nil && !unknown.contains(k) { sums[k] = 0 }
            sums[.basic_pay] = salary.base * 60
        }
        if !unknown.isEmpty { issues.append("missing_rate") }
        var result = Values()
        for (key,n) in sums where !unknown.contains(key) {
            let amount = key == .bonuses || key == .adjustments ? n : n / 60
            result[key] = key.hours ? amount.rounded(8) : rounding.apply(amount,job.digits)
        }
        if issues.contains("incomplete_work") || issues.contains("context_required") {
            for k in [Field.regular_hours,.overtime_hours,.basic_pay,.overtime_pay,.allowances] { result[k] = nil }
        }
        if issues.isEmpty { result[.gross] = Field.parts.reduce(Decimal.zero) { $0 + result[$1,default:0] } }
        totals = result
        trail = lines
        warnings = issues
    }
}
private extension Dictionary {
    func mapValuesWithKey(_ f: (Key,Value) -> Value) -> Self {
        reduce(into: Self()) { $0[$1.key] = f($1.key,$1.value) }
    }
}

struct SourceReference: Codable, Equatable {
    let page: Int
    let confidence: Float?
}
enum ReviewState: String, Codable, CaseIterable {
    case outstanding, queried, resolved
}
struct Snapshot: Codable, Identifiable {
    let sources: [Field:SourceReference]?
    let reviewState: ReviewState?
    let parentID: UUID?
    let id: UUID
    let date: Date
    let version: Int
    let revision: Int
    let estimate: Estimate
    let actual: Values
    let differences: Values
    let residual: Decimal?
    let findings: [String]
    let status: String
    let notes: String

    init(_ e: Estimate, slip: Period, actual: Values, confirmed: Bool, notes: String = "", history: [Snapshot] = [], sources: [Field:SourceReference] = [:], state: ReviewState? = nil, parent: UUID? = nil) throws {
        guard slip == e.period else { throw Fault.mismatch }
        guard confirmed else { throw Fault.unconfirmed }
        for (key,n) in actual {
            guard (key == .adjustments || n >= 0), abs(n) <= 999999999999,
                  n == n.rounded(key.hours ? 8 : e.job.digits) else { throw Fault.invalid }
        }
        if let parent {
            guard history.contains(where:{ $0.id == parent && $0.estimate.period == slip }) else { throw Fault.mismatch }
        }
        guard sources.keys.allSatisfy({ actual[$0] != nil }),
              sources.values.allSatisfy({ (1...12).contains($0.page) && (0...1).contains($0.confidence ?? 1) }) else { throw Fault.invalid }
        self.sources = sources.isEmpty ? nil : sources
        self.parentID = parent
        self.reviewState = state
        id = UUID()
        date = .now
        version = 1
        revision = (history.filter { $0.estimate.period == slip }.map(\.revision).max() ?? 0) + 1
        self.notes = notes
        estimate = e
        self.actual = actual
        var delta = Values()
        for (key,n) in actual { if let expected = e.totals[key] { delta[key] = expected - n } }
        differences = delta
        var flags = e.warnings
        if actual[.gross] == nil { flags.append("missing_gross") }
        if (Field.parts + [.regular_hours,.overtime_hours]).contains(where: { actual[$0] == nil }) { flags.append("missing_breakdown") }
        var check = [String]()
        if let g = delta[.gross], g != 0 { check.append("gross_difference") }
        if delta.contains(where: { $0.key.hours && $0.value != 0 }) { check.append("hours_difference") }
        if Field.parts.contains(where: { delta[$0,default:0] != 0 }) { check.append("component_difference") }
        if let gross = actual[.gross], Field.parts.allSatisfy({ actual[$0] != nil }) {
            let gap = Field.parts.reduce(Decimal.zero) { $0 + actual[$1,default:0] } - gross
            residual = delta[.gross] == nil ? nil : gap
            if gap != 0 { check.append("components_mismatch") }
        } else { residual = nil }
        if let g = actual[.gross], let d = actual[.deductions], let n = actual[.net], g - d != n { check.append("net_mismatch") }
        findings = flags + check
        status = delta[.gross] == nil ? "incomplete" : !check.isEmpty ? "review" : flags.isEmpty ? "match" : "incomplete"
    }
}
