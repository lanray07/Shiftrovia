import XCTest
final class Journey: XCTestCase {
    private func confirmAndSave(_ app:XCUIApplication) {
        let save = app.buttons["saveComparison"]
        let confirm = app.buttons["confirm"].firstMatch
        // Scroll the review form before tapping. Avoid the keyboard and partly visible rows.
        for _ in 0..<7 {
            if save.exists && save.isHittable && confirm.exists && confirm.isHittable { break }
            app.swipeUp(velocity:.slow)
        }
        XCTAssertTrue(save.waitForExistence(timeout:10))
        XCTAssertFalse(save.isEnabled)
        XCTAssertTrue(confirm.isHittable)
        confirm.tap()
        let enabled = NSPredicate(format:"isEnabled == true")
        let ready = XCTNSPredicateExpectation(predicate:enabled,object:save)
        XCTAssertEqual(XCTWaiter.wait(for:[ready],timeout:12),.completed)
        XCTAssertTrue(save.isEnabled)
        save.tap()
    }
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
        gross.typeText("1790\n")
        XCTAssertEqual(gross.value as? String,"1790")
        confirmAndSave(app)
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
        confirmAndSave(app)
        let delta = app.staticTexts["grossDelta"]
        XCTAssertTrue(delta.waitForExistence(timeout:12))
        XCTAssertTrue(delta.label.contains("60.00"))
    }
    func testVoiceNightShiftOpensReviewWithoutSaving() {
        continueAfterFailure = false
        let app = XCUIApplication()
        app.launchArguments = ["-fictionalPayroll","-capture","voice","-AppleLanguages","(en-GB)","-AppleLocale","en_GB","-language","en-GB"]
        app.launch()
        let input = app.textFields["voiceTranscript"]
        XCTAssertTrue(input.waitForExistence(timeout:25))
        input.tap()
        input.typeText("Tomorrow 8 pm to 8 am\n")
        XCTAssertTrue(app.buttons["saveShift"].waitForExistence(timeout:15))
        XCTAssertEqual(app.alerts.count,0)
        app.buttons["cancelDraft"].tap()
        XCTAssertTrue(input.waitForExistence(timeout:10))
        XCTAssertFalse(app.buttons["saveShift"].exists)
    }

    func testTypedVoiceFallbackWithLargeText() {
        continueAfterFailure = false
        let app = XCUIApplication()
        app.launchArguments = ["-fictionalPayroll","-capture","voice","-AppleLanguages","(en-GB)","-AppleLocale","en_GB","-language","en-GB","-UIPreferredContentSizeCategoryName","UICTContentSizeCategoryAccessibilityL"]
        app.launch()
        let input = app.textFields["voiceTranscript"]
        XCTAssertTrue(input.waitForExistence(timeout:25))
        if !input.isHittable { app.swipeUp(velocity:.slow) }
        XCTAssertFalse(input.label.isEmpty)
        input.tap()
        input.typeText("Show my next shift\n")
        let answer = app.staticTexts["voiceAnswer"]
        for _ in 0..<5 {
            if answer.waitForExistence(timeout:2) { break }
            app.swipeUp(velocity:.slow)
        }
        XCTAssertTrue(answer.label.hasPrefix("Show my next shift · "),answer.label)
        XCTAssertEqual(app.alerts.count,0)
    }
    func testSetupScalesWithDynamicType() {
        continueAfterFailure = false
        let app = XCUIApplication()
        let args = ["-fictionalPayroll", "-emptySetup", "-language", "en-GB",
                    "-UIPreferredContentSizeCategoryName"]
        let heading = app.staticTexts["setupWelcome"]
        app.launchArguments = args + ["UICTContentSizeCategoryL"]
        app.launch()
        XCTAssertTrue(heading.waitForExistence(timeout:25))
        let standard = heading.frame.height
        XCTAssertGreaterThan(standard, 0)
        app.terminate()
        app.launchArguments = args + ["UICTContentSizeCategoryAccessibilityL"]
        app.launch()
        XCTAssertTrue(heading.waitForExistence(timeout:25))
        XCTAssertGreaterThan(heading.frame.height, standard)
        for field in ["employerName", "hourly_rate"] {
            let input = app.textFields[field]
            for _ in 0..<6 {
                if input.exists && input.isHittable { break }
                app.swipeUp(velocity:.slow)
            }
            XCTAssertTrue(input.isHittable)
            XCTAssertFalse(input.label.isEmpty)
        }
        let save = app.buttons["saveEmployer"]
        if !save.exists { app.swipeUp(velocity:.slow) }
        XCTAssertTrue(save.exists)
        XCTAssertFalse(save.isEnabled)
    }
    func testLaunch() {
        let app = XCUIApplication()
        app.launchArguments = ["-reduceMotionForUITests","-AppleLanguages","(en-GB)","-AppleLocale","en_GB","-language","en-GB"]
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
