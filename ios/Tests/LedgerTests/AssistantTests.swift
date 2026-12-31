import Foundation
import XCTest
@testable import Ledger
final class AssistantTests: XCTestCase {
    func draft(_ command:String) throws -> Shift {
        try Assistant.draft(command,job:Job(name:"A",currency:"EUR",rate:15),zone:XCTUnwrap(TimeZone(identifier:"Europe/London")),today:Date(timeIntervalSince1970:1704139200),tomorrow:"demain")
    }
    func testOvernightDraft() throws {
        let s = try draft("demain 20:00 08:00")
        XCTAssertEqual(s.duration,720)
        XCTAssertFalse(s.completed)
    }
    func testRejectUncertain() throws {
        for input in ["11:00 16:00","demain 2025-05-01 10:00 15:00","2025-02-29 10:00 15:00","2024-03-31 01:30 06:00","2024-10-27 01:30 06:00","demain 20:00 20:00"] {
            XCTAssertThrowsError(try draft(input),input)
        }
    }
}
