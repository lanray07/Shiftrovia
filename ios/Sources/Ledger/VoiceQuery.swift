import Foundation

enum VoiceQuery {
    static let tabs = ["nav_dashboard","calendar","earnings","payslips","more"]
    static let keys = tabs + ["voice_next","voice_week","voice_month","voice_open","work_timer"]

    static func resolve(_ input:String,labels:[String],locale:Locale) -> String? {
        guard labels.count == keys.count else { return nil }
        func normalize(_ value:String) -> String {
            value.trimmingCharacters(in:.whitespacesAndNewlines.union(.punctuationCharacters))
                .lowercased(with:locale).split(whereSeparator:\.isWhitespace).joined(separator:" ")
        }
        let name = normalize(input)
        guard !name.isEmpty, name != "—" else { return nil }
        var hits = Set(zip(keys,labels).filter { normalize($0.1) == name }.map { $0.0 })
        if locale.language.languageCode?.identifier == "en" {
            let phrases = ["how many hours have i worked this week":"voice_week",
                           "show my estimated earnings this month":"voice_month",
                           "show my unresolved payroll differences":"voice_open",
                           "compare my latest payslip":"payslips",
                           "start my shift":"work_timer","end my shift":"work_timer",
                           "start a break":"work_timer","end my break":"work_timer"]
            if let key = phrases[name] { hits.insert(key) }
        }
        return hits.count == 1 ? hits.first : nil
    }

    static func summary(job:Job,book:[Shift],salaries:[Salary],month:Bool,now:Date,
                        rounding:Rounding,allocation:Allocation,calendar:Calendar = .current) throws -> Estimate {
        guard let dates = calendar.dateInterval(of:month ? .month : .weekOfYear,for:now) else { throw Fault.invalid }
        let period = Period(job:job.id,currency:job.currency,from:dates.start,until:dates.end)
        return try Estimate(job,period,book,now:now,salary:salaries.first { $0.period == period },
                            rounding:rounding,allocation:allocation)
    }
    static func open(_ history:[Snapshot],job:UUID?) -> [Snapshot] {
        var seen = Set<DateInterval>()
        return history.reversed().filter {
            let p = $0.estimate.period
            guard p.job == job, p.until > p.from,
                  seen.insert(DateInterval(start:p.from,end:p.until)).inserted else { return false }
            return $0.reviewState != .resolved && $0.status != "match"
        }
    }
}
