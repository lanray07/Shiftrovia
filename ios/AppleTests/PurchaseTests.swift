import StoreKit
import StoreKitTest
import SwiftUI
import XCTest
@testable import Shiftrovia

final class PurchaseTests: XCTestCase {
    #if targetEnvironment(simulator)
    @MainActor func testPendingPremiumRequiresApproval() async throws {
        let session = try SKTestSession(configurationFileNamed:"Shiftrovia")
        session.resetToDefaultState()
        session.clearTransactions()
        defer { session.clearTransactions(); session.resetToDefaultState() }
        session.disableDialogs = true
        session.askToBuyEnabled = true
        let access = Purchases()
        await access.load()
        XCTAssertNotNil(access.product)
        await access.buy(restore:false)
        XCTAssertEqual(access.notice,t("pending_payment"))
        XCTAssertFalse(access.processing)
        await access.refresh()
        XCTAssertFalse(access.active)
        let pending = try XCTUnwrap(session.allTransactions().first)
        try session.approveAskToBuyTransaction(identifier:pending.identifier)
        for _ in 0..<30 {
            await access.refresh()
            if access.active { break }
            try await Task.sleep(for:.milliseconds(200))
        }
        XCTAssertTrue(access.active)
        XCTAssertTrue(access.notice.isEmpty)
    }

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
        let restored = Purchases()
        await restored.buy(restore:true)
        XCTAssertTrue(restored.active)
        XCTAssertTrue(restored.notice.isEmpty)
        XCTAssertFalse(restored.processing)
        let purchase = try XCTUnwrap(session.allTransactions().first)
        try session.refundTransaction(identifier:purchase.identifier)
        for _ in 0..<20 {
            await reopened.refresh()
            if !reopened.active { break }
            try await Task.sleep(for:.milliseconds(200))
        }
        XCTAssertFalse(reopened.active)
        let afterRefund = Purchases()
        await afterRefund.buy(restore:true)
        XCTAssertFalse(afterRefund.active)
        XCTAssertEqual(afterRefund.notice, t("restore_empty"))
        XCTAssertFalse(afterRefund.processing)
    }
    @MainActor func testPendingApprovalUpdatesOpenPaywall() async throws {
        let session = try SKTestSession(configurationFileNamed:"Shiftrovia")
        session.resetToDefaultState()
        session.clearTransactions()
        defer { session.resetToDefaultState(); session.clearTransactions() }
        session.disableDialogs = true
        session.askToBuyEnabled = true
        let access = Purchases()
        let observer = Task { await access.listen() }
        defer { observer.cancel() }
        await access.load()
        await access.buy(restore:false)
        XCTAssertFalse(access.active)
        XCTAssertEqual(access.notice,t("pending_payment"))
        let pending = try XCTUnwrap(session.allTransactions().first)
        try session.approveAskToBuyTransaction(identifier:pending.identifier)
        for _ in 0..<50 {
            if access.active { break }
            try await Task.sleep(for:.milliseconds(200))
        }
        XCTAssertTrue(access.active)
        XCTAssertTrue(access.notice.isEmpty)
        await access.buy(restore:false)
        XCTAssertEqual(session.allTransactions().count,1)
    }

    @MainActor func testPendingDoesNotUnlock() async throws {
        let session = try SKTestSession(configurationFileNamed:"Shiftrovia")
        session.resetToDefaultState()
        session.clearTransactions()
        defer { session.resetToDefaultState(); session.clearTransactions() }
        session.disableDialogs = true
        session.askToBuyEnabled = true
        let access = Purchases()
        await access.load()
        await access.buy(restore:false)
        XCTAssertFalse(access.active)
        XCTAssertEqual(access.notice,t("pending_payment"))
        XCTAssertFalse(access.processing)
        let pending = try XCTUnwrap(session.allTransactions().first)
        try session.declineAskToBuyTransaction(identifier:pending.identifier)
        await access.refresh()
        XCTAssertFalse(access.active)
    }
    @MainActor func testEmptyRestoreAndPremiumScreen() async throws {
        let session = try SKTestSession(configurationFileNamed:"Shiftrovia")
        session.resetToDefaultState()
        session.clearTransactions()
        session.disableDialogs = true
        defer { session.resetToDefaultState() }
        let access = Purchases()
        await access.buy(restore:true)
        XCTAssertFalse(access.active)
        XCTAssertEqual(access.notice,t("restore_empty"))
        XCTAssertFalse(access.processing)
        access.notice = ""
        await access.load()
        let product = try XCTUnwrap(access.product)
        XCTAssertEqual(product.type,.nonConsumable)
        XCTAssertEqual(product.price,Decimal(string:"9.99"))
        let scene = try XCTUnwrap(UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }.first)
        let window = UIWindow(windowScene:scene)
        window.overrideUserInterfaceStyle = .light
        let host = UIHostingController(rootView:Paywall().environment(access).tint(Color(red:0.07,green:0.42,blue:0.36)))
        window.rootViewController = host
        window.isHidden = false
        defer { window.isHidden = true }
        try await Task.sleep(for:.seconds(2))
        XCTAssertFalse(access.loading)
        XCTAssertEqual(access.product?.id,access.sku)
        let renderer = UIGraphicsImageRenderer(bounds:window.bounds)
        let png = renderer.pngData { _ in
            XCTAssertTrue(window.drawHierarchy(in:window.bounds,afterScreenUpdates:true))
        }
        XCTAssertGreaterThan(png.count,10000)
        try png.write(to:URL.documentsDirectory.appending(path:"Premium.png"),options:.atomic)
        let evidence = XCTAttachment(data:png,uniformTypeIdentifier:"public.png")
        evidence.name = "Premium"
        evidence.lifetime = .keepAlways
        add(evidence)
    }
    #endif
}
