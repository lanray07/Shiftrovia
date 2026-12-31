import XCTest
final class Journey: XCTestCase {
    func testDifference() {
        continueAfterFailure = false
        let app = XCUIApplication()
        app.launchArguments = ["-fictionalPayroll","-AppleLanguages","(en-GB)","-AppleLocale","en_GB","-language","en-GB"]
        app.launch()
        let shortcut = app.buttons["homeCompare"].firstMatch
        XCTAssertTrue(shortcut.waitForExistence(timeout:20))
        shortcut.tap()
        let compare = app.buttons["compare"]
        XCTAssertTrue(compare.waitForExistence(timeout:15))
        compare.tap()
        let gross = app.textFields["gross"]
        _ = app.textFields["regular_hours"].waitForExistence(timeout:8)
        for _ in 0..<6 {
            if gross.isHittable { break }
            app.swipeUp()
        }
        gross.tap()
        gross.typeText("1790")
        let toggle = app.switches["confirm"].firstMatch
        for _ in 0..<4 {
            if toggle.isHittable { break }
            app.swipeUp()
        }
        toggle.coordinate(withNormalizedOffset:CGVector(dx:0.92,dy:0.5)).tap()
        let save = app.buttons["saveComparison"]
        if !save.isHittable { app.swipeUp() }
        save.tap()
        let delta = app.staticTexts["grossDelta"]
        XCTAssertTrue(delta.waitForExistence(timeout:8))
        XCTAssertTrue(delta.label.contains("60.00"),delta.label)
        let shot = XCTAttachment(screenshot:app.screenshot())
        shot.name = "Comparison"
        shot.lifetime = .keepAlways
        add(shot)
    }
    func testLaunch() {
        let app = XCUIApplication()
        app.launchArguments = ["-AppleLanguages","(en-GB)","-AppleLocale","en_GB","-language","en-GB"]
        app.launch()
        let name = app.textFields["employerName"]
        if name.waitForExistence(timeout:25) {
            name.tap()
            name.typeText("Fictional Studio")
            let rate = app.textFields["hourly_rate"]
            rate.tap()
            rate.typeText("15")
            if !app.buttons["saveEmployer"].isHittable { app.swipeUp() }
            app.buttons["saveEmployer"].tap()
        }
        XCTAssertTrue(app.buttons["addShift"].waitForExistence(timeout:20))
        app.buttons["addShift"].tap()
        XCTAssertTrue(app.buttons["saveShift"].waitForExistence(timeout:15))
        app.buttons["saveShift"].tap()
        XCTAssertTrue(app.buttons["addShift"].waitForExistence(timeout:15))
    }
}
