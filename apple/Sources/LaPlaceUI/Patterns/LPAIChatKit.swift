import AppKit
import SwiftUI

// MARK: - LPAISuggestionItem & LPAIEmptyGreeting

/// Quick prompt / suggestion card data for `LPAIEmptyGreeting`.
public struct LPAISuggestionItem: Identifiable, Hashable, Sendable {
    public let id: String
    public let title: String
    public let subtitle: String?
    public let prompt: String
    public let systemImage: String
    public let isHighlighted: Bool

    public init(
        id: String = UUID().uuidString,
        title: String,
        subtitle: String? = nil,
        prompt: String,
        systemImage: String = "sparkles",
        isHighlighted: Bool = false
    ) {
        self.id = id
        self.title = title
        self.subtitle = subtitle
        self.prompt = prompt
        self.systemImage = systemImage
        self.isHighlighted = isHighlighted
    }
}

/// Unified AI Assistant empty-state hero: dynamic accent sparkle emblem, gradient headline,
/// optional context badge, and responsive suggestion grid.
public struct LPAIEmptyGreeting: View {
    public let title: String
    public let subtitle: String?
    public var contextBadge: String?
    public var contextSymbol: String
    public var suggestions: [LPAISuggestionItem]
    public var compact: Bool
    public var showsHint: Bool
    public var onSelectSuggestion: ((LPAISuggestionItem) -> Void)?
    public var onSendSuggestion: ((LPAISuggestionItem) -> Void)?

    @LPAmbient private var ambient

    public init(
        title: String,
        subtitle: String? = nil,
        contextBadge: String? = nil,
        contextSymbol: String = "sparkles",
        suggestions: [LPAISuggestionItem] = [],
        compact: Bool = false,
        showsHint: Bool = false,
        onSelectSuggestion: ((LPAISuggestionItem) -> Void)? = nil,
        onSendSuggestion: ((LPAISuggestionItem) -> Void)? = nil
    ) {
        self.title = title
        self.subtitle = subtitle
        self.contextBadge = contextBadge
        self.contextSymbol = contextSymbol
        self.suggestions = suggestions
        self.compact = compact
        self.showsHint = showsHint
        self.onSelectSuggestion = onSelectSuggestion
        self.onSendSuggestion = onSendSuggestion
    }

    public var body: some View {
        let columns: [GridItem] = compact
            ? [GridItem(.flexible(), alignment: .top)]
            : [
                GridItem(.flexible(), spacing: LPTheme.Space.m, alignment: .top),
                GridItem(.flexible(), spacing: LPTheme.Space.m, alignment: .top)
            ]

        VStack(spacing: compact ? LPTheme.Space.l : LPTheme.Space.xl) {
            VStack(spacing: LPTheme.Space.m) {
                sparkleHeroBadge(size: compact ? 50 : 62)
                    .padding(.bottom, LPTheme.Space.xs)

                Text(title)
                    .font(.system(size: compact ? 22 : 28, weight: .bold))
                    .tracking(-0.5)
                    .foregroundStyle(
                        ambient.eInk
                            ? AnyShapeStyle(Color.primary)
                            : AnyShapeStyle(ambient.accentGradient)
                    )
                    .multilineTextAlignment(.center)

                if let subtitle, !subtitle.isEmpty {
                    Text(subtitle)
                        .font(compact ? LPTheme.Typography.callout : LPTheme.Typography.body)
                        .foregroundStyle(.secondary)
                        .multilineTextAlignment(.center)
                        .lineSpacing(3)
                        .frame(maxWidth: 440)
                }

                if let contextBadge, !contextBadge.isEmpty {
                    LPTintedChip(contextBadge, systemImage: contextSymbol)
                }
            }

            if !suggestions.isEmpty {
                VStack(spacing: LPTheme.Space.m) {
                    LazyVGrid(columns: columns, spacing: LPTheme.Space.m) {
                        ForEach(suggestions) { item in
                            LPAISuggestionCard(
                                item: item,
                                onInsert: { onSelectSuggestion?(item) },
                                onSendImmediately: { (onSendSuggestion ?? onSelectSuggestion)?(item) }
                            )
                        }
                    }

                    if showsHint && onSendSuggestion != nil {
                        HStack(spacing: 6) {
                            Text("单击填入编辑")
                            Text("·").foregroundStyle(.quaternary)
                            HStack(spacing: 4) {
                                LPKeyCap("⌥")
                                Text("单击直接发送")
                            }
                            Text("·").foregroundStyle(.quaternary)
                            Text("长按亦可")
                        }
                        .font(LPTheme.Typography.caption)
                        .foregroundStyle(.tertiary)
                        .padding(.top, LPTheme.Space.xs)
                    }
                }
            }
        }
        .frame(maxWidth: LPTheme.Width.chat)
        .frame(maxWidth: .infinity)
    }

    private func sparkleHeroBadge(size: CGFloat) -> some View {
        ZStack {
            if !ambient.eInk {
                Circle()
                    .fill(ambient.accentWash)
                    .frame(width: size * 1.75, height: size * 1.75)
                    .blur(radius: 16)
            }
            Circle()
                .fill(
                    ambient.eInk
                        ? AnyShapeStyle(ambient.surface(.raised))
                        : AnyShapeStyle(ambient.accentGradient)
                )
                .frame(width: size, height: size)
                .overlay {
                    if ambient.eInk {
                        Circle().strokeBorder(Color.primary, lineWidth: 1.25)
                    }
                }
                .lpShadow(LPTheme.Shadow.raised)

            Image(systemName: "sparkles")
                .font(.system(size: size * 0.44, weight: .semibold))
                .foregroundStyle(ambient.eInk ? Color.primary : Color.white)
        }
        .accessibilityHidden(true)
    }
}

private struct LPAISuggestionCard: View {
    let item: LPAISuggestionItem
    let onInsert: () -> Void
    let onSendImmediately: () -> Void

    @State private var hovering = false
    @LPAmbient private var ambient

    var body: some View {
        let accent: Color = item.isHighlighted ? LPTheme.warning : ambient.accent
        let hasSubtitle = !(item.subtitle?.isEmpty ?? true)
        HStack(alignment: hasSubtitle ? .top : .center, spacing: LPTheme.Space.m) {
            LPIconTile(item.systemImage, tint: accent, size: hasSubtitle ? 30 : 28)

            VStack(alignment: .leading, spacing: 3) {
                Text(item.title)
                    .font(LPTheme.Typography.calloutEmphasis)
                    .foregroundStyle(.primary)
                    .lineLimit(1)
                if let subtitle = item.subtitle, !subtitle.isEmpty {
                    Text(subtitle)
                        .font(LPTheme.Typography.caption)
                        .foregroundStyle(.secondary)
                        .lineLimit(2)
                        .multilineTextAlignment(.leading)
                }
            }
            Spacer(minLength: 0)
        }
        .padding(.horizontal, LPTheme.Space.m)
        .padding(.vertical, hasSubtitle ? LPTheme.Space.m : 10)
        .frame(maxWidth: .infinity, minHeight: hasSubtitle ? 74 : 48, alignment: hasSubtitle ? .topLeading : .leading)
        .lpSurface(.raised, radius: LPTheme.Radius.card)
        .lpShadow(hovering ? LPTheme.Shadow.raised : LPTheme.Shadow.hairline)
        .scaleEffect(hovering && !ambient.still ? 1.015 : 1)
        .contentShape(RoundedRectangle(cornerRadius: LPTheme.Radius.card, style: .continuous))
        .onHover { hovering = $0 }
        .animation(ambient.animation(LPTheme.Motion.hover), value: hovering)
        .onTapGesture {
            if NSEvent.modifierFlags.contains(.option) {
                onSendImmediately()
            } else {
                onInsert()
            }
        }
        .onLongPressGesture(minimumDuration: 0.45) {
            onSendImmediately()
        }
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(.isButton)
        .accessibilityAction { onInsert() }
        .accessibilityAction(named: "直接发送") { onSendImmediately() }
    }
}

// MARK: - LPAIUserBubble

/// Right-aligned user message bubble with soft dynamic accent wash (`radius: 18`, selectable text).
public struct LPAIUserBubble: View {
    public let text: String
    public var fontSize: CGFloat
    public var maxWidth: CGFloat

    @LPAmbient private var ambient

    public init(_ text: String, fontSize: CGFloat = 13.5, maxWidth: CGFloat = 560) {
        self.text = text
        self.fontSize = fontSize
        self.maxWidth = maxWidth
    }

    public var body: some View {
        HStack(spacing: 0) {
            Spacer(minLength: 56)
            Text(text)
                .font(.system(size: fontSize))
                .lineSpacing(fontSize * 0.3)
                .multilineTextAlignment(.leading)
                .fixedSize(horizontal: false, vertical: true)
                .foregroundStyle(.primary)
                .textSelection(.enabled)
                .padding(.horizontal, 14)
                .padding(.vertical, 10)
                .background(
                    RoundedRectangle(cornerRadius: 18, style: .continuous)
                        .fill(ambient.eInk ? Color.clear : ambient.accentTintFill)
                )
                .overlay {
                    RoundedRectangle(cornerRadius: 18, style: .continuous)
                        .strokeBorder(
                            ambient.eInk
                                ? Color.primary
                                : ambient.accent.opacity(ambient.isDark ? 0.22 : 0.14),
                            lineWidth: ambient.eInk ? 1 : 0.5
                        )
                }
                .frame(maxWidth: maxWidth, alignment: .trailing)
        }
        .frame(maxWidth: .infinity, alignment: .trailing)
        .accessibilityLabel("我：\(text)")
    }
}

// MARK: - LPAIComposerContainer

/// Floating Liquid Glass composer dock (`radius: 24`) hosting the chat text field and bottom toolbar chips/send button.
public struct LPAIComposerContainer<Input: View, Toolbar: View>: View {
    public var compact: Bool
    public var radius: CGFloat
    private let input: Input
    private let toolbar: Toolbar

    @LPAmbient private var ambient

    public init(
        compact: Bool = false,
        radius: CGFloat = LPTheme.Radius.hero,
        @ViewBuilder input: () -> Input,
        @ViewBuilder toolbar: () -> Toolbar
    ) {
        self.compact = compact
        self.radius = radius
        self.input = input()
        self.toolbar = toolbar()
    }

    public var body: some View {
        let base = VStack(alignment: .leading, spacing: LPTheme.Space.s) {
            input
            toolbar
        }
        .padding(.horizontal, compact ? LPTheme.Space.m : LPTheme.Space.l)
        .padding(.top, compact ? LPTheme.Space.s : LPTheme.Space.m)
        .padding(.bottom, LPTheme.Space.s + 2)
        .lpGlassRounded(radius: radius)
        .contentShape(RoundedRectangle(cornerRadius: radius, style: .continuous))

        if ambient.flatChrome {
            base.lpShadow(LPTheme.Shadow.raised)
        } else {
            base
        }
    }
}

// MARK: - LPAIReasoningDisclosure

/// Collapsible reasoning / thinking-process block with pulsing indicator while streaming.
public struct LPAIReasoningDisclosure: View {
    public let text: String
    public var isStreaming: Bool
    public var fontSize: CGFloat
    public var title: String
    public var streamingTitle: String

    @State private var isExpanded: Bool
    @LPAmbient private var ambient

    public init(
        text: String,
        isStreaming: Bool = false,
        fontSize: CGFloat = 13.5,
        title: String = "思考过程",
        streamingTitle: String = "正在思考…",
        initiallyExpanded: Bool = false
    ) {
        self.text = text
        self.isStreaming = isStreaming
        self.fontSize = fontSize
        self.title = title
        self.streamingTitle = streamingTitle
        self._isExpanded = State(initialValue: initiallyExpanded)
    }

    public var body: some View {
        VStack(alignment: .leading, spacing: LPTheme.Space.s) {
            Button {
                if let anim = ambient.animation(LPTheme.Motion.snappy) {
                    withAnimation(anim) { isExpanded.toggle() }
                } else {
                    isExpanded.toggle()
                }
            } label: {
                HStack(spacing: 6) {
                    Image(systemName: "brain")
                        .font(.system(size: 12, weight: .medium))
                        .symbolEffect(.pulse, isActive: isStreaming && !ambient.still)
                    Text(isStreaming ? streamingTitle : title)
                        .font(LPTheme.Typography.captionEmphasis)
                        .lpShimmer(active: isStreaming)
                    Image(systemName: "chevron.right")
                        .font(.system(size: 11, weight: .semibold))
                        .rotationEffect(.degrees(isExpanded ? 90 : 0))
                }
                .foregroundStyle(.secondary)
                .padding(.horizontal, 10)
                .frame(minHeight: 28)
                .background(
                    Capsule(style: .continuous)
                        .fill(ambient.eInk ? Color.clear : Color.primary.opacity(0.055))
                )
                .overlay {
                    if ambient.eInk {
                        Capsule(style: .continuous).strokeBorder(Color.primary.opacity(0.65), lineWidth: 1)
                    }
                }
                .contentShape(Capsule(style: .continuous))
            }
            .buttonStyle(.plain)
            .accessibilityLabel(isExpanded ? "收起\(title)" : "展开\(title)")

            if isExpanded {
                HStack(alignment: .top, spacing: LPTheme.Space.m) {
                    Capsule(style: .continuous)
                        .fill(ambient.eInk ? Color.primary.opacity(0.65) : Color.primary.opacity(0.16))
                        .frame(width: 2)
                    Text(text)
                        .font(.system(size: max(12, fontSize - 1.5)))
                        .lineSpacing(3)
                        .foregroundStyle(.secondary)
                        .textSelection(.enabled)
                        .frame(maxWidth: .infinity, alignment: .leading)
                }
                .fixedSize(horizontal: false, vertical: true)
                .padding(.leading, 6)
                .transition(.opacity.combined(with: .move(edge: .top)))
            }
        }
    }
}

// MARK: - LPAIToolStepStatus & LPAIToolStepRow

public enum LPAIToolStepStatus: String, Sendable, Equatable {
    case running
    case success
    case applied
    case failed
    case pendingConfirmation
    case cancelled

    public var defaultLabel: String {
        switch self {
        case .running:             return "执行中…"
        case .success:             return "已完成"
        case .applied:             return "已应用"
        case .failed:              return "失败"
        case .pendingConfirmation: return "待确认"
        case .cancelled:           return "已取消"
        }
    }
}

/// Compact vertical timeline row for an AI tool call with status rail, localized title, and expandable details.
public struct LPAIToolStepRow<ExpandedContent: View>: View {
    public let title: String
    public var systemImage: String
    public let status: LPAIToolStepStatus
    public var statusText: String?
    public var connectsUp: Bool
    public var connectsDown: Bool
    private let hasDetails: Bool
    private let expandedContent: ExpandedContent

    @State private var isExpanded = false
    @State private var hovering = false
    @LPAmbient private var ambient

    public init(
        title: String,
        systemImage: String = "wrench.and.screwdriver",
        status: LPAIToolStepStatus,
        statusText: String? = nil,
        connectsUp: Bool = false,
        connectsDown: Bool = false,
        @ViewBuilder expandedContent: () -> ExpandedContent
    ) {
        self.title = title
        self.systemImage = systemImage
        self.status = status
        self.statusText = statusText
        self.connectsUp = connectsUp
        self.connectsDown = connectsDown
        self.hasDetails = ExpandedContent.self != EmptyView.self
        self.expandedContent = expandedContent()
    }

    private var railColor: Color { Color.primary.opacity(ambient.eInk ? 0.50 : 0.12) }

    public var body: some View {
        HStack(alignment: .top, spacing: LPTheme.Space.m) {
            VStack(spacing: 0) {
                Rectangle()
                    .fill(railColor)
                    .frame(width: 1.5, height: 10)
                    .opacity(connectsUp ? 1 : 0)
                statusNode
                    .frame(width: 18, height: 18)
                Rectangle()
                    .fill(railColor)
                    .frame(width: 1.5)
                    .frame(maxHeight: .infinity)
                    .opacity(connectsDown ? 1 : 0)
            }
            .frame(width: 18)

            VStack(alignment: .leading, spacing: LPTheme.Space.s) {
                headerRow
                if hasDetails && isExpanded {
                    expandedContent
                        .transition(.opacity.combined(with: .move(edge: .top)))
                }
            }
            .padding(.vertical, 4)
            .padding(.bottom, connectsDown ? 4 : 0)
        }
        .fixedSize(horizontal: false, vertical: true)
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private var headerRow: some View {
        let shape = RoundedRectangle(cornerRadius: LPTheme.Radius.chip, style: .continuous)
        let rowContent = HStack(spacing: LPTheme.Space.s) {
            Image(systemName: systemImage)
                .font(.system(size: 12, weight: .medium))
                .foregroundStyle(.secondary)
                .frame(width: 16)

            Text(title)
                .font(LPTheme.Typography.callout)
                .foregroundStyle(.primary)
                .lineLimit(1)
                .lpShimmer(active: status == .running)

            Spacer(minLength: LPTheme.Space.s)

            Text(statusText ?? status.defaultLabel)
                .font(LPTheme.Typography.micro)
                .foregroundStyle(statusTextColor)

            if hasDetails {
                Image(systemName: "chevron.right")
                    .font(.system(size: 11, weight: .semibold))
                    .foregroundStyle(.tertiary)
                    .rotationEffect(.degrees(isExpanded ? 90 : 0))
            }
        }
        .padding(.horizontal, 10)
        .frame(minHeight: 30)
        .background(
            shape.fill(hovering && !ambient.eInk ? LPTheme.Surface.hover : Color.primary.opacity(ambient.eInk ? 0 : 0.04))
        )
        .overlay {
            if ambient.eInk {
                shape.strokeBorder(Color.primary.opacity(0.70), lineWidth: 1)
            }
        }
        .contentShape(shape)

        return Group {
            if hasDetails {
                Button {
                    if let anim = ambient.animation(LPTheme.Motion.snappy) {
                        withAnimation(anim) { isExpanded.toggle() }
                    } else {
                        isExpanded.toggle()
                    }
                } label: {
                    rowContent
                }
                .buttonStyle(.plain)
                .onHover { hovering = $0 }
                .animation(ambient.animation(LPTheme.Motion.hover), value: hovering)
            } else {
                rowContent
            }
        }
    }

    private var statusTextColor: Color {
        switch status {
        case .running:             return ambient.accent
        case .success, .applied:   return ambient.tint(LPTheme.success)
        case .failed:              return ambient.tint(LPTheme.danger)
        case .pendingConfirmation: return ambient.tint(LPTheme.warning)
        case .cancelled:           return .secondary
        }
    }

    @ViewBuilder
    private var statusNode: some View {
        switch status {
        case .running:
            ProgressView()
                .controlSize(.small)
                .scaleEffect(0.7)
        case .success, .applied:
            Image(systemName: "checkmark.circle.fill")
                .font(.system(size: 14, weight: .medium))
                .foregroundStyle(ambient.tint(LPTheme.success))
        case .failed:
            Image(systemName: "exclamationmark.circle.fill")
                .font(.system(size: 14, weight: .medium))
                .foregroundStyle(ambient.tint(LPTheme.danger))
        case .pendingConfirmation:
            Image(systemName: "hourglass.circle.fill")
                .font(.system(size: 14, weight: .medium))
                .foregroundStyle(ambient.tint(LPTheme.warning))
        case .cancelled:
            Image(systemName: "slash.circle.fill")
                .font(.system(size: 14, weight: .medium))
                .foregroundStyle(.secondary)
        }
    }
}

public extension LPAIToolStepRow where ExpandedContent == EmptyView {
    init(
        title: String,
        systemImage: String = "wrench.and.screwdriver",
        status: LPAIToolStepStatus,
        statusText: String? = nil,
        connectsUp: Bool = false,
        connectsDown: Bool = false
    ) {
        self.init(
            title: title,
            systemImage: systemImage,
            status: status,
            statusText: statusText,
            connectsUp: connectsUp,
            connectsDown: connectsDown
        ) { EmptyView() }
    }
}
