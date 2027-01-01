import Foundation
import XCTest
@testable import Ledger
final class OvertimeTests:XCTestCase {
    let j = Job(name:"A",currency:"GBP",rate:12)
    let monday = Date(timeIntervalSince1970:1704067200)
    func time(_ hour:Int) -> Date { monday.addingTimeInterval(TimeInterval(hour*3600)) }
    func shift(_ start:Int,_ end:Int) -> Shift {
        Shift(job:j.id,start:time(start),end:time(end),rate:12,zone:"UTC",completed:true)
    }
    func period(_ a:Int,_ b:Int) -> Period { Period(job:j.id,currency:j.currency,from:time(a),until:time(b)) }
    func testDailyAcrossMidnightWithWindow() throws {
        let early = shift(11,17)
        var late = shift(20,26)
        late.basis = .daily
        late.threshold = 480
        late.hourly = 2
        late.window = PremiumWindow(start:1200,end:360,includeOvertime:false)
        let e = try Estimate(j,period(0,48),[late,early])
        XCTAssertEqual(e.totals[.regular_hours],10)
        XCTAssertEqual(e.totals[.overtime_hours],2)
        XCTAssertEqual(e.totals[.allowances],8)
        XCTAssertEqual(e.totals[.gross],164)
        XCTAssertEqual(e.trail.last?.priorWork,[early.id])
    }
    func testWeeklyCarriesFromBeforePeriodAndResetsMonday() throws {
        let early = shift(8,16)
        var late = shift(24,32)
        late.basis = .weekly
        late.threshold = 600
        var next = shift(168,176)
        next.basis = .weekly
        next.threshold = 600
        let all = [late,early,next]
        let p = period(24,192)
        let incomplete = try Estimate(j,p,all)
        XCTAssertNil(incomplete.totals[.gross])
        XCTAssertNil(incomplete.totals[.overtime_hours])
        let e = try Estimate(j,p,all,weeklyConfirmed:true)
        XCTAssertEqual(e.totals[.overtime_hours],6)
        XCTAssertEqual(e.totals[.regular_hours],10)
        XCTAssertEqual(e.trail.count,2)
    }
    func testBoundaryAllocation() throws {
        let midnight = shift(16,24)
        let crossing = shift(20,28)
        let first = period(0,24), second = period(24,48)
        XCTAssertEqual(try Estimate(j,first,[midnight],allocation:.allocate_end).totals[.gross],96)
        XCTAssertNil(try Estimate(j,second,[midnight],allocation:.allocate_end).totals[.gross])
        XCTAssertEqual(try Estimate(j,first,[crossing]).totals[.gross],96)
        XCTAssertNil(try Estimate(j,first,[crossing],allocation:.allocate_end).totals[.gross])
        XCTAssertEqual(try Estimate(j,second,[crossing],allocation:.allocate_end).totals[.gross],96)
    }
    func testPeriodAndManual() throws {
        let a = shift(8,16)
        var b = shift(32,40)
        b.threshold = 720
        b.basis = .pay_period
        XCTAssertEqual(try Estimate(j,period(0,48),[a,b]).totals[.overtime_hours],4)
        b.overtime = 30
        XCTAssertEqual(try Estimate(j,period(0,48),[a,b]).totals[.overtime_hours],0.5)
    }
    func testUnlocatedUnpaidBreak() throws {
        var night = shift(18,27)
        night.basis = .daily
        night.threshold = 300
        night.unpaid = 60
        XCTAssertNil(try Estimate(j,period(0,48),[night]).totals[.gross])
        night.breakOffset = 60
        XCTAssertEqual(try Estimate(j,period(0,48),[night]).totals[.overtime_hours],0)
        night.breakOffset = 420
        XCTAssertEqual(try Estimate(j,period(0,48),[night]).totals[.overtime_hours],1)
    }
    func testRoundingByCategory() throws {
        let n = try XCTUnwrap(Decimal(string:"1.005"))
        XCTAssertEqual(Rounding.round_half_up.apply(n,2),1.01)
        XCTAssertEqual(Rounding.round_half_even.apply(n,2),1)
        XCTAssertEqual(Rounding.round_down.apply(-n,2),-1)
    }
}
