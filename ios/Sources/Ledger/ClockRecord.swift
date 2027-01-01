import Foundation
struct ClockRecord: Codable {
    var job: UUID
    var start: Date
    var paused: Date?
    var seconds: TimeInterval = 0
    mutating func toggle(_ now: Date) throws {
        guard now >= (paused ?? start) else { throw Fault.invalid }
        if let paused { seconds += now.timeIntervalSince(paused); self.paused = nil }
        else { paused = now }
    }
    func finish(_ now: Date, rate: Decimal?) throws -> Shift {
        var copy = self
        if paused != nil { try copy.toggle(now) }
        guard copy.seconds.isFinite, (0...604800).contains(copy.seconds) else { throw Fault.invalid }
        var shift = Shift(job:job,start:start,end:now,rate:rate,completed:true)
        shift.unpaid = Int(copy.seconds / 60)
        try shift.validate()
        return shift
    }
}


