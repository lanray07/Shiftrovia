import Foundation
import XCTest
@testable import Ledger

final class VoiceTests:XCTestCase {
    func testEveryCommandInEveryLocale() throws {
        let root = URL(fileURLWithPath:#filePath).deletingLastPathComponent().deletingLastPathComponent().deletingLastPathComponent()
        let data = try Data(contentsOf:root.appendingPathComponent("Shared/Localizable.xcstrings"))
        let json = try JSONSerialization.jsonObject(with:data) as! [String:Any]
        let catalog = json["strings"] as! [String:[String:Any]]
        func texts(_ key:String) -> [String:[String:[String:String]]] {
            catalog[key]!["localizations"] as! [String:[String:[String:String]]]
        }
        XCTAssertEqual(texts("voice_next").count,23)
        for code in texts("voice_next").keys {
            let labels = VoiceQuery.keys.map { texts($0)[code]!["stringUnit"]!["value"]! }
            for (key,label) in zip(VoiceQuery.keys,labels) {
                XCTAssertEqual(VoiceQuery.resolve(" "+label+"? ",labels:labels,locale:Locale(identifier:code)),key,code)
            }
        }
    }
    func testAmbiguousCommandsCannotMutate() {
        let en = Locale(identifier:"en-GB")
        let labels = VoiceQuery.keys
        XCTAssertNil(VoiceQuery.resolve("calendar",labels:Array(repeating:"calendar",count:labels.count),locale:en))
        XCTAssertNil(VoiceQuery.resolve("pay 40 then start my shift",labels:labels,locale:en))
        XCTAssertEqual(VoiceQuery.resolve("Start my shift.",labels:labels,locale:en),"work_timer")
        XCTAssertEqual(VoiceQuery.resolve("How many hours have I worked this week?",labels:labels,locale:en),"voice_week")
    }
    func testSummaryAndResolvedRevision() throws {
        let job = Job(name:"Studio",currency:"GBP",rate:20)
        let now = Date(timeIntervalSince1970:1704463200)
        let shift = Shift(job:job.id,start:now.addingTimeInterval(-7200),end:now,rate:20,completed:true,unpaid:30)
        var other = shift
        other.id = UUID()
        other.job = UUID()
        let e = try VoiceQuery.summary(job:job,book:[shift,other],salaries:[],month:true,now:now,rounding:.round_half_up,allocation:.allocate_start)
        XCTAssertEqual(e.totals[.gross],30)
        let a = try Snapshot(e,slip:e.period,actual:[.gross:10],confirmed:true)
        XCTAssertEqual(VoiceQuery.open([a],job:job.id).count,1)
        let b = try Snapshot(e,slip:e.period,actual:a.actual,confirmed:true,history:[a],state:.resolved,parent:a.id)
        XCTAssertTrue(VoiceQuery.open([a,b],job:job.id).isEmpty)
    }
}
