import SwiftUI

// MARK: - LPCommandPaletteOverlay

/// Floating macOS 26 Liquid Glass Spotlight / Command Palette overlay (`⌘K`).
/// Handles dimmed backdrop click dismissal, Escape dismissal, and consistent 680pt max width.
public struct LPCommandPaletteOverlay<Content: View>: View {
    public var maxWidth: CGFloat
    public var maxHeight: CGFloat
    public var topPadding: CGFloat
    public var wrapInGlassPanel: Bool
    public var cornerRadius: CGFloat
    public let onDismiss: () -> Void
    private let content: Content

    @LPAmbient private var ambient

    public init(
        maxWidth: CGFloat = 680,
        maxHeight: CGFloat = 520,
        topPadding: CGFloat = 72,
        wrapInGlassPanel: Bool = true,
        cornerRadius: CGFloat = LPTheme.Radius.hero,
        onDismiss: @escaping () -> Void,
        @ViewBuilder content: () -> Content
    ) {
        self.maxWidth = maxWidth
        self.maxHeight = maxHeight
        self.topPadding = topPadding
        self.wrapInGlassPanel = wrapInGlassPanel
        self.cornerRadius = cornerRadius
        self.onDismiss = onDismiss
        self.content = content()
    }

    public var body: some View {
        ZStack(alignment: .top) {
            (ambient.eInk
                ? ambient.surface(.canvas).opacity(0.80)
                : Color(nsColor: .shadowColor).opacity(0.30))
                .ignoresSafeArea()
                .contentShape(Rectangle())
                .onTapGesture(perform: onDismiss)

            panelContent
                .frame(maxWidth: maxWidth)
                .frame(maxHeight: maxHeight)
                .padding(.top, topPadding)
                .padding(.horizontal, LPTheme.Space.xl)
        }
        .onExitCommand(perform: onDismiss)
        .accessibilityAddTraits(.isModal)
    }

    @ViewBuilder
    private var panelContent: some View {
        if wrapInGlassPanel {
            let base = content
                .clipShape(RoundedRectangle(cornerRadius: cornerRadius, style: .continuous))
                .lpGlassRounded(radius: cornerRadius)
            if ambient.flatChrome {
                base.lpShadow(LPTheme.Shadow.floating)
            } else {
                base
            }
        } else {
            content
        }
    }
}
