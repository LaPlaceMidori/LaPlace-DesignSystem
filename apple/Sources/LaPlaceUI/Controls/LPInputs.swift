import SwiftUI

// MARK: - LPTextField

/// Modern LDS 3.0 tactile text input with `ambient.surface(.inset)`, 0.5pt hairline, and accent focus ring.
public struct LPTextField: View {
    public let placeholder: String
    @Binding public var text: String
    public var symbol: String?
    public var isSecure: Bool
    public var height: CGFloat
    public var onSubmit: (() -> Void)?

    @FocusState private var focused: Bool
    @LPAmbient private var ambient

    public init(
        _ placeholder: String,
        text: Binding<String>,
        symbol: String? = nil,
        isSecure: Bool = false,
        height: CGFloat = 34,
        onSubmit: (() -> Void)? = nil
    ) {
        self.placeholder = placeholder
        self._text = text
        self.symbol = symbol
        self.isSecure = isSecure
        self.height = height
        self.onSubmit = onSubmit
    }

    public init(
        placeholder: String,
        text: Binding<String>,
        symbol: String? = nil,
        isSecure: Bool = false,
        height: CGFloat = 34,
        onSubmit: (() -> Void)? = nil
    ) {
        self.init(placeholder, text: text, symbol: symbol, isSecure: isSecure, height: height, onSubmit: onSubmit)
    }

    public var body: some View {
        let shape = RoundedRectangle(cornerRadius: 10, style: .continuous)
        HStack(spacing: LPTheme.Space.s) {
            if let symbol {
                Image(systemName: symbol)
                    .font(.system(size: 12.5, weight: .medium))
                    .foregroundStyle(focused ? ambient.accent : Color.secondary)
                    .frame(width: 16)
            }

            Group {
                if isSecure {
                    SecureField(placeholder, text: $text)
                } else {
                    TextField(placeholder, text: $text)
                }
            }
            .textFieldStyle(.plain)
            .font(LPTheme.Typography.callout)
            .focused($focused)
            .onSubmit { onSubmit?() }
        }
        .padding(.horizontal, LPTheme.Space.m)
        .frame(height: height)
        .background(shape.fill(ambient.surface(.inset)))
        .overlay(
            shape.strokeBorder(
                focused ? ambient.accent.opacity(ambient.eInk ? 1.0 : 0.70) : ambient.hairline,
                lineWidth: focused ? 1.25 : ambient.hairlineWidth
            )
        )
        .shadow(
            color: focused && !ambient.flatDepth ? ambient.accent.opacity(0.12) : .clear,
            radius: 4,
            x: 0,
            y: 1
        )
        .animation(ambient.animation(LPTheme.Motion.hover), value: focused)
    }
}

// MARK: - LPSearchField

/// Compact LDS 3.0 search input with clear button, 10pt continuous radius, and 0.5pt hairline.
public struct LPSearchField: View {
    @Binding public var text: String
    public var placeholder: String
    public var width: CGFloat?
    public var height: CGFloat
    public var onSubmit: (() -> Void)?

    @FocusState private var focused: Bool
    @LPAmbient private var ambient

    public init(
        text: Binding<String>,
        placeholder: String = "搜索…",
        width: CGFloat? = 180,
        height: CGFloat = 30,
        onSubmit: (() -> Void)? = nil
    ) {
        self._text = text
        self.placeholder = placeholder
        self.width = width
        self.height = height
        self.onSubmit = onSubmit
    }

    public var body: some View {
        let shape = RoundedRectangle(cornerRadius: 10, style: .continuous)
        HStack(spacing: 6) {
            Image(systemName: "magnifyingglass")
                .font(.system(size: 12, weight: .medium))
                .foregroundStyle(focused ? ambient.accent : Color.secondary)

            TextField(placeholder, text: $text)
                .textFieldStyle(.plain)
                .font(LPTheme.Typography.callout)
                .focused($focused)
                .onSubmit { onSubmit?() }

            if !text.isEmpty {
                Button {
                    text = ""
                } label: {
                    Image(systemName: "xmark.circle.fill")
                        .font(.system(size: 12))
                        .foregroundStyle(.tertiary)
                }
                .buttonStyle(.plain)
                .help("清除搜索")
                .accessibilityLabel("清除搜索")
            }
        }
        .padding(.horizontal, 10)
        .frame(minWidth: width == nil ? nil : min(110, width!), idealWidth: width, maxWidth: width, minHeight: height, maxHeight: height)
        .background(shape.fill(ambient.surface(.inset)))
        .overlay(
            shape.strokeBorder(
                focused ? ambient.accent.opacity(ambient.eInk ? 1.0 : 0.65) : ambient.hairline,
                lineWidth: focused ? 1.25 : ambient.hairlineWidth
            )
        )
        .animation(ambient.animation(LPTheme.Motion.hover), value: focused)
    }
}

// MARK: - LPMenuPicker

/// Clean LDS 3.0 dropdown selector replacing legacy AppKit `NSPopUpButton` chrome.
public struct LPMenuPicker<Value: Hashable>: View {
    public struct Option: Identifiable {
        public var id: Value { value }
        public let value: Value
        public let label: String
        public var symbol: String?

        public init(value: Value, label: String, symbol: String? = nil) {
            self.value = value
            self.label = label
            self.symbol = symbol
        }

        public init(_ value: Value, _ label: String, symbol: String? = nil) {
            self.value = value
            self.label = label
            self.symbol = symbol
        }
    }

    @Binding public var selection: Value
    public let options: [Option]
    public var placeholder: String
    public var width: CGFloat?
    public var height: CGFloat

    @State private var hovering = false
    @LPAmbient private var ambient

    public init(
        selection: Binding<Value>,
        options: [Option],
        placeholder: String = "请选择",
        width: CGFloat? = nil,
        height: CGFloat = 32
    ) {
        self._selection = selection
        self.options = options
        self.placeholder = placeholder
        self.width = width
        self.height = height
    }

    private var current: Option? {
        options.first(where: { $0.value == selection })
    }

    public var body: some View {
        let shape = RoundedRectangle(cornerRadius: 10, style: .continuous)
        Menu {
            ForEach(options) { opt in
                Button {
                    selection = opt.value
                } label: {
                    if opt.value == selection {
                        Label(opt.label, systemImage: "checkmark")
                    } else if let symbol = opt.symbol {
                        Label(opt.label, systemImage: symbol)
                    } else {
                        Text(opt.label)
                    }
                }
            }
        } label: {
            HStack(spacing: 7) {
                if let sym = current?.symbol {
                    Image(systemName: sym)
                        .font(.system(size: 12, weight: .medium))
                        .foregroundStyle(.secondary)
                }
                Text(current?.label ?? placeholder)
                    .font(LPTheme.Typography.callout)
                    .foregroundStyle(current == nil ? .secondary : .primary)
                    .lineLimit(1)
                Spacer(minLength: 6)
                Image(systemName: "chevron.up.chevron.down")
                    .font(.system(size: 10, weight: .semibold))
                    .foregroundStyle(.tertiary)
            }
            .padding(.horizontal, 11)
            .frame(width: width, height: height)
            .background(
                shape.fill(hovering && !ambient.eInk ? LPTheme.Surface.hover : ambient.surface(.inset))
            )
            .overlay(
                shape.strokeBorder(ambient.hairline, lineWidth: ambient.hairlineWidth)
            )
            .contentShape(shape)
        }
        .menuIndicator(.hidden)
        .buttonStyle(.plain)
        .onHover { hovering = $0 }
        .lpAnimation(LPTheme.Motion.hover, value: hovering)
    }
}

// MARK: - LPSegmented

public struct LPSegmentedOption<Value: Hashable>: Identifiable {
    public let value: Value
    public let title: String
    public var systemImage: String?

    public var id: Value { value }

    public init(_ value: Value, _ title: String, systemImage: String? = nil) {
        self.value = value
        self.title = title
        self.systemImage = systemImage
    }
}

/// Sliding capsule segmented control with zero vertical divider lines and matched-geometry thumb.
public struct LPSegmented<Value: Hashable>: View {
    @Binding public var selection: Value
    public let options: [LPSegmentedOption<Value>]
    public var fill: Bool

    @Namespace private var thumbNamespace
    @State private var hoveredValue: Value?
    @LPAmbient private var ambient

    public init(
        selection: Binding<Value>,
        options: [LPSegmentedOption<Value>],
        fill: Bool = true
    ) {
        self._selection = selection
        self.options = options
        self.fill = fill
    }

    public var body: some View {
        let trackShape = RoundedRectangle(cornerRadius: 10, style: .continuous)
        let thumbShape = RoundedRectangle(cornerRadius: LPTheme.Radius.chip, style: .continuous)

        HStack(spacing: 2) {
            ForEach(options) { option in
                let isOn = option.value == selection
                let isHovered = hoveredValue == option.value && !isOn
                Button {
                    if let anim = ambient.animation(LPTheme.Motion.snappy) {
                        withAnimation(anim) { selection = option.value }
                    } else {
                        selection = option.value
                    }
                } label: {
                    HStack(spacing: 5) {
                        if let img = option.systemImage {
                            Image(systemName: img)
                                .font(.system(size: 12, weight: isOn ? .semibold : .medium))
                        }
                        if !option.title.isEmpty {
                            Text(option.title)
                                .font(.system(size: 12.5, weight: isOn ? .semibold : .regular))
                                .lineLimit(1)
                        }
                    }
                    .foregroundStyle(
                        isOn
                            ? (ambient.eInk ? (ambient.isDark ? Color.black : Color.white) : Color.primary)
                            : (isHovered ? Color.primary.opacity(0.85) : Color.secondary)
                    )
                    .padding(.horizontal, 12)
                    .frame(maxWidth: fill ? .infinity : nil, minHeight: 28)
                    .background {
                        if isOn {
                            thumbShape
                                .fill(ambient.eInk ? Color.primary : ambient.surface(.raised))
                                .overlay(
                                    thumbShape.strokeBorder(ambient.hairline, lineWidth: ambient.hairlineWidth)
                                )
                                .lpShadow(LPTheme.Shadow.hairline)
                                .matchedGeometryEffect(id: "lp-seg-thumb", in: thumbNamespace)
                        } else if isHovered {
                            thumbShape.fill(LPTheme.Surface.hover)
                        }
                    }
                    .contentShape(thumbShape)
                }
                .buttonStyle(.plain)
                .onHover { inside in
                    hoveredValue = inside ? option.value : (hoveredValue == option.value ? nil : hoveredValue)
                }
                .accessibilityLabel(option.title)
                .accessibilityAddTraits(isOn ? [.isSelected, .isButton] : .isButton)
            }
        }
        .padding(3)
        .background(trackShape.fill(ambient.eInk ? Color.clear : ambient.surface(.inset)))
        .overlay {
            if ambient.eInk {
                trackShape.strokeBorder(ambient.hairline, lineWidth: ambient.hairlineWidth)
            }
        }
        .fixedSize(horizontal: !fill, vertical: true)
        .accessibilityElement(children: .contain)
    }
}

// MARK: - LPStepper

/// Tactile inline `- / +` stepper pill with `.rounded` tabular numerals and `0.5pt` hairline.
public struct LPStepper: View {
    @Binding public var value: Int
    public let range: ClosedRange<Int>
    public var step: Int
    public var unit: String

    @State private var hoveringMinus = false
    @State private var hoveringPlus = false
    @LPAmbient private var ambient

    public init(
        value: Binding<Int>,
        in range: ClosedRange<Int>,
        step: Int = 1,
        unit: String = ""
    ) {
        self._value = value
        self.range = range
        self.step = max(1, step)
        self.unit = unit
    }

    public init(
        value: Binding<Int>,
        range: ClosedRange<Int>,
        step: Int = 1,
        unit: String = ""
    ) {
        self.init(value: value, in: range, step: step, unit: unit)
    }

    public var body: some View {
        let shape = RoundedRectangle(cornerRadius: 10, style: .continuous)
        let atMin = value <= range.lowerBound
        let atMax = value >= range.upperBound

        HStack(spacing: 0) {
            Button {
                value = max(range.lowerBound, value - step)
            } label: {
                Image(systemName: "minus")
                    .font(.system(size: 11, weight: .semibold))
                    .foregroundStyle(atMin ? .tertiary : (hoveringMinus ? .primary : .secondary))
                    .frame(width: 28, height: 28)
                    .background(hoveringMinus && !atMin ? LPTheme.Surface.hover : Color.clear)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .disabled(atMin)
            .onHover { hoveringMinus = $0 }
            .accessibilityLabel("减少")

            Text(unit.isEmpty ? "\(value)" : "\(value) \(unit)")
                .font(LPTheme.Typography.numeric(12.5, weight: .medium))
                .foregroundStyle(.primary)
                .frame(minWidth: 58)
                .padding(.horizontal, 4)

            Button {
                value = min(range.upperBound, value + step)
            } label: {
                Image(systemName: "plus")
                    .font(.system(size: 11, weight: .semibold))
                    .foregroundStyle(atMax ? .tertiary : (hoveringPlus ? .primary : .secondary))
                    .frame(width: 28, height: 28)
                    .background(hoveringPlus && !atMax ? LPTheme.Surface.hover : Color.clear)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .disabled(atMax)
            .onHover { hoveringPlus = $0 }
            .accessibilityLabel("增加")
        }
        .background(shape.fill(ambient.surface(.inset)))
        .clipShape(shape)
        .overlay(shape.strokeBorder(ambient.hairline, lineWidth: ambient.hairlineWidth))
    }
}

// MARK: - LPTimePicker

/// Modern flat hour/minute pill picker replacing legacy AppKit `.datePickerStyle(.field)`.
public struct LPTimePicker: View {
    @Binding public var date: Date
    public var minuteStep: Int

    @LPAmbient private var ambient

    public init(date: Binding<Date>, minuteStep: Int = 5) {
        self._date = date
        self.minuteStep = max(1, min(30, minuteStep))
    }

    private var hour: Int { Calendar.current.component(.hour, from: date) }
    private var minute: Int { Calendar.current.component(.minute, from: date) }

    public var body: some View {
        let shape = RoundedRectangle(cornerRadius: 10, style: .continuous)
        HStack(spacing: 2) {
            Menu {
                ForEach(0..<24, id: \.self) { h in
                    Button {
                        setTime(hour: h, minute: minute)
                    } label: {
                        if h == hour {
                            Label(String(format: "%02d 时", h), systemImage: "checkmark")
                        } else {
                            Text(String(format: "%02d 时", h))
                        }
                    }
                }
            } label: {
                Text(String(format: "%02d", hour))
                    .font(LPTheme.Typography.numeric(13, weight: .medium))
                    .foregroundStyle(.primary)
                    .padding(.horizontal, 7)
                    .frame(height: 26)
                    .contentShape(Rectangle())
            }
            .menuStyle(.borderlessButton)
            .menuIndicator(.hidden)
            .buttonStyle(.plain)

            Text(":")
                .font(LPTheme.Typography.rounded(12.5, weight: .semibold))
                .foregroundStyle(.secondary)

            Menu {
                ForEach(Array(stride(from: 0, to: 60, by: minuteStep)), id: \.self) { m in
                    Button {
                        setTime(hour: hour, minute: m)
                    } label: {
                        if m == minute {
                            Label(String(format: "%02d 分", m), systemImage: "checkmark")
                        } else {
                            Text(String(format: "%02d 分", m))
                        }
                    }
                }
            } label: {
                Text(String(format: "%02d", minute))
                    .font(LPTheme.Typography.numeric(13, weight: .medium))
                    .foregroundStyle(.primary)
                    .padding(.horizontal, 7)
                    .frame(height: 26)
                    .contentShape(Rectangle())
            }
            .menuStyle(.borderlessButton)
            .menuIndicator(.hidden)
            .buttonStyle(.plain)
        }
        .padding(.horizontal, 4)
        .frame(height: 30)
        .background(shape.fill(ambient.surface(.inset)))
        .overlay(shape.strokeBorder(ambient.hairline, lineWidth: ambient.hairlineWidth))
    }

    private func setTime(hour: Int, minute: Int) {
        var comps = Calendar.current.dateComponents([.year, .month, .day], from: date)
        comps.hour = hour
        comps.minute = minute
        comps.second = 0
        if let updated = Calendar.current.date(from: comps) {
            date = updated
        }
    }
}

// MARK: - Tickless Continuous Slider & Pixel-Aligned Slider Row

/// Smooth tickless macOS slider: snaps `step` inside the binding setter so macOS never renders tick dots.
public struct LPSlider: View {
    @Binding private var value: Double
    private let range: ClosedRange<Double>
    private let step: Double?
    private let onEditingChanged: (Bool) -> Void

    @LPAmbient private var ambient

    public init(
        value: Binding<Double>,
        in range: ClosedRange<Double>,
        step: Double? = nil,
        onEditingChanged: @escaping (Bool) -> Void = { _ in }
    ) {
        self._value = value
        self.range = range
        self.step = step
        self.onEditingChanged = onEditingChanged
    }

    private var snappedBinding: Binding<Double> {
        Binding(
            get: { min(max(value, range.lowerBound), range.upperBound) },
            set: { raw in
                let clamped = min(max(raw, range.lowerBound), range.upperBound)
                let next: Double
                if let step, step > 0 {
                    let count = ((clamped - range.lowerBound) / step).rounded()
                    let snapped = range.lowerBound + count * step
                    let clean = (snapped * 1_000_000).rounded() / 1_000_000
                    next = min(max(clean, range.lowerBound), range.upperBound)
                } else {
                    next = clamped
                }
                if abs(value - next) > 1e-9 {
                    value = next
                }
            }
        )
    }

    public var body: some View {
        Slider(value: snappedBinding, in: range, onEditingChanged: onEditingChanged)
            .labelsHidden()
            .tint(ambient.accent)
    }
}

/// Strictly aligned 3-column slider row: `[fixed leading label] -> [tickless slider] -> [fixed tabular readout]`.
public struct LPSliderRow: View {
    public let title: String
    @Binding public var value: Double
    public let range: ClosedRange<Double>
    public var step: Double?
    public let valueText: String
    public var labelWidth: CGFloat
    public var valueWidth: CGFloat
    public var sliderWidth: CGFloat?
    public var onEditingChanged: (Bool) -> Void

    public init(
        title: String,
        value: Binding<Double>,
        in range: ClosedRange<Double>,
        step: Double? = nil,
        valueText: String,
        labelWidth: CGFloat = 112,
        valueWidth: CGFloat = 58,
        sliderWidth: CGFloat? = nil,
        onEditingChanged: @escaping (Bool) -> Void = { _ in }
    ) {
        self.title = title
        self._value = value
        self.range = range
        self.step = step
        self.valueText = valueText
        self.labelWidth = labelWidth
        self.valueWidth = valueWidth
        self.sliderWidth = sliderWidth
        self.onEditingChanged = onEditingChanged
    }

    public init(
        _ title: String,
        value: Binding<Double>,
        in range: ClosedRange<Double>,
        step: Double? = nil,
        valueText: String,
        labelWidth: CGFloat = 112,
        valueWidth: CGFloat = 58,
        sliderWidth: CGFloat? = nil,
        onEditingChanged: @escaping (Bool) -> Void = { _ in }
    ) {
        self.init(
            title: title,
            value: value,
            in: range,
            step: step,
            valueText: valueText,
            labelWidth: labelWidth,
            valueWidth: valueWidth,
            sliderWidth: sliderWidth,
            onEditingChanged: onEditingChanged
        )
    }

    public init(
        title: String,
        value: Binding<Double>,
        in range: ClosedRange<Double>,
        step: Double? = nil,
        labelWidth: CGFloat = 112,
        valueWidth: CGFloat = 58,
        sliderWidth: CGFloat? = nil,
        onEditingChanged: @escaping (Bool) -> Void = { _ in },
        format: (Double) -> String
    ) {
        self.init(
            title: title,
            value: value,
            in: range,
            step: step,
            valueText: format(value.wrappedValue),
            labelWidth: labelWidth,
            valueWidth: valueWidth,
            sliderWidth: sliderWidth,
            onEditingChanged: onEditingChanged
        )
    }

    public var body: some View {
        HStack(alignment: .center, spacing: LPTheme.Space.m) {
            Text(title)
                .font(LPTheme.Typography.callout)
                .foregroundStyle(.primary)
                .lineLimit(1)
                .frame(width: labelWidth, alignment: .leading)

            if let sliderWidth {
                Spacer(minLength: LPTheme.Space.s)
                LPSlider(value: $value, in: range, step: step, onEditingChanged: onEditingChanged)
                    .frame(width: sliderWidth)
                    .accessibilityLabel(title)
                    .accessibilityValue(valueText)
            } else {
                LPSlider(value: $value, in: range, step: step, onEditingChanged: onEditingChanged)
                    .frame(maxWidth: .infinity)
                    .accessibilityLabel(title)
                    .accessibilityValue(valueText)
            }

            Text(valueText)
                .font(LPTheme.Typography.numeric(12.5, weight: .medium))
                .foregroundStyle(.secondary)
                .lineLimit(1)
                .frame(width: valueWidth, alignment: .trailing)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}
