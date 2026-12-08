import AppKit
import SwiftUI

// MARK: - LaPlace Suite App Registry

/// Canonical registry of LaPlace suite applications for cross-app switching and brand attribution.
public enum LaPlaceSuiteApp: String, CaseIterable, Identifiable, Hashable, Sendable {
    case reader
    case list

    public var id: String { rawValue }

    public var displayName: String {
        switch self {
        case .reader: return "LaPlace Reader"
        case .list:   return "LaPlace List"
        }
    }

    public var localizedName: String {
        switch self {
        case .reader: return "LaPlace 阅读"
        case .list:   return "LaPlace 清单"
        }
    }

    public var subtitle: String {
        switch self {
        case .reader: return "沉浸阅读与知识管理"
        case .list:   return "高效任务与时间规划"
        }
    }

    public var urlScheme: String {
        switch self {
        case .reader: return "laplace-reader://"
        case .list:   return "laplace-list://"
        }
    }

    public var bundleIdentifier: String {
        switch self {
        case .reader: return "com.laplacereader.app"
        case .list:   return "com.laplacelist.macos"
        }
    }

    public var accentHex: String {
        switch self {
        case .reader: return LaPlacePalette.readerDefaultHex
        case .list:   return LaPlacePalette.listDefaultHex
        }
    }

    public var accentColor: Color {
        Color(laPlaceHex: accentHex)
    }

    public var gradientColors: [Color] {
        switch self {
        case .reader:
            return [Color(laPlaceRGB: 0x7A5CF5), Color(laPlaceRGB: 0x4F46E5), Color(laPlaceRGB: 0x1F186E)]
        case .list:
            return [Color(laPlaceRGB: 0x44C8A6), Color(laPlaceRGB: 0x2E9E83), Color(laPlaceRGB: 0x124F41)]
        }
    }

    public var systemImage: String {
        switch self {
        case .reader: return "book.closed.fill"
        case .list:   return "checkmark.circle.fill"
        }
    }

    public var launchURL: URL? {
        URL(string: urlScheme)
    }

    /// Opens the target suite app via its registered URL scheme or bundle identifier.
    @discardableResult
    public func open() -> Bool {
        if let url = launchURL, NSWorkspace.shared.open(url) {
            return true
        }
        if let appURL = NSWorkspace.shared.urlForApplication(withBundleIdentifier: bundleIdentifier) {
            NSWorkspace.shared.openApplication(at: appURL, configuration: NSWorkspace.OpenConfiguration())
            return true
        }
        return false
    }
}

// MARK: - Master 6-Petal LaPlace Emblem Vector Shape

/// Vector SwiftUI `Shape` rendering the master 6-petal LaPlace rosette emblem (`icons/laplace-emblem.svg`).
public struct LaPlaceEmblemMark: Shape {
    public init() {}

    public func path(in rect: CGRect) -> Path {
        let side = min(rect.width, rect.height)
        let cx = rect.midX
        let cy = rect.midY
        let outerR = side * 0.48
        let innerR = side * 0.045
        let halfW = side * 0.105

        var path = Path()
        for i in 0..<6 {
            let angle = CGFloat(i) * (.pi / 3.0) - (.pi / 2.0)
            let cosA = cos(angle)
            let sinA = sin(angle)
            // Perpendicular unit vector
            let perpX = -sinA
            let perpY = cosA

            let pStart = CGPoint(x: cx + cosA * innerR, y: cy + sinA * innerR)
            let pTip = CGPoint(x: cx + cosA * outerR, y: cy + sinA * outerR)

            let mid1R = innerR + (outerR - innerR) * 0.34
            let mid2R = innerR + (outerR - innerR) * 0.70

            let c1Right = CGPoint(x: cx + cosA * mid1R + perpX * halfW, y: cy + sinA * mid1R + perpY * halfW)
            let c2Right = CGPoint(x: cx + cosA * mid2R + perpX * halfW, y: cy + sinA * mid2R + perpY * halfW)
            let c2Left  = CGPoint(x: cx + cosA * mid2R - perpX * halfW, y: cy + sinA * mid2R - perpY * halfW)
            let c1Left  = CGPoint(x: cx + cosA * mid1R - perpX * halfW, y: cy + sinA * mid1R - perpY * halfW)

            path.move(to: pStart)
            path.addCurve(to: pTip, control1: c1Right, control2: c2Right)
            path.addCurve(to: pStart, control1: c2Left, control2: c1Left)
            path.closeSubpath()
        }
        return path
    }
}

/// Ready-to-use brand emblem badge rendering the 6-petal LaPlace mark.
public struct LaPlaceEmblemView: View {
    public var size: CGFloat
    public var tint: Color?

    @LPAmbient private var ambient

    public init(size: CGFloat = 20, tint: Color? = nil) {
        self.size = size
        self.tint = tint
    }

    public var body: some View {
        let resolvedTint = ambient.resolveTint(tint)
        ZStack {
            RoundedRectangle(cornerRadius: size * 0.28, style: .continuous)
                .fill(
                    ambient.eInk
                        ? AnyShapeStyle(Color.primary.opacity(0.08))
                        : AnyShapeStyle(
                            LinearGradient(
                                colors: [resolvedTint.mix(with: .white, by: 0.14), resolvedTint],
                                startPoint: .topLeading,
                                endPoint: .bottomTrailing
                            )
                        )
                )
                .overlay {
                    if ambient.eInk {
                        RoundedRectangle(cornerRadius: size * 0.28, style: .continuous)
                            .strokeBorder(Color.primary, lineWidth: 1)
                    }
                }

            LaPlaceEmblemMark()
                .fill(ambient.eInk ? Color.primary : Color.white)
                .padding(size * 0.16)
        }
        .frame(width: size, height: size)
        .accessibilityHidden(true)
    }
}

// MARK: - LPAppSwitcherMenu

/// Compact suite switcher button + popover for seamless navigation between LaPlace apps.
public struct LPAppSwitcherMenu: View {
    public let currentApp: LaPlaceSuiteApp
    public var showsLabel: Bool
    public var showsChevron: Bool
    public var useLocalizedNames: Bool
    public var popoverEdge: Edge
    public var onSelect: ((LaPlaceSuiteApp) -> Void)?

    @State private var isPresented = false
    @State private var hovering = false
    @LPAmbient private var ambient

    public init(
        currentApp: LaPlaceSuiteApp,
        showsLabel: Bool = true,
        showsChevron: Bool = true,
        useLocalizedNames: Bool = true,
        popoverEdge: Edge = .top,
        onSelect: ((LaPlaceSuiteApp) -> Void)? = nil
    ) {
        self.currentApp = currentApp
        self.showsLabel = showsLabel
        self.showsChevron = showsChevron
        self.useLocalizedNames = useLocalizedNames
        self.popoverEdge = popoverEdge
        self.onSelect = onSelect
    }

    private func label(for app: LaPlaceSuiteApp) -> String {
        useLocalizedNames ? app.localizedName : app.displayName
    }

    public var body: some View {
        Button {
            isPresented.toggle()
        } label: {
            let compact = showsLabel && !showsChevron
            HStack(spacing: compact ? 6 : LPTheme.Space.s) {
                LaPlaceEmblemView(size: 20, tint: currentApp.accentColor)

                if showsLabel {
                    Text(label(for: currentApp))
                        .font(compact ? .system(size: 12, weight: .semibold) : LPTheme.Typography.calloutEmphasis)
                        .foregroundStyle(.primary)
                        .lineLimit(1)

                    if showsChevron {
                        Image(systemName: "chevron.up.chevron.down")
                            .font(.system(size: 10, weight: .semibold))
                            .foregroundStyle(.tertiary)
                    }
                }
            }
            .padding(.leading, (showsLabel && showsChevron) ? LPTheme.Space.s : LPTheme.Space.xs)
            .padding(.trailing, showsLabel ? (showsChevron ? LPTheme.Space.s : 6) : LPTheme.Space.xs)
            .frame(minHeight: 28)
            .background(
                RoundedRectangle(cornerRadius: LPTheme.Radius.chip, style: .continuous)
                    .fill(hovering || isPresented ? LPTheme.Surface.hover : Color.clear)
            )
            .contentShape(RoundedRectangle(cornerRadius: LPTheme.Radius.chip, style: .continuous))
        }
        .buttonStyle(.plain)
        .onHover { hovering = $0 }
        .lpAnimation(LPTheme.Motion.hover, value: hovering)
        .help("切换 LaPlace 套件应用")
        .accessibilityLabel("LaPlace 应用切换器，当前为 \(label(for: currentApp))")
        .popover(isPresented: $isPresented, arrowEdge: popoverEdge) {
            switcherPopover
        }
    }

    private var switcherPopover: some View {
        VStack(alignment: .leading, spacing: LPTheme.Space.s) {
            HStack(spacing: LPTheme.Space.s) {
                LaPlaceEmblemMark()
                    .fill(ambient.accent)
                    .frame(width: 16, height: 16)
                Text("LaPlace 套件")
                    .font(LPTheme.Typography.captionEmphasis)
                    .foregroundStyle(.secondary)
                Spacer()
            }
            .padding(.horizontal, LPTheme.Space.s)
            .padding(.top, LPTheme.Space.xs)

            VStack(spacing: 4) {
                ForEach(LaPlaceSuiteApp.allCases) { app in
                    SwitcherAppRow(
                        app: app,
                        title: label(for: app),
                        isCurrent: app == currentApp
                    ) {
                        isPresented = false
                        if let onSelect {
                            onSelect(app)
                        } else if app != currentApp {
                            app.open()
                        }
                    }
                }
            }
        }
        .padding(LPTheme.Space.s + 2)
        .frame(width: 248)
    }
}

private struct SwitcherAppRow: View {
    let app: LaPlaceSuiteApp
    let title: String
    let isCurrent: Bool
    let action: () -> Void

    @State private var hovering = false
    @LPAmbient private var ambient

    var body: some View {
        let shape = RoundedRectangle(cornerRadius: LPTheme.Radius.control - 2, style: .continuous)
        Button(action: action) {
            HStack(spacing: LPTheme.Space.m - 2) {
                ZStack {
                    RoundedRectangle(cornerRadius: LPTheme.Radius.chip, style: .continuous)
                        .fill(
                            ambient.eInk
                                ? AnyShapeStyle(Color.primary.opacity(0.08))
                                : AnyShapeStyle(
                                    LinearGradient(
                                        colors: app.gradientColors,
                                        startPoint: .topLeading,
                                        endPoint: .bottomTrailing
                                    )
                                )
                        )
                        .overlay {
                            if ambient.eInk {
                                RoundedRectangle(cornerRadius: LPTheme.Radius.chip, style: .continuous)
                                    .strokeBorder(Color.primary, lineWidth: 1)
                            }
                        }

                    Image(systemName: app.systemImage)
                        .font(.system(size: 14, weight: .semibold))
                        .foregroundStyle(ambient.eInk ? Color.primary : Color.white)
                }
                .frame(width: 30, height: 30)

                VStack(alignment: .leading, spacing: 1) {
                    Text(title)
                        .font(LPTheme.Typography.calloutEmphasis)
                        .foregroundStyle(.primary)
                        .lineLimit(1)
                    Text(app.subtitle)
                        .font(LPTheme.Typography.micro)
                        .foregroundStyle(.secondary)
                        .lineLimit(1)
                }

                Spacer(minLength: LPTheme.Space.xs)

                if isCurrent {
                    Image(systemName: "checkmark")
                        .font(.system(size: 11, weight: .bold))
                        .foregroundStyle(ambient.accent)
                } else {
                    Image(systemName: "arrow.up.forward")
                        .font(.system(size: 11, weight: .medium))
                        .foregroundStyle(.tertiary)
                }
            }
            .padding(.horizontal, LPTheme.Space.s)
            .padding(.vertical, LPTheme.Space.s - 1)
            .background(
                shape.fill(
                    isCurrent
                        ? ambient.accentSelectionFill
                        : (hovering ? LPTheme.Surface.hover : Color.clear)
                )
            )
            .contentShape(shape)
        }
        .buttonStyle(.plain)
        .onHover { hovering = $0 }
        .lpAnimation(LPTheme.Motion.hover, value: hovering)
    }
}
