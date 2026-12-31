import XCTest
final class Journey: XCTestCase {
    func testLaunch() {
        let app = XCUIApplication()
        app.launchArguments = ["-AppleLanguages","(en-GB)","-AppleLocale","en_GB"]
        app.launch()
        let name = app.textFields["employerName"]
        if name.waitForExistence(timeout:8) {
            name.tap()
            name.typeText("Fictional Studio")
            let rate = app.textFields["hourly_rate"]
            rate.tap()
            rate.typeText("15")
            app.buttons["saveEmployer"].tap()
        }
        XCTAssertTrue(app.buttons["addShift"].waitForExistence(timeout:10))
        app.buttons["addShift"].tap()
        XCTAssertTrue(app.buttons["saveShift"].waitForExistence(timeout:5))
        app.buttons["saveShift"].tap()
        XCTAssertTrue(app.buttons["addShift"].waitForExistence(timeout:5))
    }
}
