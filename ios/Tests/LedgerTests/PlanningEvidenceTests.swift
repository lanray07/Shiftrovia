import Foundation
import XCTest
@testable import Ledger
final class PlanningEvidenceTests:XCTestCase {
    let job = Job(name:"Clinic",currency:"GBP",rate:18)
    let start = Date(timeIntervalSince1970:1704139200)
    var utc: Calendar {
        var calendar = Calendar(identifier:.iso8601)
        calendar.timeZone = TimeZone(secondsFromGMT:0)!
        return calendar
    }
    func testTemplateRemovesPrivateAndOneOffValues() throws {
        let s = Shift(job:job.id,start:start,end:start.addingTimeInterval(43200),rate:18,zone:"UTC",completed:true,unpaid:30,bonus:50,adjustment:-2,notes:"private")
        let t = ShiftTemplate(name:"Night",example:s)
        let next = try t.occurrence(on:start.addingTimeInterval(86400),selection:utc)
        XCTAssertNotEqual(next.id,s.id)
        XCTAssertFalse(next.completed)
        XCTAssertEqual(next.payable,690)
        XCTAssertEqual(next.start,s.start.addingTimeInterval(86400))
        XCTAssertEqual(next.bonus,0)
        XCTAssertEqual(next.adjustment,0)
        XCTAssertTrue(next.notes.isEmpty)
    }
    func testWorkload() throws {
        var records = [Shift]()
        for day in [0,1,2,5,6] {
            let date = start.addingTimeInterval(Double(day*86400))
            records.append(Shift(job:job.id,start:date,end:date.addingTimeInterval(28800),rate:18,zone:"UTC",completed:day != 6))
        }
        let period = Period(job:job.id,currency:"GBP",from:start,until:start.addingTimeInterval(604800))
        let e = try Estimate(job,period,records)
        let stats = Workload(estimate:e,shifts:records,calendar:utc)
        XCTAssertEqual(stats.scheduled,480)
        XCTAssertEqual(stats.worked,1920)
        XCTAssertEqual(stats.run,3)
        XCTAssertEqual(stats.rest,960)
    }
}
