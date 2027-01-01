import Foundation

struct ShiftTemplate: Identifiable,Codable {
    var id = UUID()
    let name: String
    let example: Shift

    func occurrence(on day:Date, selection:Calendar = .current) throws -> Shift {
        try example.validate()
        guard let zone = TimeZone(identifier:example.zone) else { throw Fault.invalid }
        var local = selection
        local.timeZone = zone
        let target = selection.dateComponents([.year,.month,.day],from:day)
        let span = local.dateComponents([.day],from:local.startOfDay(for:example.start),to:local.startOfDay(for:example.end)).day ?? 0
        func transplant(_ source:Date,_ days:Int) throws -> Date {
            guard let origin = local.date(from:target),
                  let dest = local.date(byAdding:.day,value:days,to:origin) else { throw Fault.invalid }
            let match = local.dateComponents([.hour,.minute],from:source)
            let anchor = local.startOfDay(for:dest).addingTimeInterval(-1)
            guard let first = local.nextDate(after:anchor,matching:match,matchingPolicy:.strict,repeatedTimePolicy:.first),
                  local.isDate(first,inSameDayAs:dest),
                  first == local.nextDate(after:anchor,matching:match,matchingPolicy:.strict,repeatedTimePolicy:.last) else { throw Fault.invalid }
            return first
        }
        var shift = example
        shift.id = UUID()
        shift.start = try transplant(example.start,0)
        shift.end = try transplant(example.end,span)
        shift.completed = false
        shift.plannedStart = nil
        shift.plannedEnd = nil
        shift.bonus = 0
        shift.adjustment = 0
        shift.notes = ""
        try shift.validate()
        return shift
    }
}

struct Workload {
    let scheduled: Int
    let worked: Int
    let overtime: Int?
    let rest: Int?
    let run: Int
    let weekend: Int
    init(estimate:Estimate,shifts:[Shift],calendar:Calendar = .current) {
        let period = estimate.period
        let rule = estimate.allocation ?? .allocate_start
        scheduled = shifts.filter { !$0.completed && rule.contains($0,period:period) }
            .reduce(0) { $0 + $1.payable }
        let work = estimate.trail.map(\.shift)
        worked = work.reduce(0) { $0 + $1.payable }
        overtime = estimate.totals[.overtime_hours] == nil ? nil : estimate.trail.reduce(0) { $0 + ($1.overtimePaid ?? $1.shift.extra) }
        var latest: Date?
        var previous: Date?
        var longest = 0, streak = 0, weekends = 0
        var shortest: Int?
        for s in work {
            if let latest {
                let gap = Int(s.start.timeIntervalSince(latest)/60)
                shortest = min(shortest ?? Int.max,max(0,gap))
            }
            latest = max(s.end,latest ?? s.end)
            let day = calendar.startOfDay(for:s.start)
            if calendar.isDateInWeekend(day) { weekends += 1 }
            guard day != previous else { continue }
            let next = previous.flatMap { calendar.date(byAdding:.day,value:1,to:$0) }
            streak = next == day ? streak + 1 : 1
            longest = max(longest,streak)
            previous = day
        }
        run = longest
        weekend = weekends
        rest = shortest
    }
}
