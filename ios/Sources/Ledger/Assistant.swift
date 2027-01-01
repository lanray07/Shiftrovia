import Foundation

enum Assistant {
    static func tomorrow(in locale:Locale) -> String {
        // The bare Hindi word कल can also mean yesterday.
        let words = ["en":"tomorrow","fr":"demain","es":"mañana","de":"morgen",
                     "it":"domani","pt":"amanhã","nl":"morgen","pl":"jutro","sv":"imorgon",
                     "ar":"غدا","ja":"明日","ko":"내일","tr":"yarın","id":"besok","zh":"明天",
                     "hi":"आने वाला कल"]
        return words[locale.language.languageCode?.identifier ?? "en"] ?? "tomorrow"
    }

    // Only a date and two explicit times form a draft. Never persist the command.
    static func draft(_ input:String, job:Job, zone:TimeZone, today:Date, tomorrow:String) throws -> Shift {
        var calendar = Calendar(identifier:.gregorian)
        calendar.timeZone = zone
        guard input.utf8.count <= 512 else { throw Fault.invalid }
        let words = normalize(input)
        let relative = NSRegularExpression.escapedPattern(for:normalize(tomorrow))
        // Match the entire instruction. Never discard an employer, rate or break.
        let time = #"([0-9]{1,2}(?::[0-9]{2})?) *(am|pm)?"#
        let pattern = #"^(?:add (?:a )?(?:night )?shift )?("# + relative
            + #"|[0-9]{4}-[0-9]{2}-[0-9]{2}),? (?:from )?"# + time
            + #"(?: *- *| (?:to |until )?)"# + time + #"\.?$"#
        let regex = try NSRegularExpression(pattern:pattern)
        guard let match = regex.firstMatch(in:words,range:NSRange(words.startIndex...,in:words)) else { throw Fault.invalid }
        func part(_ index:Int) -> String {
            guard let range = Range(match.range(at:index),in:words) else { return "" }
            return String(words[range])
        }
        guard part(3).isEmpty == part(5).isEmpty else { throw Fault.invalid }
        let a = try minutes(part(2),part(3)), b = try minutes(part(4),part(5))
        let date = part(1)
        if words.contains("night shift "), a < b, a >= 360, b <= 1080 {
            throw Fault.invalid
        }
        let day: Date
        if date == normalize(tomorrow) {
            guard let next = calendar.date(byAdding:.day,value:1,to:today) else { throw Fault.invalid }
            day = calendar.startOfDay(for:next)
        } else {
            let c = date.split(separator:"-")
            guard c.count == 3, c[0].count == 4, let year = Int(c[0]), let month = Int(c[1]), let d = Int(c[2]),
                  (1900...2200).contains(year),
                  let parsed = calendar.date(from:DateComponents(year:year,month:month,day:d)),
                  calendar.component(.month,from:parsed) == month,calendar.component(.day,from:parsed) == d else { throw Fault.invalid }
            day = parsed
        }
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

    private static func normalize(_ input:String) -> String {
        let digits = input.lowercased().unicodeScalars.map { scalar -> String in
            if scalar.properties.numericType == .decimal, let n = scalar.properties.numericValue {
                return String(Int(n))
            }
            return String(scalar)
        }.joined()
        var text = digits.split(whereSeparator:\.isWhitespace).joined(separator:" ")
        for (phrase,replacement) in [("غدًا","غدا"),("غداً","غدا"),("：",":"),("–","-"),("—","-"),("a.m.","am"),("p.m.","pm"),
                                     (" in the evening"," pm"),(" in the morning"," am"),(" in the afternoon"," pm")] {
            text = text.replacingOccurrences(of:phrase,with:replacement)
        }
        let hours = ["one","two","three","four","five","six","seven","eight","nine","ten","eleven","twelve"]
        return text.split(separator:" ").map { word in
            hours.firstIndex(of:String(word)).map { String($0+1) } ?? String(word)
        }.joined(separator:" ")
    }

    private static func minutes(_ value:String,_ suffix:String) throws -> Int {
        if suffix.isEmpty { return try PremiumWindow.minutes(value) }
        let minutes = try PremiumWindow.minutes(value.contains(":") ? value : value + ":00")
        guard (1...12).contains(minutes / 60) else { throw Fault.invalid }
        return minutes % 720 + (suffix == "pm" ? 720 : 0)
    }
}
