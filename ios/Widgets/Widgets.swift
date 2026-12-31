import SwiftUI
import WidgetKit
import ActivityKit

struct Entry: TimelineEntry {
    let date: Date
    let next: Date?
}
struct Provider: TimelineProvider {
    func placeholder(in context:Context) -> Entry { Entry(date:.now,next:nil) }
    func getSnapshot(in context:Context,completion:@escaping (Entry)->Void) { completion(current) }
    var current: Entry {
        let date = UserDefaults(suiteName:groupID)?.object(forKey:"next") as? Date
        return Entry(date:.now,next:date.flatMap { $0 > .now ? $0 : nil })
    }
    func getTimeline(in context:Context,completion:@escaping (Timeline<Entry>)->Void) {
        let item = current
        completion(Timeline(entries:[item],policy:item.next.map { .after($0) } ?? .never))
    }
}
struct NextWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind:"Next",provider:Provider()) { entry in
            VStack(alignment:.leading) {
                Label(t("next_shift"),systemImage:"clock").font(.caption)
                if let date = entry.next { Text(date.formatted()).bold().privacySensitive() }
                else { Text("—") }
            }.containerBackground(.background,for:.widget)
        }.configurationDisplayName("Shiftrovia").supportedFamilies([.systemSmall,.systemMedium,.accessoryRectangular])
    }
}
struct WorkActivity: Widget {
    var body: some WidgetConfiguration {
        ActivityConfiguration(for:WorkStatus.self) { context in
            HStack {
                Text(t(context.state.onBreak ? "break_running" : "timer_running"))
                Text(context.attributes.start,style:.timer)
            }.padding()
        } dynamicIsland: { context in
            DynamicIsland {
                DynamicIslandExpandedRegion(.center) { Text(context.attributes.start,style:.timer) }
            } compactLeading: { Image(systemName:context.state.onBreak ? "pause" : "clock") }
            compactTrailing: { Text(context.attributes.start,style:.timer).frame(width:60) }
            minimal: { Image(systemName:"clock") }
        }
    }
}
@main struct Widgets: WidgetBundle {
    var body: some Widget { NextWidget(); WorkActivity() }
}
