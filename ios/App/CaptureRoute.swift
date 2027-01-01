#if DEBUG && targetEnvironment(simulator)
import SwiftUI
// Only the dedicated debug simulator fixture accepts these eight screen names.
struct CaptureBatch: View {
    @State private var name = "home"
    var body: some View {
        CaptureRoute(screen:name).id(name)
            .task {
                let folder = URL.documentsDirectory
                let request = folder.appending(path:"capture-request")
                let ready = folder.appending(path:"capture-ready")
                var last = ""
                while !Task.isCancelled {
                    if let value = try? String(contentsOf:request,encoding:.utf8),
                       value != last, ["home","calendar","earnings","overtime","payslips","comparison","upcoming","voice"].contains(value) {
                        name = value
                        last = value
                        try? await Task.sleep(for:.seconds(2))
                        if Task.isCancelled { return }
                        try? value.write(to:ready,atomically:true,encoding:.utf8)
                    }
                    try? await Task.sleep(for:.milliseconds(200))
                }
            }
    }
}
struct CaptureRoute: View {
    let screen: String
    @Environment(Store.self) var store
    var body: some View {
        NavigationStack {
            if let estimate = store.estimate, let last = store.book.history.last {
                switch screen {
                case "calendar": Schedule(day:estimate.period.from)
                case "earnings": Earnings()
                case "overtime":
                    if let shift = estimate.trail.last?.shift { ShiftEditor(original:shift) }
                case "payslips": Review(estimate:estimate)
                case "comparison": Evidence(item:last)
                case "upcoming": Upcoming()
                case "voice": VoicePanel().navigationTitle(t("voice"))
                default: Home()
                }
            }
        }
    }
}
#endif
