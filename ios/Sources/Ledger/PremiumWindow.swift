import Foundation

struct PremiumWindow: Codable, Equatable {
    var start = 1320
    var end = 360
    var weekdays = Set(1...7)
    var includeOvertime = true
    var unpaidOffset: Int?

    static func minutes(_ input:String) throws -> Int {
        let parts = input.split(separator:":",omittingEmptySubsequences:false)
        guard parts.count == 2, parts[1].count == 2, let h = Int(parts[0]), let m = Int(parts[1]),
              (0..<24).contains(h), (0..<60).contains(m) else { throw Fault.invalid }
        return h * 60 + m
    }
    static func time(_ n:Int) -> String { String(format:"%02d:%02d",n/60,n%60) }

    func eligible(_ shift:Shift,allocation:OvertimeAllocation? = nil) throws -> Int {
        guard (0..<1440).contains(start),(0..<1440).contains(end),start != end,
              !weekdays.isEmpty, weekdays.isSubset(of:Set(1...7)),
              let zone = TimeZone(identifier:shift.zone) else { throw Fault.invalid }
        let unpaid = unpaidOffset ?? 0
        if shift.unpaid > 0 {
            guard unpaidOffset != nil, unpaid >= 0, unpaid <= shift.payable else { throw Fault.invalid }
        }
        var calendar = Calendar(identifier:.gregorian)
        calendar.timeZone = zone
        var count = 0, paid = 0
        for i in 0..<shift.duration {
            if shift.unpaid > 0 && (unpaid..<(unpaid + shift.unpaid)).contains(i) { continue }
            let isExtra = allocation?.paidIndices?.contains(paid) ?? (paid >= shift.payable - (allocation?.count ?? shift.extra))
            paid += 1
            if !includeOvertime && isExtra { continue }
            let instant = shift.start.addingTimeInterval(TimeInterval(i * 60))
            let c = calendar.dateComponents([.weekday,.hour,.minute],from:instant)
            guard let day = c.weekday, let h = c.hour, let m = c.minute else { throw Fault.invalid }
            let minute = h * 60 + m
            let inside = start < end ? (start..<end).contains(minute) : minute >= start || minute < end
            if inside && weekdays.contains(day) { count += 1 }
        }
        return count
    }
}
