import Foundation
import XCTest
@testable import Ledger

final class AndroidArchiveTests:XCTestCase {
    typealias Row = AndroidExport.Row
    let employer = UUID().uuidString
    let slip = UUID().uuidString
    func fixture(delta:String = "10", copies:Int = 1) throws -> Data {
        func json(_ row:Row) throws -> String { String(decoding:try JSONSerialization.data(withJSONObject:row),as:UTF8.self) }
        let job:Row = ["id":employer,"archived":0,"currency":"GBP","name":"Test"]
        let period:Row = ["employer":employer,"currency":"GBP","start":"2025-01-01","end":"2025-01-31"]
        var salary = period
        salary["id"] = UUID().uuidString
        salary["base"] = "2000"
        salary["confirmed"] = true
        salary["extras"] = false
        salary["notes"] = "January"
        salary["requiresNext"] = false
        let payment:Row = ["employerId":employer,"id":salary["id"]!,"payload":try json(salary)]
        var pay = period
        pay["id"] = slip
        pay["confirmed"] = true
        pay["notes"] = "Original"
        pay["gross"] = "1990"
        pay["allowances"] = "0"
        var estimate = period
        estimate["zone"] = "Europe/London"
        estimate["lines"] = []
        let rows = Field.allCases.map { field -> Row in
            var line:Row = ["key":field.rawValue,"monetary":!field.hours]
            if field == .gross { line["expected"] = "2000";line["actual"] = "1990" }
            if field == .allowances { line["actual"] = "0" }
            return line
        }
        let revision:Row = ["employerId":employer,"payslipId":slip,"revision":1,"id":UUID().uuidString,
                            "slipJson":try json(pay),"sourceJson":"[]","estimateJson":try json(estimate),
                            "comparisonJson":try json(["rows":rows,"status":"REVIEW","difference":delta])]
        let tables:Row = ["employers":[job],"salary_payments":[payment],"payslip_revisions":Array(repeating:revision,count:copies),"shifts":[]]
        return try JSONSerialization.data(withJSONObject:["version":4,"tables":tables,"documents":[]] as Row)
    }

    func testPreserveSalaryAndEvidence() throws {
        let result = try AndroidExport.decode(fixture())
        XCTAssertEqual(result.salaries.first?.base,2000)
        let item = try XCTUnwrap(result.history.first)
        XCTAssertEqual(item.actual[.allowances],0)
        XCTAssertNil(item.actual[.net])
        XCTAssertEqual(item.difference,10)
        let restored = try JSONDecoder().decode(AndroidRevision.self,from:JSONEncoder().encode(item))
        try AndroidExport.validate([restored],result.jobs)
        XCTAssertEqual(restored,item)
    }

    func testRejectInconsistentOrDuplicateEvidence() throws {
        XCTAssertThrowsError(try AndroidExport.decode(fixture(delta:"-10")))
        XCTAssertThrowsError(try AndroidExport.decode(fixture(copies:2)))
    }

    func testPremiumExcludesUnpaidTime() throws {
        let start = Date(timeIntervalSince1970:0)
        var shift = Shift(job:UUID(),start:start,end:start.addingTimeInterval(28800),rate:20,zone:"UTC",unpaid:30,breakOffset:120)
        var allowance:Row = ["kind":"PER_HOUR","value":"2","start":"00:00","end":"06:00","days":["THURSDAY"],"includeOt":true]
        try AndroidExport.applyRules(["rules":[],"allowances":[allowance]],to:&shift)
        XCTAssertEqual(try shift.window?.eligible(shift),330)
        allowance["kind"] = "PERCENT_BASE"
        XCTAssertThrowsError(try AndroidExport.applyRules(["rules":[],"allowances":[allowance]],to:&shift))
    }
}
