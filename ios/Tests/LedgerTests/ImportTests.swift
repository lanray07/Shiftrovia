import Foundation
import XCTest
@testable import Ledger
final class ImportTests: XCTestCase {
    func sample(copies:Int = 1,complex:Bool = false) throws -> Data {
        let j = UUID().uuidString, s = UUID().uuidString
        let job: [String:Any] = ["id":j,"name":"Sample","currency":"GBP","rate":"15","archived":0]
        let payload: [String:Any] = ["id":s,"employer":j,"start":"2024-01-01T20:00Z[Europe/London]","end":"2024-01-02T08:00Z[Europe/London]","currency":"GBP","rate":"15","status":"COMPLETED","method":"ELAPSED","rules":[],"allowances":[],"otMinutes":60,"multiplier":"1.5","breaks":[["start":"2024-01-01T22:00:00Z","end":"2024-01-01T22:45:00Z","paid":false]]]
        let row = ["id":s,"employerId":j,"payload":String(decoding:try JSONSerialization.data(withJSONObject:payload),as:UTF8.self)]
        let tables: [String:Any] = ["employers":[job],"shifts":Array(repeating:row,count:copies),"payslip_revisions":complex ? [["id":"1"]] : []]
        return try JSONSerialization.data(withJSONObject:["version":4,"tables":tables,"documents":[]] as [String:Any])
    }
    func testBasicAndroid() throws {
        let (jobs,shifts) = try AndroidExport.read(sample())
        XCTAssertEqual(jobs.first?.id,shifts.first?.job)
        XCTAssertEqual(shifts.first?.payable,675)
        XCTAssertEqual(shifts.first?.extra,60)
        XCTAssertEqual(shifts.first?.zone,"Europe/London")
    }
    func testRejectLossAndDuplicates() throws {
        XCTAssertThrowsError(try AndroidExport.read(sample(copies:2)))
        XCTAssertThrowsError(try AndroidExport.read(sample(complex:true)))
    }
}
