#if DEBUG && targetEnvironment(simulator)
import UIKit
enum SampleSlip {
    static func pdf() -> Data {
        let rows = ["Harbour Studio","Pay period: 2025-09-01 to 2025-09-30","Current period","Basic pay: £1,600.00","Overtime pay: £30.00","Allowances: £160.00","Gross pay: £1,790.00","Year to date","Gross pay: £9,600.00"]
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
