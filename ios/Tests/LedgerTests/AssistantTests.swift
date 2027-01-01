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
    func testSpokenNightShiftRequiresReview() throws {
        let job = Job(name:"A",currency:"EUR",rate:15)
        let zone = try XCTUnwrap(TimeZone(identifier:"Europe/London"))
        let now = Date(timeIntervalSince1970:1704139200)
        for words in ["Add a night shift tomorrow from eight in the evening until eight in the morning.",
                      "Tomorrow, 8 p.m. to 8 a.m.", "tomorrow 8:00PM–8:00AM"] {
            let s = try Assistant.draft(words,job:job,zone:zone,today:now,tomorrow:"tomorrow")
            XCTAssertEqual(s.start, now.addingTimeInterval(86400))
            XCTAssertEqual(s.duration,720)
            XCTAssertFalse(s.completed)
            XCTAssertEqual(s.job,job.id)
        }
    }

    func testExplicitMeridiemAndLocalizedDigits() throws {
        let baseline = try draft("demain 12:30 00:15")
        for text in ["demain 12:30 PM - 12:15 AM", "demain ١٢:٣٠–٠٠:١٥",
                     "demain १२:३०-००:१५", "demain １２：３０ ００：１５"] {
            let result = try draft(text)
            XCTAssertEqual(result.start,baseline.start,text)
            XCTAssertEqual(result.end,baseline.end,text)
        }
    }

    func testUnsupportedDetailsAndAmbiguousMeridiemNeedClarification() {
        for text in ["add a night shift 2024-01-02 08:00 16:00", "demain 08:00 16:00 break 30", "demain 08:00 16:00 second employer",
                     "demain 08:00 16:00 + £30", "demain 8:00 to 9:00 pm",
                     "demain 16:00 PM 8:00 AM", "demain 8 to 9", "2024--01-02 08:00 14:00",
                     "demain 8:00 16:00 18:00", "demain 09:00 - 09:00"] {
            XCTAssertThrowsError(try draft(text),text)
        }
    }

    func testEveryLanguageHasAUsableDraftExample() throws {
        let job = Job(name:"A",currency:"EUR",rate:15)
        let zone = try XCTUnwrap(TimeZone(identifier:"Europe/London"))
        let now = Date(timeIntervalSince1970:1704139200)
        for code in "en en-GB en-US en-AU es-ES es-419 fr-FR fr-CA de-DE it-IT pt-BR pt-PT nl-NL pl-PL sv-SE ja-JP hi-IN ar tr-TR id-ID ko zh-Hans zh-Hant".split(separator:" ") {
            let word = Assistant.tomorrow(in:Locale(identifier:String(code)))
            if !code.hasPrefix("en") { XCTAssertNotEqual(word,"tomorrow",String(code)) }
            let s = try Assistant.draft(word + " 20:00–08:00",job:job,zone:zone,today:now,tomorrow:word)
            XCTAssertEqual(s.duration,720,String(code))
        }
        XCTAssertThrowsError(try Assistant.draft("कल 09:00 17:00",job:job,zone:zone,today:now,tomorrow:"आने वाला कल"))
    }

    func testRejectUncertain() throws {
        for input in ["11:00 16:00","demain 2025-05-01 10:00 15:00","2025-02-29 10:00 15:00","2024-03-31 01:30 06:00","2024-10-27 01:30 06:00","demain 20:00 20:00"] {
            XCTAssertThrowsError(try draft(input),input)
        }
    }
}
