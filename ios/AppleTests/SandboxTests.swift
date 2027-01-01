import StoreKit
import XCTest
@testable import Shiftrovia

// Run explicitly on a development-signed device. These checks never start a purchase.
final class SandboxTests: XCTestCase {
    #if os(iOS) && !targetEnvironment(simulator)
    @MainActor func testSandboxProduct() async throws {
        let access = Purchases()
        XCTAssertNil(Bundle.main.url(forResource:"Shiftrovia",withExtension:"storekit"))
        await access.load()
        let product = try XCTUnwrap(access.product)
        XCTAssertEqual(product.id,"shiftrovia_premium_lifetime")
        XCTAssertEqual(product.type,.nonConsumable)
        XCTAssertFalse(product.displayPrice.isEmpty)
        let current = await Storefront.current
        let storefront = try XCTUnwrap(current)
        XCTAssertGreaterThan(product.price, 0)
        if storefront.countryCode == "GBR" {
            XCTAssertEqual(product.price,Decimal(string:"9.99"))
            XCTAssertEqual(product.priceFormatStyle.currencyCode,"GBP")
        }
    }

    @MainActor func testPreviouslyPurchasedSandboxEntitlement() async throws {
        guard ProcessInfo.processInfo.environment["SHIFTROVIA_VERIFY_SANDBOX_PURCHASE"] == "1" else {
            throw XCTSkip("Requires a prior Sandbox Apple Account purchase on this device.")
        }
        let access = Purchases()
        await access.refresh()
        XCTAssertTrue(access.active)
        let result = await Transaction.latest(for:access.sku)
        guard case .verified(let transaction)? = result else {
            return XCTFail("No verified transaction for Premium")
        }
        XCTAssertEqual(transaction.appBundleID, "com.Shiftrovia.app")
        XCTAssertEqual(transaction.environment,.sandbox)
        XCTAssertEqual(transaction.productType,.nonConsumable)
        XCTAssertEqual(transaction.productID,access.sku)
        XCTAssertNil(transaction.revocationDate)
    }
    #endif
}
