#if canImport(Vision) && canImport(PDFKit)
import XCTest
import CoreText
import PDFKit
#if os(iOS)
@testable import Shiftrovia
#else
@testable import Ledger
#endif

final class AppleReaderTests: XCTestCase {
    private func draw(_ context:CGContext) {
        context.setFillColor(gray:1,alpha:1)
        context.fill(CGRect(x:0,y:0,width:1200,height:900))
        context.setFillColor(gray:0,alpha:1)
        let font = CTFontCreateWithName("Helvetica" as CFString,45,nil)
        let attrs = [NSAttributedString.Key(kCTFontAttributeName as String):font]
        let rows = ["Harbour Studio","Current period","Basic pay: 1600.00","Overtime pay: 30.00","Allowances: 160.00","Gross pay: 1790.00","Year to date","Gross pay: 9600.00"]
        for (i,text) in rows.enumerated() {
            context.textPosition = CGPoint(x:90,y:800-i*98)
            CTLineDraw(CTLineCreateWithAttributedString(NSAttributedString(string:text,attributes:attrs)),context)
        }
    }
    private func image() throws -> CGImage {
        let ctx = try XCTUnwrap(CGContext(data:nil,width:1200,height:900,bitsPerComponent:8,bytesPerRow:0,space:CGColorSpaceCreateDeviceRGB(),bitmapInfo:CGImageAlphaInfo.noneSkipLast.rawValue))
        draw(ctx)
        return try XCTUnwrap(ctx.makeImage())
    }
    private func pdf(scanned:Bool) throws -> Data {
        let data = NSMutableData()
        let consumer = try XCTUnwrap(CGDataConsumer(data:data))
        var media = CGRect(x:0,y:0,width:1200,height:900)
        let ctx = try XCTUnwrap(CGContext(consumer:consumer,mediaBox:&media,nil))
        ctx.beginPDFPage(nil)
        if scanned { ctx.draw(try image(),in:media) } else { draw(ctx) }
        ctx.endPDFPage()
        ctx.closePDF()
        return data as Data
    }
    private func check(_ data:Data,vision:Bool) throws {
        let doc = try SlipReader.read(data,language:"en-US")
        XCTAssertEqual(doc.pages.count,1)
        XCTAssertEqual(doc.lines.contains { $0.confidence != nil },vision)
        let job = Job(name:"Harbour Studio",currency:"GBP",rate:20)
        let reading = Reading(lines:doc.lines,labels:[:],job:job,locale:Locale(identifier:"en_GB"))
        XCTAssertEqual(reading.suggestions[.gross],1790,doc.raw)
        XCTAssertEqual(reading.suggestions[.basic_pay],1600,doc.raw)
        XCTAssertEqual(reading.suggestions[.overtime_pay],30,doc.raw)
        XCTAssertNil(reading.suggestions[.net],doc.raw)
        XCTAssertEqual(reading.suggestions[.allowances],160,doc.raw)
        XCTAssertGreaterThan(reading.excluded,0)
        let day = Date(timeIntervalSince1970:1704139200)
        let period = Period(job:job.id,currency:job.currency,from:day,until:day.addingTimeInterval(86400))
        var s = Shift(job:job.id,start:day,end:day.addingTimeInterval(28800),rate:nil,completed:true)
        s.fixedPay = 1850
        let e = try Estimate(job,period,[s])
        XCTAssertThrowsError(try Snapshot(e,slip:period,actual:reading.suggestions,confirmed:false))
        let snap = try Snapshot(e,slip:period,actual:reading.suggestions,confirmed:true)
        XCTAssertEqual(snap.differences[.gross],60)
    }
    func testTextPDF() throws { try check(pdf(scanned:false),vision:false) }
    func testScannedPDF() throws { try check(pdf(scanned:true),vision:true) }
    func testPhotograph() throws { try check(SlipReader.jpeg(image()),vision:true) }
    #if os(iOS)
    func testLocalBackupAndRestore() throws {
        let job = Job(name:"Test Clinic",currency:"GBP",rate:22)
        let start = Date(timeIntervalSince1970:1704139200)
        let shift = Shift(job:job.id,start:start,end:start.addingTimeInterval(28800),rate:22,completed:true)
        let book = Book(jobs:[job],shifts:[shift])
        let password = UUID().uuidString
        let bytes = try Vault.seal(JSONEncoder().encode(book),password:password)
        let restored = try Vault.open(bytes,password:password)
        XCTAssertEqual(restored.jobs,book.jobs)
        XCTAssertEqual(restored.shifts,book.shifts)
        XCTAssertThrowsError(try Vault.open(bytes,password:UUID().uuidString))
    }
    @MainActor func testEvidenceExport() throws {
        let job = Job(name:"=Example",currency:"GBP",rate:22)
        let start = Date(timeIntervalSince1970:1704139200)
        let shift = Shift(job:job.id,start:start,end:start.addingTimeInterval(28800),rate:22,completed:true)
        let period = Period(job:job.id,currency:"GBP",from:start,until:start.addingTimeInterval(86400))
        let snap = try Snapshot(Estimate(job,period,[shift]),slip:period,actual:[.gross:150],confirmed:true,notes:"@Mock")
        XCTAssertTrue(snap.csv(includeNotes:true).contains("'=Example"))
        XCTAssertTrue(snap.csv(includeNotes:true).contains("'@Mock"))
        XCTAssertFalse(snap.csv().contains("@Mock"))
        XCTAssertFalse(snap.text().contains("@Mock"))
        let pdf = try XCTUnwrap(PDFDocument(data:snap.pdf()))
        XCTAssertFalse(pdf.string?.contains("@Mock") == true)
        XCTAssertTrue(pdf.pageCount > 0)
        XCTAssertTrue(pdf.string?.contains("Shiftrovia") == true)
    }
    #endif
    func testBadInput() {
        XCTAssertThrowsError(try SlipReader.read(Data("not a payslip".utf8),language:"en-US"))
        XCTAssertThrowsError(try SlipReader.read(Data(count:SlipReader.maximumBytes+1),language:"en-US"))
    }
}
#endif
