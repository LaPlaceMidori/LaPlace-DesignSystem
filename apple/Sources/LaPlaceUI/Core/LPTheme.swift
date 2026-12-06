import AppKit
import SwiftUI

// MARK: - Accent Preset Model & Shared 8-Color Palette (LDS 3.0)

/// One entry in the shared 8-color LaPlace suite accent palette.
public struct LPAccentPreset: Identifiable, Hashable, Sendable {
    public let key: String
    public let name: String
    public let hex: String

    public var id: String { key }

    public var cleanHex: String {
        hex.replacingOccurrences(of: "#", with: "").uppercased()
    }

    public var color: Color {
        Color(laPlaceHex: hex)
    }

    public init(key: String, name: String, hex: String) {
        self.key = key
        self.name = name
        self.hex = hex
    }
}

/// Curated cross-suite accent, tag, highlight, and chart palettes shared by all LaPlace apps.
public enum LaPlacePalette {
    public static let readerDefaultHex = "5B5BD6"
    public static let listDefaultHex = "2E9E83"

    /// Canonical 8-color accent palette (synchronized with `tokens/laplace-tokens.json` & Android `LaPlacePalettes`).
    public static let accentPresets: [LPAccentPreset] = [
        LPAccentPreset(key: "indigo",   name: "墨韵靛", hex: "#5B5BD6"),
        LPAccentPreset(key: "emerald",  name: "翡翠绿", hex: "#2E9E83"),
        LPAccentPreset(key: "blue",     name: "海蓝色", hex: "#2563EB"),
        LPAccentPreset(key: "amber",    name: "琥珀金", hex: "#D97706"),
        LPAccentPreset(key: "violet",   name: "曜石紫", hex: "#8B5CF6"),
        LPAccentPreset(key: "crimson",  name: "绯红色", hex: "#E5484D"),
        LPAccentPreset(key: "teal",     name: "青碧色", hex: "#0D9488"),
        LPAccentPreset(key: "graphite", name: "石墨灰", hex: "#475569")
    ]

    /// Legacy & canonical key -> 6-char uppercase hex mapping.
    public static let keyToHex: [String: String] = [
        "indigo":   "5B5BD6",
        "emerald":  "2E9E83",
        "blue":     "2563EB",
        "amber":    "D97706",
        "violet":   "8B5CF6",
        "crimson":  "E5484D",
        "teal":     "0D9488",
        "graphite": "475569"
    ]

    /// Resolves either a canonical key (`"emerald"`, `"indigo"`, ...) or a hex string (`"#5B5BD6"`, `"2E9E83"`).
    /// Maps legacy system-blue `"007AFF"`, empty string, or `nil` to `defaultHex`.
    public static func resolveHex(_ raw: String?, defaultHex: String = readerDefaultHex) -> String {
        let fallback = defaultHex
            .trimmingCharacters(in: .whitespacesAndNewlines)
            .replacingOccurrences(of: "#", with: "")
            .uppercased()
        guard let raw else { return fallback }
        let trimmed = raw.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return fallback }

        if let mapped = keyToHex[trimmed.lowercased()] {
            return mapped
        }

        let stripped = trimmed
            .replacingOccurrences(of: "#", with: "")
            .replacingOccurrences(of: "0x", with: "")
            .replacingOccurrences(of: "0X", with: "")
            .uppercased()

        if stripped.isEmpty || stripped == "007AFF" {
            return fallback
        }
        if stripped.count == 6, UInt64(stripped, radix: 16) != nil {
            return stripped
        }
        return fallback
    }

    /// Resolves a key or hex string to a SwiftUI `Color` (returns `.primary` when `eInk` is true).
    public static func resolveColor(
        _ raw: String?,
        defaultHex: String = readerDefaultHex,
        eInk: Bool = false
    ) -> Color {
        if eInk { return .primary }
        let hex = resolveHex(raw, defaultHex: defaultHex)
        return Color(laPlaceHex: hex, fallback: Color(laPlaceHex: defaultHex))
    }

    /// Returns the Chinese display name for a preset key/hex, or `"自定义"` for custom hex colors.
    public static func presetName(for raw: String?, defaultHex: String = readerDefaultHex) -> String {
        let resolved = resolveHex(raw, defaultHex: defaultHex)
        if let match = accentPresets.first(where: { $0.cleanHex == resolved }) {
            return match.name
        }
        return "自定义"
    }

    public static let tagRGBPresets: [Int] = [
        0x5B5BD6, // Ink Indigo
        0x2E9E83, // Emerald
        0x2563EB, // Ocean Blue
        0xD97706, // Amber
        0xE5484D, // Crimson
        0x8B5CF6, // Violet
        0xEC4899, // Pink
        0x0D9488, // Teal
        0x475569  // Graphite
    ]

    public static let highlightHexPresets: [(name: String, hex: String)] = [
        ("黄色", "#F5D547"),
        ("绿色", "#6FCF97"),
        ("蓝色", "#6AA9F5"),
        ("粉色", "#F28DB2"),
        ("紫色", "#B794F4")
    ]

    public static let chartPalette: [Color] = [
        Color(laPlaceRGB: 0x5B5BD6),
        Color(laPlaceRGB: 0x2E9E83),
        Color(laPlaceRGB: 0x2563EB),
        Color(laPlaceRGB: 0xD97706),
        Color(laPlaceRGB: 0xE5484D),
        Color(laPlaceRGB: 0x8B5CF6)
    ]
}

// MARK: - LPTheme Tokens (LaPlace Design System 3.0)

/// Single source of truth for spacing, radii, typography, adaptive surfaces, semantic colors, shadows, and motion.
public enum LPTheme {

    // MARK: Spacing (4/8-pt grid)
    public enum Space {
        public static let xxs: CGFloat = 2
        public static let xs: CGFloat = 4
        public static let s: CGFloat = 8
        public static let m: CGFloat = 12
        public static let l: CGFloat = 16
        public static let xl: CGFloat = 24
        public static let xxl: CGFloat = 32
        public static let huge: CGFloat = 48
    }

    // MARK: Corner Radii (always `.continuous`)
    public enum Radius {
        public static let xs: CGFloat = 6
        public static let cover: CGFloat = 7
        public static let chip: CGFloat = 8
        public static let control: CGFloat = 12
        public static let card: CGFloat = 16
        public static let hero: CGFloat = 24
        public static let sheet: CGFloat = 24
    }

    // MARK: Max Readable Widths
    public enum Width {
        public static let form: CGFloat = 720
        public static let chat: CGFloat = 760
        public static let reader: CGFloat = 720
    }

    // MARK: Brand & Default Product Signatures
    public static let inkIndigo = Color(laPlaceRGB: 0x4F46E5)
    public static let inkViolet = Color(laPlaceRGB: 0x8B5CF6)
    public static let inkDeep = Color(laPlaceRGB: 0x2E2A8F)

    /// Default brand accent (Ink Indigo `#5B5BD6`).
    public static let brand = Color(laPlaceRGB: 0x5B5BD6)
    public static let brandPrimary = brand
    public static let brandHex = LaPlacePalette.readerDefaultHex
    public static let readerDefaultHex = LaPlacePalette.readerDefaultHex
    public static let listDefaultHex = LaPlacePalette.listDefaultHex

    public static var inkGradient: LinearGradient {
        LinearGradient(colors: [inkIndigo, inkViolet], startPoint: .topLeading, endPoint: .bottomTrailing)
    }

    public static var inkWash: LinearGradient {
        LinearGradient(
            colors: [inkIndigo.opacity(0.22), inkViolet.opacity(0.10), .clear],
            startPoint: .topLeading,
            endPoint: .bottomTrailing
        )
    }

    // MARK: Dynamic Accent Gradients & Resolution

    /// Derives a harmonious two-stop tonal pair from any dynamic accent color in HSB space.
    /// Keeps the user's hue faithful (emerald -> teal-mint, indigo -> violet, amber -> warm gold).
    public static func accentPair(for color: Color, isDark: Bool = false) -> (Color, Color) {
        var h: CGFloat = 0.67
        var s: CGFloat = 0.57
        var b: CGFloat = 0.84
        var a: CGFloat = 1.0

        var resolvedRGB: NSColor?
        if let appearance = NSAppearance(named: isDark ? .darkAqua : .aqua) {
            appearance.performAsCurrentDrawingAppearance {
                resolvedRGB = NSColor(color).usingColorSpace(.sRGB)
            }
        } else {
            resolvedRGB = NSColor(color).usingColorSpace(.sRGB)
        }

        guard let rgb = resolvedRGB else {
            return (color, color)
        }
        rgb.getHue(&h, saturation: &s, brightness: &b, alpha: &a)

        if s < 0.08 {
            let b1 = Double(b)
            let b2 = b1 > 0.55 ? max(0.20, b1 - 0.16) : min(0.92, b1 + 0.16)
            return (
                Color(hue: Double(h), saturation: Double(s), brightness: b1, opacity: Double(a)),
                Color(hue: Double(h), saturation: Double(s), brightness: b2, opacity: Double(a))
            )
        }

        let h1 = Double(h)
        let s1 = min(1.0, max(0.08, Double(s) * (isDark ? 0.96 : 1.02)))
        let b1 = isDark ? max(0.54, min(0.94, Double(b) * 1.08)) : min(0.92, Double(b))

        let h2 = (h1 + 0.045).truncatingRemainder(dividingBy: 1.0)
        let s2 = min(1.0, max(0.08, Double(s) * 0.90))
        let b2 = b1 < 0.78 ? min(0.96, b1 + 0.14) : max(0.36, b1 - 0.12)

        return (
            Color(hue: h1, saturation: s1, brightness: b1, opacity: Double(a)),
            Color(hue: h2, saturation: s2, brightness: b2, opacity: Double(a))
        )
    }

    public static func accentGradient(for color: Color, isDark: Bool = false) -> LinearGradient {
        let pair = accentPair(for: color, isDark: isDark)
        return LinearGradient(colors: [pair.0, pair.1], startPoint: .topLeading, endPoint: .bottomTrailing)
    }

    public static func accentHorizontalGradient(for color: Color, isDark: Bool = false) -> LinearGradient {
        let pair = accentPair(for: color, isDark: isDark)
        return LinearGradient(colors: [pair.0, pair.1], startPoint: .leading, endPoint: .trailing)
    }

    public static func accentWash(for color: Color, isDark: Bool = false) -> LinearGradient {
        let pair = accentPair(for: color, isDark: isDark)
        return LinearGradient(
            colors: [
                pair.0.opacity(isDark ? 0.24 : 0.16),
                pair.1.opacity(isDark ? 0.10 : 0.06),
                .clear
            ],
            startPoint: .topLeading,
            endPoint: .bottomTrailing
        )
    }

    /// Resolves a key (`"emerald"`, `"indigo"`, ...) or hex string (`"#5B5BD6"`). Legacy `"007AFF"`/empty maps to `defaultHex`.
    public static func resolvedAccentHex(_ raw: String?, defaultHex: String = brandHex) -> String {
        LaPlacePalette.resolveHex(raw, defaultHex: defaultHex)
    }

    /// Resolves a key or hex string into a SwiftUI `Color` (returns `.primary` when `eInk` is true).
    public static func resolvedAccent(
        hex raw: String?,
        defaultHex: String = brandHex,
        eInk: Bool = false
    ) -> Color {
        LaPlacePalette.resolveColor(raw, defaultHex: defaultHex, eInk: eInk)
    }

    // MARK: Adaptive Semantic Colors (aligned with Android & laplace-tokens.json)
    public static let success = Color.dynamic(light: 0x257952, dark: 0x4CD090)
    public static let warning = Color.dynamic(light: 0xD97706, dark: 0xF5B841)
    public static let danger  = Color.dynamic(light: 0xE5484D, dark: 0xF26D72)
    public static let info    = Color.dynamic(light: 0x2563EB, dark: 0x6CA8FF)

    // MARK: Unified 5-Color Highlight Palette
    public enum Highlight: String, CaseIterable, Identifiable, Sendable {
        case yellow, green, blue, pink, purple

        public var id: String { rawValue }

        public var hex: String {
            switch self {
            case .yellow: return "#F5D547"
            case .green:  return "#6FCF97"
            case .blue:   return "#6AA9F5"
            case .pink:   return "#F28DB2"
            case .purple: return "#B794F4"
            }
        }

        public var color: Color {
            switch self {
            case .yellow: return Color(laPlaceRGB: 0xF5D547)
            case .green:  return Color(laPlaceRGB: 0x6FCF97)
            case .blue:   return Color(laPlaceRGB: 0x6AA9F5)
            case .pink:   return Color(laPlaceRGB: 0xF28DB2)
            case .purple: return Color(laPlaceRGB: 0xB794F4)
            }
        }

        public var name: String {
            switch self {
            case .yellow: return "黄色"
            case .green:  return "绿色"
            case .blue:   return "蓝色"
            case .pink:   return "粉色"
            case .purple: return "紫色"
            }
        }
    }

    // MARK: Unified 6-Color Chart Categorical Palette
    public static let chartPalette: [Color] = LaPlacePalette.chartPalette

    // MARK: Adaptive Surfaces (Native macOS Seamless Chrome — use `@LPAmbient` for OLED / E-Ink aware values)
    public enum Surface {
        /// Window / page background matching native macOS window chrome seamlessly (zero toolbar seam).
        public static let canvas = Color(nsColor: .windowBackgroundColor)

        /// Elevated cards on canvas: crisp control background in Light mode, opaque softly lifted surface in Dark mode.
        public static let raised = Color(nsColor: NSColor(name: nil) { appearance in
            let isDark = appearance.bestMatch(from: [.darkAqua, .aqua]) == .darkAqua
            if isDark {
                var resolved = NSColor(srgbRed: 0x18 / 255.0, green: 0x1B / 255.0, blue: 0x22 / 255.0, alpha: 1)
                appearance.performAsCurrentDrawingAppearance {
                    if let base = NSColor.windowBackgroundColor.usingColorSpace(.sRGB) {
                        resolved = base.blended(withFraction: 0.06, of: .white) ?? base
                    }
                }
                return resolved
            } else {
                var resolved = NSColor.white
                appearance.performAsCurrentDrawingAppearance {
                    resolved = NSColor.controlBackgroundColor
                }
                return resolved
            }
        })

        /// Nested wells, inputs, and segmented tracks inside cards or canvas.
        public static let inset = Color(nsColor: NSColor(name: nil) { appearance in
            let isDark = appearance.bestMatch(from: [.darkAqua, .aqua]) == .darkAqua
            return isDark
                ? NSColor.white.withAlphaComponent(0.045)
                : NSColor.black.withAlphaComponent(0.045)
        })

        /// Quiet hover & pressed fills.
        public static let hover = Color.primary.opacity(0.06)
        public static let pressed = Color.primary.opacity(0.11)
    }

    // MARK: Typography (LDS 3.0 macOS Type Ramp — minimum size 11pt)
    public enum Typography {
        public static let largeTitle = Font.system(size: 32, weight: .bold)
        public static let title = Font.system(size: 22, weight: .bold)
        public static let title2 = Font.system(size: 18, weight: .semibold)
        public static let headline = Font.system(size: 15, weight: .semibold)
        public static let body = Font.system(size: 13.5, weight: .regular)
        public static let callout = Font.system(size: 13, weight: .regular)
        public static let calloutEmphasis = Font.system(size: 13, weight: .semibold)
        public static let caption = Font.system(size: 12, weight: .regular)
        public static let captionEmphasis = Font.system(size: 12, weight: .medium)
        public static let micro = Font.system(size: 11, weight: .medium)

        /// New York serif for book titles, excerpts, and quotes.
        public static func serif(_ size: CGFloat, weight: Font.Weight = .semibold) -> Font {
            .system(size: size, weight: weight, design: .serif)
        }

        /// SF Rounded tabular numerals; pair with `.contentTransition(.numericText())`.
        public static func numeric(_ size: CGFloat, weight: Font.Weight = .semibold) -> Font {
            .system(size: size, weight: weight, design: .rounded).monospacedDigit()
        }

        /// SF Rounded display / badge text.
        public static func rounded(_ size: CGFloat, weight: Font.Weight = .semibold) -> Font {
            .system(size: size, weight: weight, design: .rounded)
        }
    }

    // MARK: Two-Layer Soft Shadows
    public struct ShadowSpec: Sendable, Equatable {
        public let ambientRadius: CGFloat
        public let ambientY: CGFloat
        public let ambientOpacity: Double
        public let keyRadius: CGFloat
        public let keyY: CGFloat
        public let keyOpacity: Double

        public init(
            ambientRadius: CGFloat,
            ambientY: CGFloat,
            ambientOpacity: Double,
            keyRadius: CGFloat,
            keyY: CGFloat,
            keyOpacity: Double
        ) {
            self.ambientRadius = ambientRadius
            self.ambientY = ambientY
            self.ambientOpacity = ambientOpacity
            self.keyRadius = keyRadius
            self.keyY = keyY
            self.keyOpacity = keyOpacity
        }
    }

    public enum Shadow {
        public static let none = ShadowSpec(ambientRadius: 0, ambientY: 0, ambientOpacity: 0, keyRadius: 0, keyY: 0, keyOpacity: 0)
        public static let hairline = ShadowSpec(ambientRadius: 1, ambientY: 0, ambientOpacity: 0.04, keyRadius: 3, keyY: 1, keyOpacity: 0.05)
        public static let card = ShadowSpec(ambientRadius: 2, ambientY: 0, ambientOpacity: 0.04, keyRadius: 12, keyY: 4, keyOpacity: 0.07)
        public static let raised = ShadowSpec(ambientRadius: 3, ambientY: 1, ambientOpacity: 0.08, keyRadius: 22, keyY: 10, keyOpacity: 0.14)
        public static let floating = ShadowSpec(ambientRadius: 4, ambientY: 1, ambientOpacity: 0.10, keyRadius: 34, keyY: 16, keyOpacity: 0.22)
        public static let cover = ShadowSpec(ambientRadius: 1.5, ambientY: 0.5, ambientOpacity: 0.20, keyRadius: 10, keyY: 5, keyOpacity: 0.22)
    }

    // MARK: Motion Curves
    public enum Motion {
        public static let smooth = Animation.smooth(duration: 0.35)
        public static let snappy = Animation.snappy(duration: 0.28)
        public static let bouncy = Animation.bouncy(duration: 0.45, extraBounce: 0.1)
        public static let hover = Animation.smooth(duration: 0.18)
        public static let press = Animation.snappy(duration: 0.14)
        public static let numeric = Animation.smooth(duration: 0.5)
    }
}

// MARK: - Color Hex / RGB / Dynamic Helpers

public extension Color {
    /// Initializes a SwiftUI Color from a hex string (`#RRGGBB`, `RRGGBB`, `#AARRGGBB`, or `0xRRGGBB`).
    init(laPlaceHex hex: String, fallback: Color = LPTheme.brand) {
        let cleaned = hex
            .trimmingCharacters(in: .whitespacesAndNewlines)
            .replacingOccurrences(of: "#", with: "")
            .replacingOccurrences(of: "0x", with: "")
            .replacingOccurrences(of: "0X", with: "")

        guard let value = UInt64(cleaned, radix: 16) else {
            self = fallback
            return
        }

        switch cleaned.count {
        case 6:
            let r = Double((value >> 16) & 0xFF) / 255.0
            let g = Double((value >> 8) & 0xFF) / 255.0
            let b = Double(value & 0xFF) / 255.0
            self.init(.sRGB, red: r, green: g, blue: b, opacity: 1.0)
        case 8:
            let a = Double((value >> 24) & 0xFF) / 255.0
            let r = Double((value >> 16) & 0xFF) / 255.0
            let g = Double((value >> 8) & 0xFF) / 255.0
            let b = Double(value & 0xFF) / 255.0
            self.init(.sRGB, red: r, green: g, blue: b, opacity: a)
        default:
            self = fallback
        }
    }

    /// Initializes a SwiftUI Color from a 24-bit RGB integer (`0xRRGGBB`).
    init(laPlaceRGB rgb: Int, opacity: Double = 1.0) {
        let r = Double((rgb >> 16) & 0xFF) / 255.0
        let g = Double((rgb >> 8) & 0xFF) / 255.0
        let b = Double(rgb & 0xFF) / 255.0
        self.init(.sRGB, red: r, green: g, blue: b, opacity: opacity)
    }

    /// Converts a SwiftUI Color to an uppercase `#RRGGBB` hex string.
    var laPlaceHexString: String {
        let nsColor = NSColor(self).usingColorSpace(.sRGB) ?? NSColor.controlAccentColor
        let r = Int(round(max(0, min(1, nsColor.redComponent)) * 255))
        let g = Int(round(max(0, min(1, nsColor.greenComponent)) * 255))
        let b = Int(round(max(0, min(1, nsColor.blueComponent)) * 255))
        return String(format: "#%02X%02X%02X", r, g, b)
    }

    /// Converts a SwiftUI Color to a 24-bit RGB integer (`0xRRGGBB`).
    var laPlaceRGBInt: Int {
        let nsColor = NSColor(self).usingColorSpace(.sRGB) ?? NSColor.controlAccentColor
        let r = Int(round(max(0, min(1, nsColor.redComponent)) * 255))
        let g = Int(round(max(0, min(1, nsColor.greenComponent)) * 255))
        let b = Int(round(max(0, min(1, nsColor.blueComponent)) * 255))
        return (r << 16) | (g << 8) | b
    }

    /// Appearance-adaptive color from two 24-bit RGB values (`0xRRGGBB`).
    static func dynamic(light: Int, dark: Int) -> Color {
        Color(nsColor: NSColor(name: nil) { appearance in
            let isDark = appearance.bestMatch(from: [.darkAqua, .aqua]) == .darkAqua
            let v = isDark ? dark : light
            return NSColor(
                srgbRed: CGFloat((v >> 16) & 0xFF) / 255.0,
                green: CGFloat((v >> 8) & 0xFF) / 255.0,
                blue: CGFloat(v & 0xFF) / 255.0,
                alpha: 1.0
            )
        })
    }
}

// MARK: - View Typography Modifiers

public extension View {
    /// Screen title: 32pt bold, tight tracking.
    func lpLargeTitle() -> some View {
        font(LPTheme.Typography.largeTitle).tracking(-0.6)
    }

    func lpTitle() -> some View {
        font(LPTheme.Typography.title).tracking(-0.3)
    }

    func lpTitle2() -> some View {
        font(LPTheme.Typography.title2).tracking(-0.2)
    }

    func lpHeadline() -> some View {
        font(LPTheme.Typography.headline)
    }

    func lpBody() -> some View {
        font(LPTheme.Typography.body)
    }

    func lpCallout() -> some View {
        font(LPTheme.Typography.callout)
    }

    /// Secondary metadata (12pt, secondary foreground).
    func lpCaption() -> some View {
        font(LPTheme.Typography.caption).foregroundStyle(.secondary)
    }

    /// New York serif text for titles, excerpts, and quotes.
    func lpSerif(_ size: CGFloat = 15, weight: Font.Weight = .semibold) -> some View {
        font(LPTheme.Typography.serif(size, weight: weight))
    }

    /// Rounded monospaced numerals with smooth numeric transition.
    func lpNumeric(_ size: CGFloat = 20, weight: Font.Weight = .semibold) -> some View {
        font(LPTheme.Typography.numeric(size, weight: weight))
            .contentTransition(.numericText())
    }

    /// Subtle section overline label (11pt medium secondary).
    func lpOverline() -> some View {
        font(LPTheme.Typography.micro).foregroundStyle(.secondary).tracking(0.4)
    }
}

public extension ShapeStyle where Self == LinearGradient {
    /// `LPTheme.inkGradient` as a ShapeStyle: `.foregroundStyle(.laPlaceInk)`.
    static var laPlaceInk: LinearGradient { LPTheme.inkGradient }
}
