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
        XCTAssertEqual(gross.value as? String,"1790")
        let toggle = app.buttons["confirm"].firstMatch
        for _ in 0..<4 {
            if toggle.isHittable { break }
            app.swipeUp()
        }
        XCTAssertTrue(toggle.waitForExistence(timeout:10))
        toggle.tap()
        let save = app.buttons["saveComparison"]
        for _ in 0..<4 {
            if save.exists && save.isHittable { break }
            app.swipeUp(velocity:.slow)
        }
        XCTAssertTrue(save.isEnabled)
        save.tap()
        let delta = app.staticTexts["grossDelta"]
        XCTAssertTrue(delta.waitForExistence(timeout:8))
        XCTAssertTrue(delta.label.contains("60.00"),delta.label)
        let shot = XCTAttachment(screenshot:app.screenshot())
        shot.name = "Comparison"
        shot.lifetime = .keepAlways
        add(shot)
    }
    func testPDFReview() {
        continueAfterFailure = false
        let app = XCUIApplication()
        app.launchArguments = ["-fictionalPayroll","-capture","payslips","-AppleLanguages","(en-GB)","-AppleLocale","en_GB","-language","en-GB"]
        app.launch()
        let review = app.buttons["previewDocument"]
        XCTAssertTrue(review.waitForExistence(timeout:30))
        let use = app.buttons["use-gross"]
        for _ in 0..<6 {
            if use.isHittable { break }
            app.swipeUp(velocity:.slow)
        }
        XCTAssertTrue(use.label.contains("1,790.00"),use.label)
        use.tap()
        let gross = app.textFields["gross"]
        for _ in 0..<8 {
            if gross.isHittable { break }
            app.swipeUp(velocity:.slow)
        }
        XCTAssertEqual(gross.value as? String,"1790")
        let save = app.buttons["saveComparison"]
        for _ in 0..<4 {
            if save.isHittable { break }
            app.swipeUp(velocity:.slow)
        }
        XCTAssertFalse(save.isEnabled)
        let toggle = app.buttons["confirm"].firstMatch
        XCTAssertTrue(toggle.waitForExistence(timeout:10))
        toggle.tap()
        XCTAssertTrue(save.isEnabled)
        save.tap()
        let delta = app.staticTexts["grossDelta"]
        XCTAssertTrue(delta.waitForExistence(timeout:12))
        XCTAssertTrue(delta.label.contains("60.00"))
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
