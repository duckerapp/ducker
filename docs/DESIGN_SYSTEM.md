# Ducker UI redesign v2

Kotlin and Jetpack Compose design specification for Android phones and Android TV. Ducker research baseline `f4e0975ea2c350185965a15e775c241c988615e1`, branch `feat/ui-redesign-v2`. The handset pilot uses Neutral Gray Air and deferred the decision on migrating the existing Ducker Glass appearance until after phone review.

## Reference study and Ducker baseline

Reviewed eight supplied Ducker handset images and five FlClash handset images at 1080 × 2376, plus both upstream preview graphics. Ducker covers Home, Proxies and Subscriptions in both themes, the light node picker and the dark add-subscription sheet. FlClash covers Dashboard and Proxies in both themes and light Profiles. Ducker Settings and both TV implementations were reviewed in source. Screenshot build revisions are unknown. JPEG color samples below are observations, and the source links refer to the checked-out revisions.

FlClash source is pinned to `deba70d80d2af509171f9c6465de9d14719f0399` and its UI plugin `prism_ui` to `cae9a43572bddb9b20b9350ef7fde3f434a758c7`. `AGENTS.md`, `.agents/`, `pubspec.yaml` and the two analyzer configs map the design rules and the UI plugin boundary. `lib/` holds app screens and their visual roles. `plugins/prism_ui` holds the theme, shapes, interactions and focus. `plugins/dynamic_color` feeds system color into the theme. `assets/fonts` contains JetBrains Mono and Twemoji, while `snapshots/` shows desktop and phone layouts. [FlClash UI map](https://github.com/chen08209/FlClash/blob/deba70d80d2af509171f9c6465de9d14719f0399/.agents/architecture.md#ui-layer) · [Package and assets](https://github.com/chen08209/FlClash/blob/deba70d80d2af509171f9c6465de9d14719f0399/pubspec.yaml#L49-L97)

| Topic | Observed in FlClash | Observed in Ducker and proposed change |
| --- | --- | --- |
| Tone and selection | Light Proxies and Profiles show warm-gray `#F1EDEC` behind near-white `#FCF8F7`. Dark Proxies shows `#131313`, `#262626` and `#323232` at successive depths. FlClash uses check marks for selected nodes and profiles and reserves strong status color for small areas. | Connected Home, the selected node and the active subscription use `primaryContainer`. Its `#101010` light and `#FFFFFF` dark fills are also visible in the captures. Retone the entire family of selected states and keep the status text readable within the surface. |
| Depth | The proxy grid uses nested fill levels and very little edge decoration. FlClash uses shadows on floating layers and Dashboard cards. | Light Proxies, Subscriptions and the node picker show gray halos where several card shadows stack. `DuckerCard` and `airShadow` are shared paths. Give content depth with fills and a hairline where an edge needs definition. |
| Type | Prism has a named scale, including page title 24/30 at 600, headline 17/22 at 600 and body 17/22 at 400. Style definitions set tracking to zero. Dashboard uptime explicitly enables tabular figures. The proxy delay uses an emphasized caption and semantic color. | Onest inherits most Material defaults. Proxy names are 400/500 and inactive subscription names are 450. Weight 600 identifies group and card titles, 500 identifies compact row titles. Home's uptime already sets `tnum`. Apply the shared metric style to its timer and the proxy delay readouts. |
| Geometry and motion | Prism enforces superellipse corners. In Proxies the header and its visible grid read as one group. A single interruptible spring drives the reveal, and the dock springs to the next slot with selection haptics. Snap sheets support intermediate and tall detents. | The rounded group header and disconnected node tiles in Proxies read as different components. Nodes already reserve two title lines for equal heights. Keep the lazy rows and coordinated scroll, restyle them as an inset grid, and reserve one title line. Phone sheets already coordinate drag, nested scroll, keyboard and Back. |
| Icon weight and dock | The reference uses a shared glyph engine. Its phone dock shows four labeled destinations and uses 10-point labels, 28-point icon boxes and a sliding lens in current source. | Ducker already generates most UI symbols from one Rounded weight. The handset dock uses 23.dp icons, Settings uses 20.dp on compact rows and the connection power icon has its own treatment. The combination of size, tint and fill makes weight look uneven. The control at the bottom of the handset is prominent in both themes. Keep Ducker's three destinations and tune a smaller, quieter dock. |
| TV | Android television detection enables Prism's remote focus adapter with directional traversal and keyboard handling. The Home shell adapts navigation to its layout, and TV Back from a root tab returns to Dashboard. | Ducker has its own side dock, focus outline, page boundary and return contracts. Use those as the starting point for TV. |

FlClash sources for the comparison. [Levels and selection](https://github.com/chen08209/FlClash/blob/deba70d80d2af509171f9c6465de9d14719f0399/.agents/surfaces.md) · [Type scale](https://github.com/chen08209/prism_ui/blob/cae9a43572bddb9b20b9350ef7fde3f434a758c7/lib/typography.dart#L4-L69) · [Uptime](https://github.com/chen08209/FlClash/blob/deba70d80d2af509171f9c6465de9d14719f0399/lib/views/dashboard/widgets/live_status.dart#L270-L297) · [Proxy disclosure and lazy rows](https://github.com/chen08209/FlClash/blob/deba70d80d2af509171f9c6465de9d14719f0399/lib/views/proxies/list.dart#L315-L472) · [Shape tokens](https://github.com/chen08209/prism_ui/blob/cae9a43572bddb9b20b9350ef7fde3f434a758c7/lib/shape.dart#L4-L109) · [Disclosure spring](https://github.com/chen08209/prism_ui/blob/cae9a43572bddb9b20b9350ef7fde3f434a758c7/lib/collapsible_section.dart#L486-L520) · [Dock tokens and spring](https://github.com/chen08209/prism_ui/blob/cae9a43572bddb9b20b9350ef7fde3f434a758c7/lib/navigation_dock.dart#L40-L100) · [Dock haptics](https://github.com/chen08209/prism_ui/blob/cae9a43572bddb9b20b9350ef7fde3f434a758c7/lib/navigation_dock.dart#L1436-L1502) · [Sheet detents](https://github.com/chen08209/prism_ui/blob/cae9a43572bddb9b20b9350ef7fde3f434a758c7/lib/snap_sheet.dart#L25-L43) · [TV integration](https://github.com/chen08209/FlClash/blob/deba70d80d2af509171f9c6465de9d14719f0399/lib/application.dart#L181-L195) · [Remote focus](https://github.com/chen08209/prism_ui/blob/cae9a43572bddb9b20b9350ef7fde3f434a758c7/lib/focus.dart#L53-L105) · [TV Back](https://github.com/chen08209/FlClash/blob/deba70d80d2af509171f9c6465de9d14719f0399/lib/pages/home.dart#L472-L495)

Ducker source locations for the comparison.

| Source | Baseline lines |
| --- | --- |
| [Theme.kt](../app/src/main/java/com/github/kr328/clash/ui/theme/Theme.kt) and [Type.kt](../app/src/main/java/com/github/kr328/clash/ui/theme/Type.kt) | Theme 54–129, 140–188 and 253–295. The original `Typography.kt` 13–43 is now in `Type.kt`. |
| [DuckerComponents.kt](../app/src/main/java/com/github/kr328/clash/ui/components/DuckerComponents.kt), [DuckerScaffold.kt](../app/src/main/java/com/github/kr328/clash/ui/components/DuckerScaffold.kt) and [GlassDock.kt](../app/src/main/java/com/github/kr328/clash/ui/components/GlassDock.kt) | Components 189–204 and 283–337. Scaffold 356–369, 790 and 810–912. Dock 90–97 and 170–176. |
| [HomeScreen.kt](../app/src/main/java/com/github/kr328/clash/ui/home/HomeScreen.kt) and [NodePickerSheet.kt](../app/src/main/java/com/github/kr328/clash/ui/home/NodePickerSheet.kt) | Home 1037–1113, 1524–1546 and 1703. Picker 103–135 and 313–354. |
| [ProxyScreen.kt](../app/src/main/java/com/github/kr328/clash/ui/proxy/ProxyScreen.kt) and [DelayStore.kt](../app/src/main/java/com/github/kr328/clash/store/DelayStore.kt) | Proxies 250–351, 522–539, 843–925 and 990–1086. Delay states 120–126 and 205–216. |
| [SubscriptionsScreen.kt](../app/src/main/java/com/github/kr328/clash/ui/subscriptions/SubscriptionsScreen.kt), [AddSubscriptionDialog.kt](../app/src/main/java/com/github/kr328/clash/ui/subscriptions/AddSubscriptionDialog.kt) and [DuckerSheet.kt](../app/src/main/java/com/github/kr328/clash/ui/components/DuckerSheet.kt) | Subscriptions 531–549 and 728–778. Add form 71–201. Sheet 275–439 and 489–556. |
| [SettingsScreen.kt](../app/src/main/java/com/github/kr328/clash/ui/settings/SettingsScreen.kt), [Symbols.kt](../app/src/main/java/com/github/kr328/clash/ui/components/Symbols.kt) and [Tv.kt](../app/src/main/java/com/github/kr328/clash/ui/components/Tv.kt) | Settings 1549–1568 and 1611–1673. Symbols 11–15. TV 446–469, 510–522, 806 and 1633–1690. |

FlClash's plain press surfaces use ink or tint with cancel/release handling. The dock uses a separate elastic press and a spring for tab travel. Its Proxy disclosure uses one critically damped spring, and its snap sheet starts with `9/16` and `0.90` detents. These are reference values. Ducker's target uses `0.97f` press scale and preserves the Ducker picker opening height and scroll behavior. The captured Ducker dock is visually heavy, and the phone Air layout's nominal size sums to about `64.dp` at default text scale. [FlClash press surface](https://github.com/chen08209/prism_ui/blob/cae9a43572bddb9b20b9350ef7fde3f434a758c7/lib/press_surface.dart#L222-L323)

## 1. Palette and surfaces (`Color.kt`)

Keep `DuckerTheme` as the entry point and use Compose `lightColorScheme` and
`darkColorScheme`. Neutral Gray Air uses the following fixed roles at default
settings. OLED inherits the Dark foreground and power roles. Provider
artwork and status colors keep their semantic roles.

| Material or Ducker role | Light | Dark | OLED |
| --- | --- | --- | --- |
| `background` / `surface` · page | `#F2F2F2` | `#111111` | `#000000` |
| `surfaceContainer` / `dockSurface` · cards, Features and dock | `#FFFFFF` | `#1B1B1B` | `#161616` |
| `surfaceContainerHigh` · nested buttons, timer and unselected proxy tiles | `#ECECEC` | `#262626` | `#222222` |
| `selectedSurface` / `primaryContainer` · shared selection | `#E2E2E2` | `#323232` | `#2E2E2E` |
| `proxySelectedSurface` · selected tile in Proxies | `#DCDCDC` | `#383838` | `#343434` |
| `proxySelectionBadge` / `onProxySelectionBadge` · 20 dp selection check | `#2C2C2C` / `#FFFFFF` | `#E6E6E6` / `#171717` | Dark |
| `onSurface` / `onPrimaryContainer` · main and selected ink | `#1A1A1A` | `#F2F2F2` | Dark |
| `onSurfaceVariant` · secondary ink and latency | `#6B6B6B` | `#9B9B9B` | Dark |
| `outline` · muted ink | `#969696` | `#6E6E6E` | Dark |
| `dockActiveSurface` · active dock pill | `#EFEFEF` | `#282828` | `#242424` |
| `dockActiveInk` · active dock label and icon | `#464646` | `#C6C6C6` | Dark |
| `dockInactive` · inactive dock label and icon | `#5E5E5E` | `#A3A3A3` | `#9E9E9E` |
| `powerIdle` / `onPowerIdle` | `#EAEAEA` / `#1F1F1F` | `#282828` / `#EBEBEB` | Dark |
| `powerOn` / `onPowerOn` · vertical satin disc | `#3F3F3F → #2C2C2C` / `#FFFFFF` | `#E6E6E6 → #D2D2D2` / `#171717` | Dark |
| Traffic bar track / fill | `#E5E5E5` / `#222222` | `#323232` / `#EBEBEB` | `#2E2E2E` / `#EBEBEB` |

Home keeps the same card and nested fills during the connection wave. The
96 dp power disc changes to the satin fill on connection. The gradient is
clipped to the disc. The status title and timer still transition with the
wave. A transient neutral wave front keeps the circular feedback visible
over the steady card tone. Keep the status title and timer in one row, with
the title taking the room left by the timer. The power control shows busy
feedback. Use a `14.dp` visible side and bottom inset for the Home node and
subscription controls. The subscription actions use a `40.dp` visual minimum
centered within a `48.dp` touch target. The node capsule uses Medium weight for the name, tabular digits and a muted chevron.
It opens the same picker in both power states. The subscription date uses
Normal weight and Features uses `13.5.sp` Medium. Home uses the scaffold's
single `WindowInsets.safeDrawing` top inset.

- **OLED.** Use a `1.dp` `#FFFFFF` edge at `0.08f` alpha where a card
  meets the black page. Draw one edge around a proxy group's full panel.
- **System colors.** Air uses HCT tone with zero chroma. Fall back to the
  fixed role if conversion produces unequal sRGB channels. The power,
  progress and OLED surface roles use fixed values.

### Status and latency

| Semantic role | Light ink | Dark and OLED ink | Display mapping |
| --- | --- | --- | --- |
| Positive | `#216245` | `#9BDBB3` | Connected uptime dot |
| Neutral | `onSurfaceVariant` | `onSurfaceVariant` | Every measured ping, unknown ping and idle timer. Show the existing localized units, limit and unknown glyph. |
| Failure | `#9B3934` | `#FFB8B0` | Connection error and `DelayStore.NO_ANSWER`. Preserve the localized failure text. |

Retain the existing raw values, unknown and timeout states, presentation limit,
sorting and tests of the connection path. Keep the Android-selected and
focused semantics on proxy tiles. The check glyph supplements the tonal fill.

## 2. Layers and contrast

Apple's current HIG describes a functional control layer over content and a scroll-edge treatment where the two overlap. The iOS 27 design kit continues the same material language. Ducker uses that hierarchy through Compose fills and small separations. [Apple HIG Materials](https://developer.apple.com/design/human-interface-guidelines/materials) · [Apple HIG Scroll views](https://developer.apple.com/design/human-interface-guidelines/scroll-views) · [Apple iOS 27 design kits](https://developer.apple.com/news/?id=e2lxw9l1)

- **Content.** On the three main Air tabs, use opaque card fills with `10.dp` blur, `2.dp` downward offset and 3% black shadow in Light. Dark and OLED use the same opaque surfaces without card strokes. Node tiles sit flat inside their proxy group.
- **Controls over content.** The opaque Air dock and proxy search use `14.dp` blur, `3.dp` downward offset and 5% black shadow in Light. Use `#464646` in Light and `#C6C6C6` in Dark and OLED for quiet graphite accents. Headlines keep the on-surface ink.
- **Scroll edge.** The three main Air tabs draw a background-colored status-bar veil from 72% to transparent through the status-bar inset plus `54.dp`. The layer only draws. Keep the existing bottom fade and the shared header and list geometry.
- **Contrast.** Target `4.5:1` for ordinary text and `3:1` for meaningful glyphs, control edges and focus. For a translucent overlay, check composited colors over both brightest and darkest underlying content as well as real scroll captures. Decorative hairlines can be quieter if the fill, label or glyph already conveys the boundary. Use explicit ink tokens for readable secondary text. [W3C text contrast](https://www.w3.org/WAI/WCAG21/Techniques/general/G18) · [W3C non-text contrast](https://www.w3.org/WAI/WCAG22/Understanding/non-text-contrast.html)
- Implement with `Surface`, `BorderStroke`, simple drawing and a single `Brush.verticalGradient` per required edge. V2 uses zero blur in content and zero refraction, AGSL, backdrop capture or per-row optical effects. The existing user-selectable Ducker Glass appearance is a separate owner decision before any migration. Apply the no-shader recipe to all v2 surfaces.

## 3. Typography (`Type.kt`)

Keep the bundled **Onest** family for UI. It covers Latin and Cyrillic and its font file supplies OpenType `tnum`. Use the Android system fallback where a script is absent, including Persian and Chinese text. Choose **JetBrains Mono Regular** for log/config code in the later rollout, bundled from its upstream project with the license. Use the existing Android monospace fallback and the editor's font-size setting. Keep prose, settings labels and general readouts in Onest. [Compose font resources](https://developer.android.com/develop/ui/compose/text/fonts)

| Compose role | Size / line height | Weight | `letterSpacing` | Typical use |
| --- | --- | --- | --- | --- |
| `displaySmall` | `32.sp` / `38.sp` | Bold 700 | `-0.5.sp` | Large value or display heading |
| `headlineSmall` | `24.sp` / `30.sp` | Bold 700 | `-0.35.sp` | Page title |
| `titleLarge` | `20.sp` / `26.sp` | SemiBold 600 | `-0.2.sp` | Connected hero title and sheet title |
| `titleMedium` | `16.sp` / `22.sp` | SemiBold 600 | `0.sp` | Card, proxy group, active subscription |
| `titleSmall` | `15.sp` / `20.sp` | Medium 500 | `0.sp` | Node, inactive subscription and settings row titles |
| `bodyLarge` | `16.sp` / `22.sp` | Normal 400 | `0.sp` | Form input and main descriptions |
| `bodyMedium` | `14.sp` / `20.sp` | Normal 400 | `0.sp` | Descriptions and settings explanations |
| `bodySmall` | `13.sp` / `18.sp` | Normal 400 | `0.sp` | Supporting text and metadata |
| `labelLarge` | `14.sp` / `18.sp` | SemiBold 600 | `0.sp` | Button labels and interactive labels |
| `labelMedium` | `12.sp` / `16.sp` | Medium 500 | `0.sp` | Compact metadata |
| `labelSmall` | `11.sp` / `14.sp` | Medium 500 | `0.sp` | Small status text |
| Compact Air dock override | `10.sp` / `13.sp` | Medium 500, selected 600 | `0.sp` | Single-line dock labels |
| `Metric` (`TextStyle`) | `13.sp` / `18.sp` | Medium 500 | `0.sp` | Ping, VPN uptime, aligned numeric counters |
| `Code` (`TextStyle`) | `13.sp` / `19.sp` | Normal 400 | `0.sp` | Logs and config at default editor scale |

Make `Metric` a shared `TextStyle` with `fontFeatureSettings = "tnum"`. Check that digit advances stay even in the actual Android renderer and in fallback fonts for localized numerals. Give the metric a stable width for its longest expected value, keep the unit with its number, and retain `machine()`, `named()` and `asName()` for direction and truncation. Reserve one title line for each proxy tile and allow the container to grow with the scaled line height. Allow wrapping or height growth on settings rows and sheet forms. Test large text, RU/EN, RTL, fallback glyphs and TalkBack before accepting the migration.

## 4. Shapes, spacing and icons (`Shape.kt`)

Use Compose `RoundedCornerShape(28.dp)` for outer Air cards. Home uses the same shape for the wave clip, inset by `1.dp` in OLED where the clip sits inside the edge. Use `CircleShape` for Features, Update, Support, UptimePill, the Home node row and the dock.

| Token | Size | Use |
| --- | --- | --- |
| Base spacing | `4.dp` | Icon/text separation and small gaps |
| Standard spacing | `8.dp` | Group inset, grid gap and dock clearance |
| Card/row spacing | `12.dp` / `16.dp` | Card padding, handset margins and grouped rows |
| Section spacing | `24.dp` | Grouped sections and sheet rhythm |
| Small corner | `12.dp` | Compact controls and small nested tiles |
| Nested corner | `20.dp` | Default nested containers |
| Outer card corner | `28.dp` | Home and default Air cards |
| Proxy group and other subscription card corners | `28.dp` | Card outline and shadow |
| Proxy tile corner | `18.dp` | Node tiles inside a group |
| Sheet corner | `28.dp` | All four floating sheet corners and the top corners of attached phone sheets |

Use `innerRadius = max(0.dp, outerRadius - padding)` for each concentric inset. A proxy group at `28.dp` and a `10.dp` inset gives `18.dp` tiles. A sheet at `28.dp` with a `12.dp` inset gives `16.dp` inner blocks, and a block with `4.dp` nested padding gives a `12.dp` control. Use the same corner curve and the same inset on both axes at the shared corner. Use circles for icon buttons and a capsule silhouette for navigation. Leave room for a stable selection glyph and the favorite action within each tile.

Keep the generated **Material Symbols Rounded** `ImageVector` set at weight **500**, grade 0, optical size 24. Use `20.dp` for toolbars and row actions, `24.dp` for prominent actions and TV, and `16.dp` for small supporting glyphs. Calibrate optical alignment in the dock, power control and Settings. Use filled variants for state marks. Provider logos and the Ducker brand mark are artwork. Keep semantic names and RTL mirroring through the existing vector set. Maintain at least `48.dp × 48.dp` interactive targets regardless of visible glyph size. [Ducker icon generator](../scripts/material-symbols.py)

## 5. Compact floating dock

- Center the Air phone capsule at `63%` width with a `236.dp` minimum, `60.dp` height and `4.dp` above the navigation-bar inset. Use `CircleShape` and `duckerSoftShadow`.
- Give the three equal slots a `4.dp` inset. Center the custom `24.dp` Home, globe and document glyphs with their single-line `10.sp` labels and `2.dp` gap. Use even-odd fills for the globe and document cutouts. Disable additional font padding. Use a `2.6.dp` round-ended stroke for Add. Keep full accessibility names and the list's reserved dock clearance.
- Draw one `dockActiveSurface` indicator beneath the tabs, `52.dp` tall at rest. Use `dockActiveInk` and SemiBold for the active slot, and `dockInactive` and Medium for the others. Move the indicator with the pager and apply damping `0.80f` to tap-driven travel and ink transitions. Follow drag position during a swipe. Sample pager velocity while scrolling and draw the elastic stretch within the inset using RTL-aware coordinates. At full stretch the pill is 10% wider and 6% shorter. Keep one accessibility item per tab and preserve the Profiles tab's Add action and click label.
- When the selected tab changes, scale its icon to `1.12f` over 80 ms and return it to `1f` with damping `0.58f` and stiffness `420f`. Limit the visible return to `1f` or larger. Keep the labels at their normal scale and give tab presses no additional indication. Skip the icon pulse when system animation is off.
- Emit `LocalHapticFeedback.current.performHapticFeedback(HapticFeedbackType.SegmentTick)` once on a successful direct touch tab change where the platform supports it. A tap on the already selected destination, state restoration, and repeated D-pad input produce no added vibration. [Compose haptic feedback](https://developer.android.com/reference/kotlin/androidx/compose/ui/hapticfeedback/HapticFeedbackType#SegmentTick())
- TV uses the existing side dock layout and traversal. Apply v2 colors and a clearly visible focus outline after the handset pilot. Focus and selected tab are distinct states. Focus has a `2.dp` outline that follows the resting item geometry and stays legible over the selected fill.

## 6. Motion and 120 Hz performance (`Motion.kt`)

Use central Compose spring presets for new tactile or spatial transitions. `StiffnessMediumLow` is 400 and is the initial travel and layout stiffness. Use velocity-preserving retargeting when a user interrupts a gesture. [Compose spring constants](https://developer.android.com/reference/kotlin/androidx/compose/animation/core/Spring) · [Compose animation guidance](https://developer.android.com/develop/ui/compose/animation/quick-guide)

| Preset | Initial spec | Use |
| --- | --- | --- |
| Press | `spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium, visibilityThreshold = 0.001f)` | Animate visual scale `1f ↔ 0.97f`. Drive only the visual child with lambda `Modifier.graphicsLayer`, keeping the interaction, hit target and focus outline on the unscaled parent. Use the existing interaction source. Cancel on drag or release. |
| Travel | `spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)` | General travel and stretch settling. |
| Compact Air dock travel | `spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)` | Tab tap travel and ink. Drag follows the input directly. |
| Disclosure | `spring<IntSize>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntSize(1, 1))` | Bounded content resize and the initial spring target for coordinated group motion. |
| Sheet settle | `spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow, visibilityThreshold = 0.5f)` | Settle from current offset and release velocity, in pixels. |

Honor system animator duration scale, including app-owned motion loops through the existing `MotionTime` helper. At scale zero, snap to final visuals and allow non-drag actions to reach the same destinations. Keep the existing predictive Back contracts, including cancellation and focus restoration.

### Proxies disclosure and stable grid

1. Keep one lazy list and its stable group and row keys. A shared
   `RoundedCornerShape(28.dp)` outline clips the full group, including the
   header and the visible grid. The list measures the group height with the
   existing single fold value and scroll coordination. The clip and shadow
   follow the revealed height through the transition.
2. Use two columns at ordinary handset sizes and the existing one-column
   fallback for larger text. Use a `10.dp` inset around `18.dp` tiles, a
   `100.dp` minimum tile height and two reserved name lines with ellipsis.
   Use SemiBold for selected names and Medium for the remaining names.
   Keep separate protocol and metric lines, a 20 dp selection badge and an
   independent favorite target whose icon updates without a ripple.
3. Place the delay-sort toggle at the trailing end of the header, aligned
   with the Subscriptions bell. Use a full-width capsule for the returning
   search below the header. Keep the provider-gated Rules/Global control in
   the header. Keep checks on each group and use an inset capsule for
   the group header's pressed state.

### Bottom sheets

Adapt `DuckerSheet` and its existing gesture/nested-scroll connection for phone detents. The node picker starts at `0.80f` of available height, its current normal opening size, and can expand to `0.92f`. The add-subscription form starts at its measured content height, capped at `0.80f`, with an expanded `0.92f` stop if the content needs it. Remove duplicate or unreachable anchors after measuring the safe viewport. For a short window, enlarged fonts or when the IME constrains the form, use a single usable open stop up to the available viewport and keep the focused field and submit action reachable. Factor the system insets once. Offer an accessible expand/collapse action when two stops exist. Drag follows the finger, release selects the next stop by direction and velocity or the nearest stop on slow release. From the lowest stop, dismiss according to the existing dismiss threshold and form rules. Keep current nested-sheet, Back, focus return and TV keyboard behavior. Evaluate `AnchoredDraggableState` only if the current drag owner cannot represent the new anchors while preserving those contracts. [Compose anchored drag state](https://developer.android.com/reference/kotlin/androidx/compose/foundation/gestures/AnchoredDraggableState)

### Frame budget and acceptance

- A 120 Hz display gives about **8.33 ms per frame** and 60 Hz about **16.67 ms**. Measure the actual refresh interval. Read visual animation state in draw or layer blocks and placement state in layout. Scope timer updates to the numeric label, ping updates to affected rows, and theme/list data to stable state and stable item keys. Precompute or cache geometry that is reused. In a `LazyColumn`, keep content free of blur and backdrop capture. Stretch the straight edges of cached Air shadow masks when a panel changes size. A changing height intentionally uses layout. A press scale or dock translation only changes drawing.
- Compare the same fixtures before and after on the phone using a profileable release build and Perfetto FrameTimeline. Use `FrameTimingMetric` when available. Record 60 and 120 Hz, cold first opening separately from steady repeats, and at least three measured series per action. Cover dock taps and swipes, Home timer and connection state presentation, repeated rapid proxy fold/reversal at the bottom, fast scroll with ping updates, node picker and add-form sheet show/drag/dismiss with the IME. Record P50/P95/P99, missed deadlines and affected traces. Target `frameOverrunMs` P95 ≤ 0 and no recurring cluster of missed deadlines through an animation. A 120 Hz display setting and a debug build alone provide no frame-performance evidence. [Android Macrobenchmark metrics](https://developer.android.com/topic/performance/benchmarking/macrobenchmark-metrics#frametimingmetric)

## 7. Guardrails and rollout

- Keep business logic, `core/`, `data/`, service and mihomo boundaries, subscription actions and data, provider controls and settings persistence. Reuse the state/callback contracts in the existing screens. Android 8 / API 26 is the minimum. Gate dynamic APIs to their supported versions and verify `NewApi` lint in implementation.
- TV remote navigation remains a release gate. Keep `TvFocus`, its parked dock and ring, `LocalTv`, page boundaries, Left/Right behavior and return to the opener after sheets or Back. Ensure every visible action is reachable in a predictable order using D-pad, Select and Back alone. Honor RTL and keyboard insets. [Android TV navigation](https://developer.android.com/training/tv/get-started/navigation) · [Compose focus](https://developer.android.com/develop/ui/compose/touch-input/focus/request-focus)
- Keep decorative badging, strong inversion, heavy shadows and shader effects out of v2. Use the compact satin gradient only on the connected power disc. A state mark earns its place by conveying status, selection or an available action. Use Ducker's layouts, icons and brand assets and implement the studied interaction principles directly in Compose.

| Stage | Deliverable | Verification and owner checkpoint |
| --- | --- | --- |
| 2 | `Color.kt`, `Type.kt`, `Shape.kt`, `Motion.kt`, shared surface, row and control recipes, and compact dock behind the scoped preview. | Run `./gradlew assembleDebug` and the applicable app lint and host checks. Check fixed color roles, Compose previews, RTL, large text and dock action semantics. Establish a handset baseline on `ducker35` with a synthetic fixture. |
| 3 | Home and the new dock form the first screen for review. Cover idle, connecting, connected and failure, timer, chosen node and supporting subscription card. | Verify idle and connected in both themes on an isolated `ducker35` disk. Check the status bar and provide an ARM64 debug APK for a separate preview package. Review both appearances and the dock and obtain approval before moving the design to Proxies. |
| 4 | Proxies gets nested disclosure, compact header/search, aligned grid, semantic delay and coordinated motion. | Exercise rapid reversal, groups at the end of the list, search/clear, scroll interruption, favorite/selection, RTL, large text and unchanged TV focus paths. Compare the fold with the baseline using named emulator checks and a phone trace in the agreed window. |
| 5 | Apply the system to Subscriptions, node picker/add-subscription sheets and Settings, and the code font to log/config text. Apply scoped TV visual tokens through the existing navigation. | Run the API 26/28 TV matrix on `ducker26-tv` and `ducker28-tv`, then a real remote in an agreed window. Check sheet focus/keyboard, localized labels, both handset themes, OLED, optional Dynamic Color and accessibility. Measure the 60/120 Hz matrix on a capable phone. Track emulator results, physical results and owner acceptance separately. |

Preserve the theme reveal and the connection wave while bringing the Air hero into the foundation. Stage 3 is the first handset visual acceptance checkpoint. The owner's decision on Ducker Glass follows the Air phone review.
