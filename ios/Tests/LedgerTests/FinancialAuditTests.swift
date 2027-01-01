import Foundation
import XCTest
@testable import Ledger

final class FinancialAuditTests: XCTestCase {
    func testIntegerReference() throws {
        let start = Date(timeIntervalSince1970:1704099600)
        let job = Job(name:"Fictional",currency:"GBP",rate:20)
        let period = Period(job:job.id,currency:"GBP",from:start,until:start.addingTimeInterval(86400))
        var count = 0
        // Independent integer pence. Round each category once.
        func pence(_ sixtieths:Int) -> Decimal { Decimal((sixtieths + 30)/60)/100 }
        for minutes in [1,29,30,31,59,60,61,239,479,480,481,515,600,720,845,1440] {
            for unpaid in [0,1,15,30,45] where unpaid < minutes {
                for rate in [1,999,1500,1515,2081,3300] {
                    let n = minutes-unpaid
                    let ot = max(0,n-480)
                    let amount = pence(min(480,n)*rate)+Decimal((ot*rate*3+60)/120)/100+pence(125*n)+20
                    var s = Shift(job:job.id,start:start,end:start.addingTimeInterval(Double(minutes*60)),rate:Decimal(rate)/100,completed:true,unpaid:unpaid,threshold:480)
                    s.fixed = 20
                    s.hourly = 1.25
                    let estimate = try Estimate(job,period,[s])
                    let snapshot = try Snapshot(estimate,slip:period,actual:[.gross:amount-0.01],confirmed:true)
                    if estimate.totals[.gross] != amount || snapshot.differences[.gross] != 0.01 {
                        XCTFail("Mismatch at \(minutes) minutes, \(unpaid) unpaid and \(rate) pence")
                    }
                    count += 1
                }
            }
        }
        XCTAssertEqual(count,426)
    }

    func testRecognizedValuesAcrossCatalog() throws {
        let job = Job(name:"Fictional",currency:"GBP",rate:20)
        let root = URL(fileURLWithPath:#filePath).deletingLastPathComponent().deletingLastPathComponent().deletingLastPathComponent()
        let data = try Data(contentsOf:root.appendingPathComponent("Shared/Localizable.xcstrings"))
        let json = try JSONSerialization.jsonObject(with:data) as! [String:Any]
        let catalog = json["strings"] as! [String:[String:Any]]
        func texts(_ key:String) -> [String:[String:[String:String]]] {
            catalog[key]!["localizations"] as! [String:[String:[String:String]]]
        }
        for code in texts("gross").keys.sorted() where code != "en" {
            let locale = Locale(identifier:code)
            let labels = Dictionary(uniqueKeysWithValues:Field.allCases.map { ($0,texts($0.rawValue)[code]!["stringUnit"]!["value"]!) })
            var lines = [SlipLine(text:"Current period")]
            let numbers:Values = [.gross:Decimal(179012)/100,.basic_pay:1600,.overtime_pay:30,.allowances:Decimal(16012)/100,.regular_hours:80,.overtime_hours:1]
            for key in Field.allCases {
                if let n = numbers[key] {
                    let amount = n.formatted(.number.locale(locale).precision(.fractionLength(2)))
                    lines.append(SlipLine(text:labels[key]! + ": " + (key.hours ? "" : "GBP ") + amount))
                }
            }
            lines += [SlipLine(text:"YTD"), SlipLine(text:"Gross pay 9600")]
            let read = Reading(lines:lines,labels:labels,job:job,locale:locale)
            let missing = numbers.keys.filter { read.suggestions[$0] != numbers[$0] }
            XCTAssertTrue(missing.isEmpty,"\(code) missing \(missing)")
        }
    }
}
