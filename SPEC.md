# LaPlace Design System 3.0 (LDS 3.0) Specification

Binding cross-suite design and API specification for all LaPlace applications (**LaPlace Reader**, **LaPlace List**, and future suite apps).

Single source of truth for token values: [`tokens/laplace-tokens.json`](tokens/laplace-tokens.json).

---

## 1. Core Principles

1. **90% Shared Skeleton + 10% Product Signature**: Every LaPlace app shares identical neutral surface ramps, spacing, radii, typography, motion, sidebar/toolbar/settings/AI/stats patterns, and keyboard shortcuts. Apps differentiate through their default signature accent, core domain canvas, and foreground icon glyph.
2. **Global Neutral Chrome**: UI shells (sidebars, toolbars, cards, settings, AI, stats) always use neutral Porcelain Light / Slate Dark / OLED Black / E-Ink Monochrome. Domain-specific backgrounds (e.g., Reader warm paper canvas `#F7F5F0`) are strictly scoped to the domain canvas.
3. **Liquid Glass Boundary (macOS 26)**: `.lpGlass*` is reserved exclusively for **floating chrome** (toasts, command palette, floating AI composer, reader floating overlays, hover tooltips). Never stack glass on glass; never wrap native `.toolbar` buttons in custom glass; primary content cards always use opaque layered surfaces (`LPSoftCard` / `.lpSurface`).
4. **Zero Heavy Borders**: Never draw `1pt` heavy gray card borders on macOS (use `0.5pt` `ambient.hairline` + two-layer soft shadow) or forced borders on Android tonal cards (except E-Ink mode, which automatically switches to crisp monochrome outlines and disables shadows & animations).
5. **Concise Copy Budget**: Minimum font size `11pt` / `11sp`. Buttons start with verbs (≤ 4 Chinese characters). Switch rows use clean labels without walls of explanatory text. Never leak engineering jargon (`Daemon`, `SQLite`, `WebSocket`, `FTS5`, `UNUserNotificationCenter`) outside Diagnostics/Advanced panes.

---

## 2. Canonical Tokens

### 2.1 Surfaces

| Token | Light (Porcelain) | Dark (Slate) | OLED True Black | E-Ink |
| :--- | :--- | :--- | :--- | :--- |
| `canvas` | `#F6F7F9` (macOS `.windowBackgroundColor`) | `#111318` (macOS `.windowBackgroundColor`) | `#000000` | `#FFFFFF` |
| `raised` / `card` | `#FFFFFF` (macOS `.controlBackgroundColor`) | `#181B22` | `#101216` | `#FFFFFF` (+ border) |
| `inset` | `#EEF0F4` (macOS `black @ 4.5%`) | `#21252F` (macOS `white @ 4.5%`) | `#181B22` | `#F5F5F5` |
| `elevated` | `#E5E8EF` (Android) / `#FFFFFF` + shadow | `#252A36` | `#1D212B` | `#FFFFFF` |
| `hairline` | `#DCE0E8` / `rgba(15,23,42,0.075)` | `#2B303C` / `rgba(255,255,255,0.10)` | `#252934` / `rgba(255,255,255,0.14)` | `#111111` |
| `textPrimary` | `#14171F` | `#EEF0F6` | `#F5F6FA` | `#111111` |
| `textSecondary` | `#5B6270` | `#9CA3B2` | `#9CA3B2` | `#333333` |
| `textTertiary` | `#8E95A4` | `#697080` | `#697080` | `#555555` |

### 2.2 Shared 8-Color Accent Palette (`LaPlacePalette`)

| Key | Name | Hex | Default Product Signature |
| :--- | :--- | :--- | :--- |
| `indigo` | 墨韵靛 | `#5B5BD6` | **LaPlace Reader** |
| `emerald` | 翡翠绿 | `#2E9E83` | **LaPlace List** |
| `blue` | 海蓝色 | `#2563EB` | Future Drive / Mail |
| `amber` | 琥珀金 | `#D97706` | Future Notes |
| `violet` | 曜石紫 | `#8B5CF6` | Future AI Studio |
| `crimson` | 绯红色 | `#E5484D` | Optional Accent |
| `teal` | 青碧色 | `#0D9488` | Optional Accent |
| `graphite` | 石墨灰 | `#475569` | Optional Monochrome Accent |

Key & Hex Resolution Rules (`LaPlacePalette.resolveHex(_:defaultHex:)`):
- Maps keys `"indigo"`, `"emerald"`, `"blue"`, `"amber"`, `"violet"`, `"crimson"`, `"teal"`, `"graphite"` (case-insensitive) to their canonical 6-char hex.
- Accepts `#RRGGBB`, `RRGGBB`, `0xRRGGBB`.
- Maps legacy `"007AFF"`, empty string, or `nil` to `defaultHex` (`"5B5BD6"` for Reader, `"2E9E83"` for List).

### 2.3 Semantic, Highlight, Chart & Heatmap Colors

- **Semantic (adaptive)**:
  - `success`: Light `#257952` / Dark `#4CD090`
  - `warning`: Light `#D97706` / Dark `#F5B841`
  - `danger`: Light `#E5484D` / Dark `#F26D72`
  - `info`: Light `#2563EB` / Dark `#6CA8FF`
- **Highlights (5)**: Yellow `#F5D547`, Green `#6FCF97`, Blue `#6AA9F5`, Pink `#F28DB2`, Purple `#B794F4`
- **Chart Palette (6)**: `#5B5BD6`, `#2E9E83`, `#2563EB`, `#D97706`, `#E5484D`, `#8B5CF6`
- **Heatmap 5-Level Opacity Ramp**: `[0.055, 0.28, 0.52, 0.76, 1.0]`

### 2.4 Spacing, Radii, Widths & Typography (Apple / macOS)

- **Space** (`LPTheme.Space`): `xxs: 2`, `xs: 4`, `s: 8`, `m: 12`, `l: 16`, `xl: 24`, `xxl: 32`, `huge: 48`
- **Radius** (`LPTheme.Radius`, always `.continuous`): `xs: 6`, `cover: 7`, `chip: 8`, `control: 12`, `card: 16`, `hero: 24`, `sheet: 24` (Android: `cover: 8`, `hero: 20`, `sheet: 28`)
- **Width** (`LPTheme.Width`): `form: 720`, `chat: 760`, `reader: 720`
- **Typography** (`LPTheme.Typography`):
  - `largeTitle` 32 Bold (`tracking -0.6`) · `title` 22 Bold (`-0.3`) · `title2` 18 Semibold (`-0.2`)
  - `headline` 15 Semibold · `body` 13.5 Regular · `callout` 13 Regular · `calloutEmphasis` 13 Semibold
  - `caption` 12 Regular · `captionEmphasis` 12 Medium · `micro` 11 Medium
  - `serif(_:weight:)` (New York, quotes/reading only) · `numeric(_:weight:)` (SF Rounded + `.monospacedDigit()`) · `rounded(_:weight:)`

---

## 3. Unified Shortcuts & Suite Shell Contract (macOS)

- **Window Shell**: Native `NavigationSplitView` + `.windowToolbarStyle(.unified(showsTitle: false))` + optional native `.inspector(isPresented:)` (320–360pt). Never use `.hiddenTitleBar` with manual traffic-light spacing.
- **Settings Entry**: Single inline Master-Detail settings surface (`LPSettingsShell`, `188pt` rail + `maxWidth: 720pt` detail) triggered by both `⌘,` and sidebar footer `设置`. Do not create a duplicate `Settings { }` Scene.
- **Standard Shortcuts**:
  - `⌘K`: Global Command/Search Palette (`LPCommandPaletteOverlay`)
  - `⌘,`: Settings
  - `⌘R`: Sync Now / Refresh (unified across Reader and List; reserves `⌘S` for Save)
  - `⌘N`: New Primary Entity (`⌘O` for Import Document in Reader)
  - `⌘⇧N`: New Collection (List / Bookshelf Group)
  - `⌘1`–`⌘6`: Primary Sidebar Destinations
  - `⌘\` / `⌘⌃S`: Toggle Sidebar · `⌘⌥I`: Toggle Inspector
- **Suite URL Schemes**: `laplace-reader://` (Reader), `laplace-list://` (List). Exposed via `LPAppSwitcherMenu`.

---

## 4. Apple Swift Package (`LaPlaceUI`) Public API Map

Package location: `apple/Package.swift` (`swift-tools-version: 6.2`, `.macOS(.v26)`, zero third-party dependencies).

### Core (`Core/`)
- **`LPTheme`**: `Space`, `Radius`, `Width`, `Highlight`, `Surface`, `Typography`, `ShadowSpec`, `Shadow`, `Motion`, `brand`, `brandHex`, `readerDefaultHex`, `listDefaultHex`, `inkIndigo`, `inkViolet`, `inkDeep`, `inkGradient`, `inkWash`, `accentPair(for:isDark:)`, `accentGradient(for:isDark:)`, `accentHorizontalGradient(for:isDark:)`, `accentWash(for:isDark:)`, `resolvedAccentHex(_:defaultHex:)`, `resolvedAccent(hex:defaultHex:eInk:)`, `success`, `warning`, `danger`, `info`, `chartPalette`.
- **`LPAccentPreset`** & **`LaPlacePalette`**: `accentPresets`, `keyToHex`, `resolveHex(_:defaultHex:)`, `resolveColor(_:defaultHex:eInk:)`, `presetName(for:defaultHex:)`, `tagRGBPresets`, `highlightHexPresets`, `chartPalette`.
- **`Color` extensions**: `init(laPlaceHex:fallback:)`, `init(laPlaceRGB:opacity:)`, `laPlaceHexString`, `laPlaceRGBInt`, `static func dynamic(light:dark:)`.
- **`View` typography modifiers**: `.lpLargeTitle()`, `.lpTitle()`, `.lpTitle2()`, `.lpHeadline()`, `.lpBody()`, `.lpCallout()`, `.lpCaption()`, `.lpSerif(_:weight:)`, `.lpNumeric(_:weight:)`, `.lpOverline()`.
- **`LPAppearance`**, **`LPSurfaceLevel`**, **`LPAmbientValues`**, **`@LPAmbient`**: Apply `.lpAppearance(eInk:oled:accent:)` ONCE at each window root. Modifiers: `.lpSurface(...)`, `.lpShadow(...)`, `.lpAnimation(...)`, `.lpCanvasBackground()`, `.lpEInkAware(enabled:)`.

### Chrome (`Chrome/`)
- **`LPGlass.swift`**: `.lpGlass(in:tint:interactive:)`, `.lpGlassCapsule(tint:interactive:)`, `.lpGlassRounded(radius:tint:interactive:)`, `LPGlassCapsule`, `LPGlassPanel`.
- **`LPToast.swift`**: `LPToastKind`, `LPToastMessage`, `LPToastManager`, `LPToastCapsule`, `LPToastOverlay`.
- **`LPSidebar.swift`**: `LPSidebarLayout`, `LPNavIcon`, `LPSidebarRow`, `LPSidebarGroupHeader`, `LPSidebarEmptyActionRow`, `LPSidebarSyncCapsule`, `LPSidebarFooterButton`, `LPSidebarFooter`.
- **`LPCommandPalette.swift`**: `LPCommandPaletteOverlay`.
- **`LPAppSwitcher.swift`**: `LaPlaceSuiteApp`, `LaPlaceEmblemMark`, `LaPlaceEmblemView`, `LPAppSwitcherMenu`.

### Controls (`Controls/`)
- **`LPButtons.swift`**: `LPPrimaryButtonStyle` (`.lpPrimary`), `LPSecondaryButtonStyle` (`.lpSecondary`), `LPQuietIconButtonStyle` (`.lpQuietIcon`), `LPActionButton`, `LPIconButton`.
- **`LPInputs.swift`**: `LPTextField`, `LPSearchField`, `LPMenuPicker`, `LPSegmentedOption`, `LPSegmented`, `LPStepper`, `LPTimePicker`, `LPSlider`, `LPSliderRow`.
- **`LPChips.swift`**: `LPTintedChip`, `LPStatusKind`, `LPStatusBadge`, `LPKeyCap`, `LPFlowLayout`.
- **`LPProgress.swift`**: `LPProgressRing`, `LPProgressCapsule`, `LPMotion`, `.lpHoverLift(scale:shadow:)`, `.lpShimmer(active:)`, `LPSkeletonBlock`.

### Patterns (`Patterns/`)
- **`LPCards.swift`**: `LPSoftCard`, `LPSectionHeader`, `LPIconTile`, `LPMetricCard`, `LPEmptyState`.
- **`LPSettingsKit.swift`**: `LPSettingsPaneDescriptor`, `LPSettingsShell`, `LPSettingsCard`, `LPSettingsRow`, `LPSettingsForm`, `LPSettingsChoiceCard`, `LPSettingsMiniWindowPreview`, `LPSettingsAccentPicker`, `LPSettingsStatusPill`, `LPSettingsResultState`, `LPSettingsResultCard`, `LPSettingsMonogramAvatar`, `LPSettingsChip`, `LPSettingsSectionFooter`.
- **`LPAIChatKit.swift`**: `LPAISuggestionItem`, `LPAIEmptyGreeting`, `LPAIUserBubble`, `LPAIComposerContainer`, `LPAIReasoningDisclosure`, `LPAIToolStepStatus`, `LPAIToolStepRow`.
- **`LPStatsKit.swift`**: `LPHeatmapScale`, `LPHeatmapLegend`.

---

## 5. Brand Assets & Icon Pipeline (`icons/`)

- **`icons/laplace-emblem.svg`**: Master 6-petal LaPlace brand rosette (vector source for About dialogs, App Switcher, splash screens).
- **`icons/generate_suite_icons.swift`**: CoreGraphics macOS 26 squircle (`n=5`) icon generator outputting `.appiconset` PNGs (`16`–`1024`), `.icns` via `iconutil`, and `1024px` preview PNGs into `icons/out/` for both `reader` and `list`.
  - Run: `swift icons/generate_suite_icons.swift` (or pass `--app reader|list|all --out <dir>`).
