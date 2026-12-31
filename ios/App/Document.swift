import PDFKit
import Vision
import VisionKit
import SwiftUI

enum Document {
    static func text(_ url: URL) throws -> String {
        let scoped = url.startAccessingSecurityScopedResource()
        defer { if scoped { url.stopAccessingSecurityScopedResource() } }
        guard let size = try url.resourceValues(forKeys:[.fileSizeKey]).fileSize, size <= 15_000_000 else { throw Fault.invalid }
        let data = try Data(contentsOf:url)
        guard url.pathExtension.lowercased() == "pdf" else { return try image(data) }
        return try pages(data)
    }
    static func pages(_ data:Data) throws -> String {
        guard let pdf = PDFDocument(data:data), !pdf.isLocked, (1...12).contains(pdf.pageCount) else { throw Fault.invalid }
        var pages = [String]()
        for i in 0..<pdf.pageCount {
            try Task.checkCancellation()
            guard let page = pdf.page(at:i) else { throw Fault.invalid }
            if let s = page.string, !s.trimmingCharacters(in:.whitespacesAndNewlines).isEmpty { pages.append(s) }
            else if let data = page.thumbnail(of:CGSize(width:1600,height:2200),for:.mediaBox).pngData() {
                pages.append(try image(data))
            }
        }
        return pages.joined(separator:"\n")
    }
    static func image(_ data: Data) throws -> String {
        let request = VNRecognizeTextRequest()
        request.recognitionLevel = .accurate
        request.automaticallyDetectsLanguage = true
        request.usesLanguageCorrection = false
        try VNImageRequestHandler(data:data,options:[:]).perform([request])
        let lines = (request.results ?? []).compactMap { $0.topCandidates(1).first }
        guard !lines.isEmpty else { throw Fault.invalid }
        return lines.map { ($0.confidence < 0.85 ? "? " : "") + $0.string }.joined(separator:"\n")
    }
}
struct Scanner: UIViewControllerRepresentable {
    let done: (Data?) -> Void
    func makeCoordinator() -> Coordinator { Coordinator(done) }
    func makeUIViewController(context:Context) -> VNDocumentCameraViewController {
        let camera = VNDocumentCameraViewController()
        camera.delegate = context.coordinator
        return camera
    }
    func updateUIViewController(_ controller:VNDocumentCameraViewController,context:Context) {}
    final class Coordinator: NSObject,VNDocumentCameraViewControllerDelegate {
        let done: (Data?) -> Void
        init(_ done:@escaping (Data?) -> Void) { self.done = done }
        func documentCameraViewControllerDidCancel(_ controller:VNDocumentCameraViewController) { done(nil) }
        func documentCameraViewController(_ controller:VNDocumentCameraViewController,didFailWithError error:Error) { done(nil) }
        func documentCameraViewController(_ controller:VNDocumentCameraViewController,didFinishWith scan:VNDocumentCameraScan) {
            let pdf = PDFDocument()
            guard (1...12).contains(scan.pageCount) else { done(nil); return }
            for i in 0..<scan.pageCount {
                if let page = PDFPage(image:scan.imageOfPage(at:i)) { pdf.insert(page,at:pdf.pageCount) }
            }
            done(pdf.dataRepresentation())
        }
    }
}
