# Nuvia Fluid · Eclipse

Exploration reference. Production uses [Obsidian](../../DESIGN.md).

Midnight surfaces and periwinkle focus around real media. Defaults to Dark.

## Semantic color roles

| Role | Light | Dark | AMOLED |
| --- | --- | --- | --- |
| Canvas | `#F0F2FA` | `#111423` | `#000` |
| Panel | `#F9FAFF` | `#1A1E31` | `#111523` |
| Recessed / high surface | `#E4E8F7` | `#262C44` | `#1C2238` |
| Divider | `#CDD4EB` | `#383E58` | `#2F3650` |
| Control boundary | `#6D78A0` | `#848DAC` | `#848DAC` |
| Primary text | `#202741` | `#F1F2FA` | `#F1F2FA` |
| Secondary text | `#515B80` | `#B7BFDB` | `#B7BFDB` |
| Accent and focus | `#434FAF` | `#C2CAFF` | `#C2CAFF` |
| On accent | `#FFF` | `#212A57` | `#212A57` |
| Selection surface | `#DFE4FF` | `#303C63` | `#29315B` |
| Dock base | `#23294D` | `#202640` | `#181E35` |
| Inactive dock icons | `#D2D8F2` | `#D2D8F2` | `#D2D8F2` |
| Dock active fill | `#C9D2FF` | `#C2CAFF` | `#C2CAFF` |
| Active dock content | `#222B57` | `#212A57` | `#212A57` |
| Destructive text | `#922F46` | `#FFB5B2` | `#FFB5B2` |
| Error surface | `#F9E2E9` | `#402632` | `#402632` |

## Type and spacing

Manrope 34 sp at 790 for titles, 15 sp at 800 for compact headings, and 13–14 sp for interface copy. Keep playback numerals tabular.

Use a 4 dp spacing base with 8, 12, 16, 20 and 24 dp intervals. Reserve at least 48 dp for command targets. Media remains square or landscape as appropriate. The icon family uses a consistent rounded 1.7 dp outlined stroke in a 24 dp viewport. Use the supplied navigation geometry as the dock reference. 8 dp tiles, 13 dp covers and settings blocks, 24 dp key faces, 20 dp sheets.

## Components

- **Photos and albums.** Use a recent playable video as the wide lead on the unfiltered gallery. The default album layout starts with one wide cover, followed by near-square pairs. Compact tonal media filters and the inset grid keep the rest of the page quiet.
- **Settings.** Use 18 dp gutters, grouped surfaces and 56 dp divider-separated rows. Storage belongs to the same tonal hierarchy.
- **Authentication.** Center the heading and domain seal. Use separated 75 dp-wide key faces with 50 dp height and large corner radii. The shared lower action area stays within thumb reach.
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
