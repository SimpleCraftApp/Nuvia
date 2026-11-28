# Nuvia design system

Stage 7A draws from two supplied references. Lumen Dark contributes its green-black canvas, mint focus and inset navigation dock. Soft UI contributes its pale green neutrals and compact grouped settings. The shipped system uses opaque surfaces, fine boundaries and local Manrope typography. Photos and videos provide the visual variety.

## Color

| Role | Light | Dark | AMOLED |
| --- | --- | --- | --- |
| Canvas | `#F4F7F5` | `#0D1210` | `#000000` |
| Raised surface | `#FFFFFF` | `#161E1A` | `#101512` |
| Recessed surface | `#E8EFEA` | `#1C2721` | `#18201B` |
| High surface | `#E1EBE4` | `#25332B` | `#202B24` |
| Primary text | `#14221A` | `#EEF5F0` | `#EEF5F0` |
| Secondary text | `#52645A` | `#AAB9B0` | `#AAB9B0` |
| Primary accent | `#1B6649` | `#83E5B7` | `#83E5B7` |
| Text on accent | `#FFFFFF` | `#0B1912` | `#0B1912` |
| Secondary accent | `#466C58` | `#B1D3BF` | `#B1D3BF` |
| Boundary | `#C9D8CF` | `#36453B` | `#36453B` |
| Control outline | `#687E70` | `#83988A` | `#83988A` |

System follows device brightness. AMOLED keeps the canvas pure black and uses dark green-gray only where an interactive surface needs separation. The wallpaper preference blends up to 28% of Android's wallpaper color into mint. Light first reduces the donor's luminance so a bright wallpaper keeps white action labels legible. Neutral colors retain hierarchy across wallpapers. State uses an icon change, an explicit mark or a selection label as well as color.

## Type and layout

Use bundled, OFL-licensed variable Manrope through `NuviaTokens.fontFamily` and `NuviaVisualTheme.typeface`. The platform supplies missing glyphs. Flutter uses 27/800 for screen titles, 20/750 for sheet titles, 15/700 for compact headings, 14/550 for body, 12/550 for supporting text and 11–13/700–750 for labels. Native authentication uses the same font with a 24 sp title and 15 sp controls. Preserve the single Flutter asset when adding system font or user font selection in Stage 7F. The entry points for font resolution are ready for that work.

Use 16 dp side gutters, 4 and 8 dp internal spacing, 12 dp media corners, 14 dp interactive surfaces and 20 dp panels. Capsule shapes belong to the dock, destinations and chips. Gallery timeline tiles keep their narrow gutters and edge-to-edge geometry. Album grids use rounded thumbnail covers with a title and quieter count beneath. Keep text scalable, truncating filenames only when the full name remains available through semantics or the item detail view. Key controls have a 48 dp minimum target. Use logical start and end where an alignment must follow locale.

## Component rules

- **Dock.** Three labeled destinations in a single opaque, inset capsule, with a 392 dp maximum width. A selected tint and filled icon mark the current destination. Reserve a normal scaffold slot and honor bottom and side safe areas. Keep the tab subtree alive when switching.
- **Header and media grid.** Use one short screen heading, compact toolbar actions and restrained timeline labels. Maintain existing stable media keys, gestures, lazy rows, thumbnail sizes and lightweight selection badges.
- **Search and chips.** Use a filled search field with an outlined focus state. Filters scroll on narrow screens. Keep active and clear states legible, with actionable controls labeled for assistive technologies.
- **Settings and sheets.** Use one tonal panel per settings section, separated by fine dividers. Rows use shared labels and outline icons. Toggles, forms, dialogs and bottom sheets inherit type, color, shape and focus roles. Destructive actions use their dedicated error role and existing confirmation.
- **Feedback.** Use small progress indicators and quiet contextual messages. Actionable states keep one clear next action. Place short action outcomes in a tonal floating snackbar.
- **Authentication and viewer.** Native PIN and pattern controls share the same neutral and accent roles, Manrope and platform ripple. Security gates, visibility, consent and screenshot flags remain owned by native authentication. The native viewer keeps a black canvas and high-contrast chrome over media.

## Photos and Albums

Photos aligns the Nuvia wordmark, toolbar and filter pills above the photo grid. Search occupies the same toolbar and Back clears selection before closing search. A counted reset clears the media filters while keeping the text query. A compact duration or GIF marker sits over media. Favorite markers appear when results are known to be favorites. Selected tiles add an accent outline and a check, with a separate count and media action strip.

Timeline navigation uses chronological dates from the current paginated window. The month label tracks the first visible row. A draggable scrollbar and the loaded-date picker allow movement within that window; regular edge paging makes more dates available. This avoids a library-wide index, estimated calendar dates or queries during scrubbing. The last row can scroll clear of the date control.

Albums places Favorites and the available Private shortcut above device folders. Library cards use a shallow rectangular cover and a compact name/count footer. Private access remains a shortcut without media or counts. Collection entry uses a short fade, while the dock animates one indicator without reparenting the retained tab screens.

## Motion and performance

Use the 160 ms ease-out cubic control transition and 180 ms theme interpolation for simple state changes. The dock can retarget its tint mid-transition. With Android animation reduction or Nuvia's preference enabled, the dock and theme settle immediately. Touch ripple and keyboard focus retain feedback. Native viewer entry continues to honor reduced motion and existing activity transitions. A spring is appropriate for a future direct-manipulation release with velocity, such as a viewer gesture. Keep that work in Stage 7E and give each animated surface a static reduced-motion equivalent.

Use tonal separation and modest radii. Avoid continuous blur, translucent floating backgrounds over scroll content, offscreen compositing, large card shadows, decorative gradients and motion on each thumbnail. Keep gallery builds lazy and isolate the dock repaint. Check contrast at 4.5:1 for body text and 3:1 for large text and important control boundaries, validate enlarged text and accessible labels, and verify Android system bar legibility in each theme. Profile the actual device before reporting 60 or 120 Hz performance. Relevant frame budgets are 16.7 ms and 8.3 ms.

Flutter roles and component themes live in `lib/app/theme.dart`. Native color and type equivalents live in `NuviaVisualTheme.kt` and the existing authentication components. Keep both implementations aligned when extending the system.
