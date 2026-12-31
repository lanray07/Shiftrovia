import Foundation

enum Assistant {
    // Only a date and two explicit times form a draft. Never persist the command.
    static func draft(_ input:String, job:Job, zone:TimeZone, today:Date, tomorrow:String) throws -> Shift {
        var calendar = Calendar(identifier:.gregorian)
        calendar.timeZone = zone
        let parts = input.lowercased().split(whereSeparator:\.isWhitespace).map(String.init)
        let dates = parts.filter { $0.contains("-") || $0 == tomorrow.lowercased() }
        let times = parts.filter { $0.contains(":") }
        guard dates.count == 1, times.count == 2 else { throw Fault.invalid }
        let day: Date
        if dates[0] == tomorrow.lowercased() {
            guard let next = calendar.date(byAdding:.day,value:1,to:today) else { throw Fault.invalid }
            day = calendar.startOfDay(for:next)
        } else {
            let c = dates[0].split(separator:"-")
            guard c.count == 3, c[0].count == 4, let year = Int(c[0]), let month = Int(c[1]), let d = Int(c[2]),
                  (1900...2200).contains(year),
                  let parsed = calendar.date(from:DateComponents(year:year,month:month,day:d)),
                  calendar.component(.month,from:parsed) == month,calendar.component(.day,from:parsed) == d else { throw Fault.invalid }
            day = parsed
        }
        let a = try PremiumWindow.minutes(times[0]), b = try PremiumWindow.minutes(times[1])
        guard a != b, let endDay = calendar.date(byAdding:.day,value:b < a ? 1 : 0,to:day) else { throw Fault.invalid }
        func instant(_ day:Date,_ n:Int) throws -> Date {
            let c = DateComponents(hour:n/60,minute:n%60,second:0)
            let anchor = day.addingTimeInterval(-1)
            guard let first = calendar.nextDate(after:anchor,matching:c,matchingPolicy:.strict,repeatedTimePolicy:.first),
                  let last = calendar.nextDate(after:anchor,matching:c,matchingPolicy:.strict,repeatedTimePolicy:.last),
                  calendar.isDate(first,inSameDayAs:day),first == last else { throw Fault.invalid }
            return first
        }
        return try Shift(job:job.id,start:instant(day,a),end:instant(endDay,b),rate:job.rate,zone:zone.identifier)
    }
}
