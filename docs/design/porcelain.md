# Nuvia Fluid · Porcelain

Exploration reference. Production uses [Obsidian](../../DESIGN.md).

An archive printed on warm paper, with clay controls and an editorial type hierarchy. Defaults to Light.

## Semantic color roles

| Role | Light | Dark | AMOLED |
| --- | --- | --- | --- |
| Canvas | `#F6F1E8` | `#26201C` | `#000` |
| Panel | `#FFFAF2` | `#302822` | `#171411` |
| Recessed / high surface | `#EDE4D9` | `#3C312A` | `#231B17` |
| Divider | `#D9CDBF` | `#55483E` | `#40332B` |
| Control boundary | `#8C7669` | `#A48E80` | `#A48E80` |
| Primary text | `#2E231D` | `#F7EADF` | `#F7EADF` |
| Secondary text | `#68554B` | `#CFBBAE` | `#CFBBAE` |
| Accent and focus | `#8B4A34` | `#F2C5AB` | `#F2C5AB` |
| On accent | `#FFF7F2` | `#39251C` | `#39251C` |
| Selection surface | `#EADBD0` | `#48362E` | `#39291F` |
| Dock base | `#3C2C24` | `#3B2D25` | `#2B211A` |
| Inactive dock icons | `#F2DFD2` | `#F2DCCD` | `#F2DCCD` |
| Dock active fill | `#F0D5C3` | `#F2C5AB` | `#F2C5AB` |
| Active dock content | `#3B251D` | `#39251C` | `#39251C` |
| Destructive text | `#992F2C` | `#FFB5AD` | `#FFB5AD` |
| Error surface | `#F7E1DC` | `#492623` | `#492623` |

## Type and spacing

Georgia or a system serif for 39 sp titles, 20 sp section titles and 26 sp keypad numerals. Use Manrope for 12–15 sp labels and body. The HTML references the installed serif and includes a generic serif fallback. Choose a licensed bundled serif for Android only after visual approval.

Use a 4 dp spacing base with 8, 12, 16, 20 and 24 dp intervals. Reserve at least 48 dp for command targets. Media remains square or landscape as appropriate. The icon family uses a consistent rounded 1.7 dp outlined stroke in a 24 dp viewport. Use the supplied navigation geometry as the dock reference. 3 dp tiles, 6 dp covers and action buttons, squared ruled keypad, 20 dp sheets.

## Components

- **Photos and albums.** Give the first date group an asymmetric lead tile and two stacked images. Switch to regular rows during selection, filtering or custom grid density. Use horizontal album rows with 108 dp covers to leave room for names and counts.
- **Settings.** Use 22 dp gutters and 58 dp rows. Paper-colored surfaces and fine rules keep storage and each section readable. Serif section titles establish the break between groups.
- **Authentication.** Align the heading and thin outlined seal to the reading edge. The keypad uses ruled rows and serif numerals. Keep the simple bottom-centered primary action and 48 dp or larger command targets.
- **Search and filters.** Bring the editable field into the existing header region. Use a persistent label for the clear action and retain focus through filtering. Keep the current media type visually selected with a line or tonal fill.
- **Dock.** 320 × 62 dp public shell, 7 dp inset, 48 dp high indicator, 115 / 111 / 122 dp selected widths where available. Vault uses a 227 dp two-destination shell. Center icon-and-label content in the active position. Retain accessible names for both inactive icons.
- **Sheets and buttons.** Use one primary action and text for secondary routes. Apply a dim scrim and preserve the visual parent. Use the destructive role for permanent deletion and keep Cancel visible.
- **Selection.** Keep the photo stable beneath the outline and check mark. Move the selected count and transferable controls into their contextual bar.
- **Viewer.** Place neutral, opaque-enough control backplates over the media. Keep the center clear. Match video seek and time labels to the existing native capabilities.

## States and motion

- Empty screens pair a quiet icon with a short description and one relevant action. Loading uses a neutral placeholder or an inline progress indicator. Errors name the action that failed and its next step. Retry restrictions show remaining time and an unavailable action until expiry.
- Use 100 ms touch feedback, 160 ms for color and visibility, and 245 ms for dock travel and sheet entrance. The main cubic curve is (0.20, 0.76, 0.23, 1.00). Retarget the moving shape from its current position. On Android, retain a near-critically damped spring only for gesture release and existing viewer cancellation. Snap optional animation for reduced motion.

## Flutter and Kotlin

Share color meanings and sizing across Flutter ThemeExtension and the native visual theme. Keep viewer rendering, system consent and independent credential gates in their existing native surfaces. Use demo screenshots to select a direction, then verify TalkBack, Android font scaling, insets and each real credential state in the implementation.
