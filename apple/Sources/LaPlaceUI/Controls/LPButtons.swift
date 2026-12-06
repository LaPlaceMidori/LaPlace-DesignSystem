import SwiftUI

// MARK: - Core Button Styles (LDS 3.0 — Zero Heavy 1pt Gray Boxes)

private struct LPButtonBody: View {
    enum Kind { case primary, secondary, subtle, destructive }
    let configuration: ButtonStyleConfiguration
    let kind: Kind
    let compact: Bool

    @State private var hovering = false
    @Environment(\.isEnabled) private var isEnabled
    @LPAmbient private var ambient

    private var accent: Color { kind == .destructive ? LPTheme.danger : ambient.accent }

    var body: some View {
        let pressed = configuration.isPressed
        let shape = RoundedRectangle(
            cornerRadius: compact ? LPTheme.Radius.chip : LPTheme.Radius.control,
            style: .continuous
        )

        configuration.label
            .font(.system(size: compact ? 12 : 13, weight: .semibold))
            .padding(.horizontal, compact ? 12 : 16)
            .frame(minHeight: compact ? 28 : 34)
            .foregroundStyle(foreground)
            .background { background(shape: shape, pressed: pressed) }
            .overlay {
                if ambient.eInk && kind != .subtle {
                    shape.strokeBorder(Color.primary, lineWidth: 1)
                }
            }
            .contentShape(shape)
            .scaleEffect(pressed && !ambient.still ? 0.97 : 1)
            .opacity(isEnabled ? 1 : 0.45)
            .onHover { hovering = $0 }
            .animation(ambient.animation(LPTheme.Motion.press), value: pressed)
            .animation(ambient.animation(LPTheme.Motion.hover), value: hovering)
    }

    private var foreground: Color {
        switch kind {
        case .primary:
            return ambient.eInk ? (ambient.isDark ? .black : .white) : .white
        case .secondary:
            return ambient.eInk ? .primary : ambient.accent
        case .subtle:
            return hovering ? .primary : .secondary
        case .destructive:
            return ambient.eInk ? .primary : LPTheme.danger
        }
    }

    @ViewBuilder
    private func background(shape: RoundedRectangle, pressed: Bool) -> some View {
        switch kind {
        case .primary:
            if ambient.eInk {
                shape.fill(Color.primary)
            } else {
                shape
                    .fill(
                        LinearGradient(
                            colors: [
                                accent.mix(with: .white, by: hovering ? 0.14 : 0.08),
                                accent.mix(with: .black, by: pressed ? 0.14 : 0.04)
                            ],
                            startPoint: .top,
                            endPoint: .bottom
                        )
                    )
                    .shadow(color: accent.opacity(hovering ? 0.30 : 0.20), radius: hovering ? 8 : 5, x: 0, y: 2)
            }
        case .secondary, .destructive:
            shape.fill(ambient.tintFill(accent, pressed ? 0.22 : (hovering ? 0.17 : 0.11)))
        case .subtle:
            shape.fill(pressed ? LPTheme.Surface.pressed : (hovering ? LPTheme.Surface.hover : Color.clear))
        }
    }
}

/// Filled brand button (12pt regular / 8pt compact continuous rounded rect, dynamic `ambient.accent`).
public struct LPPrimaryButtonStyle: ButtonStyle {
    public var compact: Bool

    public init(compact: Bool = false) {
        self.compact = compact
    }

    public func makeBody(configuration: Configuration) -> some View {
        LPButtonBody(configuration: configuration, kind: .primary, compact: compact)
    }
}

/// Tinted-fill (dynamic accent @ 11%) button for secondary or destructive actions.
public struct LPSecondaryButtonStyle: ButtonStyle {
    public var compact: Bool
    public var destructive: Bool

    public init(compact: Bool = false, destructive: Bool = false) {
        self.compact = compact
        self.destructive = destructive
    }

    public func makeBody(configuration: Configuration) -> some View {
        LPButtonBody(configuration: configuration, kind: destructive ? .destructive : .secondary, compact: compact)
    }
}

private struct LPQuietIconBody: View {
    let configuration: ButtonStyleConfiguration
    let size: CGFloat
    let prominent: Bool
    let isActive: Bool

    @State private var hovering = false
    @Environment(\.isEnabled) private var isEnabled
    @LPAmbient private var ambient

    var body: some View {
        configuration.label
            .font(.system(size: 13, weight: .medium))
            .symbolRenderingMode(.hierarchical)
            .foregroundStyle(
                (prominent || isActive)
                    ? ambient.accent
                    : Color.primary.opacity(hovering ? 0.90 : 0.65)
            )
            .frame(width: size, height: size)
            .background(
                Circle().fill(
                    isActive
                        ? ambient.accentTintFill
                        : (configuration.isPressed ? LPTheme.Surface.pressed : (hovering ? LPTheme.Surface.hover : .clear))
                )
            )
            .overlay {
                if ambient.eInk && (hovering || isActive) {
                    Circle().strokeBorder(Color.primary, lineWidth: 1)
                }
            }
            .contentShape(Circle())
            .opacity(isEnabled ? 1 : 0.4)
            .onHover { hovering = $0 }
            .animation(ambient.animation(LPTheme.Motion.hover), value: hovering)
    }
}

/// Borderless circular icon button (minimum 28pt) with soft hover/pressed fill.
public struct LPQuietIconButtonStyle: ButtonStyle {
    public var size: CGFloat
    public var prominent: Bool

    public init(size: CGFloat = 28, prominent: Bool = false) {
        self.size = max(28, size)
        self.prominent = prominent
    }

    public func makeBody(configuration: Configuration) -> some View {
        LPQuietIconBody(configuration: configuration, size: size, prominent: prominent, isActive: false)
    }
}

public extension ButtonStyle where Self == LPPrimaryButtonStyle {
    static var lpPrimary: LPPrimaryButtonStyle { LPPrimaryButtonStyle() }
    static func lpPrimary(compact: Bool) -> LPPrimaryButtonStyle { LPPrimaryButtonStyle(compact: compact) }
}

public extension ButtonStyle where Self == LPSecondaryButtonStyle {
    static var lpSecondary: LPSecondaryButtonStyle { LPSecondaryButtonStyle() }
    static func lpSecondary(compact: Bool = false, destructive: Bool = false) -> LPSecondaryButtonStyle {
        LPSecondaryButtonStyle(compact: compact, destructive: destructive)
    }
}

public extension ButtonStyle where Self == LPQuietIconButtonStyle {
    static var lpQuietIcon: LPQuietIconButtonStyle { LPQuietIconButtonStyle() }
    static func lpQuietIcon(size: CGFloat, prominent: Bool = false) -> LPQuietIconButtonStyle {
        LPQuietIconButtonStyle(size: size, prominent: prominent)
    }
}

// MARK: - Convenience Button Views

/// Ergonomic LDS 3.0 action button wrapping `LPPrimaryButtonStyle` / `LPSecondaryButtonStyle` / subtle variant.
public struct LPActionButton: View {
    public enum Kind: Sendable { case primary, secondary, subtle, destructive }
    public enum Size: Sendable { case compact, regular, large }

    public let title: String
    public var symbol: String?
    public var kind: Kind
    public var size: Size
    public var minWidth: CGFloat?
    public let action: () -> Void

    @State private var hovering = false
    @Environment(\.isEnabled) private var isEnabled
    @LPAmbient private var ambient

    public init(
        _ title: String,
        symbol: String? = nil,
        kind: Kind = .secondary,
        size: Size = .regular,
        minWidth: CGFloat? = nil,
        action: @escaping () -> Void
    ) {
        self.title = title
        self.symbol = symbol
        self.kind = kind
        self.size = size
        self.minWidth = minWidth
        self.action = action
    }

    public init(
        title: String,
        symbol: String? = nil,
        kind: Kind = .secondary,
        size: Size = .regular,
        minWidth: CGFloat? = nil,
        action: @escaping () -> Void
    ) {
        self.init(title, symbol: symbol, kind: kind, size: size, minWidth: minWidth, action: action)
    }

    private var height: CGFloat {
        switch size {
        case .compact: return 28
        case .regular: return 34
        case .large:   return 38
        }
    }

    private var cornerRadius: CGFloat {
        size == .compact ? LPTheme.Radius.chip : LPTheme.Radius.control
    }

    private var hPad: CGFloat {
        switch size {
        case .compact: return 12
        case .regular: return 16
        case .large:   return 20
        }
    }

    private var fontSize: CGFloat {
        switch size {
        case .compact: return 12
        case .regular: return 13
        case .large:   return 13.5
        }
    }

    public var body: some View {
        let shape = RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
        let accent = kind == .destructive ? LPTheme.danger : ambient.accent

        Button(action: action) {
            HStack(spacing: size == .compact ? 5 : 6) {
                if let symbol {
                    Image(systemName: symbol)
                        .font(.system(size: size == .compact ? 11.5 : 12.5, weight: .semibold))
                }
                Text(title)
                    .font(.system(size: fontSize, weight: .semibold))
                    .lineLimit(1)
            }
            .padding(.horizontal, hPad)
            .frame(minWidth: minWidth, minHeight: height)
            .foregroundStyle(foregroundColor)
            .background {
                switch kind {
                case .primary:
                    if ambient.eInk {
                        shape.fill(Color.primary)
                    } else {
                        shape
                            .fill(
                                LinearGradient(
                                    colors: [
                                        accent.mix(with: .white, by: hovering ? 0.14 : 0.08),
                                        accent.mix(with: .black, by: 0.04)
                                    ],
                                    startPoint: .top,
                                    endPoint: .bottom
                                )
                            )
                            .shadow(
                                color: isEnabled ? accent.opacity(hovering ? 0.30 : 0.20) : .clear,
                                radius: hovering ? 8 : 5,
                                x: 0,
                                y: 2
                            )
                    }
                case .secondary, .destructive:
                    shape.fill(ambient.tintFill(accent, hovering ? 0.17 : 0.11))
                case .subtle:
                    shape.fill(hovering ? LPTheme.Surface.hover : Color.clear)
                }
            }
            .overlay {
                if ambient.eInk && kind != .subtle {
                    shape.strokeBorder(Color.primary, lineWidth: 1)
                }
            }
            .contentShape(shape)
            .opacity(isEnabled ? 1 : 0.45)
        }
        .buttonStyle(.plain)
        .onHover { hovering = $0 }
        .lpAnimation(LPTheme.Motion.hover, value: hovering)
    }

    private var foregroundColor: Color {
        switch kind {
        case .primary:
            return ambient.eInk ? (ambient.isDark ? .black : .white) : .white
        case .secondary:
            return ambient.eInk ? .primary : ambient.accent
        case .subtle:
            return hovering ? .primary : .secondary
        case .destructive:
            return ambient.eInk ? .primary : LPTheme.danger
        }
    }
}

/// Borderless tactile icon button with optional active highlight and tooltip.
public struct LPIconButton: View {
    public let symbol: String
    public var help: String
    public var isActive: Bool
    public var size: CGFloat
    public var prominent: Bool
    public let action: () -> Void

    @State private var hovering = false
    @Environment(\.isEnabled) private var isEnabled
    @LPAmbient private var ambient

    public init(
        symbol: String,
        help: String = "",
        isActive: Bool = false,
        size: CGFloat = 28,
        prominent: Bool = false,
        action: @escaping () -> Void
    ) {
        self.symbol = symbol
        self.help = help
        self.isActive = isActive
        self.size = max(28, size)
        self.prominent = prominent
        self.action = action
    }

    public var body: some View {
        Button(action: action) {
            Image(systemName: symbol)
                .font(.system(size: 13, weight: .medium))
                .symbolRenderingMode(.hierarchical)
                .foregroundStyle(
                    (isActive || prominent)
                        ? ambient.accent
                        : Color.primary.opacity(hovering ? 0.90 : 0.65)
                )
                .frame(width: size, height: size)
                .background(
                    Circle().fill(
                        isActive
                            ? ambient.accentTintFill
                            : (hovering ? LPTheme.Surface.hover : Color.clear)
                    )
                )
                .overlay {
                    if ambient.eInk && (hovering || isActive) {
                        Circle().strokeBorder(Color.primary, lineWidth: 1)
                    }
                }
                .contentShape(Circle())
                .opacity(isEnabled ? 1 : 0.4)
        }
        .buttonStyle(.plain)
        .onHover { hovering = $0 }
        .lpAnimation(LPTheme.Motion.hover, value: hovering)
        .help(help)
        .accessibilityLabel(help.isEmpty ? symbol : help)
    }
}
