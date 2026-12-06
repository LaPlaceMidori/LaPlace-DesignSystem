import SwiftUI

// MARK: - LPTintedChip

/// Soft tinted capsule (accent @ 10–14%) for filters, tags, and metadata. Zero border except in E-Ink.
public struct LPTintedChip: View {
    public let title: String
    public var systemImage: String?
    public var dotColor: Color?
    public var tint: Color
    public var isSelected: Bool
    public var compact: Bool
    public var action: (() -> Void)?

    @State private var hovering = false
    @LPAmbient private var ambient

    public init(
        _ title: String,
        systemImage: String? = nil,
        dotColor: Color? = nil,
        tint: Color = .accentColor,
        isSelected: Bool = false,
        compact: Bool = false,
        action: (() -> Void)? = nil
    ) {
        self.title = title
        self.systemImage = systemImage
        self.dotColor = dotColor
        self.tint = tint
        self.isSelected = isSelected
        self.compact = compact
        self.action = action
    }

    public var body: some View {
        if let action {
            Button(action: action) { chip }
                .buttonStyle(.plain)
                .accessibilityAddTraits(isSelected ? [.isSelected, .isButton] : .isButton)
        } else {
            chip
        }
    }

    private var chip: some View {
        let c = ambient.tint(tint)
        let fg: Color = {
            if ambient.eInk {
                return isSelected ? (ambient.isDark ? .black : .white) : .primary
            }
            return isSelected ? c : c.opacity(0.92)
        }()

        return HStack(spacing: 5) {
            if let dotColor {
                Circle()
                    .fill(ambient.eInk ? fg : dotColor)
                    .frame(width: compact ? 6 : 7, height: compact ? 6 : 7)
            }
            if let systemImage {
                Image(systemName: systemImage)
                    .font(.system(size: compact ? 11 : 12, weight: .medium))
                    .symbolRenderingMode(.hierarchical)
            }
            Text(title)
                .font(.system(size: compact ? 11 : 12, weight: isSelected ? .semibold : .medium))
                .lineLimit(1)
        }
        .foregroundStyle(fg)
        .padding(.horizontal, compact ? 8 : 10)
        .frame(minHeight: compact ? 22 : 26)
        .background(
            Capsule(style: .continuous).fill(
                ambient.eInk
                    ? (isSelected ? Color.primary : Color.clear)
                    : c.opacity(
                        isSelected
                            ? (ambient.isDark ? 0.24 : 0.18)
                            : (hovering && action != nil ? (ambient.isDark ? 0.19 : 0.15) : (ambient.isDark ? 0.14 : 0.10))
                    )
            )
        )
        .overlay {
            if ambient.eInk {
                Capsule(style: .continuous).strokeBorder(Color.primary, lineWidth: 0.75)
            }
        }
        .contentShape(Capsule(style: .continuous))
        .onHover { hovering = $0 }
        .animation(ambient.animation(LPTheme.Motion.hover), value: hovering)
        .animation(ambient.animation(LPTheme.Motion.snappy), value: isSelected)
    }
}

// MARK: - LPStatusKind & LPStatusBadge

public enum LPStatusKind: Sendable, Equatable {
    case success
    case warning
    case error
    case info
    case neutral

    public var color: Color {
        switch self {
        case .success: return LPTheme.success
        case .warning: return LPTheme.warning
        case .error:   return LPTheme.danger
        case .info:    return LPTheme.info
        case .neutral: return .secondary
        }
    }

    public func resolvedColor(accent: Color) -> Color {
        switch self {
        case .info: return accent
        default:    return color
        }
    }

    public var symbol: String {
        switch self {
        case .success: return "checkmark.circle.fill"
        case .warning: return "exclamationmark.triangle.fill"
        case .error:   return "xmark.octagon.fill"
        case .info:    return "info.circle.fill"
        case .neutral: return "circle.fill"
        }
    }
}

/// Compact semantic status pill: colored dot (or SF Symbol) + label on a tinted capsule.
public struct LPStatusBadge: View {
    public let text: String
    public var status: LPStatusKind
    public var showsIcon: Bool

    @LPAmbient private var ambient

    public init(_ text: String, status: LPStatusKind = .neutral, showsIcon: Bool = false) {
        self.text = text
        self.status = status
        self.showsIcon = showsIcon
    }

    public var body: some View {
        let base = status == .info ? ambient.accent : status.color
        let c = ambient.tint(base)
        HStack(spacing: 5) {
            if showsIcon {
                Image(systemName: status.symbol)
                    .font(.system(size: 11, weight: .semibold))
                    .symbolRenderingMode(.hierarchical)
            } else {
                Circle().fill(c).frame(width: 6, height: 6)
            }
            Text(text)
                .font(.system(size: 11, weight: .semibold))
        }
        .foregroundStyle(status == .neutral ? Color.secondary : c)
        .padding(.horizontal, 8)
        .frame(minHeight: 20)
        .background(Capsule(style: .continuous).fill(ambient.eInk ? Color.clear : base.opacity(0.13)))
        .overlay {
            if ambient.eInk {
                Capsule(style: .continuous).strokeBorder(Color.primary, lineWidth: 0.75)
            }
        }
        .fixedSize()
        .accessibilityElement(children: .combine)
    }
}

// MARK: - LPKeyCap

/// Keyboard shortcut key cap, e.g. `LPKeyCap("⌘")` `LPKeyCap("K")`.
public struct LPKeyCap: View {
    public let label: String
    @LPAmbient private var ambient

    public init(_ label: String) {
        self.label = label
    }

    public var body: some View {
        Text(label)
            .font(LPTheme.Typography.rounded(11, weight: .semibold))
            .foregroundStyle(.secondary)
            .frame(minWidth: 20, minHeight: 20)
            .padding(.horizontal, 3)
            .background(
                RoundedRectangle(cornerRadius: LPTheme.Radius.xs, style: .continuous)
                    .fill(ambient.surface(.inset))
            )
            .overlay(
                RoundedRectangle(cornerRadius: LPTheme.Radius.xs, style: .continuous)
                    .strokeBorder(ambient.hairline, lineWidth: max(0.5, ambient.hairlineWidth))
            )
            .shadow(color: .black.opacity(ambient.flatDepth ? 0 : 0.10), radius: 0, x: 0, y: 1)
            .accessibilityLabel(label)
    }
}

// MARK: - LPFlowLayout

/// Wrapping horizontal flow layout for tag clouds, filter chips, and quick prompts.
public struct LPFlowLayout: Layout {
    public var spacing: CGFloat
    public var rowSpacing: CGFloat

    public init(spacing: CGFloat = LPTheme.Space.s, rowSpacing: CGFloat = LPTheme.Space.s) {
        self.spacing = spacing
        self.rowSpacing = rowSpacing
    }

    public func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        let maxWidth = proposal.width ?? .infinity
        var currentX: CGFloat = 0
        var currentY: CGFloat = 0
        var rowHeight: CGFloat = 0
        var maxRowWidth: CGFloat = 0

        for subview in subviews {
            let size = subview.sizeThatFits(.unspecified)
            if currentX > 0 && currentX + size.width > maxWidth {
                maxRowWidth = max(maxRowWidth, currentX - spacing)
                currentX = 0
                currentY += rowHeight + rowSpacing
                rowHeight = 0
            }
            currentX += size.width + spacing
            rowHeight = max(rowHeight, size.height)
        }
        maxRowWidth = max(maxRowWidth, max(0, currentX - spacing))
        return CGSize(width: maxRowWidth, height: currentY + rowHeight)
    }

    public func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        var currentX = bounds.minX
        var currentY = bounds.minY
        var rowHeight: CGFloat = 0

        for subview in subviews {
            let size = subview.sizeThatFits(.unspecified)
            if currentX > bounds.minX && currentX + size.width > bounds.maxX {
                currentX = bounds.minX
                currentY += rowHeight + rowSpacing
                rowHeight = 0
            }
            subview.place(
                at: CGPoint(x: currentX, y: currentY),
                proposal: ProposedViewSize(width: size.width, height: size.height)
            )
            currentX += size.width + spacing
            rowHeight = max(rowHeight, size.height)
        }
    }
}
