import StoreKit
import StoreKitTest
import XCTest
@testable import Shiftrovia

final class PurchaseTests: XCTestCase {
    #if targetEnvironment(simulator)
    @MainActor func testLocalPremiumLifecycle() async throws {
        let session = try SKTestSession(configurationFileNamed:"Shiftrovia")
        session.resetToDefaultState()
        session.clearTransactions()
        defer { session.clearTransactions() }
        session.disableDialogs = true
        let access = Purchases()
        await access.refresh()
        XCTAssertFalse(access.active)
        await access.load()
        let product = try XCTUnwrap(access.product)
        XCTAssertEqual(product.id,"shiftrovia_premium_lifetime")
        await access.buy(restore:false)
        XCTAssertTrue(access.active)
        let reopened = Purchases()
        await reopened.refresh()
        XCTAssertTrue(reopened.active)
        let purchase = try XCTUnwrap(session.allTransactions().first)
        try session.refundTransaction(identifier:purchase.identifier)
        for _ in 0..<20 {
            await reopened.refresh()
            if !reopened.active { break }
            try await Task.sleep(for:.milliseconds(200))
        }
        XCTAssertFalse(reopened.active)
    }
    #endif
}
