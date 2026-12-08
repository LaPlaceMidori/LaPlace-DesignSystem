// swift-tools-version: 6.2
import PackageDescription

let package = Package(
    name: "LaPlaceUI",
    defaultLocalization: "zh-Hans",
    platforms: [
        .macOS(.v26)
    ],
    products: [
        .library(
            name: "LaPlaceUI",
            targets: ["LaPlaceUI"]
        )
    ],
    targets: [
        .target(
            name: "LaPlaceUI",
            path: "Sources/LaPlaceUI"
        ),
        .testTarget(
            name: "LaPlaceUITests",
            dependencies: ["LaPlaceUI"],
            path: "Tests/LaPlaceUITests"
        )
    ],
    swiftLanguageModes: [.v5]
)
