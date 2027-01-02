import SwiftUI
import StoreKit
import EventKit
import UserNotifications
import ActivityKit
import WidgetKit
import AppIntents

@MainActor @Observable final class Purchases {
    let sku = "shiftrovia_premium_lifetime"
    private(set) var active = false
    var product: Product?
    var notice = ""
    var loading = false
    var processing = false
    func refresh() async {
        var allowed = false
        for await result in StoreKit.Transaction.currentEntitlements {
            if case .verified(let tx) = result, tx.productID == sku, tx.productType == .nonConsumable, tx.revocationDate == nil { allowed = true }
        }
        active = allowed
        if allowed { notice = "" }
    }
    func listen() async {
        await refresh()
        for await result in StoreKit.Transaction.updates {
            if case .verified(let tx) = result, tx.productID == sku {
                await refresh()
                await tx.finish()
            }
        }
    }
    private var loadID = UUID()
    func load() async {
        // A foreground refresh may overlap a lookup from the former storefront.
        let request = UUID()
        loadID = request
        product = nil
        loading = true
        let products = try? await Product.products(for:[sku])
        guard loadID == request else { return }
        loading = false
        product = products?.first { $0.id == sku && $0.type == .nonConsumable }
    }
    func buy(restore:Bool) async {
        guard !processing else { return }
        processing = true
        defer { processing = false }
        notice = ""
        do {
            if restore {
                try await AppStore.sync()
                await refresh()
                if !active { notice = t("restore_empty") }
                return
            }
            guard !active else { return }
            guard let product else { throw Fault.invalid }
            switch try await product.purchase() {
            case .success(.verified(let tx)) where tx.productID == sku:
                await refresh()
                await tx.finish()
            case .pending: notice = t("pending_payment")
            case .userCancelled: return
            default: throw Fault.invalid
            }
        } catch { notice = t("purchase_error") }
    }
}
struct Paywall: View {
    @Environment(\.scenePhase) private var phase
    @Environment(Purchases.self) var access
    @Environment(\.dismiss) var dismiss
    var body: some View {
        NavigationStack {
            List {
                Text("Shiftrovia Premium").font(.title.bold()).accessibilityAddTraits(.isHeader)
                Text(t("free_scope"))
                Text(t("premium_scope"))
                if access.active { Text(t("premium_active")) }
                else if access.loading { ProgressView() }
                else if let product = access.product {
                    Button(t("buy_premium") + " · " + product.displayPrice) { Task { await access.buy(restore:false) } }
                } else {
                    Text(t("purchase_error"))
                    Button(t("store_retry")) { Task { await access.load() } }
                }
                Button(t("restore_purchases")) { Task { await access.buy(restore:true) } }
                if access.processing { ProgressView() }
                if !access.notice.isEmpty {
                    Text(access.notice)
                        .onAppear { UIAccessibility.post(notification: .announcement, argument: access.notice) }
                }
            }.disabled(access.processing).toolbar { Button(t("close")) { dismiss() } }
            .task(id:phase) {
                guard phase == .active else { return }
                await access.load()
                await access.refresh()
            }
        }
    }
}
extension Store {
    func calendar(_ shift: Shift) async {
        let db = EKEventStore()
        do {
            guard try await db.requestFullAccessToEvents(), ready, unlocked,
                  book.shifts.contains(shift) else { throw Fault.invalid }
            let key = shift.id.uuidString
            let event: EKEvent
            if let id = book.events[key] {
                guard let found = db.event(withIdentifier:id), found.url?.absoluteString == "shiftrovia://shift/" + key else { throw Fault.invalid }
                event = found
            } else {
                event = EKEvent(eventStore:db)
                event.calendar = db.defaultCalendarForNewEvents
            }
            event.title = "Shiftrovia"
            event.url = URL(string:"shiftrovia://shift/" + key)
            event.startDate = shift.start
            event.endDate = shift.end
            try db.save(event,span:.thisEvent)
            if !save({ $0.events[key] = event.eventIdentifier }) && book.events[key] == nil { try db.remove(event,span:.thisEvent) }
        } catch { message = t("error") }
    }
    func removeExport(_ shift:Shift) async {
        let db = EKEventStore()
        let key = shift.id.uuidString
        do {
            guard let id = book.events[key], try await db.requestFullAccessToEvents(),
                  ready, unlocked, book.events[key] == id, book.shifts.contains(shift),
                  let event = db.event(withIdentifier:id), event.url?.absoluteString == "shiftrovia://shift/" + key else { throw Fault.invalid }
            try db.remove(event,span:.thisEvent)
            save { $0.events[key] = nil }
        } catch { message = t("error") }
    }
    func clearReminder(_ id:UUID) {
        let center = UNUserNotificationCenter.current()
        center.removePendingNotificationRequests(withIdentifiers:[id.uuidString])
        center.removeDeliveredNotifications(withIdentifiers:[id.uuidString])
    }
    func updateReminder(_ shift:Shift) async {
        let pending = await UNUserNotificationCenter.current().pendingNotificationRequests()
        guard ready, unlocked, book.shifts.contains(shift), let request = pending.first(where:{ $0.identifier == shift.id.uuidString }) else { return }
        let lead = request.content.userInfo["lead"] as? Int ?? 15
        clearReminder(shift.id)
        if !shift.completed && shift.start.timeIntervalSinceNow > Double(lead*60) {
            await remind(shift,lead:lead)
        }
    }
    func remind(_ shift:Shift,lead:Int = 15) async {
        let center = UNUserNotificationCenter.current()
        do {
            guard (0...10080).contains(lead), !shift.completed, try await center.requestAuthorization(options:[.alert,.sound]), ready, unlocked, book.shifts.contains(shift), shift.start.timeIntervalSinceNow > Double(lead*60) else { throw Fault.invalid }
            let content = UNMutableNotificationContent()
            content.title = "Shiftrovia"
            content.body = t("next_shift") + " · " + shift.start.formatted()
            content.userInfo = ["lead":lead]
            let trigger = UNTimeIntervalNotificationTrigger(timeInterval:max(1,shift.start.timeIntervalSinceNow-Double(lead*60)),repeats:false)
            try await center.add(UNNotificationRequest(identifier:shift.id.uuidString,content:content,trigger:trigger))
        } catch { message = t("notification_denied") }
    }
    func removeShift(_ s:Shift) {
        if save({ $0.shifts.removeAll { $0.id == s.id } }) {
            clearReminder(s.id)
        }
    }
    func refreshApple(_ data:Book,old:ClockRecord?) {
        if let shared = UserDefaults(suiteName:groupID) {
            let next = data.shifts.filter { !$0.completed && $0.start > .now }.map(\.start).min()
            gate.publishNext(next, to: shared)
            WidgetCenter.shared.reloadAllTimelines()
        }
        // A restore may replace one running timer with another. Activity attributes
        // are immutable, so end obsolete instances instead of reusing their start.
        let timer = gate.enabled ? nil : data.timer
        let content = ActivityContent(state:WorkStatus.ContentState(onBreak:timer?.paused != nil),staleDate:nil)
        var found = false
        for activity in Activity<WorkStatus>.activities {
            if let timer, !found, activity.attributes.start == timer.start,
               activity.activityState == .active || activity.activityState == .stale {
                found = true
                if activity.content.state != content.state {
                    Task { await activity.update(content) }
                }
            } else {
                Task { await activity.end(nil,dismissalPolicy:.immediate) }
            }
        }
        if let timer, !found, timer.start != old?.start, ActivityAuthorizationInfo().areActivitiesEnabled {
            _ = try? Activity.request(attributes:WorkStatus(start:timer.start),content:content,pushType:nil)
        }
    }
}
extension Notification.Name { static let openSlip = Notification.Name("OpenSlip") }
@MainActor enum Route { static var pending: Int? }
struct OpenComparison: AppIntent {
    static var title: LocalizedStringResource = "Open payslips"
    static var openAppWhenRun = true
    @MainActor func perform() async throws -> some IntentResult {
        Route.pending = 3
        NotificationCenter.default.post(name:.openSlip,object:nil)
        return .result()
    }
}
struct Shortcuts: AppShortcutsProvider {
    static var appShortcuts: [AppShortcut] {
        AppShortcut(intent:OpenComparison(),phrases:["Open payslips in \(.applicationName)"],shortTitle:"Payslips",systemImageName:"doc.text")
    }
}

