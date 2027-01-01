#if DEBUG && targetEnvironment(simulator)
import SwiftUI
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
