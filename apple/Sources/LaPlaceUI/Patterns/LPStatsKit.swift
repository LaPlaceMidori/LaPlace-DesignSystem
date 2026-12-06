import Charts
import SwiftUI

// MARK: - LPHeatmapScale

/// Unified 5-level activity heatmap color scale shared across Reader & List statistics dashboards.
/// Canonical opacity ramp: `0.055 / 0.28 / 0.52 / 0.76 / 1.0`.
public enum LPHeatmapScale {
    public static let opacities: [Double] = [0.055, 0.28, 0.52, 0.76, 1.0]

    /// Returns the fill color for a heatmap intensity level (`0...4`).
    public static func color(
        level: Int,
        accent: Color,
        isDark: Bool = false,
        eInk: Bool = false
    ) -> Color {
        let clamped = max(0, min(4, level))
        let opacity = opacities[clamped]

        if eInk {
            if clamped == 0 {
                return isDark ? Color.white.opacity(0.08) : Color.black.opacity(0.055)
            }
            return Color.primary.opacity(opacity)
        }

        if clamped == 0 {
            return isDark ? Color.white.opacity(0.065) : Color.primary.opacity(opacity)
        }
        return accent.opacity(opacity)
    }

    /// Maps a numeric metric (`value` / `maxValue`) cleanly into discrete level `0...4`.
    public static func level(for value: Double, maxValue: Double) -> Int {
        guard value > 0, maxValue > 0 else { return 0 }
        let ratio = min(1.0, value / maxValue)
        if ratio <= 0.25 { return 1 }
        if ratio <= 0.50 { return 2 }
        if ratio <= 0.75 { return 3 }
        return 4
    }
}

// MARK: - LPHeatmapLegend

/// Standard 5-level heatmap intensity legend (`少 □ □ □ □ □ 多`) matching `LPHeatmapScale`.
public struct LPHeatmapLegend: View {
    public var lessLabel: String
    public var moreLabel: String
    public var accent: Color?
    public var cellSize: CGFloat
    public var cornerRadius: CGFloat

    @LPAmbient private var ambient

    public init(
        lessLabel: String = "少",
        moreLabel: String = "多",
        accent: Color? = nil,
        cellSize: CGFloat = 14,
        cornerRadius: CGFloat = 4
    ) {
        self.lessLabel = lessLabel
        self.moreLabel = moreLabel
        self.accent = accent
        self.cellSize = cellSize
        self.cornerRadius = cornerRadius
    }

    public var body: some View {
        let resolvedAccent = ambient.resolveTint(accent)
        HStack(spacing: 6) {
            Text(lessLabel)
                .font(LPTheme.Typography.micro)
                .foregroundStyle(.secondary)

            ForEach(0..<5, id: \.self) { level in
                let shape = RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                shape
                    .fill(
                        LPHeatmapScale.color(
                            level: level,
                            accent: resolvedAccent,
                            isDark: ambient.isDark,
                            eInk: ambient.eInk
                        )
                    )
                    .frame(width: cellSize, height: cellSize)
                    .overlay {
                        if ambient.eInk {
                            shape.strokeBorder(Color.primary.opacity(0.45), lineWidth: 0.5)
                        }
                    }
            }

            Text(moreLabel)
                .font(LPTheme.Typography.micro)
                .foregroundStyle(.secondary)
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("热力图图例：从\(lessLabel)到\(moreLabel)")
    }
}
