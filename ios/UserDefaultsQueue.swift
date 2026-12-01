import Foundation
import MatomoTracker

public final class UserDefaultsQueue: NSObject, Queue {
    private var items: [Event] {
        didSet {
            if autoSave {
                try? UserDefaultsQueue.write(items, to: userDefaults)
            }
        }
    }
    private let userDefaults: UserDefaults
    private let autoSave: Bool
    
    /// Max age (seconds) of a queued event. Older events are dropped instead of being sent,
    /// mirroring Android's `Tracker.setOfflineCacheAge`. `nil` or <= 0 = no limit.
    /// Access on the main thread (MatomoTracker reads the queue there).
    public var maxAge: TimeInterval? {
        didSet { dropExpiredEvents() }
    }

    init(_ userDefaults: UserDefaults, autoSave: Bool = false, maxAge: TimeInterval? = nil) {
        self.userDefaults = userDefaults
        self.autoSave = autoSave
        self.maxAge = maxAge
        self.items = (try? UserDefaultsQueue.readEvents(from: userDefaults)) ?? []
        super.init()
        dropExpiredEvents()
    }
    
    public var eventCount: Int {
        return items.count
    }
    
    public func enqueue(events: [Event], completion: (()->())?) {
        items.append(contentsOf: events)
        completion?()
    }
    
    public func first(limit: Int, completion: (_ items: [Event])->()) {
        dropExpiredEvents()
        let amount = [limit,eventCount].min()!
        let dequeuedItems = Array(items[0..<amount])
        completion(dequeuedItems)
    }
    
    public func remove(events: [Event], completion: ()->()) {
        items = items.filter({ event in !events.contains(where: { eventToRemove in eventToRemove.uuid == event.uuid })})
        completion()
    }
    
    public func save() throws {
        try UserDefaultsQueue.write(items, to: userDefaults)
    }

    /// Removes events older than `maxAge`. Events whose date can't be read are kept.
    private func dropExpiredEvents() {
        guard let maxAge = maxAge, maxAge > 0, !items.isEmpty else { return }
        let cutoff = Date().addingTimeInterval(-maxAge)
        let kept = items.filter { event in
            guard let date = UserDefaultsQueue.eventDate(event) else { return true }
            return date >= cutoff
        }
        if kept.count != items.count {
            items = kept
        }
    }
}

extension UserDefaultsQueue {
    
    private static let userDefaultsKey = "UserDefaultsQueue.items"
    
    private static func readEvents(from userDefaults: UserDefaults) throws -> [Event] {
        guard let data = userDefaults.data(forKey: userDefaultsKey) else { return [] }
        let decoder = JSONDecoder()
        return try decoder.decode([Event].self, from: data)
    }
    
    private static func write(_ events: [Event], to userDefaults: UserDefaults) throws {
        let encoder = JSONEncoder()
        let data = try encoder.encode(events)
        userDefaults.set(data, forKey: userDefaultsKey)
    }

    /// `Event.date` is internal to MatomoTracker, so read it from the encoded event.
    /// `JSONEncoder`'s default date strategy writes seconds since the reference date (2001-01-01).
    static func eventDate(_ event: Event) -> Date? {
        guard let data = try? JSONEncoder().encode(event),
              let json = try? JSONSerialization.jsonObject(with: data) as? [String: Any],
              let seconds = json["date"] as? Double else { return nil }
        return Date(timeIntervalSinceReferenceDate: seconds)
    }
}
