import SwiftUI

// MARK: - LPAmbient (Single Environment Contract)
//
// Apply `.lpAppearance(eInk:oled:accent:)` ONCE at each window root.
// Every LaPlaceUI component reads `@LPAmbient private var ambient`, merging:
//   E-Ink · OLED · Dynamic Accent · Reduce Motion · Reduce Transparency · ColorScheme.

public struct LPAppearance: Equatable, Sendable {
    public var eInk: Bool
    public var oled: Bool
    public var accent: Color

    public init(eInk: Bool = false, oled: Bool = false, accent: Color = LPTheme.brand) {
        self.eInk = eInk
        self.oled = oled
        self.accent = accent
    }
}

private struct LPAppearanceKey: EnvironmentKey {
    static let defaultValue = LPAppearance()
}

public extension EnvironmentValues {
    var lpAppearance: LPAppearance {
        get { self[LPAppearanceKey.self] }
        set { self[LPAppearanceKey.self] = newValue }
    }
}

public extension View {
    /// Publishes E-Ink, OLED, and dynamic accent switches to the subtree. Apply once at each window root.
    func lpAppearance(eInk: Bool = false, oled: Bool = false, accent: Color = LPTheme.brand) -> some View {
        let effectiveAccent: Color = eInk ? .primary : accent
        return self
            .environment(\.lpAppearance, LPAppearance(eInk: eInk, oled: oled, accent: accent))
            .tint(effectiveAccent)
    }

    /// Safely propagates E-Ink mode and disables implicit animations without `.saturation(0)` offscreen compositing bugs.
    func lpEInkAware(enabled: Bool) -> some View {
        self
            .transformEnvironment(\.lpAppearance) { $0.eInk = enabled }
            .transaction { tx in
                if enabled {
                    tx.animation = nil
                    tx.disablesAnimations = true
                }
            }
    }
}

public enum LPSurfaceLevel: Sendable {
    /// Window / page background.
    case canvas
    /// Elevated cards, settings groups, panels on canvas.
    case raised
    /// Nested fills inside cards, inputs, segmented tracks, wells.
    case inset
}

/// Resolved ambient values combining app switches and macOS accessibility settings.
public struct LPAmbientValues {
    public let eInk: Bool
    public let oled: Bool
    public let rawAccent: Color
    public let reduceMotion: Bool
    public let reduceTransparency: Bool
    public let colorScheme: ColorScheme

    public init(
        eInk: Bool,
        oled: Bool,
        accent: Color = LPTheme.brand,
        reduceMotion: Bool,
        reduceTransparency: Bool,
        colorScheme: ColorScheme
    ) {
        self.eInk = eInk
        self.oled = oled
        self.rawAccent = accent
        self.reduceMotion = reduceMotion
        self.reduceTransparency = reduceTransparency
        self.colorScheme = colorScheme
    }

    public var isDark: Bool { colorScheme == .dark }
    /// Suppresses all motion/animation (E-Ink or Reduce Motion).
    public var still: Bool { eInk || reduceMotion }
    /// Replaces Liquid Glass / translucent materials with opaque surfaces.
    public var flatChrome: Bool { eInk || reduceTransparency }
    /// Suppresses drop shadows.
    public var flatDepth: Bool { eInk }

    /// Dynamic app accent color (degrades to `.primary` in E-Ink).
    public var accent: Color { eInk ? .primary : rawAccent }

    /// Two-stop tonal pair derived dynamically from `accent` in HSB space.
    public var accentPair: (Color, Color) {
        eInk ? (.primary, .primary) : LPTheme.accentPair(for: rawAccent, isDark: isDark)
    }

    /// Dynamic tonal diagonal gradient derived from `accent`.
    public var accentGradient: LinearGradient {
        let pair = accentPair
        return LinearGradient(colors: [pair.0, pair.1], startPoint: .topLeading, endPoint: .bottomTrailing)
    }

    /// Dynamic horizontal gradient for progress bars and horizontal accents.
    public var accentHorizontalGradient: LinearGradient {
        let pair = accentPair
        return LinearGradient(colors: [pair.0, pair.1], startPoint: .leading, endPoint: .trailing)
    }

    /// Soft hero/empty-state wash derived from `accent` (transparent in E-Ink).
    public var accentWash: LinearGradient {
        if eInk {
            return LinearGradient(colors: [.clear, .clear], startPoint: .topLeading, endPoint: .bottomTrailing)
        }
        return LPTheme.accentWash(for: rawAccent, isDark: isDark)
    }

    /// Soft accent tint fill for badges, user chat bubbles, and subtle highlights.
    public var accentTintFill: Color {
        eInk ? Color.primary.opacity(0.06) : rawAccent.opacity(isDark ? 0.16 : 0.11)
    }

    /// Accent selection fill for selected sidebar rows, active cards, and active pills.
    public var accentSelectionFill: Color {
        eInk ? Color.primary.opacity(0.14) : rawAccent.opacity(isDark ? 0.22 : 0.14)
    }

    /// Animation gated on Reduce Motion / E-Ink.
    public func animation(_ a: Animation) -> Animation? { still ? nil : a }

    /// Resolves adaptive surface fill honoring Light / Dark / OLED / E-Ink.
    public func surface(_ level: LPSurfaceLevel) -> Color {
        if eInk {
            switch level {
            case .canvas, .raised: return isDark ? .black : .white
            case .inset: return isDark ? Color(laPlaceRGB: 0x161616) : Color(laPlaceRGB: 0xF5F5F5)
            }
        }
        if oled && isDark {
            switch level {
            case .canvas: return .black
            case .raised: return Color(laPlaceRGB: 0x101216)
            case .inset: return Color(laPlaceRGB: 0x181B22)
            }
        }
        switch level {
        case .canvas: return LPTheme.Surface.canvas
        case .raised: return LPTheme.Surface.raised
        case .inset: return LPTheme.Surface.inset
        }
    }

    /// `0.5pt` hairline color (crisp `1pt` monochrome outline in E-Ink).
    public var hairline: Color {
        if eInk { return Color.primary.opacity(0.85) }
        if oled && isDark { return Color.white.opacity(0.14) }
        return isDark ? Color.white.opacity(0.10) : Color.primary.opacity(0.075)
    }

    public var hairlineWidth: CGFloat { eInk ? 1.0 : 0.5 }

    /// Resolves an optional tint, redirecting `nil` and `.accentColor` to dynamic `accent`.
    public func resolveTint(_ tint: Color?) -> Color {
        if eInk { return .primary }
        guard let tint, tint != .accentColor else { return rawAccent }
        return tint
    }

    /// Tinted fill (default 12%). Redirects `.accentColor` to dynamic `accent`; neutral in E-Ink.
    public func tintFill(_ tint: Color, _ strength: Double = 0.12) -> Color {
        if eInk { return Color.primary.opacity(0.06) }
        let resolved = (tint == .accentColor) ? rawAccent : tint
        return resolved.opacity(strength)
    }

    /// Resolves a color, redirecting `.accentColor` to dynamic `accent` and degrading to `.primary` in E-Ink.
    public func tint(_ c: Color) -> Color {
        if eInk { return .primary }
        return c == .accentColor ? rawAccent : c
    }
}

/// `@LPAmbient private var ambient` — merges all appearance and accessibility switches into one value.
@propertyWrapper
public struct LPAmbient: DynamicProperty {
    @Environment(\.lpAppearance) private var appearance
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.accessibilityReduceTransparency) private var reduceTransparency
    @Environment(\.colorScheme) private var colorScheme

    public init() {}

    public var wrappedValue: LPAmbientValues {
        LPAmbientValues(
            eInk: appearance.eInk,
            oled: appearance.oled,
            accent: appearance.accent,
            reduceMotion: reduceMotion,
            reduceTransparency: reduceTransparency,
            colorScheme: colorScheme
        )
    }
}

// MARK: - Surface, Shadow, Animation & Canvas Modifiers

private struct LPShadowModifier: ViewModifier {
    let spec: LPTheme.ShadowSpec
    @LPAmbient private var ambient

    func body(content: Content) -> some View {
        let k: Double = ambient.isDark ? 1.6 : 1.0
        content
            .shadow(
                color: .black.opacity(ambient.flatDepth ? 0 : min(0.6, spec.ambientOpacity * k)),
                radius: spec.ambientRadius,
                x: 0,
                y: spec.ambientY
            )
            .shadow(
                color: .black.opacity(ambient.flatDepth ? 0 : min(0.6, spec.keyOpacity * k)),
                radius: spec.keyRadius,
                x: 0,
                y: spec.keyY
            )
    }
}

private struct LPSurfaceModifier<S: InsettableShape>: ViewModifier {
    let level: LPSurfaceLevel
    let shape: S
    let hairline: Bool
    @LPAmbient private var ambient

    func body(content: Content) -> some View {
        content
            .background(shape.fill(ambient.surface(level)))
            .overlay {
                if hairline || ambient.eInk {
                    shape.strokeBorder(ambient.hairline, lineWidth: ambient.hairlineWidth)
                }
            }
    }
}

private struct LPAnimationModifier<V: Equatable>: ViewModifier {
    let animation: Animation
    let value: V
    @LPAmbient private var ambient

    func body(content: Content) -> some View {
        content.animation(ambient.animation(animation), value: value)
    }
}

private struct LPCanvasModifier: ViewModifier {
    @LPAmbient private var ambient

    func body(content: Content) -> some View {
        content.background(ambient.surface(.canvas).ignoresSafeArea())
    }
}

public extension View {
    /// Two-layer soft shadow (automatically suppressed in E-Ink).
    func lpShadow(_ spec: LPTheme.ShadowSpec = LPTheme.Shadow.card) -> some View {
        modifier(LPShadowModifier(spec: spec))
    }

    /// Solid layered surface fill in any shape with optional `0.5pt` hairline (always outlined in E-Ink).
    func lpSurface<S: InsettableShape>(
        _ level: LPSurfaceLevel = .raised,
        in shape: S,
        hairline: Bool = true
    ) -> some View {
        modifier(LPSurfaceModifier(level: level, shape: shape, hairline: hairline))
    }

    /// Rounded-rectangle layered surface convenience (`.continuous` corner style).
    func lpSurface(
        _ level: LPSurfaceLevel = .raised,
        radius: CGFloat = LPTheme.Radius.card,
        hairline: Bool = true
    ) -> some View {
        lpSurface(level, in: RoundedRectangle(cornerRadius: radius, style: .continuous), hairline: hairline)
    }

    /// `.animation(_:value:)` that becomes a no-op under Reduce Motion or E-Ink.
    func lpAnimation<V: Equatable>(_ animation: Animation = LPTheme.Motion.smooth, value: V) -> some View {
        modifier(LPAnimationModifier(animation: animation, value: value))
    }

    /// Fills the window / detail area with the canvas surface (native macOS window background / OLED / E-Ink aware).
    func lpCanvasBackground() -> some View {
        modifier(LPCanvasModifier())
    }
}
