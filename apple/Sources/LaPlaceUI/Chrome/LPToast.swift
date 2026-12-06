import Observation
import SwiftUI

// MARK: - Toast Model & Manager

public enum LPToastKind: Sendable, Equatable {
    case info
    case success
    case warning
    case error

    public var iconName: String {
        switch self {
        case .info:    return "info.circle.fill"
        case .success: return "checkmark.circle.fill"
        case .warning: return "exclamationmark.triangle.fill"
        case .error:   return "xmark.octagon.fill"
        }
    }

    public var tint: Color {
        switch self {
        case .info:    return .accentColor
        case .success: return LPTheme.success
        case .warning: return LPTheme.warning
        case .error:   return LPTheme.danger
        }
    }
}

public struct LPToastMessage: Identifiable, Equatable, Sendable {
    public let id: UUID
    public let text: String
    public let kind: LPToastKind

    public init(id: UUID = UUID(), text: String, kind: LPToastKind = .info) {
        self.id = id
        self.text = text
        self.kind = kind
    }
}

@Observable
@MainActor
public final class LPToastManager {
    public private(set) var currentToast: LPToastMessage?
    private var dismissTask: Task<Void, Never>?

    public init() {}

    public func show(_ text: String, kind: LPToastKind = .info, duration: Duration = .seconds(3.2)) {
        dismissTask?.cancel()
        let toast = LPToastMessage(text: text, kind: kind)
        currentToast = toast
        dismissTask = Task { [weak self] in
            try? await Task.sleep(for: duration)
            guard !Task.isCancelled else { return }
            if self?.currentToast?.id == toast.id {
                self?.currentToast = nil
            }
        }
    }

    public func dismiss() {
        dismissTask?.cancel()
        currentToast = nil
    }
}

// MARK: - LPToastCapsule

/// Top-center Liquid Glass toast capsule with semantic status icon and optional close button.
public struct LPToastCapsule: View {
    public let text: String
    public var kind: LPToastKind
    public var onDismiss: (() -> Void)?

    @State private var hoveringClose = false
    @LPAmbient private var ambient

    public init(_ text: String, kind: LPToastKind = .info, onDismiss: (() -> Void)? = nil) {
        self.text = text
        self.kind = kind
        self.onDismiss = onDismiss
    }

    private var resolvedTint: Color {
        kind == .info ? ambient.accent : ambient.tint(kind.tint)
    }

    public var body: some View {
        let base = HStack(spacing: LPTheme.Space.m - 2) {
            Image(systemName: kind.iconName)
                .font(.system(size: 16, weight: .medium))
                .symbolRenderingMode(.hierarchical)
                .foregroundStyle(resolvedTint)

            Text(text)
                .font(.system(size: 13, weight: .medium))
                .foregroundStyle(.primary)
                .lineLimit(3)
                .fixedSize(horizontal: false, vertical: true)

            if let onDismiss {
                Button(action: onDismiss) {
                    Image(systemName: "xmark")
                        .font(.system(size: 11, weight: .semibold))
                        .foregroundStyle(.secondary)
                        .frame(width: 28, height: 28)
                        .background(Circle().fill(hoveringClose ? LPTheme.Surface.hover : .clear))
                        .contentShape(Circle())
                }
                .buttonStyle(.plain)
                .onHover { hoveringClose = $0 }
                .help("关闭")
                .accessibilityLabel("关闭提示")
            }
        }
        .padding(.leading, LPTheme.Space.l)
        .padding(.trailing, onDismiss == nil ? LPTheme.Space.l : LPTheme.Space.s)
        .padding(.vertical, onDismiss == nil ? LPTheme.Space.m - 2 : LPTheme.Space.s)
        .frame(maxWidth: 520)
        .lpGlassCapsule(tint: ambient.eInk ? nil : resolvedTint)
        .accessibilityElement(children: .contain)

        if ambient.flatChrome {
            base.lpShadow(LPTheme.Shadow.raised)
        } else {
            base
        }
    }
}

// MARK: - LPToastOverlay

/// Top-center overlay host for `LPToastCapsule`. Place as a top ZStack layer at window root.
public struct LPToastOverlay: View {
    public let toast: LPToastMessage?
    public var onDismiss: (() -> Void)?

    @LPAmbient private var ambient

    public init(toast: LPToastMessage?, onDismiss: (() -> Void)? = nil) {
        self.toast = toast
        self.onDismiss = onDismiss
    }

    public var body: some View {
        VStack {
            if let toast {
                LPToastCapsule(toast.text, kind: toast.kind, onDismiss: onDismiss)
                    .padding(.top, LPTheme.Space.l)
                    .transition(
                        ambient.still
                            ? .identity
                            : .move(edge: .top)
                                .combined(with: .opacity)
                                .combined(with: .scale(scale: 0.92, anchor: .top))
                    )
            }
            Spacer()
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
        .animation(ambient.animation(LPTheme.Motion.snappy), value: toast)
        .allowsHitTesting(toast != nil)
    }
}
