import Foundation

extension AndroidExport {
    static func applyRules(_ payload:Row,to shift:inout Shift) throws {
        guard let rules = payload["rules"] as? [Row], rules.count <= 1,
              let allowances = payload["allowances"] as? [Row], allowances.count <= 2 else { throw Fault.invalid }
        if let rule = rules.first {
            guard shift.overtime == 0, let after = rule["after"] as? Int, let factor = try number(rule,"multiplier"),
                  let basis = ThresholdBasis(rawValue:try string(rule,"threshold").lowercased()),basis != .shift_details else { throw Fault.invalid }
            shift.threshold = after
            shift.basis = basis
            shift.factor = factor
        }
        let names = ["SUNDAY","MONDAY","TUESDAY","WEDNESDAY","THURSDAY","FRIDAY","SATURDAY"]
        var kinds = Set<String>()
        for a in allowances {
            let kind = try string(a,"kind")
            guard kinds.insert(kind).inserted, let value = try number(a,"value"),
                  let include = a["includeOt"] as? Bool, let days = a["days"] as? [String], !days.isEmpty else { throw Fault.invalid }
            let weekdays = Set(days.compactMap { names.firstIndex(of:$0).map { $0 + 1 } })
            guard weekdays.count == days.count else { throw Fault.invalid }
            let all = weekdays.count == 7 && include && (a["start"] == nil || a["start"] is NSNull) && (a["end"] == nil || a["end"] is NSNull)
            if kind == "FIXED_SHIFT" && all { shift.fixed = value }
            else if kind == "PER_HOUR" {
                shift.hourly = value
                if !all {
                    func minute(_ raw:String) throws -> Int {
                        guard raw.range(of:#"^([01][0-9]|2[0-3]):[0-5][0-9]$"#,options:.regularExpression) != nil,
                              let h = Int(raw.prefix(2)),let m = Int(raw.suffix(2)) else { throw Fault.invalid }
                        return h*60+m
                    }
                    shift.window = try PremiumWindow(start:minute(string(a,"start")),end:minute(string(a,"end")),
                                                      weekdays:weekdays,includeOvertime:include,unpaidOffset:shift.breakOffset)
                }
            } else { throw Fault.invalid }
            if let label = a["label"] as? String,!label.isEmpty { shift.notes += (shift.notes.isEmpty ? "" : "\n") + label }
        }
    }

    static func period(_ row:Row,_ job:Job,_ zone:TimeZone) throws -> Period {
        var calendar = Calendar(identifier:.gregorian)
        calendar.timeZone = zone
        let formatter = DateFormatter()
        formatter.locale = Locale(identifier:"en_US_POSIX")
        formatter.calendar = calendar
        formatter.timeZone = zone
        formatter.dateFormat = "yyyy-MM-dd"
        func day(_ key:String) throws -> Date {
            let text = try string(row,key)
            guard let date = formatter.date(from:text),formatter.string(from:date) == text else { throw Fault.invalid }
            return date
        }
        let first = try day("start"), last = try day("end")
        guard first <= last, let until = calendar.date(byAdding:.day,value:1,to:last),
              try string(row,"currency") == job.currency, UUID(uuidString:try string(row,"employer")) == job.id else { throw Fault.invalid }
        return Period(job:job.id,currency:job.currency,from:first,until:until)
    }

    static func salary(_ row:Row,_ jobs:[Job]) throws -> Salary {
        guard let id = UUID(uuidString:try string(row,"employerId")),let job = jobs.first(where:{$0.id == id}),
              let payload = try JSONSerialization.jsonObject(with:Data(string(row,"payload").utf8)) as? Row,
              try string(payload,"id") == string(row,"id"),payload["confirmed"] as? Bool == true,
              payload["requiresNext"] as? Bool == false,let extras = payload["extras"] as? Bool,
              let base = try number(payload,"base"),try (number(payload,"bonus") ?? 0) == 0,
              try (number(payload,"adjustment") ?? 0) == 0,let notes = payload["notes"] as? String else { throw Fault.invalid }
        let period = try period(payload,job,.current)
        let salary = Salary(period:period,base:base,extras:extras,notes:notes)
        _ = try Estimate(job,period,[],salary:salary)
        return salary
    }
}
