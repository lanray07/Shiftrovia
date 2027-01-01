import VisionKit
import PDFKit
import PhotosUI
import SwiftUI

struct Scanner: UIViewControllerRepresentable {
    let done: (Result<Data?,Error>) -> Void
    func makeCoordinator() -> Coordinator { Coordinator(done) }
    func makeUIViewController(context:Context) -> VNDocumentCameraViewController {
        let camera = VNDocumentCameraViewController()
        camera.delegate = context.coordinator
        return camera
    }
    func updateUIViewController(_ controller:VNDocumentCameraViewController,context:Context) {}
    final class Coordinator: NSObject,VNDocumentCameraViewControllerDelegate {
        let done: (Result<Data?,Error>) -> Void
        init(_ done:@escaping (Result<Data?,Error>) -> Void) { self.done = done }
        func documentCameraViewControllerDidCancel(_ controller:VNDocumentCameraViewController) { done(.success(nil)) }
        func documentCameraViewController(_ controller:VNDocumentCameraViewController,didFailWithError error:Error) { done(.failure(error)) }
        func documentCameraViewController(_ controller:VNDocumentCameraViewController,didFinishWith scan:VNDocumentCameraScan) {
            guard (1...12).contains(scan.pageCount) else { done(.failure(ImportError.tooLarge)); return }
            let pdf = PDFDocument()
            for i in 0..<scan.pageCount {
                guard let page = PDFPage(image:scan.imageOfPage(at:i)) else { done(.failure(ImportError.unreadable)); return }
                pdf.insert(page,at:pdf.pageCount)
            }
            guard let data = pdf.dataRepresentation() else { done(.failure(ImportError.unreadable)); return }
            done(.success(data))
        }
    }
}

enum SlipSource {
    case file(URL)
    case photo(PhotosPickerItem)
    case bytes(Data)
    func load() async throws -> Data {
        switch self {
        case .file(let url):
            let granted = url.startAccessingSecurityScopedResource()
            defer { if granted { url.stopAccessingSecurityScopedResource() } }
            guard let size = try url.resourceValues(forKeys:[.fileSizeKey]).fileSize, size <= SlipReader.maximumBytes else { throw ImportError.tooLarge }
            let file = try FileHandle(forReadingFrom:url)
            defer { try? file.close() }
            guard let data = try file.read(upToCount:SlipReader.maximumBytes+1), data.count == size else { throw ImportError.unreadable }
            return data
        case .photo(let photo):
            guard let data = try await photo.loadTransferable(type:Data.self) else { throw ImportError.unreadable }
            return data
        case .bytes(let data): return data
        }
    }
}

struct SourceBadge: View {
    let source: SourceReference
    var body: some View {
        HStack {
            Label(t("page") + " " + String(source.page),systemImage:"doc.text")
            if let c = source.confidence { Text(c,format:.percent.precision(.fractionLength(0))) }
            else { Text("PDF") }
        }.font(.caption).foregroundStyle(.secondary)
    }
}

struct PagePreview: View {
    @Environment(\.dismiss) var dismiss
    let document: SlipDocument
    let reprocess: (Data) -> Void
    @State private var page = 0
    @State private var scale: CGFloat = 1
    @State private var turns = 0
    @State private var top = 0.0
    @State private var bottom = 1.0
    @State private var failed = false
    var body: some View {
        NavigationStack {
            VStack {
                if document.pages.count > 1 {
                    Stepper(t("page") + " \(page+1) / \(document.pages.count)",value:$page,in:0...(document.pages.count-1)).padding(.horizontal)
                }
                GeometryReader { area in
                    ScrollView([.horizontal,.vertical]) {
                        if let image = UIImage(data:document.pages[page]) {
                            let width = area.size.width * scale
                            let height = width * image.size.height / image.size.width
                            Image(uiImage:image).resizable().frame(width:width,height:height)
                                .overlay(alignment:.top) { Color.black.opacity(0.6).frame(height:height*top) }
                                .overlay(alignment:.bottom) { Color.black.opacity(0.6).frame(height:height*(1-bottom)) }
                                .rotationEffect(.degrees(Double(turns*90)))
                                .frame(width:turns%2 == 0 ? width : height,height:turns%2 == 0 ? height : width)
                        }
                    }
                }
                HStack {
                    Image(systemName:"magnifyingglass")
                    Slider(value:$scale,in:1...4).accessibilityLabel(t("zoom"))
                    Button { turns = (turns + 1) % 4 } label: { Image(systemName:"rotate.right").frame(width:44,height:44) }.accessibilityLabel(t("rotate"))
                }.padding(.horizontal)
                if document.pages.count == 1 {
                    DisclosureGroup(t("crop")) {
                        Slider(value:$top,in:0...(bottom-0.1)).accessibilityLabel(t("top_edge"))
                        Slider(value:$bottom,in:(top+0.1)...1).accessibilityLabel(t("bottom_edge"))
                    }.padding(.horizontal)
                    Button(t("read_again"),action:apply).buttonStyle(.borderedProminent)
                }
            }.navigationTitle(t("attachment_preview")).navigationBarTitleDisplayMode(.inline)
            .toolbar { Button(t("close")) { dismiss() } }
            .alert(t("ocr_failed"),isPresented:$failed) {}
        }
    }
    private func apply() {
        guard let original = UIImage(data:document.pages[page])?.cgImage else { failed = true; return }
        let h = CGFloat(original.height)
        let crop = CGRect(x:0,y:h*top,width:CGFloat(original.width),height:h*(bottom-top))
        guard let part = original.cropping(to:crop) else { failed = true; return }
        let w = CGFloat(part.width), height = CGFloat(part.height)
        let size = turns%2 == 0 ? CGSize(width:w,height:height) : CGSize(width:height,height:w)
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        let image = UIGraphicsImageRenderer(size:size,format:format).image { context in
            context.cgContext.translateBy(x:size.width/2,y:size.height/2)
            context.cgContext.rotate(by:CGFloat(turns) * .pi / 2)
            UIImage(cgImage:part).draw(in:CGRect(x:-w/2,y:-height/2,width:w,height:height))
        }
        guard let bytes = image.jpegData(compressionQuality:0.94) else { failed = true; return }
        dismiss()
        reprocess(bytes)
    }
}
