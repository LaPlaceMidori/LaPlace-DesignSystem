import SwiftUI

// MARK: - LPNavIcon

/// Unified macOS navigation icon: `.medium` weight inactive, `.semibold` when selected,
/// monochrome `.secondary` inactive and dynamic `ambient.accent` when selected.
public struct LPNavIcon: View {
    public let systemImage: String
    public var isSelected: Bool
    public var size: CGFloat
    public var frameWidth: CGFloat
    public var tint: Color?
    public var onFilledBackground: Bool

    @LPAmbient private var ambient

    public init(
        _ systemImage: String,
        isSelected: Bool = false,
        size: CGFloat = 14,
        frameWidth: CGFloat = 20,
        tint: Color? = nil,
        onFilledBackground: Bool = false
    ) {
        self.systemImage = systemImage
        self.isSelected = isSelected
        self.size = size
        self.frameWidth = frameWidth
        self.tint = tint
        self.onFilledBackground = onFilledBackground
    }

    private var foregroundColor: Color {
        if isSelected {
            if onFilledBackground {
                return ambient.eInk ? (ambient.isDark ? .black : .white) : .white
            }
            return ambient.resolveTint(tint)
        }
        if let tint {
            return ambient.tint(tint)
        }
        return .secondary
    }

    public var body: some View {
        Image(systemName: systemImage)
            .font(.system(size: size, weight: isSelected ? .semibold : .medium))
            .symbolRenderingMode(.monochrome)
            .foregroundStyle(foregroundColor)
            .frame(width: frameWidth, height: frameWidth, alignment: .center)
            .accessibilityHidden(true)
    }
}

// MARK: - LPSidebarRow

/// Unified 30pt sidebar row with 8pt continuous selection pill, dynamic accent highlight,
/// optional dot color or SF Symbol icon, optional numeric badge, and optional trailing view.
public struct LPSidebarRow<Trailing: View>: View {
    public let title: String
    public var systemImage: String?
    public var dotColor: Color?
    public var badge: Int?
    public var isSelected: Bool
    public var iconTint: Color?
    public let action: () -> Void
    private let trailing: Trailing

    @State private var hovering = false
    @LPAmbient private var ambient

    public init(
        _ title: String,
        systemImage: String? = nil,
        dotColor: Color? = nil,
        badge: Int? = nil,
        isSelected: Bool,
        iconTint: Color? = nil,
        action: @escaping () -> Void,
        @ViewBuilder trailing: () -> Trailing
    ) {
        self.title = title
        self.systemImage = systemImage
        self.dotColor = dotColor
        self.badge = badge
        self.isSelected = isSelected
        self.iconTint = iconTint
        self.action = action
        self.trailing = trailing()
    }

    public var body: some View {
        let shape = RoundedRectangle(cornerRadius: LPTheme.Radius.chip, style: .continuous)
        Button(action: action) {
            HStack(spacing: LPTheme.Space.s) {
                if let systemImage {
                    LPNavIcon(
                        systemImage,
                        isSelected: isSelected,
                        size: 14,
                        frameWidth: 20,
                        tint: iconTint
                    )
                } else if let dotColor {
                    Circle()
                        .fill(ambient.eInk ? Color.primary : dotColor)
                        .frame(width: 8, height: 8)
                        .frame(width: 20, height: 20)
                        .accessibilityHidden(true)
                }

                Text(title)
                    .font(isSelected ? LPTheme.Typography.calloutEmphasis : LPTheme.Typography.callout)
                    .foregroundStyle(isSelected ? (ambient.eInk ? Color.primary : ambient.accent) : Color.primary)
                    .lineLimit(1)

                Spacer(minLength: 0)

                if let badge, badge > 0 {
                    Text("\(badge)")
                        .font(LPTheme.Typography.numeric(11, weight: .medium))
                        .foregroundStyle(isSelected ? (ambient.eInk ? Color.primary : ambient.accent) : Color.secondary)
                }

                trailing
            }
            .padding(.horizontal, LPTheme.Space.s)
            .frame(minHeight: 30)
            .background(
                shape.fill(
                    isSelected
                        ? ambient.accentSelectionFill
                        : (hovering ? LPTheme.Surface.hover : Color.clear)
                )
            )
            .overlay(
                shape.strokeBorder(
                    ambient.eInk && isSelected ? Color.primary : Color.clear,
                    lineWidth: 1
                )
            )
            .contentShape(shape)
        }
        .buttonStyle(.plain)
        .onHover { hovering = $0 }
        .lpAnimation(LPTheme.Motion.hover, value: hovering)
        .accessibilityLabel(title)
        .accessibilityAddTraits(isSelected ? [.isSelected, .isButton] : .isButton)
    }
}

public extension LPSidebarRow where Trailing == EmptyView {
    init(
        _ title: String,
        systemImage: String? = nil,
        dotColor: Color? = nil,
        badge: Int? = nil,
        isSelected: Bool,
        iconTint: Color? = nil,
        action: @escaping () -> Void
    ) {
        self.init(
            title,
            systemImage: systemImage,
            dotColor: dotColor,
            badge: badge,
            isSelected: isSelected,
            iconTint: iconTint,
            action: action
        ) { EmptyView() }
    }
}

// MARK: - LPSidebarGroupHeader

/// Collapsible sidebar section header with optional disclosure chevron, item count, and trailing `+` button.
public struct LPSidebarGroupHeader: View {
    public let title: String
    public var count: Int?
    private var isExpanded: Binding<Bool>?
    public var addHelp: String
    public var onAdd: (() -> Void)?

    @State private var hovering = false
    @LPAmbient private var ambient

    public init(
        _ title: String,
        count: Int? = nil,
        isExpanded: Binding<Bool>? = nil,
        addHelp: String = "新建",
        onAdd: (() -> Void)? = nil
    ) {
        self.title = title
        self.count = count
        self.isExpanded = isExpanded
        self.addHelp = addHelp
        self.onAdd = onAdd
    }

    public var body: some View {
        HStack(spacing: LPTheme.Space.xs) {
            if let isExpanded {
                Button {
                    if let anim = ambient.animation(LPTheme.Motion.snappy) {
                        withAnimation(anim) { isExpanded.wrappedValue.toggle() }
                    } else {
                        isExpanded.wrappedValue.toggle()
                    }
                } label: {
                    HStack(spacing: LPTheme.Space.xs) {
                        Image(systemName: "chevron.right")
                            .font(.system(size: 10, weight: .semibold))
                            .foregroundStyle(.tertiary)
                            .rotationEffect(.degrees(isExpanded.wrappedValue ? 90 : 0))
                            .frame(width: 12)
                        headerTitle
                    }
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityLabel(title)
                .accessibilityHint(isExpanded.wrappedValue ? "收起分组" : "展开分组")
            } else {
                headerTitle
            }

            if let count, count > 0 {
                Text("\(count)")
                    .font(LPTheme.Typography.numeric(11, weight: .medium))
                    .foregroundStyle(.tertiary)
            }

            Spacer(minLength: LPTheme.Space.xs)

            if let onAdd {
                Button(action: onAdd) {
                    Image(systemName: "plus")
                        .font(.system(size: 11, weight: .semibold))
                        .foregroundStyle(hovering ? .primary : .secondary)
                        .frame(width: 22, height: 22)
                        .background(
                            RoundedRectangle(cornerRadius: LPTheme.Radius.xs, style: .continuous)
                                .fill(hovering ? LPTheme.Surface.hover : Color.clear)
                        )
                        .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .onHover { hovering = $0 }
                .help(addHelp)
                .accessibilityLabel(addHelp)
            }
        }
        .padding(.vertical, 2)
    }

    private var headerTitle: some View {
        Text(title)
            .font(LPTheme.Typography.micro)
            .foregroundStyle(.secondary)
            .lineLimit(1)
    }
}

// MARK: - LPSidebarSyncCapsule

/// Unified sidebar footer capsule displaying cloud sync status and invoking sync popover/actions.
public struct LPSidebarSyncCapsule: View {
    public let icon: String
    public let title: String
    public let subtitle: String
    public var tint: Color
    public var isSyncing: Bool
    public var helpText: String
    public let action: () -> Void

    @State private var hovering = false
    @LPAmbient private var ambient

    public init(
        icon: String,
        title: String,
        subtitle: String,
        tint: Color = .secondary,
        isSyncing: Bool = false,
        helpText: String = "云同步状态与操作",
        action: @escaping () -> Void
    ) {
        self.icon = icon
        self.title = title
        self.subtitle = subtitle
        self.tint = tint
        self.isSyncing = isSyncing
        self.helpText = helpText
        self.action = action
    }

    public var body: some View {
        Button(action: action) {
            HStack(spacing: LPTheme.Space.s) {
                Image(systemName: icon)
                    .font(.system(size: 14, weight: .medium))
                    .symbolRenderingMode(.monochrome)
                    .symbolEffect(.variableColor.iterative, isActive: isSyncing && !ambient.still)
                    .foregroundStyle(ambient.tint(tint))
                    .frame(width: 20)

                VStack(alignment: .leading, spacing: 0) {
                    Text(title)
                        .font(LPTheme.Typography.captionEmphasis)
                        .foregroundStyle(.primary)
                        .lineLimit(1)
                    Text(subtitle)
                        .font(LPTheme.Typography.micro)
                        .foregroundStyle(.secondary)
                        .lineLimit(1)
                }

                Spacer(minLength: 0)

                Image(systemName: "chevron.up.chevron.down")
                    .font(.system(size: 11, weight: .medium))
                    .foregroundStyle(.tertiary)
            }
            .padding(.horizontal, LPTheme.Space.m)
            .padding(.vertical, 7)
            .background(
                Capsule(style: .continuous)
                    .fill(ambient.tintFill(tint, hovering ? 0.15 : 0.10))
            )
            .overlay(
                Capsule(style: .continuous)
                    .strokeBorder(ambient.eInk ? ambient.hairline : Color.clear, lineWidth: ambient.hairlineWidth)
            )
            .contentShape(Capsule(style: .continuous))
        }
        .buttonStyle(.plain)
        .onHover { hovering = $0 }
        .lpAnimation(LPTheme.Motion.hover, value: hovering)
        .help(helpText)
        .accessibilityLabel("\(title)，\(subtitle)")
    }
}
