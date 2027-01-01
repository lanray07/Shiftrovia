import Foundation
import XCTest
@testable import Ledger

final class ClockRecordTests: XCTestCase {
    private let start = Date(timeIntervalSince1970: 1704139200)
    private func at(_ seconds: Double) -> Date { start.addingTimeInterval(seconds) }

    func testPausedClockSurvivesReloadAndMultipleBreaks() throws {
        var clock = ClockRecord(job: UUID(), start: start)
        try clock.toggle(at(600))
        try clock.toggle(at(720))
        try clock.toggle(at(1800))
        let data = try JSONEncoder().encode(clock)
        var restored = try JSONDecoder().decode(ClockRecord.self, from: data)
        XCTAssertEqual(try restored.workedSeconds(at: at(2100)), 1680)
        XCTAssertEqual(try restored.finish(at(2100), rate: nil).payable, 28)
        try restored.toggle(at(2400))
        XCTAssertEqual(try restored.workedSeconds(at: at(3600)), 2880)
        let shift = try restored.finish(at(3600), rate: 15)
        XCTAssertEqual(shift.unpaid, 12)
        XCTAssertEqual(shift.payable, 48)
    }

    func testInvalidRestoredTimersAreRejected() {
        for (pause, seconds) in [(at(-1),0.0),(at(301),0),(at(150),151),(nil,-1),(nil,301),(nil,Double.infinity)] {
            var clock = ClockRecord(job: UUID(), start: start, paused: pause, seconds: seconds)
            XCTAssertThrowsError(try clock.validateHistory(at: at(300)))
            XCTAssertThrowsError(try clock.toggle(at(300)))
            XCTAssertThrowsError(try clock.finish(at(300),rate:nil))
        }
        let clock = ClockRecord(job: UUID(), start: start)
        XCTAssertThrowsError(try clock.validate(at: at(-1)))
        XCTAssertNoThrow(try clock.validateHistory(at: at(604801)))
        XCTAssertThrowsError(try clock.finish(at(604801), rate: nil))
    }
}
