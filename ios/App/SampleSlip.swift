#if DEBUG && targetEnvironment(simulator)
import UIKit
enum SampleSlip {
    static func pdf() -> Data {
        func line(_ key:Field, _ amount:Decimal) -> String {
            t(key.rawValue) + ": GBP " + amount.formatted(.number.locale(.payroll).precision(.fractionLength(2)))
        }
        let rows = ["Harbour Studio","Pay period: 2025-09-01 to 2025-09-30","Current period",
                    line(.basic_pay,1600),line(.overtime_pay,30),line(.allowances,160),
                    line(.gross,1790),"Year to date",line(.gross,9600)]
        return UIGraphicsPDFRenderer(bounds:CGRect(x:0,y:0,width:600,height:750)).pdfData { context in
            context.beginPage()
            for (i,row) in rows.enumerated() {
                let font = i == 0 ? UIFont.boldSystemFont(ofSize:28) : UIFont.systemFont(ofSize:20)
                (row as NSString).draw(at:CGPoint(x:40,y:40+60*i),withAttributes:[.font:font,.foregroundColor:UIColor.black])
            }
        }
    }
}
#endif
