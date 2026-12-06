# LaPlace Design System 3.0

**LaPlace Design System 3.0（LDS 3.0）** 是 LaPlace 套件（`LaPlace-List`、`LaPlace-Reader` 及后续应用）共享的跨平台设计系统，统一提供设计 Token、原生 macOS SwiftUI 组件库与原生 Android Jetpack Compose 组件库。

## 目录结构

```text
LaPlace-DesignSystem/
├── SPEC.md                     # LDS 3.0 跨平台设计规范与组件契约
├── tokens/
│   └── laplace-tokens.json     # 跨平台单一事实源 Design Tokens（色板 / 圆角 / 间距 / 字阶 / 动效）
├── apple/                      # Swift Package: LaPlaceUI（macOS 26+ / Swift 6.2）
│   ├── Package.swift
│   └── Sources/LaPlaceUI/
└── android/
    └── laplace-ui/             # Gradle Android Library: :laplace-ui（Compose / Material 3）
```

## 与套件应用配合使用

将本仓库与 `LaPlace-List` / `LaPlace-Reader` 克隆到**同一父目录**下，各应用客户端即通过相对路径 `../../LaPlace-DesignSystem/...` 自动引用：

```bash
mkdir LaPlace && cd LaPlace
git clone https://github.com/LaPlaceMidori/LaPlace-DesignSystem.git
git clone https://github.com/LaPlaceMidori/LaPlace-List.git
git clone https://github.com/LaPlaceMidori/LaPlace-Reader.git
```

## 独立编译检查

```bash
# 校验 Apple Swift Package（零警告）
cd apple
swift build -Xswiftc -warnings-as-errors
```

Android 模块 `:laplace-ui` 由消费方应用（`LaPlace-List/android`、`LaPlace-Reader/android`）通过 `settings.gradle.kts` 直接编译引入。

## 设计核心

- **单一品牌色体系**：8 色统一预设强调色（`emerald` / `indigo` / `cobalt` / `amber` / `crimson` / `plum` / `teal` / `graphite`），完整支持浅色、深色、OLED 纯黑与墨水屏模式。
- **平台原生优先**：macOS 遵循 Apple HIG + Liquid Glass，Android 遵循 Material 3 + Pixel 分层导航；去说教、去装饰冗余，内容优先。
- 详细规范见 [SPEC.md](SPEC.md)。
