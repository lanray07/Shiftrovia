import Foundation
import XCTest
@testable import Ledger

final class AccessGateTests: XCTestCase {
    func testDeniedSetupLeavesRecordsAccessible() throws {
        var gate = AccessGate(enabled: false)
        let token = try XCTUnwrap(gate.begin(target: true))
        XCTAssertNil(gate.begin(target: true))
        XCTAssertFalse(gate.complete(token, granted: false))
        gate.background()
        XCTAssertTrue(gate.isUnlocked)
        XCTAssertFalse(gate.enabled)
    }

    func testBackgroundInvalidatesUnlockEvenDuringRetry() throws {
        var gate = AccessGate(enabled: true)
        XCTAssertNil(gate.begin(target: false))
        let first = try XCTUnwrap(gate.begin())
        gate.background()
        let second = try XCTUnwrap(gate.begin())
        XCTAssertFalse(gate.complete(first, granted: true))
        XCTAssertFalse(gate.isUnlocked)
        XCTAssertEqual(gate.pending, second)
        XCTAssertFalse(gate.complete(second, granted: false))
        XCTAssertFalse(gate.isUnlocked)
    }

    func testDisableNeedsFreshApproval() throws {
        var gate = AccessGate(enabled: false)
        let setup = try XCTUnwrap(gate.begin(target: true))
        XCTAssertTrue(gate.complete(setup, granted: true))
        let disable = try XCTUnwrap(gate.begin(target: false))
        gate.background()
        XCTAssertFalse(gate.complete(disable, granted: true))
        XCTAssertTrue(gate.enabled)
        XCTAssertFalse(gate.isUnlocked)
        let unlock = try XCTUnwrap(gate.begin())
        XCTAssertTrue(gate.complete(unlock, granted: true))
        let denied = try XCTUnwrap(gate.begin(target: false))
        XCTAssertFalse(gate.complete(denied, granted: false))
        XCTAssertTrue(gate.enabled)
        let retry = try XCTUnwrap(gate.begin(target: false))
        XCTAssertTrue(gate.complete(retry, granted: true))
        gate.background()
        XCTAssertTrue(gate.isUnlocked)
        XCTAssertFalse(gate.enabled)
    }

    func testWidgetClearsExistingTimeEvenDuringUnlockedSession() throws {
        let suite = "WidgetTest-\(UUID())"
        let shared = try XCTUnwrap(UserDefaults(suiteName: suite))
        defer { shared.removePersistentDomain(forName: suite) }
        let date = Date(timeIntervalSince1970: 1900000000)
        var gate = AccessGate(enabled: false)
        gate.publishNext(date, to: shared)
        XCTAssertEqual(shared.object(forKey: "next") as? Date, date)
        let setup = try XCTUnwrap(gate.begin(target: true))
        XCTAssertTrue(gate.complete(setup, granted: true))
        XCTAssertTrue(gate.isUnlocked)
        gate.publishNext(date, to: shared)
        XCTAssertNil(shared.object(forKey: "next"))
        gate.background()
        gate.publishNext(date, to: shared)
        XCTAssertNil(shared.object(forKey: "next"))
    }
}
