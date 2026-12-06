import SwiftUI

// MARK: - Liquid Glass (Floating Chrome Only)
//
// Rules:
// - Apply ONLY to floating chrome (toasts, command palette, AI composer, floating reader bars, tooltips).
// - NEVER apply inside native `.toolbar` buttons (toolbar items already receive native macOS 26 glass).
// - NEVER stack glass on glass; primary content cards must use opaque `.lpSurface` / `LPSoftCard`.

private struct LPGlassModifier<S: InsettableShape>: ViewModifier {
    let shape: S
    let tint: Color?
    let interactive: Bool
    @LPAmbient private var ambient

    func body(content: Content) -> some View {
        if ambient.flatChrome {
            content
                .background(shape.fill(ambient.surface(.raised)))
                .overlay(shape.strokeBorder(ambient.hairline, lineWidth: ambient.hairlineWidth))
        } else {
            let resolvedTint = tint.map { ambient.tint($0).opacity(0.24) }
            content
                .glassEffect(.regular.tint(resolvedTint).interactive(interactive), in: shape)
        }
    }
}

public extension View {
    /// macOS 26 Liquid Glass in any shape with automatic opaque fallback (Reduce Transparency / E-Ink).
    func lpGlass<S: InsettableShape>(
        in shape: S,
        tint: Color? = nil,
        interactive: Bool = false
    ) -> some View {
        modifier(LPGlassModifier(shape: shape, tint: tint, interactive: interactive))
    }

    /// Liquid Glass capsule convenience.
    func lpGlassCapsule(tint: Color? = nil, interactive: Bool = false) -> some View {
        lpGlass(in: Capsule(style: .continuous), tint: tint, interactive: interactive)
    }

    /// Liquid Glass continuous rounded-rectangle convenience.
    func lpGlassRounded(
        radius: CGFloat = LPTheme.Radius.card,
        tint: Color? = nil,
        interactive: Bool = false
    ) -> some View {
        lpGlass(in: RoundedRectangle(cornerRadius: radius, style: .continuous), tint: tint, interactive: interactive)
    }
}

/// Floating Liquid Glass capsule container (pills, now-playing bars, floating controls over content).
public struct LPGlassCapsule<Content: View>: View {
    private let tint: Color?
    private let interactive: Bool
    private let padding: EdgeInsets
    private let content: Content
    @LPAmbient private var ambient

    public init(
        tint: Color? = nil,
        interactive: Bool = false,
        horizontalPadding: CGFloat = LPTheme.Space.l,
        verticalPadding: CGFloat = LPTheme.Space.s,
        @ViewBuilder content: () -> Content
    ) {
        self.tint = tint
        self.interactive = interactive
        self.padding = EdgeInsets(
            top: verticalPadding,
            leading: horizontalPadding,
            bottom: verticalPadding,
            trailing: horizontalPadding
        )
        self.content = content()
    }

    public var body: some View {
        let base = content
            .padding(padding)
            .lpGlassCapsule(tint: tint, interactive: interactive)
        if ambient.flatChrome {
            base.lpShadow(LPTheme.Shadow.raised)
        } else {
            base
        }
    }
}

/// Floating Liquid Glass rounded panel (command palette, floating inspector, AI composer).
public struct LPGlassPanel<Content: View>: View {
    private let radius: CGFloat
    private let tint: Color?
    private let padding: CGFloat
    private let content: Content
    @LPAmbient private var ambient

    public init(
        radius: CGFloat = LPTheme.Radius.hero,
        tint: Color? = nil,
        padding: CGFloat = LPTheme.Space.l,
        @ViewBuilder content: () -> Content
    ) {
        self.radius = radius
        self.tint = tint
        self.padding = padding
        self.content = content()
    }

    public var body: some View {
        let base = content
            .padding(padding)
            .lpGlassRounded(radius: radius, tint: tint)
        if ambient.flatChrome {
            base.lpShadow(LPTheme.Shadow.raised)
        } else {
            base
        }
    }
}
