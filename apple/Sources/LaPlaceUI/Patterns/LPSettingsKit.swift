import SwiftUI

// MARK: - LPSettingsPaneDescriptor & LPSettingsShell

/// Descriptor for one category pane in the unified inline Master-Detail Settings shell.
public struct LPSettingsPaneDescriptor<ID: Hashable & Sendable>: Identifiable, Hashable, Sendable {
    public let id: ID
    public let title: String
    public let subtitle: String
    public let systemImage: String

    public init(id: ID, title: String, subtitle: String = "", systemImage: String) {
        self.id = id
        self.title = title
        self.subtitle = subtitle
        self.systemImage = systemImage
    }
}

/// Unified inline Master-Detail settings shell: 188pt category rail + hairline + pane header + detail area.
/// Eliminates nested `NavigationSplitView` and duplicate standalone `Settings` windows.
public struct LPSettingsShell<PaneID: Hashable & Sendable, Detail: View>: View {
    @Binding public var selection: PaneID
    public let panes: [LPSettingsPaneDescriptor<PaneID>]
    public var railTitle: String
    public var railSubtitle: String
    public var railWidth: CGFloat
    private let detail: (PaneID) -> Detail

    @LPAmbient private var ambient

    public init(
        selection: Binding<PaneID>,
        panes: [LPSettingsPaneDescriptor<PaneID>],
        railTitle: String = "设置",
        railSubtitle: String = "",
        railWidth: CGFloat = 188,
        @ViewBuilder detail: @escaping (PaneID) -> Detail
    ) {
        self._selection = selection
        self.panes = panes
        self.railTitle = railTitle
        self.railSubtitle = railSubtitle
        self.railWidth = railWidth
        self.detail = detail
    }

    private var activeDescriptor: LPSettingsPaneDescriptor<PaneID>? {
        panes.first(where: { $0.id == selection }) ?? panes.first
    }

    public var body: some View {
        HStack(spacing: 0) {
            categoryRail

            Rectangle()
                .fill(ambient.hairline)
                .frame(width: ambient.hairlineWidth)

            VStack(spacing: 0) {
                if let active = activeDescriptor {
                    paneHeader(active)
                }

                detail(selection)
                    .id(selection)
                    .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .lpCanvasBackground()
    }

    private var categoryRail: some View {
        VStack(alignment: .leading, spacing: 0) {
            VStack(alignment: .leading, spacing: LPTheme.Space.xs) {
                Text(railTitle)
                    .lpLargeTitle()
                if !railSubtitle.isEmpty {
                    Text(railSubtitle)
                        .font(LPTheme.Typography.caption)
                        .foregroundStyle(.secondary)
                }
            }
            .padding(.horizontal, LPTheme.Space.l)
            .padding(.top, LPTheme.Space.xs)
            .padding(.bottom, LPTheme.Space.m)

            ScrollView {
                VStack(alignment: .leading, spacing: 2) {
                    ForEach(panes) { pane in
                        LPSettingsCategoryRow(
                            title: pane.title,
                            systemImage: pane.systemImage,
                            isSelected: pane.id == selection
                        ) {
                            selection = pane.id
                        }
                    }
                }
                .padding(.horizontal, LPTheme.Space.s + 2)
                .padding(.bottom, LPTheme.Space.l)
            }
            .scrollIndicators(.automatic)
            .scrollEdgeEffectStyle(ambient.flatChrome ? .hard : .soft, for: .top)
        }
        .frame(width: railWidth)
        .frame(maxHeight: .infinity, alignment: .top)
    }

    private func paneHeader(_ pane: LPSettingsPaneDescriptor<PaneID>) -> some View {
        HStack(spacing: LPTheme.Space.s + 2) {
            LPNavIcon(pane.systemImage, isSelected: true, size: 16, frameWidth: 22)
            VStack(alignment: .leading, spacing: 1) {
                Text(pane.title)
                    .lpTitle2()
                if !pane.subtitle.isEmpty {
                    Text(pane.subtitle)
                        .font(LPTheme.Typography.caption)
                        .foregroundStyle(.secondary)
                        .lineLimit(1)
                }
            }
            Spacer(minLength: 0)
        }
        .padding(.horizontal, LPTheme.Space.xl)
        .padding(.vertical, LPTheme.Space.m)
        .overlay(alignment: .bottom) {
            Rectangle()
                .fill(ambient.hairline)
                .frame(height: ambient.hairlineWidth)
        }
    }
}

private struct LPSettingsCategoryRow: View {
    let title: String
    let systemImage: String
    let isSelected: Bool
    let action: () -> Void

    @State private var hovering = false
    @LPAmbient private var ambient

    var body: some View {
        let shape = RoundedRectangle(cornerRadius: LPTheme.Radius.chip, style: .continuous)
        Button(action: action) {
            HStack(spacing: LPTheme.Space.s) {
                LPNavIcon(systemImage, isSelected: isSelected, size: 14, frameWidth: 20)
                Text(title)
                    .font(isSelected ? LPTheme.Typography.calloutEmphasis : LPTheme.Typography.callout)
                    .foregroundStyle(isSelected ? (ambient.eInk ? Color.primary : ambient.accent) : Color.primary)
                    .lineLimit(1)
                Spacer(minLength: 0)
            }
            .padding(.horizontal, LPTheme.Space.s + 2)
            .padding(.vertical, 7)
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

// MARK: - LPSettingsForm

/// Grouped settings form capped at the canonical readable width (`720pt`).
public struct LPSettingsForm<Content: View>: View {
    private let content: Content
    @LPAmbient private var ambient

    public init(@ViewBuilder content: () -> Content) {
        self.content = content()
    }

    public var body: some View {
        Form { content }
            .formStyle(.grouped)
            .scrollContentBackground(.hidden)
            .scrollEdgeEffectStyle(ambient.flatChrome ? .hard : .soft, for: .top)
            .frame(maxWidth: LPTheme.Width.form)
            .frame(maxWidth: .infinity)
            .transaction { if ambient.still { $0.animation = nil } }
    }
}

/// Guaranteed >=11pt secondary section footer text.
public struct LPSettingsSectionFooter: View {
    public let text: String

    public init(_ text: String) {
        self.text = text
    }

    public var body: some View {
        Text(text)
            .font(LPTheme.Typography.micro)
            .foregroundStyle(.secondary)
            .fixedSize(horizontal: false, vertical: true)
    }
}

// MARK: - LPSettingsCard & LPSettingsRow

/// Grouped settings card with automatic inset hairline dividers between child rows.
public struct LPSettingsCard<Content: View>: View {
    public var title: String?
    public var footer: String?
    private let content: Content

    @LPAmbient private var ambient

    public init(
        _ title: String? = nil,
        footer: String? = nil,
        @ViewBuilder content: () -> Content
    ) {
        self.title = title
        self.footer = footer
        self.content = content()
    }

    public var body: some View {
        VStack(alignment: .leading, spacing: LPTheme.Space.s) {
            if let title {
                Text(title)
                    .font(LPTheme.Typography.captionEmphasis)
                    .foregroundStyle(.secondary)
                    .padding(.leading, LPTheme.Space.l)
            }

            VStack(spacing: 0) {
                Group(subviews: content) { subviews in
                    ForEach(Array(subviews.enumerated()), id: \.offset) { index, subview in
                        subview
                        if index < subviews.count - 1 {
                            Rectangle()
                                .fill(ambient.hairline)
                                .frame(height: ambient.hairlineWidth)
                                .padding(.leading, LPTheme.Space.l)
                        }
                    }
                }
            }
            .lpSurface(.raised, radius: LPTheme.Radius.card)
            .lpShadow(LPTheme.Shadow.hairline)

            if let footer {
                Text(footer)
                    .font(LPTheme.Typography.caption)
                    .foregroundStyle(.secondary)
                    .fixedSize(horizontal: false, vertical: true)
                    .padding(.horizontal, LPTheme.Space.l)
            }
        }
    }
}

/// Standard settings row: optional icon tile, title + optional subtitle, arbitrary trailing control (`minHeight: 44`).
public struct LPSettingsRow<Trailing: View>: View {
    public let title: String
    public var subtitle: String?
    public var systemImage: String?
    public var tint: Color
    private let trailing: Trailing

    public init(
        _ title: String,
        subtitle: String? = nil,
        systemImage: String? = nil,
        tint: Color = .accentColor,
        @ViewBuilder trailing: () -> Trailing
    ) {
        self.title = title
        self.subtitle = subtitle
        self.systemImage = systemImage
        self.tint = tint
        self.trailing = trailing()
    }

    public var body: some View {
        HStack(spacing: LPTheme.Space.m) {
            if let systemImage {
                LPIconTile(systemImage, tint: tint)
            }

            VStack(alignment: .leading, spacing: 2) {
                Text(title)
                    .font(LPTheme.Typography.callout)
                    .foregroundStyle(.primary)
                if let subtitle {
                    Text(subtitle)
                        .font(LPTheme.Typography.caption)
                        .foregroundStyle(.secondary)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }

            Spacer(minLength: LPTheme.Space.m)

            trailing
                .controlSize(.regular)
        }
        .padding(.horizontal, LPTheme.Space.l)
        .padding(.vertical, LPTheme.Space.s + 2)
        .frame(minHeight: 44)
        .contentShape(Rectangle())
    }
}

public extension LPSettingsRow where Trailing == EmptyView {
    init(_ title: String, subtitle: String? = nil, systemImage: String? = nil, tint: Color = .accentColor) {
        self.init(title, subtitle: subtitle, systemImage: systemImage, tint: tint) { EmptyView() }
    }
}

// MARK: - LPSettingsChoiceCard & LPSettingsMiniWindowPreview

/// Visual choice card for selecting theme mode, layout style, or display options.
public struct LPSettingsChoiceCard<Preview: View>: View {
    public let title: String
    public let isSelected: Bool
    public let action: () -> Void
    private let preview: Preview

    @State private var hovering = false
    @LPAmbient private var ambient

    public init(
        title: String,
        isSelected: Bool,
        action: @escaping () -> Void,
        @ViewBuilder preview: () -> Preview
    ) {
        self.title = title
        self.isSelected = isSelected
        self.action = action
        self.preview = preview()
    }

    public var body: some View {
        let shape = RoundedRectangle(cornerRadius: LPTheme.Radius.control, style: .continuous)
        let accent = ambient.accent

        Button(action: action) {
            VStack(spacing: LPTheme.Space.s) {
                preview
                    .frame(maxWidth: .infinity)
                    .frame(height: 64)
                    .clipShape(RoundedRectangle(cornerRadius: LPTheme.Radius.chip, style: .continuous))
                    .overlay(
                        RoundedRectangle(cornerRadius: LPTheme.Radius.chip, style: .continuous)
                            .strokeBorder(ambient.hairline, lineWidth: ambient.hairlineWidth)
                    )

                HStack(spacing: 4) {
                    if isSelected {
                        Image(systemName: "checkmark.circle.fill")
                            .font(.system(size: 12, weight: .semibold))
                            .foregroundStyle(accent)
                    }
                    Text(title)
                        .font(.system(size: 12.5, weight: isSelected ? .semibold : .regular))
                        .foregroundStyle(isSelected ? accent : Color.primary)
                        .lineLimit(1)
                }
            }
            .padding(LPTheme.Space.s)
            .background(
                shape.fill(
                    isSelected
                        ? ambient.accentSelectionFill
                        : Color.primary.opacity(hovering ? 0.065 : 0.03)
                )
            )
            .overlay(
                shape.strokeBorder(
                    isSelected
                        ? (ambient.eInk ? Color.primary : accent.opacity(0.60))
                        : (ambient.eInk ? ambient.hairline : Color.clear),
                    lineWidth: isSelected ? 1.5 : ambient.hairlineWidth
                )
            )
            .contentShape(shape)
        }
        .buttonStyle(.plain)
        .onHover { hovering = $0 }
        .animation(ambient.animation(LPTheme.Motion.hover), value: hovering)
        .animation(ambient.animation(LPTheme.Motion.snappy), value: isSelected)
        .accessibilityLabel(title)
        .accessibilityAddTraits(isSelected ? [.isSelected, .isButton] : .isButton)
    }
}

/// Miniature window thumbnail swatch illustrating System / Light / Dark / OLED / E-Ink modes.
public struct LPSettingsMiniWindowPreview: View {
    public enum Style: Sendable, Equatable {
        case light, dark, oled, eInk, system
    }

    public let style: Style
    public let accent: Color

    public init(style: Style, accent: Color = LPTheme.brand) {
        self.style = style
        self.accent = accent
    }

    private func palette(_ s: Style) -> (bg: Color, bar: Color, card: Color, line: Color, accent: Color) {
        switch s {
        case .light, .system:
            return (
                Color(laPlaceRGB: 0xF6F7F9),
                Color(laPlaceRGB: 0xECEEF2),
                Color(laPlaceRGB: 0xE2E5EC),
                Color(laPlaceRGB: 0xC4C9D4),
                accent
            )
        case .dark:
            return (
                Color(laPlaceRGB: 0x111318),
                Color(laPlaceRGB: 0x181B22),
                Color(laPlaceRGB: 0x252A36),
                Color(laPlaceRGB: 0x454B59),
                accent
            )
        case .oled:
            return (
                .black,
                Color(laPlaceRGB: 0x0A0B0E),
                Color(laPlaceRGB: 0x181B22),
                Color(laPlaceRGB: 0x353944),
                accent
            )
        case .eInk:
            return (
                Color(white: 0.97),
                Color(white: 0.97),
                .clear,
                Color(white: 0.16),
                Color(white: 0.10)
            )
        }
    }

    public var body: some View {
        if style == .system {
            ZStack {
                content(.light)
                content(.dark).mask(HalfMask())
            }
        } else {
            content(style)
        }
    }

    private func content(_ s: Style) -> some View {
        let c = palette(s)
        return HStack(spacing: 0) {
            Rectangle()
                .fill(c.bar)
                .frame(width: 26)
                .overlay(alignment: .trailing) {
                    if s == .eInk {
                        Rectangle().fill(c.line.opacity(0.6)).frame(width: 0.75)
                    }
                }
                .overlay(alignment: .top) {
                    VStack(spacing: 4) {
                        Capsule().fill(c.accent.opacity(0.92)).frame(width: 16, height: 4)
                        Capsule().fill(c.line).frame(width: 16, height: 3)
                        Capsule().fill(c.line.opacity(0.8)).frame(width: 14, height: 3)
                        Capsule().fill(c.line.opacity(0.6)).frame(width: 16, height: 3)
                    }
                    .padding(.top, 9)
                }

            VStack(alignment: .leading, spacing: 6) {
                HStack {
                    Capsule().fill(c.line).frame(width: 44, height: 5)
                    Spacer(minLength: 4)
                    Circle().fill(c.accent.opacity(0.85)).frame(width: 6, height: 6)
                }
                HStack(spacing: 6) {
                    ForEach(0..<4, id: \.self) { idx in
                        RoundedRectangle(cornerRadius: 3, style: .continuous)
                            .fill(s == .eInk ? Color.clear : (idx == 0 ? c.accent.opacity(0.45) : c.card))
                            .overlay(
                                RoundedRectangle(cornerRadius: 3, style: .continuous)
                                    .strokeBorder(c.line, lineWidth: s == .eInk ? 0.9 : 0)
                            )
                            .frame(maxWidth: .infinity)
                            .frame(height: 24)
                    }
                }
                Capsule().fill(c.line.opacity(0.55)).frame(maxWidth: .infinity).frame(height: 3)
            }
            .padding(8)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
            .background(c.bg)
        }
        .background(c.bg)
    }

    private struct HalfMask: Shape {
        func path(in rect: CGRect) -> Path {
            Path(CGRect(x: rect.midX, y: rect.minY, width: rect.width / 2, height: rect.height))
        }
    }
}

// MARK: - LPSettingsAccentPicker

/// Shared 8-color `LaPlacePalette` accent swatch row + optional custom SwiftUI `ColorPicker`.
public struct LPSettingsAccentPicker: View {
    @Binding public var selectedHex: String
    public var defaultHex: String
    public var title: String
    public var allowsCustomColor: Bool

    @LPAmbient private var ambient

    public init(
        selectedHex: Binding<String>,
        defaultHex: String = LaPlacePalette.readerDefaultHex,
        title: String = "强调色",
        allowsCustomColor: Bool = true
    ) {
        self._selectedHex = selectedHex
        self.defaultHex = defaultHex
        self.title = title
        self.allowsCustomColor = allowsCustomColor
    }

    private var resolvedHex: String {
        LaPlacePalette.resolveHex(selectedHex, defaultHex: defaultHex)
    }

    private var activePresetName: String {
        LaPlacePalette.presetName(for: selectedHex, defaultHex: defaultHex)
    }

    public var body: some View {
        HStack(alignment: .center, spacing: LPTheme.Space.m) {
            VStack(alignment: .leading, spacing: 2) {
                Text(title)
                    .font(LPTheme.Typography.callout)
                Text(activePresetName)
                    .font(LPTheme.Typography.micro)
                    .foregroundStyle(.secondary)
            }

            Spacer(minLength: LPTheme.Space.s)

            HStack(spacing: 4) {
                ForEach(LaPlacePalette.accentPresets) { preset in
                    let isSelected = resolvedHex == preset.cleanHex
                    swatchButton(preset: preset, selected: isSelected)
                }

                if allowsCustomColor {
                    ColorPicker(
                        "自定义强调色",
                        selection: Binding(
                            get: { Color(laPlaceHex: resolvedHex) },
                            set: { selectedHex = $0.laPlaceHexString.replacingOccurrences(of: "#", with: "") }
                        ),
                        supportsOpacity: false
                    )
                    .labelsHidden()
                    .frame(minWidth: 28, minHeight: 28)
                    .help("自定义强调色")
                    .accessibilityLabel("自定义强调色")
                }
            }
        }
    }

    private func swatchButton(preset: LPAccentPreset, selected: Bool) -> some View {
        Button {
            selectedHex = preset.cleanHex
        } label: {
            ZStack {
                Circle()
                    .fill(preset.color)
                    .frame(width: 20, height: 20)
                    .overlay(Circle().strokeBorder(.white.opacity(0.28), lineWidth: 0.5))
                    .overlay {
                        if selected {
                            Image(systemName: "checkmark")
                                .font(.system(size: 11, weight: .bold))
                                .foregroundStyle(.white)
                        }
                    }

                if selected {
                    Circle()
                        .strokeBorder(ambient.eInk ? Color.primary : preset.color, lineWidth: 1.75)
                        .frame(width: 26, height: 26)
                }
            }
            .frame(width: 28, height: 28)
            .contentShape(Circle())
        }
        .buttonStyle(.plain)
        .help(preset.name)
        .accessibilityLabel("强调色 \(preset.name)")
        .accessibilityAddTraits(selected ? [.isSelected, .isButton] : .isButton)
    }
}

// MARK: - LPSettingsStatusPill, LPSettingsResultCard, LPSettingsMonogramAvatar, LPSettingsChip

public struct LPSettingsStatusPill: View {
    public let text: String
    public var kind: LPStatusKind
    public var systemImage: String?

    @LPAmbient private var ambient

    public init(_ text: String, kind: LPStatusKind = .neutral, systemImage: String? = nil) {
        self.text = text
        self.kind = kind
        self.systemImage = systemImage
    }

    public var body: some View {
        let base = kind.resolvedColor(accent: ambient.accent)
        let fg: Color = ambient.eInk ? .primary : (kind == .neutral ? .secondary : base)
        HStack(spacing: 4) {
            if let systemImage {
                Image(systemName: systemImage)
                    .font(.system(size: 11, weight: .semibold))
            }
            Text(text)
                .font(.system(size: 11, weight: .semibold))
        }
        .foregroundStyle(fg)
        .padding(.horizontal, 8)
        .padding(.vertical, 3)
        .background(
            Capsule(style: .continuous)
                .fill(ambient.eInk ? Color.clear : base.opacity(0.13))
        )
        .overlay {
            if ambient.eInk {
                Capsule(style: .continuous).strokeBorder(Color.primary, lineWidth: 0.75)
            }
        }
        .fixedSize()
    }
}

public enum LPSettingsResultState: Equatable, Sendable {
    case idle
    case running(String)
    case success(String)
    case failure(String)
}

public struct LPSettingsResultCard: View {
    public let state: LPSettingsResultState
    public var idleHint: String

    @LPAmbient private var ambient

    public init(state: LPSettingsResultState, idleHint: String = "尚未测试") {
        self.state = state
        self.idleHint = idleHint
    }

    private var symbol: String {
        switch state {
        case .idle:    return "circle.dashed"
        case .running: return "arrow.triangle.2.circlepath"
        case .success: return "checkmark.circle.fill"
        case .failure: return "exclamationmark.triangle.fill"
        }
    }

    private var tint: Color {
        switch state {
        case .idle:    return .secondary
        case .running: return ambient.accent
        case .success: return LPTheme.success
        case .failure: return LPTheme.danger
        }
    }

    private var message: String {
        switch state {
        case .idle: return idleHint
        case .running(let s), .success(let s), .failure(let s): return s
        }
    }

    public var body: some View {
        let shape = RoundedRectangle(cornerRadius: LPTheme.Radius.control, style: .continuous)
        let effectiveTint = ambient.tint(tint)
        HStack(alignment: .top, spacing: 10) {
            Group {
                if case .running = state {
                    ProgressView().controlSize(.small)
                } else {
                    Image(systemName: symbol)
                        .symbolRenderingMode(.hierarchical)
                        .font(.system(size: 16, weight: .medium))
                }
            }
            .foregroundStyle(effectiveTint)
            .frame(width: 20, height: 20)

            Text(message)
                .font(LPTheme.Typography.callout)
                .foregroundStyle(state == .idle ? .secondary : .primary)
                .frame(maxWidth: .infinity, alignment: .leading)
                .textSelection(.enabled)
        }
        .padding(LPTheme.Space.m)
        .background(
            shape.fill(ambient.eInk ? Color.primary.opacity(0.04) : tint.opacity(0.10))
        )
        .overlay(
            shape.strokeBorder(
                ambient.eInk ? ambient.hairline : tint.opacity(state == .idle ? 0 : 0.18),
                lineWidth: ambient.hairlineWidth
            )
        )
        .accessibilityElement(children: .combine)
    }
}

public struct LPSettingsMonogramAvatar: View {
    public let name: String
    public let colorHex: String
    public var size: CGFloat

    @LPAmbient private var ambient

    public init(name: String, colorHex: String, size: CGFloat = 32) {
        self.name = name
        self.colorHex = colorHex
        self.size = size
    }

    private var monogram: String {
        let trimmed = name.trimmingCharacters(in: .whitespaces)
        guard !trimmed.isEmpty else { return "?" }
        if trimmed.count == 2 && trimmed.allSatisfy({ $0.isASCII && $0.isLetter }) {
            return trimmed.uppercased()
        }
        return String(trimmed.prefix(1)).uppercased()
    }

    public var body: some View {
        let base = Color(laPlaceHex: colorHex)
        let shape = RoundedRectangle(cornerRadius: size * 0.3, style: .continuous)
        let fontRatio: CGFloat = monogram.count > 1 ? 0.38 : 0.46
        Text(monogram)
            .font(LPTheme.Typography.rounded(size * fontRatio, weight: .bold))
            .foregroundStyle(ambient.eInk ? Color.primary : base)
            .frame(width: size, height: size)
            .background {
                if ambient.eInk {
                    shape.fill(Color.primary.opacity(0.06))
                } else {
                    shape.fill(base.opacity(ambient.isDark ? 0.22 : 0.14))
                }
            }
            .overlay(
                shape.strokeBorder(
                    ambient.eInk ? Color.primary.opacity(0.85) : base.opacity(0.26),
                    lineWidth: ambient.eInk ? 0.75 : 0.5
                )
            )
            .accessibilityHidden(true)
    }
}

public struct LPSettingsChip: View {
    public let title: String
    public var systemImage: String?
    public var dotColor: Color?
    public let isSelected: Bool
    public var tint: Color?
    public let action: () -> Void

    @State private var hovering = false
    @LPAmbient private var ambient

    public init(
        _ title: String,
        systemImage: String? = nil,
        dotColor: Color? = nil,
        isSelected: Bool,
        tint: Color? = nil,
        action: @escaping () -> Void
    ) {
        self.title = title
        self.systemImage = systemImage
        self.dotColor = dotColor
        self.isSelected = isSelected
        self.tint = tint
        self.action = action
    }

    public var body: some View {
        let activeColor = tint ?? ambient.accent
        let fg: Color = {
            if ambient.eInk {
                return isSelected ? (ambient.isDark ? .black : .white) : .primary
            }
            return isSelected ? activeColor : Color.secondary
        }()
        let bg: Color = {
            if ambient.eInk {
                return isSelected ? .primary : .clear
            }
            if isSelected { return activeColor.opacity(0.16) }
            return Color.primary.opacity(hovering ? 0.085 : 0.05)
        }()

        Button(action: action) {
            HStack(spacing: 5) {
                if let dotColor {
                    Circle()
                        .fill(ambient.eInk ? fg : dotColor)
                        .frame(width: 7, height: 7)
                }
                if let systemImage {
                    Image(systemName: systemImage)
                        .font(.system(size: 11, weight: .medium))
                }
                Text(title)
                    .font(.system(size: 12.5, weight: isSelected ? .semibold : .regular))
            }
            .foregroundStyle(fg)
            .padding(.horizontal, 12)
            .frame(minHeight: 28)
            .background(Capsule(style: .continuous).fill(bg))
            .overlay {
                if ambient.eInk {
                    Capsule(style: .continuous).strokeBorder(Color.primary, lineWidth: 0.75)
                }
            }
            .contentShape(Capsule(style: .continuous))
        }
        .buttonStyle(.plain)
        .onHover { hovering = $0 }
        .animation(ambient.animation(LPTheme.Motion.hover), value: hovering)
        .animation(ambient.animation(LPTheme.Motion.snappy), value: isSelected)
        .accessibilityAddTraits(isSelected ? [.isSelected, .isButton] : .isButton)
    }
}
