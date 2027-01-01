import Foundation

struct AccessGate {
    private(set) var enabled: Bool
    private(set) var isUnlocked: Bool
    private(set) var pending: UUID?
    private var requested: Bool?

    init(enabled: Bool) {
        self.enabled = enabled
        isUnlocked = !enabled
    }

    // A nil target means unlock for this foreground session only.
    mutating func begin(target: Bool? = nil) -> UUID? {
        guard pending == nil else { return nil }
        if let target {
            guard isUnlocked, target != enabled else { return nil }
        } else if isUnlocked { return nil }
        requested = target
        pending = UUID()
        return pending
    }

    mutating func complete(_ token: UUID, granted: Bool) -> Bool {
        guard token == pending else { return false }
        pending = nil
        defer { requested = nil }
        guard granted else { return false }
        enabled = requested ?? enabled
        isUnlocked = true
        return true
    }

    mutating func background() {
        pending = nil
        requested = nil
        isUnlocked = !enabled
    }

    func publishNext(_ date: Date?, to shared: UserDefaults) {
        if !enabled, let date {
            shared.set(date, forKey: "next")
        } else {
            shared.removeObject(forKey: "next")
        }
    }
}
