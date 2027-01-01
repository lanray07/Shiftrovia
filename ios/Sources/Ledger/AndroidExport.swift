import Foundation

// Fail the entire import if any populated table or pay rule cannot be represented.
enum AndroidExport {
    typealias Row = [String:Any]
    static func read(_ data:Data) throws -> ([Job],[Shift]) {
        let result = try decode(data)
        guard result.salaries.isEmpty, result.history.isEmpty else { throw Fault.invalid }
        return (result.jobs,result.shifts)
    }
    static func decode(_ data:Data) throws -> (jobs:[Job],shifts:[Shift],salaries:[Salary],history:[AndroidRevision]) {
        guard let root = try JSONSerialization.jsonObject(with:data) as? Row,
              let version = root["version"] as? Int, (2...4).contains(version),
              let tables = root["tables"] as? [String:[Row]],
              let employers = tables["employers"], !employers.isEmpty,
              let records = tables["shifts"], (root["documents"] as? [Row])?.isEmpty == true,
              tables.values.reduce(0,{ $0 + $1.count }) <= 20000,
              tables.allSatisfy({ ["employers","shifts","salary_payments","payslip_revisions"].contains($0.key) || $0.value.isEmpty }) else { throw Fault.invalid }
        return try convert(employers,records,tables)
    }
    static func string(_ row:Row,_ key:String) throws -> String {
        guard let s = row[key] as? String,!s.isEmpty else { throw Fault.invalid }
        return s
    }
    static func number(_ row:Row,_ key:String) throws -> Decimal? {
            if row[key] == nil || row[key] is NSNull { return nil }
            return try Decimal.input(string(row,key),locale:Locale(identifier:"en_US_POSIX"))
        }
    static func convert(_ employers:[Row],_ records:[Row],_ tables:[String:[Row]]) throws -> (jobs:[Job],shifts:[Shift],salaries:[Salary],history:[AndroidRevision]) {
        func date(_ raw:String) throws -> Date {
            var value = String(raw.prefix { $0 != "[" })
            if value.count == 16 || ["Z","+","-"].contains(String(value.dropFirst(16).prefix(1))) {
                value.insert(contentsOf:":00",at:value.index(value.startIndex,offsetBy:16))
            }
            let result = try Date(value,strategy:.iso8601)
            if raw.contains("[") {
                let name = String(raw.drop(while:{$0 != "["}).dropFirst().dropLast())
                guard raw.hasSuffix("]"),let zone = TimeZone(identifier:name) else { throw Fault.invalid }
                let offset = zone.secondsFromGMT(for:result)
                let expected = String(format:"%@%02d:%02d",offset < 0 ? "-" : "+",abs(offset)/3600,abs(offset)%3600/60)
                guard value.hasSuffix(expected) || (offset == 0 && value.hasSuffix("Z")) else { throw Fault.invalid }
            }
            return result
        }
        var jobs = [Job](), shifts = [Shift]()
        for row in employers {
            guard let id = UUID(uuidString:try string(row,"id")), (row["archived"] as? Int) == 0 else { throw Fault.invalid }
            let job = try Job(id:id,name:string(row,"name"),currency:string(row,"currency"),rate:number(row,"rate"))
            guard Locale.commonISOCurrencyCodes.contains(job.currency), (job.rate ?? 0) >= 0 else { throw Fault.invalid }
            jobs.append(job)
        }
        for row in records {
            guard let payload = try JSONSerialization.jsonObject(with:Data(string(row,"payload").utf8)) as? Row,
                  let id = UUID(uuidString:try string(payload,"id")),id == UUID(uuidString:try string(row,"id")),
                  let jobID = UUID(uuidString:try string(payload,"employer")),jobID == UUID(uuidString:try string(row,"employerId")),
                  let job = jobs.first(where:{$0.id == jobID}), try string(payload,"currency") == job.currency,
                  try string(payload,"method") == "ELAPSED",
                  payload["job"] == nil || payload["job"] is NSNull,
                  let breaks = payload["breaks"] as? [Row], let overtime = payload["otMinutes"] as? Int,
                  let factor = try number(payload,"multiplier") else { throw Fault.invalid }
            let status = try string(payload,"status")
            let raw = try string(payload,"start")
            let zone = raw.split(separator:"[").dropFirst().first.map { String($0.dropLast()) } ?? "UTC"
            guard ["SCHEDULED","COMPLETED"].contains(status), raw.contains("[") || raw.hasSuffix("Z") else { throw Fault.invalid }
            var shift = try Shift(id:id,job:jobID,start:date(raw),end:date(string(payload,"end")),rate:number(payload,"rate"),zone:zone,completed:status == "COMPLETED")
            guard let end = payload["end"] as? String, raw.contains("[") ? end.hasSuffix("[\(zone)]") : end.hasSuffix("Z"),
                  shift.end.timeIntervalSince(shift.start).truncatingRemainder(dividingBy:60) == 0 else { throw Fault.invalid }
            shift.fixedPay = try number(payload,"fixedPayment")
            shift.overtime = overtime
            shift.factor = factor
            var intervals = [DateInterval]()
            for b in breaks {
                let a = try date(string(b,"start")), z = try date(string(b,"end"))
                guard a >= shift.start,z <= shift.end,z > a, z.timeIntervalSince(a) <= 604800,
                      let paid = b["paid"] as? Bool,!intervals.contains(where:{$0.start < z && $0.end > a}) else { throw Fault.invalid }
                intervals.append(DateInterval(start:a,end:z))
                let minutes = Int(z.timeIntervalSince(a)/60)
                guard z.timeIntervalSince(a) == Double(minutes*60), a.timeIntervalSince(shift.start).truncatingRemainder(dividingBy:60) == 0 else { throw Fault.invalid }
                if paid { shift.paid += minutes } else {
                    guard shift.breakOffset == nil else { throw Fault.invalid }
                    shift.breakOffset = Int(a.timeIntervalSince(shift.start)/60)
                    shift.unpaid += minutes
                }
            }
            try applyRules(payload,to:&shift)
            try shift.validate()
            if let window = shift.window { _ = try window.eligible(shift) }
            shifts.append(shift)
        }
        guard Set(jobs.map(\.id)).count == jobs.count, Set(shifts.map(\.id)).count == shifts.count else { throw Fault.duplicate }
        let salaries = try (tables["salary_payments"] ?? []).map { try salary($0,jobs) }
        let history = try (tables["payslip_revisions"] ?? []).map { try AndroidRevision($0,jobs) }
        try validate(history,jobs)
        return (jobs,shifts,salaries,history)
    }
}
