# NOVA design system

NOVA's look is one theme document, `builtin:nova`, compiled by Spotube's theme engine. Because every Millennium
component **and** every in-house component (cards, players, queue, track lists, headers, empty/error/login states,
sections, lyrics lines) is themed through that engine, a single token set restyles every screen, including secondary
ones (settings, plugin management, dialogs, sheets, menus). No screen keeps a private palette.

Source: `composeApp/src/commonMain/kotlin/org/spotube/spotube/core/ui/theming/engine/NovaTheme.kt`.

## Principles
* **Dark-first.** Deep charcoal base, three surface levels, light theme as an equal secondary mode.
* **Calm.** One accent, used for state (selected, playing, progress, primary action), never for decoration.
* **Flat and fast.** No drop shadows or glow (`tokens.surface.shadows/glow = false`): shadows are the most expensive draw
  operation in Millennium, so the flat look is also the performance choice. Depth comes from surface steps and
  1 px borders.
* **One gradient.** The accent runs from `primary` to `primary2` (primary buttons, slider and progress fills) and a
  faint, opaque radial accent tint (background mixed with 7–12 % accent; opaque so nothing behind the window
  shows through) sits at the top-left of the app background. Nothing else is gradient.

## Color tokens
| Token | Dark | Light | Use |
|---|---|---|---|
| `bg` | `#0B0B10` | `#F6F6F9` | app background |
| `surface` | `#121219` | `#FFFFFF` | sidebar, panels, cards, settings groups |
| `raised` | `#1A1A23` | `#FFFFFF` | dialogs, sheets, menus, mini-player, fields |
| `muted` | `#23232E` | `#ECECF2` | hover/pressed fills, artwork placeholders, tracks |
| `border` | `#2A2A37` | `#E1E1EA` | 1 px separators and outlines |
| `fg` | `#F4F4F8` | `#0E0E16` | primary text and icons |
| `mutedFg` | `#ADADBF` | `#56566C` | secondary text, idle icons |
| `primary` / `primary2` | per accent | per accent | accent and its gradient partner |
| `primarySoft` | `primary` @ 16 % | same | selected rows, active nav item, icon boxes |
| `destructive` | `#F25555` | `#DC2626` | danger buttons, destructive menu items |
| `success` | `#34D399` | `#16A34A` | success states |
| scrim | `#000000A6` | | modal scrims |

Contrast: `fg` on `bg` is ~18:1, `mutedFg` on `bg` 8.9:1 (dark) and 6.6:1 (light), dark-on-Aurora button text 6.0:1, white on every light-mode accent stop ≥ 4.9:1 — all above WCAG AA (4.5:1). Computed with the WCAG relative-luminance formula.

### Accents (user parameter `accent`)
| Name | Dark `primary` → `primary2` | Light |
|---|---|---|
| **Aurora** (default) | `#8B7CFF` → `#5EB0FF` | `#6A55F5` → `#2563EB` |
| Ember | `#FF7A59` → `#FF5C8A` | `#C2410C` → `#D02F5E` |
| Lagoon | `#2DD4BF` → `#38BDF8` | `#0E7C6E` → `#2B6CD9` |
| Bloom | `#F472B6` → `#A78BFA` | `#BE2F78` → `#7C3AED` |
| Sky | `#60A5FA` → `#8B7CFF` | `#2563EB` → `#5A45E0` |

No accent is Spotify green; the palette is original.

## Shape tokens (user parameter `radius`, default 12)
| Token | Value | Use |
|---|---|---|
| `rSm` | radius − 4 (min 2) | thumbnails, checkboxes, tabs |
| `r` | radius | buttons, rows, menu items, artwork |
| `rLg` | radius + 4 | cards, fields, menus, mini-player |
| `rXl` | radius + 10 | dialogs, sheets, floating dock, full-player artwork |

## Density tokens (user parameter `density`)
| Token | Compact | Comfortable (default) | Spacious |
|---|---|---|---|
| `ctl` control height | 36 | 44 | 52 |
| `rowH` list row height | 48 | 60 | 72 |
| `padH` / `padV` button padding | 14 / 6 | 18 / 10 | 22 / 12 |
| `rowPadH` / `rowPadV` | 10 / 6 | 14 / 10 | 18 / 14 |

Comfortable rows (60 dp) and controls (44 dp) meet the 48 dp touch-target guidance with row padding included.

## Typography
Millennium's type scale with NOVA weights: section titles 20/700, collection titles 800, full-player title 22/700,
buttons 14/600, card titles 14/600, nav labels 11/500 (700 selected), current lyric line 700.

## Iconography
Lucide outline icons at 20 dp in the sidebar and 18 dp elsewhere (inherited from the Modern icon replacement set), tinted `mutedFg` at rest and
`fg`/`primary` when active.

## Motion
Hover/press scales are 1.0 everywhere except a 0.98 press on media cards. Millennium's default transitions are kept;
no blur or animated gradients are added (performance).

## Components (all from the shared engine)
Buttons (primary gradient / secondary / quiet / danger), icon buttons, text fields, cards, list tiles, track rows,
media cards (album / artist / playlist / track), sidebar items with a 3 dp accent indicator, a floating rounded
bottom dock (mobile), mini-player, desktop player bar, full-screen player, sliders and progress bars, tabs, segmented
buttons, dialogs, bottom sheets, dropdown menus, tooltips, snackbars (toasts), skeleton loaders, empty / error /
login-required states.

## Responsive breakpoints
Millennium's `WindowBreakpoints` (compact < 600 dp, medium < 840 dp, expanded ≥ 840 dp). Compact = phone layout with
the floating dock and mini-player; medium and up = sidebar + bottom player bar.

## Changing the look
Edit the variables in `NOVA_OVERRIDES_JSON`; never hardcode a color in a composable. `ThemeGalleryTest` renders the
stock and built-in looks to `composeApp/build/theme-gallery/*.png` for visual review, and `NovaThemeTest` fails on any
theme warning.
