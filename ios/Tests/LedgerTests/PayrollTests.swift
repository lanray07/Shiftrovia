import Foundation
import XCTest
@testable import Ledger

final class PayrollTests: XCTestCase {
    let job = Job(name:"Fictional",currency:"GBP",rate:15)
    let start = Date(timeIntervalSince1970:1704139200)
    var period: Period { Period(job:job.id,currency:"GBP",from:start,until:start.addingTimeInterval(86400)) }
    func shift(_ hours: Int = 8) -> Shift {
        Shift(job:job.id,start:start,end:start.addingTimeInterval(Double(hours * 3600)),rate:15,completed:true)
    }
    func estimate(_ s: Shift) throws -> Estimate { try Estimate(job,period,[s]) }
    func compare(_ s: Shift,_ values: Values) throws -> Snapshot { try Snapshot(estimate(s),slip:period,actual:values,confirmed:true) }
    func testSalaryReplacesHourly() throws {
        let base = try Salary.allocation(30000,payments:12,job:job)
        var s = shift()
        s.overtime = 60
        s.fixed = 25
        for extras in [true,false] {
            let salary = Salary(period:period,base:base,extras:extras,notes:"")
            let e = try Estimate(job,period,[s],salary:salary)
            XCTAssertEqual(e.totals[.gross],extras ? 2547.5 : 2500)
            XCTAssertEqual(e.totals[.regular_hours],7)
        }
        XCTAssertThrowsError(try Salary.allocation(30000,payments:0,job:job))
    }
    func testNightWindow() throws {
        var s = shift(12)
        s.zone = "UTC"
        s.window = PremiumWindow()
        s.hourly = 2
        XCTAssertEqual(try estimate(s).totals[.allowances],16)
        s.unpaid = 30
        XCTAssertThrowsError(try estimate(s))
        s.window?.unpaidOffset = 180
        XCTAssertEqual(try estimate(s).totals[.allowances],15)
        s.overtime = 180
        s.window?.includeOvertime = false
        XCTAssertEqual(try estimate(s).totals[.allowances],13)
        XCTAssertThrowsError(try PremiumWindow.minutes("24:00"))
    }
    func testRegular() throws { XCTAssertEqual(try estimate(shift()).totals[.gross],120) }
    func testOvernight() throws {
        var s = shift(12)
        XCTAssertEqual(s.duration,720)
        s.unpaid = 45
        XCTAssertEqual(try estimate(s).totals[.regular_hours],11.25)
        s.unpaid = 0
        s.paid = 30
        XCTAssertEqual(s.payable,720)
        s.unpaid = 721
        XCTAssertThrowsError(try estimate(s))
    }
    func testOvertime() throws {
        var s = shift(10)
        s.threshold = 480
        XCTAssertEqual(try estimate(s).totals[.gross],165)
        s.overtime = 60
        XCTAssertEqual(try estimate(s).totals[.regular_hours],9)
    }
    func testStacking() throws {
        var s = shift()
        s.fixed = 20
        XCTAssertEqual(try estimate(s).totals[.gross],140)
        s.hourly = 2
        s.overtime = 120
        XCTAssertEqual(try estimate(s).totals[.gross],171)
        XCTAssertEqual(try estimate(s).trail[0].values[.allowances],36)
    }
    func testUnknownAndZero() throws {
        let a = try compare(shift(),[.gross:120,.allowances:0])
        XCTAssertEqual(a.differences[.allowances],0)
        XCTAssertNil(a.differences[.overtime_hours])
        XCTAssertNil(a.residual)
        XCTAssertEqual(a.status,"incomplete")
        var s = shift()
        s.rate = nil
        XCTAssertNil(try compare(s,[.gross:120]).differences[.gross])
    }
    func testReconcile() throws {
        var a: Values = [.basic_pay:120,.overtime_pay:0,.allowances:0,.bonuses:0,.adjustments:0,.regular_hours:8,.overtime_hours:0,.gross:120]
        XCTAssertEqual(try compare(shift(),a).status,"match")
        a[.gross] = 119
        a[.deductions] = 5
        a[.net] = 115
        a[.regular_hours] = 7
        let result = try compare(shift(),a)
        XCTAssertEqual(result.residual,1)
        XCTAssertTrue(result.findings.contains("hours_difference"))
        XCTAssertTrue(result.findings.contains("net_mismatch"))
        XCTAssertEqual(result.status,"review")
    }
    func testCorrectionRetainsEvidence() throws {
        let e = try estimate(shift())
        let ref = SourceReference(page:2,confidence:0.98)
        let old = try Snapshot(e,slip:period,actual:[.gross:100],confirmed:true,sources:[.gross:ref])
        let next = try Snapshot(e,slip:period,actual:[.gross:120],confirmed:true,notes:"Checked",history:[old],state:.resolved,parent:old.id)
        XCTAssertEqual(old.differences[.gross],20)
        XCTAssertEqual(next.differences[.gross],0)
        XCTAssertEqual(next.revision,2)
        XCTAssertEqual(next.parentID,old.id)
        XCTAssertEqual(next.reviewState,.resolved)
        XCTAssertEqual(old.sources?[.gross],ref)
        XCTAssertNil(next.sources)
        XCTAssertThrowsError(try Snapshot(e,slip:period,actual:[.gross:100],confirmed:true,sources:[.net:ref]))
        XCTAssertThrowsError(try Snapshot(e,slip:period,actual:[.gross:100],confirmed:true,parent:UUID()))
        let copy = try JSONDecoder().decode([Snapshot].self,from:JSONEncoder().encode([old,next]))
        XCTAssertEqual(copy.last?.parentID,copy.first?.id)
        XCTAssertEqual(copy.first?.sources?[.gross],ref)
    }
    func testRevision() throws {
        var s = shift()
        s.fixedPay = 1850
        let a = try compare(s,[.gross:1790])
        s.fixedPay = nil
        s.rate = 23
        let b = try Snapshot(estimate(s),slip:period,actual:[.gross:1790],confirmed:true,history:[a])
        XCTAssertEqual(a.differences[.gross],60)
        XCTAssertEqual(a.estimate.trail[0].shift.rate,15)
        XCTAssertEqual(b.revision,2)
        XCTAssertEqual(b.differences[.gross],-1606)
        let copy = try JSONDecoder().decode(Snapshot.self,from:JSONEncoder().encode(a))
        XCTAssertEqual(copy.actual,a.actual)
    }
    func testBoundaries() throws {
        var p = period
        p.currency = "EUR"
        XCTAssertThrowsError(try Snapshot(estimate(shift()),slip:p,actual:[:],confirmed:true))
        XCTAssertThrowsError(try Snapshot(estimate(shift()),slip:period,actual:[:],confirmed:false))
        XCTAssertThrowsError(try compare(shift(),[.gross:1.001]))
        XCTAssertThrowsError(try compare(shift(),[.regular_hours:-1]))
        var s = shift()
        s.completed = false
        XCTAssertNil(try estimate(s).totals[.gross])
        s.job = UUID()
        XCTAssertEqual(try Estimate(job,period,[s,shift()]).totals[.gross],120)
    }
    func testOverlapAndDuplicates() throws {
        let s = shift()
        XCTAssertThrowsError(try Estimate(job,period,[s,s]))
        let e = try Estimate(job,period,[s,shift()])
        XCTAssertNil(e.totals[.gross])
        XCTAssertEqual(e.trail.count,2)
    }
    func testRotationAndDST() throws {
        var cal = Calendar(identifier:.gregorian)
        cal.timeZone = try XCTUnwrap(TimeZone(identifier:"Europe/London"))
        for (month,day,hours) in [(3,31,7),(10,27,9)] {
            var s = shift()
            s.completed = false
            s.start = try XCTUnwrap(cal.date(from:DateComponents(year:2024,month:month,day:day)))
            s.end = try XCTUnwrap(cal.date(bySettingHour:8,minute:0,second:0,of:s.start))
            XCTAssertEqual(s.duration,hours*60)
            let batch = try s.rotation(on:4,off:4,cycles:2,calendar:cal)
            XCTAssertEqual(Set(batch.map(\.id)).count,8)
            XCTAssertEqual(cal.dateComponents([.day],from:s.start,to:batch[4].start).day,8)
        }
    }
    func testOCR() {
        let labels: [Field:String] = [.gross:"Gross pay"]
        func scan(_ text: String) -> Decimal? { Reading.suggestions(text,labels:labels,locale:Locale(identifier:"en_GB"))[.gross] }
        XCTAssertEqual(scan("Gross pay: 1790.00"),1790)
        for input in ["Gross pay 1790\nYTD 3000","Gross pay 1,790","Gross pay 1.790","Gross pay 3\nGross pay 4","Gross pay 11 22"] {
            XCTAssertNil(scan(input))
        }
    }
    func testTimer() throws {
        var timer = ClockRecord(job:job.id,start:start)
        try timer.toggle(start.addingTimeInterval(60))
        let copy = try JSONDecoder().decode(ClockRecord.self,from:JSONEncoder().encode(timer))
        XCTAssertEqual(try copy.finish(start.addingTimeInterval(180),rate:15).payable,1)
    }
    func testPrecision() throws {
        XCTAssertEqual(try Decimal.input("12,50",locale:Locale(identifier:"fr_FR")),12.5)
        XCTAssertThrowsError(try Decimal.input("12abc"))
        XCTAssertThrowsError(try Decimal.input("1.234",locale:Locale(identifier:"de_DE")))
        XCTAssertThrowsError(try Decimal.input("⑩"))
        XCTAssertEqual(try Decimal.input("١٢٫٥",locale:Locale(identifier:"ar_EG")),12.5)
        var s = shift(1)
        s.rate = try Decimal.input("1.005")
        XCTAssertEqual(try estimate(s).totals[.gross],1.01)
        XCTAssertEqual(Job(name:"A",currency:"JPY",rate:nil).digits,0)
        XCTAssertEqual(Job(name:"B",currency:"KWD",rate:nil).digits,3)
    }
}
