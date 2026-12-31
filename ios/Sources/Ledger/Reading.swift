import Foundation

// Only label/value pairs. Never guess a column, currency, or an ambiguous separator.
enum Reading {
    static func suggestions(_ text: String, labels: [Field:String], locale: Locale) -> Values {
        let lower = text.lowercased()
        if ["ytd","year to date","year-to-date","cumulative"].contains(where: lower.contains) { return [:] }
        var values = Values(), seen = Set<Field>()
        for line in lower.components(separatedBy:.newlines) {
            let parts = line.split(whereSeparator: { $0 == ":" || $0.isWhitespace })
            guard let last = parts.last, parts.count > 1 else { continue }
            let matches = labels.filter { $0.value.lowercased() == parts.dropLast().joined(separator:" ") }
            guard matches.count == 1, let key = matches.first?.key else { continue }
            if !seen.insert(key).inserted { values[key] = nil; continue }
            guard !last.contains(","), !last.contains(".") || locale.decimalSeparator == ".",
                  last.split(separator:".").count == 1 || last.split(separator:".").last?.count != 3,
                  let x = try? Decimal.input(String(last),locale:locale) else { continue }
            values[key] = x
        }
        return values
    }
}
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
