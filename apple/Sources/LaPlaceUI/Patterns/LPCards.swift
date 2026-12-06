import SwiftUI

// MARK: - LPSoftCard

/// Solid layered content card: raised surface, 0.5pt hairline, two-layer soft shadow. NOT Liquid Glass.
public struct LPSoftCard<Content: View>: View {
    private let radius: CGFloat
    private let padding: CGFloat
    private let level: LPSurfaceLevel
    private let shadow: LPTheme.ShadowSpec?
    private let tint: Color?
    private let content: Content

    @LPAmbient private var ambient

    public init(
        radius: CGFloat = LPTheme.Radius.card,
        padding: CGFloat = LPTheme.Space.l,
        level: LPSurfaceLevel = .raised,
        shadow: LPTheme.ShadowSpec? = LPTheme.Shadow.card,
        tint: Color? = nil,
        @ViewBuilder content: () -> Content
    ) {
        self.radius = radius
        self.padding = padding
        self.level = level
        self.shadow = shadow
        self.tint = tint
        self.content = content()
    }

    public var body: some View {
        let shape = RoundedRectangle(cornerRadius: radius, style: .continuous)
        content
            .padding(padding)
            .background {
                shape.fill(ambient.surface(level))
                if let tint, !ambient.eInk {
                    let c = ambient.tint(tint)
                    shape.fill(
                        LinearGradient(
                            colors: [c.opacity(0.14), c.opacity(0.03)],
                            startPoint: .topLeading,
                            endPoint: .bottomTrailing
                        )
                    )
                }
            }
            .overlay(shape.strokeBorder(ambient.hairline, lineWidth: ambient.hairlineWidth))
            .lpShadow(shadow ?? LPTheme.Shadow.none)
    }
}

// MARK: - LPSectionHeader

/// Section title with optional SF Symbol, subtitle, and trailing accessory.
public struct LPSectionHeader<Trailing: View>: View {
    public let title: String
    public var subtitle: String?
    public var systemImage: String?
    private let trailing: Trailing

    @LPAmbient private var ambient

    public init(
        _ title: String,
        subtitle: String? = nil,
        systemImage: String? = nil,
        @ViewBuilder trailing: () -> Trailing
    ) {
        self.title = title
        self.subtitle = subtitle
        self.systemImage = systemImage
        self.trailing = trailing()
    }

    public init(
        title: String,
        subtitle: String? = nil,
        systemImage: String? = nil,
        @ViewBuilder trailing: () -> Trailing
    ) {
        self.init(title, subtitle: subtitle, systemImage: systemImage, trailing: trailing)
    }

    public var body: some View {
        HStack(alignment: .firstTextBaseline, spacing: LPTheme.Space.s) {
            if let systemImage {
                Image(systemName: systemImage)
                    .font(.system(size: 15, weight: .medium))
                    .symbolRenderingMode(.hierarchical)
                    .foregroundStyle(ambient.accent)
            }
            VStack(alignment: .leading, spacing: 2) {
                Text(title)
                    .font(LPTheme.Typography.title2)
                    .tracking(-0.2)
                    .foregroundStyle(.primary)
                if let subtitle {
                    Text(subtitle)
                        .font(LPTheme.Typography.caption)
                        .foregroundStyle(.secondary)
                }
            }
            Spacer(minLength: LPTheme.Space.m)
            trailing
        }
        .accessibilityElement(children: .contain)
        .accessibilityAddTraits(.isHeader)
    }
}

public extension LPSectionHeader where Trailing == EmptyView {
    init(_ title: String, subtitle: String? = nil, systemImage: String? = nil) {
        self.init(title, subtitle: subtitle, systemImage: systemImage) { EmptyView() }
    }

    init(title: String, subtitle: String? = nil, systemImage: String? = nil) {
        self.init(title, subtitle: subtitle, systemImage: systemImage) { EmptyView() }
    }
}

// MARK: - LPIconTile & LPIconBadge

/// Restrained tinted icon container: subtle translucent fill (11% light / 16% dark) with `.medium` SF Symbol.
/// Redirects `.accentColor` to dynamic `ambient.accent`; monochrome hairline in E-Ink.
public struct LPIconTile: View {
    public let systemImage: String
    public var tint: Color
    public var size: CGFloat
    public var circular: Bool

    @LPAmbient private var ambient

    public init(
        _ systemImage: String,
        tint: Color = .accentColor,
        size: CGFloat = 28,
        circular: Bool = false
    ) {
        self.systemImage = systemImage
        self.tint = tint
        self.size = size
        self.circular = circular
    }

    public var body: some View {
        let resolvedTint = ambient.tint(tint)
        let cornerRadius = circular ? size * 0.5 : size * 0.28
        let shape = RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
        shape
            .fill(
                ambient.eInk
                    ? Color.primary.opacity(0.06)
                    : resolvedTint.opacity(ambient.isDark ? 0.16 : 0.11)
            )
            .overlay(
                shape.strokeBorder(
                    ambient.eInk
                        ? Color.primary.opacity(0.85)
                        : resolvedTint.opacity(ambient.isDark ? 0.22 : 0.14),
                    lineWidth: ambient.eInk ? 0.75 : 0.5
                )
            )
            .overlay(
                Image(systemName: systemImage)
                    .font(.system(size: size * 0.48, weight: .medium))
                    .symbolRenderingMode(.hierarchical)
                    .foregroundStyle(ambient.eInk ? Color.primary : resolvedTint)
            )
            .frame(width: size, height: size)
            .accessibilityHidden(true)
    }
}

/// Compact inline icon badge convenience (modernized LDS 3.0 replacement for List's `LPIconBadge`).
public struct LPIconBadge: View {
    public let symbol: String
    public var color: Color
    public var size: CGFloat

    public init(symbol: String, color: Color = .accentColor, size: CGFloat = 24) {
        self.symbol = symbol
        self.color = color
        self.size = size
    }

    public var body: some View {
        LPIconTile(symbol, tint: color, size: size)
    }
}

// MARK: - LPMetric & LPMetricCard

/// Bare tabular-numeral metric stack for embedding inside composite Bento cards.
public struct LPMetric: View {
    public let value: String
    public let label: String
    public var subtitle: String?
    public var valueTint: Color?
    public var valueSize: CGFloat

    @LPAmbient private var ambient

    public init(
        value: String,
        label: String,
        subtitle: String? = nil,
        valueTint: Color? = nil,
        valueSize: CGFloat = 24
    ) {
        self.value = value
        self.label = label
        self.subtitle = subtitle
        self.valueTint = valueTint
        self.valueSize = valueSize
    }

    public var body: some View {
        VStack(alignment: .leading, spacing: LPTheme.Space.xs) {
            Text(value)
                .lpNumeric(valueSize, weight: .bold)
                .foregroundStyle(valueTint.map { ambient.tint($0) } ?? Color.primary)
                .lineLimit(1)
                .minimumScaleFactor(0.75)

            Text(label)
                .font(LPTheme.Typography.caption)
                .foregroundStyle(.secondary)
                .lineLimit(1)

            if let subtitle, !subtitle.isEmpty {
                Text(subtitle)
                    .font(LPTheme.Typography.micro)
                    .foregroundStyle(.tertiary)
                    .lineLimit(1)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .accessibilityElement(children: .combine)
    }
}

/// Bento KPI metric card with tabular SF Rounded numerals, optional icon tile, subtitle, and soft tint.
public struct LPMetricCard: View {
    public let value: String
    public let label: String
    public var subtitle: String?
    public var systemImage: String?
    public var tint: Color?
    public var useAccentValue: Bool

    @LPAmbient private var ambient

    public init(
        value: String,
        label: String,
        subtitle: String? = nil,
        systemImage: String? = nil,
        tint: Color? = nil,
        useAccentValue: Bool = false
    ) {
        self.value = value
        self.label = label
        self.subtitle = subtitle
        self.systemImage = systemImage
        self.tint = tint
        self.useAccentValue = useAccentValue
    }

    public var body: some View {
        let resolvedTint = tint.map { ambient.tint($0) } ?? ambient.accent
        LPSoftCard(padding: LPTheme.Space.l, tint: tint) {
            VStack(alignment: .leading, spacing: LPTheme.Space.m) {
                HStack(alignment: .center, spacing: LPTheme.Space.s) {
                    Text(label)
                        .font(LPTheme.Typography.captionEmphasis)
                        .foregroundStyle(.secondary)
                        .lineLimit(1)
                    Spacer(minLength: LPTheme.Space.xs)
                    if let systemImage {
                        LPIconTile(systemImage, tint: resolvedTint, size: 26)
                    }
                }

                VStack(alignment: .leading, spacing: LPTheme.Space.xxs) {
                    Text(value)
                        .lpNumeric(28, weight: .bold)
                        .foregroundStyle(
                            useAccentValue && !ambient.eInk
                                ? AnyShapeStyle(ambient.accentGradient)
                                : AnyShapeStyle(Color.primary)
                        )
                        .lineLimit(1)
                        .minimumScaleFactor(0.75)

                    if let subtitle, !subtitle.isEmpty {
                        Text(subtitle)
                            .font(LPTheme.Typography.micro)
                            .foregroundStyle(.secondary)
                            .lineLimit(1)
                    }
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .accessibilityElement(children: .combine)
    }
}

// MARK: - LPEmptyState

/// Centered empty-state placeholder with soft accent halo, elevated emblem circle, copy, and optional CTA.
public struct LPEmptyState: View {
    public let systemImage: String
    public let title: String
    public let message: String
    public var actionTitle: String?
    public var action: (() -> Void)?

    @LPAmbient private var ambient

    public init(
        systemImage: String,
        title: String,
        message: String,
        actionTitle: String? = nil,
        action: (() -> Void)? = nil
    ) {
        self.systemImage = systemImage
        self.title = title
        self.message = message
        self.actionTitle = actionTitle
        self.action = action
    }

    public var body: some View {
        VStack(spacing: LPTheme.Space.m) {
            ZStack {
                if !ambient.eInk {
                    Circle()
                        .fill(ambient.accentWash)
                        .frame(width: 112, height: 112)
                        .blur(radius: 18)
                }

                Circle()
                    .fill(ambient.surface(.raised))
                    .frame(width: 84, height: 84)
                    .overlay(Circle().strokeBorder(ambient.hairline, lineWidth: ambient.hairlineWidth))
                    .lpShadow(LPTheme.Shadow.raised)

                Image(systemName: systemImage)
                    .font(.system(size: 34, weight: .medium))
                    .symbolRenderingMode(.hierarchical)
                    .foregroundStyle(
                        ambient.eInk
                            ? AnyShapeStyle(Color.primary)
                            : AnyShapeStyle(ambient.accentGradient)
                    )
            }
            .padding(.bottom, LPTheme.Space.xs)

            Text(title)
                .lpTitle2()
                .foregroundStyle(.primary)
                .multilineTextAlignment(.center)

            Text(message)
                .lpCallout()
                .foregroundStyle(.secondary)
                .multilineTextAlignment(.center)
                .fixedSize(horizontal: false, vertical: true)
                .frame(maxWidth: 380)

            if let actionTitle, let action {
                Button(action: action) {
                    Text(actionTitle)
                }
                .buttonStyle(.lpPrimary)
                .padding(.top, LPTheme.Space.s)
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .padding(LPTheme.Space.xxl)
        .accessibilityElement(children: .contain)
    }
}
