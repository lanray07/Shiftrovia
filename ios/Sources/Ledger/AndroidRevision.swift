import Foundation

// Keep the original calculation and source snapshots alongside the read-only projection.
struct AndroidRevision: Codable, Identifiable, Equatable {
    let id, slip: UUID
    let revision: Int
    let period: Period
    let dates, notes: String
    let expected, actual: Values
    let difference: Decimal?
    let original: Data

    init(_ row:AndroidExport.Row,_ jobs:[Job]) throws {
        let string = AndroidExport.string
        func object(_ key:String) throws -> AndroidExport.Row {
            guard let result = try JSONSerialization.jsonObject(with:Data(string(row,key).utf8)) as? AndroidExport.Row else { throw Fault.invalid }
            return result
        }
        let pay = try object("slipJson"), estimate = try object("estimateJson"), comparison = try object("comparisonJson")
        guard let id = UUID(uuidString:try string(row,"id")),let slip = UUID(uuidString:try string(row,"payslipId")),
              let revision = row["revision"] as? Int, revision > 0, row["attachmentId"] == nil || row["attachmentId"] is NSNull,
              let employer = UUID(uuidString:try string(row,"employerId")),let job = jobs.first(where:{$0.id == employer}),
              let zone = TimeZone(identifier:try string(estimate,"zone")),
              UUID(uuidString:try string(pay,"id")) == slip, pay["confirmed"] as? Bool == true,
              let notes = pay["notes"] as? String,let rows = comparison["rows"] as? [AndroidExport.Row],
              let sources = try JSONSerialization.jsonObject(with:Data(string(row,"sourceJson").utf8)) as? [String],
              estimate["lines"] is [AndroidExport.Row],["MATCH","REVIEW","INCOMPLETE","BLOCKED"].contains(try string(comparison,"status"))
              else { throw Fault.invalid }
        for source in sources {
            guard let shift = try JSONSerialization.jsonObject(with:Data(source.utf8)) as? AndroidExport.Row,
                  UUID(uuidString:try string(shift,"employer")) == employer,try string(shift,"currency") == job.currency else { throw Fault.invalid }
        }
        let p = try AndroidExport.period(pay,job,zone)
        guard try AndroidExport.period(estimate,job,zone) == p else { throw Fault.mismatch }
        let aliases:[Field:String] = [.regular_hours:"regularHours",.overtime_hours:"overtimeHours",.basic_pay:"basic",.overtime_pay:"ot"]
        var seen = Set<Field>(), actual = Values(), expected = Values()
        for line in rows {
            guard let field = Field(rawValue:try string(line,"key")),seen.insert(field).inserted,
                  line["monetary"] as? Bool == !field.hours else { throw Fault.invalid }
            actual[field] = try AndroidExport.number(line,"actual")
            expected[field] = try AndroidExport.number(line,"expected")
            guard try AndroidExport.number(pay,aliases[field] ?? field.rawValue) == actual[field] else { throw Fault.mismatch }
        }
        guard seen.count == Field.allCases.count else { throw Fault.invalid }
        difference = try AndroidExport.number(comparison,"difference")
        if let delta = difference {
            guard let a = actual[.gross],let e = expected[.gross],e-a == delta else { throw Fault.mismatch }
        }
        self.id = id
        self.slip = slip
        self.revision = revision
        self.period = p
        self.dates = try string(pay,"start") + " – " + string(pay,"end")
        self.notes = notes
        self.actual = actual
        self.expected = expected
        original = try JSONSerialization.data(withJSONObject:row,options:.sortedKeys)
    }
}

extension AndroidExport {
    static func validate(_ history:[AndroidRevision],_ jobs:[Job]) throws {
        var ids = Set<UUID>(), versions = Set<String>()
        for item in history {
            guard ids.insert(item.id).inserted,versions.insert("\(item.slip):\(item.revision)").inserted else { throw Fault.duplicate }
            guard let row = try JSONSerialization.jsonObject(with:item.original) as? Row,
                  try AndroidRevision(row,jobs) == item else { throw Fault.mismatch }
        }
    }
}
