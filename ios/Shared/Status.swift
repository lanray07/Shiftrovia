import ActivityKit
import Foundation
let groupID = "group.com.shiftrovia.ios"
struct WorkStatus: ActivityAttributes {
    struct ContentState: Codable, Hashable { let onBreak: Bool }
    let start: Date
}
