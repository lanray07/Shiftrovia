import Foundation

enum ThresholdBasis: String, Codable, CaseIterable {
    case shift_details, daily, weekly, pay_period
}
enum Rounding: String, Codable, CaseIterable {
    case round_half_up, round_half_even, round_down
    func apply(_ amount:Decimal,_ digits:Int) -> Decimal {
        switch self {
        case .round_half_up: return amount.rounded(digits)
        case .round_half_even: return amount.rounded(digits,.bankers)
        case .round_down: return amount.rounded(digits,amount < 0 ? .up : .down)
        }
    }
}

// The original shift retains its rule. Only the estimate stores the computed result.
struct OvertimeAllocation {
    let count: Int
    let paidIndices: Set<Int>?
    let prior: [UUID]
    var uncertain = false

    static func calculate(_ s:Shift, earlier:[Shift], periodPaid:Int) throws -> Self {
        guard let threshold = s.threshold, s.overtime == 0 else {
            return Self(count:s.extra,paidIndices:nil,prior:[])
        }
        let basis = s.basis ?? .shift_details
        if basis == .shift_details { return Self(count:s.extra,paidIndices:nil,prior:[]) }
        if basis == .pay_period {
            return Self(count:max(0,s.payable - max(0,threshold-periodPaid)),paidIndices:nil,prior:[])
        }
        guard let zone = TimeZone(identifier:s.zone) else { throw Fault.invalid }
        var cal = Calendar(identifier:.iso8601)
        cal.timeZone = zone
        cal.firstWeekday = 2
        let unit: Calendar.Component = basis == .weekly ? .weekOfYear : .day
        guard let interval = cal.dateInterval(of:unit,for:s.start) else { throw Fault.invalid }
        let context = earlier.filter { $0.job == s.job && $0.end > interval.start && $0.start < s.start }
        let confirmed = context.filter(\.completed)
        var uncertain = context.contains { !$0.completed || $0.end > s.start }
        if zip(confirmed,confirmed.dropFirst()).contains(where:{ $0.overlaps($1) }) { uncertain = true }
        var prior = 0
        for previous in confirmed {
            try previous.validate()
            let raw = previous.paidBefore(interval.start)
            if raw == nil { uncertain = true }
            prior += previous.payable - (raw ?? 0)
        }
        var selected = Set<Int>()
        var current = interval
        var paid = 0
        while paid < s.payable {
            let boundary = s.paidBefore(current.end)
            if boundary == nil { uncertain = true; break }
            let end = boundary ?? paid
            let first = paid + max(0,threshold - prior)
            if end > first { selected.formUnion(first..<end) }
            paid = end
            prior = 0
            if paid < s.payable {
                guard let next = cal.dateInterval(of:unit,for:current.end), next.end > current.end else { throw Fault.invalid }
                current = next
            }
        }
        return Self(count:selected.count,paidIndices:selected,prior:confirmed.map(\.id),uncertain:uncertain)
    }
}

extension Shift {
    func paidBefore(_ date:Date) -> Int? {
        if date <= start { return 0 }
        if date >= end { return payable }
        let elapsed = min(duration,Int(ceil(date.timeIntervalSince(start)/60)))
        if unpaid == 0 { return elapsed }
        guard let offset = window?.unpaidOffset ?? breakOffset, (0...payable).contains(offset) else { return nil }
        return elapsed - min(unpaid,max(0,elapsed-offset))
    }
}
