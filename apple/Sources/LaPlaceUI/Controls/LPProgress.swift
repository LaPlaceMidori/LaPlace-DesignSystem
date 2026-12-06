import SwiftUI

// MARK: - LPProgressRing

/// Circular progress ring (`0...1`) with rounded caps and dynamic `ambient.accent` tonal gradient.
public struct LPProgressRing: View {
    public let progress: Double
    public var lineWidth: CGFloat
    public var size: CGFloat
    public var tint: Color?
    public var showsLabel: Bool
    public var systemImage: String?

    @LPAmbient private var ambient

    public init(
        progress: Double,
        size: CGFloat = 44,
        lineWidth: CGFloat? = nil,
        tint: Color? = nil,
        showsLabel: Bool = false,
        systemImage: String? = nil
    ) {
        self.progress = progress.isFinite ? max(0, min(1, progress)) : 0
        self.size = size
        self.lineWidth = lineWidth ?? max(3, size * 0.11)
        self.tint = tint
        self.showsLabel = showsLabel
        self.systemImage = systemImage
    }

    private var resolvedTint: Color {
        ambient.resolveTint(tint)
    }

    private var gradient: AngularGradient {
        let pair: (Color, Color)
        if let tint, tint != .accentColor {
            pair = (tint.mix(with: .white, by: 0.12), tint)
        } else {
            pair = ambient.accentPair
        }
        return AngularGradient(
            colors: [pair.0, pair.1],
            center: .center,
            startAngle: .degrees(0),
            endAngle: .degrees(360 * max(progress, 0.01))
        )
    }

    public var body: some View {
        ZStack {
            Circle()
                .stroke(
                    ambient.eInk ? Color.primary.opacity(0.20) : resolvedTint.opacity(0.14),
                    lineWidth: lineWidth
                )

            Circle()
                .trim(from: 0, to: progress)
                .stroke(
                    ambient.eInk ? AnyShapeStyle(Color.primary) : AnyShapeStyle(gradient),
                    style: StrokeStyle(lineWidth: lineWidth, lineCap: .round)
                )
                .rotationEffect(.degrees(-90))

            if let systemImage {
                Image(systemName: systemImage)
                    .font(.system(size: size * 0.32, weight: .medium))
                    .symbolRenderingMode(.hierarchical)
                    .foregroundStyle(resolvedTint)
            } else if showsLabel {
                let pct = Int((progress * 100).rounded())
                Text("\(pct)%")
                    .font(LPTheme.Typography.numeric(max(11, size * 0.27), weight: .semibold))
                    .lineLimit(1)
                    .minimumScaleFactor(0.75)
                    .contentTransition(.numericText(value: progress))
                    .foregroundStyle(.primary)
                    .padding(.horizontal, lineWidth * 0.75 + 2)
            }
        }
        .frame(width: size, height: size)
        .animation(ambient.animation(LPTheme.Motion.numeric), value: progress)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("进度")
        .accessibilityValue("\(Int((progress * 100).rounded()))%")
    }
}

// MARK: - LPProgressCapsule

/// Thin rounded progress capsule (default 4pt height) tinted dynamically with `ambient.accentHorizontalGradient`.
public struct LPProgressCapsule: View {
    public let progress: Double
    public var height: CGFloat
    public var tint: Color?

    @LPAmbient private var ambient

    public init(progress: Double, height: CGFloat = 4, tint: Color? = nil) {
        self.progress = progress.isFinite ? max(0, min(1, progress)) : 0
        self.height = height
        self.tint = tint
    }

    private var fillStyle: AnyShapeStyle {
        if ambient.eInk {
            return AnyShapeStyle(Color.primary)
        }
        if let tint, tint != .accentColor {
            return AnyShapeStyle(
                LinearGradient(
                    colors: [tint.mix(with: .white, by: 0.14), tint],
                    startPoint: .leading,
                    endPoint: .trailing
                )
            )
        }
        return AnyShapeStyle(ambient.accentHorizontalGradient)
    }

    public var body: some View {
        GeometryReader { geo in
            ZStack(alignment: .leading) {
                Capsule(style: .continuous)
                    .fill(ambient.eInk ? Color.primary.opacity(0.18) : Color.primary.opacity(0.09))
                Capsule(style: .continuous)
                    .fill(fillStyle)
                    .frame(width: progress > 0 ? max(height, geo.size.width * progress) : 0)
            }
        }
        .frame(height: height)
        .animation(ambient.animation(LPTheme.Motion.smooth), value: progress)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("进度")
        .accessibilityValue("\(Int((progress * 100).rounded()))%")
    }
}

// MARK: - LPMotion (Hover Lift, Shimmer & Skeleton Block)

/// Motion presets and modifier namespace (Reduce Motion & E-Ink safe).
public enum LPMotion {
    public static let smooth = LPTheme.Motion.smooth
    public static let snappy = LPTheme.Motion.snappy
    public static let bouncy = LPTheme.Motion.bouncy
    public static let hover = LPTheme.Motion.hover
    public static let press = LPTheme.Motion.press
    public static let numeric = LPTheme.Motion.numeric
}

private struct LPHoverLiftModifier: ViewModifier {
    let scale: CGFloat
    let lift: Bool

    @State private var hovering = false
    @LPAmbient private var ambient

    func body(content: Content) -> some View {
        content
            .scaleEffect(hovering && !ambient.still ? scale : 1)
            .shadow(
                color: .black.opacity(hovering && lift && !ambient.flatDepth ? (ambient.isDark ? 0.55 : 0.26) : 0),
                radius: hovering ? 18 : 0,
                x: 0,
                y: hovering ? 10 : 0
            )
            .zIndex(hovering ? 1 : 0)
            .onHover { hovering = $0 }
            .animation(ambient.animation(.smooth(duration: 0.22)), value: hovering)
    }
}

private struct LPShimmerModifier: ViewModifier {
    let active: Bool

    @State private var phase: CGFloat = -1
    @LPAmbient private var ambient

    func body(content: Content) -> some View {
        if !active || ambient.still {
            content
        } else {
            content
                .overlay {
                    GeometryReader { geo in
                        LinearGradient(
                            colors: [.clear, .white.opacity(ambient.isDark ? 0.28 : 0.55), .clear],
                            startPoint: .leading,
                            endPoint: .trailing
                        )
                        .frame(width: geo.size.width * 0.6)
                        .offset(x: phase * geo.size.width * 1.6)
                        .blendMode(.plusLighter)
                    }
                    .mask(content)
                    .allowsHitTesting(false)
                }
                .onAppear {
                    withAnimation(.linear(duration: 1.6).repeatForever(autoreverses: false)) {
                        phase = 1
                    }
                }
        }
    }
}

public extension View {
    /// Subtle hover lift for covers and cards (`scale ≈ 1.03` + elevated shadow). No-op under Reduce Motion / E-Ink.
    func lpHoverLift(scale: CGFloat = 1.03, shadow: Bool = true) -> some View {
        modifier(LPHoverLiftModifier(scale: scale, lift: shadow))
    }

    /// Sweeping highlight for loading / streaming states. Automatically disabled under Reduce Motion / E-Ink.
    func lpShimmer(active: Bool = true) -> some View {
        modifier(LPShimmerModifier(active: active))
    }
}

/// Rounded skeleton placeholder block with shimmer.
public struct LPSkeletonBlock: View {
    public var height: CGFloat
    public var radius: CGFloat

    @LPAmbient private var ambient

    public init(height: CGFloat = 14, radius: CGFloat = LPTheme.Radius.xs) {
        self.height = height
        self.radius = radius
    }

    public var body: some View {
        RoundedRectangle(cornerRadius: radius, style: .continuous)
            .fill(Color.primary.opacity(ambient.eInk ? 0.12 : 0.07))
            .frame(height: height)
            .lpShimmer()
    }
}
