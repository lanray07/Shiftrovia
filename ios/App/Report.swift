import SwiftUI
import UniformTypeIdentifiers

extension Snapshot {
    var draft: String {
        var text = t("enquiry_template")
        let fields = [estimate.period.from.formatted(date:.abbreviated,time:.omitted),estimate.period.until.addingTimeInterval(-1).formatted(date:.abbreviated,time:.omitted),estimate.job.money(estimate.totals[.gross]),estimate.job.money(actual[.gross])]
        for (i,value) in fields.enumerated() { text = text.replacingOccurrences(of:"%\(i+1)$@",with:value) }
        return text
    }
    func rows(includeNotes:Bool) -> [[String]] {
        var result = [["Shiftrovia",estimate.job.name,estimate.period.range,estimate.job.currency,"#\(revision) v\(version)",date.formatted()],
                      [t("item"),t("expected"),t("payslip"),t("difference")]]
        for k in Field.allCases {
            result.append([t(k.rawValue)] + [estimate.totals,actual,differences].map { k.display($0[k],estimate.job) })
        }
        if let residual { result.append([t("unexplained"),estimate.job.money(residual)]) }
        if let state = reviewState { result.append([t(state.rawValue)]) }
        if let parentID { result.append([t("new_revision"),parentID.uuidString]) }
        result.append([t((estimate.allocation ?? .allocate_start).rawValue)])
        result.append([t("payroll_rounding"),t((estimate.rounding ?? .round_half_up).rawValue)])
        result.append([t("difference_direction")])
        result.append([t("review_guidance")])
        result += findings.map { [t($0)] }
        if let salary = estimate.salary { result.append([t("salary_base"),estimate.job.money(salary.base),includeNotes ? salary.notes : ""]) }
        for line in estimate.trail {
            let s = line.shift
            result.append([s.start.formatted(),s.end.formatted(),s.zone,t("unpaid_break"),"\(s.unpaid) min"])
            result.append([t("hourly_rate"),estimate.job.money(s.rate),t("overtime_minutes"),"\(line.overtimePaid ?? s.extra) × \(s.factor)",t("fixed_shift_payment"),estimate.job.money(s.fixedPay)])
            result.append([t("paid_break"),"\(s.paid) min",t("fixed_allowance"),estimate.job.money(s.fixed),t("hourly_allowance"),estimate.job.money(s.hourly),"\(line.eligibleMinutes ?? s.payable) min"])
            if let threshold = s.threshold { result.append([t("threshold_minutes"),s.basisTitle,String(threshold)]) }
            if let window = s.window { result.append([PremiumWindow.time(window.start),PremiumWindow.time(window.end),window.weekdays.sorted().map(String.init).joined(separator:",")]) }
            for k in [Field.regular_hours,.overtime_hours] + Field.parts { result.append([t(k.rawValue),k.display(line.values[k],estimate.job)]) }
        }
        if includeNotes { result.append([notes]) }
        return result
    }
    func text(includeNotes:Bool = false) -> String { rows(includeNotes:includeNotes).map { $0.joined(separator:" · ") }.joined(separator:"\n") }
    func csv(includeNotes:Bool = false) -> String {
        rows(includeNotes:includeNotes).map { row in row.map { value in
            let clean = value.replacingOccurrences(of:"\"",with:"\"\"")
            let guardChar = clean.trimmingCharacters(in:.whitespacesAndNewlines).first.map { "=+-@".contains($0) } ?? false
            return "\"" + (guardChar ? "'" : "") + clean + "\""
        }.joined(separator:",") }.joined(separator:"\r\n")
    }
    @MainActor func pdf(includeNotes:Bool = false) -> Data {
        let rect = CGRect(x:0,y:0,width:595,height:842)
        return UIGraphicsPDFRenderer(bounds:rect).pdfData { context in
            let string = NSAttributedString(string:text(includeNotes:includeNotes),attributes:[.font:UIFont.systemFont(ofSize:12),.foregroundColor:UIColor.black])
            let framesetter = CTFramesetterCreateWithAttributedString(string)
            var offset = 0, page = 0
            while offset < string.length {
                page += 1
                context.beginPage()
                ("Shiftrovia     /     \(page)" as NSString).draw(at:CGPoint(x:40,y:26),withAttributes:[.font:UIFont.boldSystemFont(ofSize:16),.foregroundColor:UIColor.systemTeal])
                let cg = context.cgContext
                cg.saveGState()
                cg.translateBy(x:0,y:842)
                cg.scaleBy(x:1,y:-1)
                let frame = CTFramesetterCreateFrame(framesetter,CFRangeMake(offset,0),CGPath(rect:CGRect(x:40,y:44,width:515,height:730),transform:nil),nil)
                CTFrameDraw(frame,cg)
                cg.restoreGState()
                let count = CTFrameGetVisibleStringRange(frame).length
                if count == 0 { break }
                offset += count
            }
        }
    }
}
struct Output: FileDocument {
    static var readableContentTypes: [UTType] { [.pdf,.commaSeparatedText,.data] }
    var data: Data
    init(data:Data) { self.data = data }
    init(configuration:ReadConfiguration) throws { data = configuration.file.regularFileContents ?? Data() }
    func fileWrapper(configuration:WriteConfiguration) throws -> FileWrapper { FileWrapper(regularFileWithContents:data) }
}
struct ExportButtons: View {
    let item: Snapshot
    let includeNotes:Bool
    @State private var output: Output?
    @State private var type = UTType.pdf
    @State private var show = false
    @Environment(Store.self) var store
    var body: some View {
        Group {
            Button(t("export_pdf")) { type = .pdf; output = Output(data:item.pdf(includeNotes:includeNotes)); show = true }
            Button(t("export_csv")) { type = .commaSeparatedText; output = Output(data:Data(item.csv(includeNotes:includeNotes).utf8)); show = true }
        }.fileExporter(isPresented:$show,document:output,contentType:type,defaultFilename:"Shiftrovia") { result in
            if case .failure = result { store.message = t("storage_error") }
        }
    }
}
