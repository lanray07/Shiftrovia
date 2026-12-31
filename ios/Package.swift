// swift-tools-version: 6.0
import PackageDescription
let package = Package(name: "Shiftrovia", platforms: [.macOS(.v13), .iOS(.v17)], targets: [
    .target(name: "Ledger"),
    .testTarget(name: "LedgerTests", dependencies: ["Ledger"])
])

