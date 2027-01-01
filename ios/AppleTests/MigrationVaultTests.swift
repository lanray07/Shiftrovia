import XCTest
@testable import Shiftrovia

final class MigrationVaultTests: XCTestCase {
    func testJavaEncryptedBackup() throws {
        // Fictional payroll fixture encrypted independently with the JDK 17 Android-compatible envelope.
        let bytes = try XCTUnwrap(Data(base64Encoded:"U0hGVEJLMDLfh+coMSvBg5gLAcOaGwEnvrRAq+xjgL8NMn0d6LVdA4HvcY9x/Q+IswA0vrwp2TWlDrbVx/5VljOTh2wytAuibmaMQv84b2fwyQatsx4JWZOY/Hh0LkIw5JnmakEw8D38JfKrPZmX82c+DD+eiNcf3jwlgCLFO8z48yXBWeb+pTK98wHFybkseneOXCjRjBDuHYcGZatKEp8oOj2Aq2i8GoUrX3IDyl9bXkWhN3cjgtXBDFTT3inLsNabRx7alnUs5cZQpsJ1sWFDmX5vwz6ZGaUgk9jiCOWOwlxVnUNvi0ooERFHrZMDV286NWAvhjBMHr2YCkYAzwhdnO5OslJjSiuYiJzeuzxlQhArBsWmPGFaV3HUarsT7YeovEa+IoF0GgWLlFfQaix9jzYOIBLPdARBU/yGYSoyp/knp7ImFPPg1A03GYGWeRjl6qEA4DUmOpfbn3S0mx7PPmM5LoK3zS9f+E/N/P2I1HGhwzicJGdaIJzSYGCmSdPBA6naeFDKaend7ApQ4sQbyN0DZf8rwWJqol0DmSYyF59mnmRdAe/4rDupWEjPeGSH2bRQ/dIuiJhPrqc0Xd2AMgUS8kJ4LQnXjeRyCHmsuThnJFEIRBpt6zYBoeKQ6ygSfTjey9f+anKv/qMQd+m996w0PWV7rTyGHVQbIUqxg36f4qqVjjgoz0MWhK+wuBSFEN+9wcnAiSEQ+TvltVpsZ19LFke2a2SWjtpu6Seqk6/r/TaO3On9yFk4ejnDbxDX1afoniGH4TR3SSoksGFiYmxtqeUOhXNvVzTCf/dfOUQm//5A+QaM9bLLWSsXfXq3OP7ez68fAmcrqVouZh29vV6ZJ3uBNiyZtorUo83fFl30nTPkDQNb1j4P3baGTsJP3OXC44LeAAj6U1II+lVcObNuxvWIIhF9wOGSqB2bljVHKOX8f/mdK0taEBnQIQs0QX6FGeUW+l6vnHIHIKRNK85NSvJyCQh4CyjPkm7Dd9v+KCaNin2T6SKSij+2wxzimuj4f2HASdAmy3cB4Z+MkE5AfzcuyAayK2tgMWUAi4zS+xXt4IdxfOgrLF7bWg5d4tKhkggYNAtqhq7+vujLYjmFbr/EEHPNgK2EskoJGTsmEJzn9j2sZ0IelZ2cookThMN9peoLrR5BK35cKZHUfNCfdno1Q23Uwx9lqELlWyWeexLaAKM+S7Bp5uFNr287yCnIcfHFMZujZvyMLB+yNjgfkAcizg46qipAwcD5GoMwePh7tQpwIzxv+XLSS5lX9oQLUoY16+ll90hikrO6JhhOYyyazvzypnmiumD2o0pZLsaDKhNNn3uMzVxKeI0u4n02mdexC/VSl4noeevibkiJUNDZgqV5oGTOgyDYFJt/plrRTJQlpr2QHfdIhuRn/qiCMjvQr0lVbpfJP2Jl86NOKd+gj9K866JEgbI61ww7hxccCfIWTTify083H1hJk0KAKra5MYvAn0y/W7ohYm3PA3LivBMiACi47RJFc3EQ6iO5Cu+p+Q8oGZH8DsQEziPd6cjNqmkcUYcAYjqybixWZAehevYs5ouImTW4TvC1a84zGHE9u7LHRHeLdC4+dxTwRlBgv4OEo/z7BTcW9dDsesLovs/SEPmSzAhAq1qF5v9hBWWL44LbKiyxJDvjiFwS4m717UOFR5hchjfzy/olP1rqFdJABuOEbYJbD8y9vn+oXoFNUzxVRTCH0KzuNNzlQj6bYInNMSXX"))
        XCTAssertThrowsError(try Vault.open(bytes,password:"FictionalOops!"))
        var damaged = bytes
        damaged[damaged.count-1] ^= 1
        XCTAssertThrowsError(try Vault.open(damaged,password:"FictionalOnly!"))
        XCTAssertThrowsError(try Vault.open(Data(bytes.dropLast(16)),password:"FictionalOnly!"))
        let book = try Vault.open(bytes,password:"FictionalOnly!")
        let shift = try XCTUnwrap(book.shifts.first)
        XCTAssertEqual(shift.job,book.jobs.first?.id)
        XCTAssertEqual(shift.payable,450)
        XCTAssertEqual(shift.basis,.daily)
        XCTAssertEqual(shift.threshold,360)
        XCTAssertEqual(shift.hourly,2)
        XCTAssertEqual(try shift.window?.eligible(shift),330)
        XCTAssertEqual(shift.notes,"Nights")
    }
}
