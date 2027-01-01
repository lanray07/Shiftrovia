import XCTest
import Foundation
@testable import Ledger

final class ReadingTests: XCTestCase {
    let job = Job(name:"Harbour Studio",currency:"GBP",rate:20)
    func parse(_ text:String, _ locale:String = "en_GB", currency:String = "GBP") -> Reading {
        let lines = text.components(separatedBy:"\n").map { SlipLine(text:$0) }
        return Reading(lines:lines,labels:[:],job:Job(name:job.name,currency:currency,rate:nil),locale:Locale(identifier:locale))
    }
    func testGroupedAndSigned() {
        let result = parse("Gross Pay: £1,790.00\nAdjustments (£10.50)\nBasic pay 1600.00 GBP\nOT hours 1\nTotal allowances 0")
        XCTAssertEqual(result.suggestions,[.gross:1790,.adjustments:-10.5,.basic_pay:1600,.overtime_hours:1,.allowances:0])
        XCTAssertNil(result.suggestions[.net])
    }
    func testLocalized() {
        XCTAssertEqual(parse("Salaire brut : 1 790,55 €","fr_FR",currency:"EUR").suggestions[.gross],1790.55)
        XCTAssertEqual(parse("Gesamtbrutto: 3.200,00","de_DE",currency:"EUR").suggestions[.gross],3200)
        XCTAssertEqual(parse("Net pay: 300.123","en_GB",currency:"KWD").suggestions[.net],Decimal(string:"300.123"))
        XCTAssertNil(parse("Gross pay: 100.10","ja_JP",currency:"JPY").suggestions[.gross])
        XCTAssertEqual(parse("إجمالي الأجر: ١٢٣٫٤٥","ar_EG",currency:"EGP").suggestions[.gross],123.45)
    }
    func testRejectAmbiguity() {
        for s in ["1,222","1.222","12,34.56","4 15","$400","1O0.00","-200","1250 9999","1.79.00","12%","(5.00)"] {
            XCTAssertNil(parse("Gross pay: " + s).suggestions[.gross],s)
        }
        let duplicate = parse("Gross pay: 100\nGross salary: 101")
        XCTAssertTrue(duplicate.suggestions.isEmpty)
        XCTAssertEqual(duplicate.candidates.compactMap(\.issue),["ocr_duplicate","ocr_duplicate"])
    }
    func testLabelledColumns() {
        let a = parse("Item | Current | YTD\nGross pay | 1790.00 | 9400.00\nNet pay | 1300 | 8000")
        XCTAssertEqual(a.suggestions,[.gross:1790,.net:1300])
        let b = parse("Item\tYear to date\tThis period\nGross pay\t9400\t1790")
        XCTAssertEqual(b.suggestions,[.gross:1790])
        XCTAssertTrue(parse("Item | Current | YTD\nGross pay | 9400").suggestions.isEmpty)
        XCTAssertTrue(parse("Item | YTD | Unknown\nGross pay | 9000 | 1000").suggestions.isEmpty)
    }
    func testVisionColumnAlignment() {
        func row(_ labels:[String],_ centers:[Double],page:Int = 1) -> SlipLine {
            SlipLine(text:labels.joined(separator:" "),page:page,confidence:0.95,
                     columns:zip(labels,centers).map { SlipCell(text:$0,center:$1) })
        }
        let header = row(["Item","YTD","Current"],[0.1,0.5,0.85])
        let amounts = ["Gross pay","9400","1790"]
        func read(_ line:SlipLine) -> Values {
            Reading(lines:[header,line],labels:[:],job:job,locale:.current).suggestions
        }
        XCTAssertEqual(read(row(amounts,[0.18,0.52,0.86])),[.gross:1790])
        XCTAssertTrue(read(row(amounts,[0.18,0.38,0.61])).isEmpty)
        XCTAssertTrue(read(row(amounts,[0.18,0.5,0.85],page:2)).isEmpty)
        XCTAssertTrue(read(row(["Gross pay","9400"],[0.18,0.5])).isEmpty)
    }
    func testScopes() {
        let r = parse("Current period\nGross pay 1790.00\nYear to date\nGross pay 13400.00")
        XCTAssertEqual(r.suggestions[.gross],1790)
        XCTAssertEqual(r.excluded,2)
        XCTAssertTrue(parse("Current period YTD\nGross pay 175.00 1600.00").suggestions.isEmpty)
        XCTAssertTrue(parse("YTD\nGross pay 1700.00").suggestions.isEmpty)
        let lines = [SlipLine(text:"Current period"),SlipLine(text:"Gross pay 123"),SlipLine(text:"Net pay 700",page:2),SlipLine(text:"YTD",page:2)]
        XCTAssertEqual(Reading(lines:lines,labels:[:],job:job,locale:.current).suggestions,[.gross:123])
    }
    func testConflictsAndConfidence() {
        for s in ["Gross pay EUR 200","Employer: Wrong\nGross pay 20","Currency: USD\nBasic pay 130"] {
            let r = parse(s)
            XCTAssertFalse(r.conflicts.isEmpty)
            XCTAssertTrue(r.suggestions.isEmpty)
        }
        let r = Reading(lines:[SlipLine(text:"Gross pay 100",confidence:0.50)],labels:[:],job:job,locale:.current)
        XCTAssertTrue(r.suggestions.isEmpty)
        XCTAssertEqual(r.candidates.first?.issue,"ocr_uncertain")
    }
    func testPeriodGuard() {
        let period = Period(job:job.id,currency:"GBP",from:Date(timeIntervalSince1970:0),until:Date(timeIntervalSince1970:86400))
        var calendar = Calendar(identifier:.gregorian)
        calendar.timeZone = TimeZone(secondsFromGMT:0)!
        for day in ["01","02"] {
            let r = Reading(lines:[SlipLine(text:"Pay period: 1970-01-01 to 1970-01-"+day),SlipLine(text:"Gross pay 20")],labels:[:],job:job,locale:.current,period:period,calendar:calendar)
            XCTAssertEqual(r.suggestions.isEmpty,day == "02")
        }
    }
}
