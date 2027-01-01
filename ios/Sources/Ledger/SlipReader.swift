#if canImport(Vision) && canImport(PDFKit)
import Foundation
import Vision
import PDFKit
import ImageIO

enum ImportError: Error { case unsupported, tooLarge, locked, noText, unreadable }
struct SlipDocument: Sendable {
    let pages: [Data] // transient, orientation-normalised page previews
    let lines: [SlipLine]
    var raw: String { lines.map(\.text).joined(separator:"\n") }
}
enum SlipReader {
    static let maximumBytes = 15_000_000
    static func read(_ data:Data, language:String, forceVision:Bool = false) throws -> SlipDocument {
        guard !data.isEmpty else { throw ImportError.unsupported }
        guard data.count <= maximumBytes else { throw ImportError.tooLarge }
        try Task.checkCancellation()
        var previews = [Data]()
        var result = [SlipLine]()
        if data.prefix(1024).range(of:Data("%PDF-".utf8)) != nil, let pdf = PDFDocument(data:data) {
            guard !pdf.isLocked else { throw ImportError.locked }
            guard (1...12).contains(pdf.pageCount) else { throw ImportError.tooLarge }
            for i in 0..<pdf.pageCount {
                try Task.checkCancellation()
                try autoreleasepool {
                    guard let page = pdf.page(at:i), let ref = page.pageRef else { throw ImportError.unreadable }
                    let image = try raster(ref)
                    previews.append(try jpeg(image))
                    let text = page.string?.trimmingCharacters(in:.whitespacesAndNewlines) ?? ""
                    if text.utf8.count > 100_000 { throw ImportError.tooLarge }
                    if !forceVision, text.contains(where:\.isNumber), text.contains(where:\.isLetter) {
                        result += text.split(whereSeparator:\.isNewline).map { SlipLine(text:String($0),page:i+1) }
                    } else {
                        result += try recognize(image,language:language,page:i+1)
                    }
                }
            }
        } else {
            let image = try photo(data)
            previews.append(try jpeg(image))
            result = try recognize(image,language:language,page:1)
        }
        guard !result.isEmpty else { throw ImportError.noText }
        guard result.count <= 3000, result.allSatisfy({ $0.text.utf8.count < 4096 }) else { throw ImportError.tooLarge }
        try Task.checkCancellation()
        return SlipDocument(pages:previews,lines:result)
    }
    static func photo(_ data:Data) throws -> CGImage {
        guard let source = CGImageSourceCreateWithData(data as CFData,nil),
              CGImageSourceGetCount(source) == 1 else { throw ImportError.unsupported }
        let options: [CFString:Any] = [kCGImageSourceCreateThumbnailFromImageAlways:true,
            kCGImageSourceCreateThumbnailWithTransform:true,kCGImageSourceThumbnailMaxPixelSize:2600]
        guard let image = CGImageSourceCreateThumbnailAtIndex(source,0,options as CFDictionary) else { throw ImportError.unreadable }
        return image
    }
    static func raster(_ page:CGPDFPage) throws -> CGImage {
        let source = page.getBoxRect(.cropBox)
        let sideways = page.rotationAngle % 180 != 0
        guard source.width.isFinite, source.height.isFinite, source.width > 0, source.height > 0 else { throw ImportError.unreadable }
        let scale = 2400 / max(source.width,source.height)
        let width = (sideways ? source.height : source.width) * scale
        let height = (sideways ? source.width : source.height) * scale
        guard width >= 20, height >= 20, width <= 2500, height <= 2500,
              let context = CGContext(data:nil,width:Int(width),height:Int(height),bitsPerComponent:8,bytesPerRow:0,
                                      space:CGColorSpaceCreateDeviceRGB(),bitmapInfo:CGImageAlphaInfo.noneSkipLast.rawValue) else { throw ImportError.unreadable }
        let rect = CGRect(x:0,y:0,width:width,height:height)
        context.setFillColor(gray:1,alpha:1)
        context.fill(rect)
        context.concatenate(page.getDrawingTransform(.cropBox,rect:rect,rotate:0,preserveAspectRatio:true))
        context.drawPDFPage(page)
        guard let image = context.makeImage() else { throw ImportError.unreadable }
        return image
    }
    static func jpeg(_ image:CGImage) throws -> Data {
        let bytes = NSMutableData()
        guard let dest = CGImageDestinationCreateWithData(bytes,"public.jpeg" as CFString,1,nil) else { throw ImportError.unreadable }
        CGImageDestinationAddImage(dest,image,[kCGImageDestinationLossyCompressionQuality:0.86] as CFDictionary)
        guard CGImageDestinationFinalize(dest) else { throw ImportError.unreadable }
        return bytes as Data
    }
    static func recognize(_ image:CGImage,language:String,page:Int) throws -> [SlipLine] {
        let request = VNRecognizeTextRequest()
        request.recognitionLevel = .accurate
        request.usesLanguageCorrection = false
        let supported = try request.supportedRecognitionLanguages()
        let prefix = String(language.prefix(2))
        if let preferred = supported.first(where:{ $0 == language }) ?? supported.first(where:{ $0.hasPrefix(prefix) }) {
            request.recognitionLanguages = [preferred]
            if prefix != "en", supported.contains("en-US") { request.recognitionLanguages.append("en-US") }
        } else { request.automaticallyDetectsLanguage = true }
        try Task.checkCancellation()
        try VNImageRequestHandler(cgImage:image,options:[:]).perform([request])
        try Task.checkCancellation()
        typealias Block = (box:CGRect,text:String,confidence:Float)
        var groups = [[Block]]()
        for observation in (request.results ?? []).sorted(by:{ $0.boundingBox.midY > $1.boundingBox.midY }) {
            guard let candidate = observation.topCandidates(1).first else { continue }
            let box = observation.boundingBox
            let block: Block = (box,candidate.string,candidate.confidence)
            if let first = groups.last?.first, abs(first.box.midY - box.midY) < min(first.box.height,box.height) * 0.45 {
                groups[groups.count-1].append(block)
            } else { groups.append([block]) }
        }
        return groups.map { group in
            let cells = group.sorted { $0.box.minX < $1.box.minX }.map {
                SlipCell(text:$0.text,center:Double($0.box.midX))
            }
            return SlipLine(text:cells.map(\.text).joined(separator:" "),page:page,
                            confidence:group.map(\.confidence).min(),columns:cells)
        }
    }
}
#endif
