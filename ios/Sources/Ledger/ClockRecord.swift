import Foundation
struct ClockRecord: Codable {
    var job: UUID
    var start: Date
    var paused: Date?
    var seconds: TimeInterval = 0
    // A completed break cannot overlap the current pause or predate the shift.
    func validateHistory(at now: Date) throws {
        let cutoff = paused ?? now
        guard start <= cutoff, cutoff <= now, seconds.isFinite,
              seconds >= 0, seconds <= cutoff.timeIntervalSince(start),
              now.timeIntervalSince(start).isFinite else { throw Fault.invalid }
    }

    // An abandoned timer must not prevent restoring the rest of a valid backup.
    func validate(at now: Date) throws {
        try validateHistory(at: now)
        guard now.timeIntervalSince(start) <= 604800 else { throw Fault.invalid }
    }

    func workedSeconds(at now: Date) throws -> TimeInterval {
        try validate(at: now)
        return (paused ?? now).timeIntervalSince(start) - seconds
    }

    mutating func toggle(_ now: Date) throws {
        try validate(at: now)
        if let paused { seconds += now.timeIntervalSince(paused); self.paused = nil }
        else { paused = now }
    }
    func finish(_ now: Date, rate: Decimal?) throws -> Shift {
        try validate(at: now)
        var copy = self
        if paused != nil { try copy.toggle(now) }
        guard copy.seconds.isFinite, (0...604800).contains(copy.seconds) else { throw Fault.invalid }
        var shift = Shift(job:job,start:start,end:now,rate:rate,completed:true)
        shift.unpaid = Int(copy.seconds / 60)
        try shift.validate()
        return shift
    }
}


