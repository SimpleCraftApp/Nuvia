# Nuvia Fluid V2 · Production design system

Obsidian is the approved production direction for Nuvia. The light, dark and true-black AMOLED variants share one architecture. The visual references are the approved Nuvia Fluid V2 prototype, its phone captures and the supplied floating navigation SVG. App appearance continues to follow the saved System, Light, Dark or AMOLED preference.

## Semantic color roles

| Role | Light | Dark | AMOLED |
| --- | --- | --- | --- |
| Canvas | `#F4F5F6` | `#111216` | `#000` |
| Panel | `#FFF` | `#1A1C21` | `#101114` |
| Recessed / high surface | `#E7E9ED` | `#24262D` | `#1B1D23` |
| Divider | `#D8DBE0` | `#363941` | `#2F3239` |
| Control boundary | `#6D727C` | `#777C87` | `#777C87` |
| Primary text | `#17191D` | `#F5F5F7` | `#F5F5F7` |
| Secondary text | `#4C535E` | `#B1B4BE` | `#B1B4BE` |
| Accent and focus | `#252B34` | `#DBE0E7` | `#DBE0E7` |
| On accent | `#FFF` | `#1B2028` | `#1B2028` |
| Selection surface | `#E2E6EB` | `#2C3039` | `#262931` |
| Dock base | `#272A30` | `#202228` | `#181A1F` |
| Inactive dock icons | `#D3D6DE` | `#C8CBD3` | `#C8CBD3` |
| Dock active fill | `#E1E5EC` | `#DBE0E7` | `#DBE0E7` |
| Active dock content | `#1B2028` | `#1B2028` | `#1B2028` |
| Destructive text | `#942F2A` | `#FFB4AD` | `#FFB4AD` |
| Error surface | `#F9E5E3` | `#3B2222` | `#3B2222` |

## Type and spacing

Manrope 32 sp at 790 for titles, 15 sp at 800 for compact headings, and 13–14 sp for dialog and list copy. Tabular numerals measure time and storage.

Use a 4 dp spacing base with 8, 12, 16, 20 and 24 dp intervals. Reserve at least 48 dp for command targets. Media remains square or landscape as appropriate. The dock icon family uses a consistent rounded 1.7 dp outlined stroke in a 24 dp viewport. Other controls use the existing platform glyphs and accessible names. Use the approved SVG geometry. The source viewBox is 340 × 100. Inside it the public capsule measures 320 × 62 and its Photos indicator 115 × 48. 4 dp tiles, 8 dp cover and key plates, 10 dp compact controls, 20 dp sheets.

## Components

- **Photos and albums.** Use a 3 dp gutter and 4 dp tile radius. Date headings and media badges stay subordinate to the edge-to-edge contact sheet. A shallow rectangular cover anchors each two-column album.
- **Settings.** Use 18 dp side gutters, a 9 dp segmented storage bar, simple section rules and 56 dp rows. The list keeps one field of graphite or paper.
- **Authentication.** Keep the heading left-aligned. PIN numerals sit on 8 dp rectangular plates. Use 19 dp spacing between 13 dp marks. Private Vault uses the lock inset. App Lock uses the outlined shield.
- **Search and filters.** Bring the editable field into the existing header region. Use a persistent label for the clear action and retain focus through filtering. Keep the current media type visually selected with a line or tonal fill.
- **Dock.** 320 × 62 dp public shell, 7 dp inset, 48 dp high indicator, 115 / 111 / 122 dp selected widths where available. Vault uses a 227 dp two-destination shell. Center icon-and-label content in the active position. Retain accessible names for both inactive icons.
- **Sheets and buttons.** Use one primary action and text for secondary routes. Apply a dim scrim and preserve the visual parent. Use the destructive role for permanent deletion and keep Cancel visible.
- **Selection.** Keep the photo stable beneath the outline and check mark. Move the selected count and transferable controls into their contextual bar.
- **Viewer.** Place neutral, opaque-enough control backplates over the media. Keep the center clear. Match video seek and time labels to the existing native capabilities.

## States and motion

- Empty screens pair a quiet icon with a short description and one relevant action. Loading uses a neutral placeholder or an inline progress indicator. Errors name the action that failed and its next step. Retry restrictions show remaining time and an unavailable action until expiry.
- Use 100 ms touch feedback, 160 ms for color and visibility, and 245 ms for dock travel. The main cubic curve is (0.20, 0.76, 0.23, 1.00). Retarget the moving shape from its current position. On Android, retain a near-critically damped spring only for gesture release and existing viewer cancellation. Snap optional animation for reduced motion.

## Flutter and Kotlin

Share color meanings and sizing across Flutter ThemeExtension and the native visual theme. Keep viewer rendering, system consent and independent credential gates in their existing native surfaces. Review real-device TalkBack, Android font scaling, window insets and each real credential state before advancing the draft.

## Production mapping

- **Flutter tokens and components.** Semantic colors and typography live in \`lib/app/theme.dart\`. The retained navigation dock lives in \`lib/widgets/navigation_dock.dart\`. Its active slot and indicator share the same motion. Inactive destinations keep their accessible names.
- **Native tokens and components.** \`NuviaVisualTheme.kt\` mirrors the roles. \`CredentialSurface.kt\`, \`VaultInputs.kt\` and \`PrivateNavigationDock.kt\` implement the secure layouts and shared geometry. The viewer retains its separate dark media chrome in every appearance.
- **Wallpaper and custom accents.** Optional user accents remain available for application controls. The navigation shell uses the fixed Obsidian silver, graphite and contrast pairs.
- **Private access.** App Lock and Private Vault share the visual surface and keep separate credential owners. Real verification, expiry, retry, biometrics, credential recovery and backup remain native. PIN length comes from the existing credential record. Checking a PIN or pattern disables the existing controls and displays an inline status.
- **Private browsing.** The two-destination dock responds immediately. The current authorized grid stays in place while the next encrypted page loads. The next page replaces it when ready. Album covers show counts from the authenticated catalog.
- **Real gallery adaptations.** Device dates, labels, storage totals, counts, permission states and actual media replace the examples in the prototype. The compact storage overview retains the existing storage tools. Search, sorting and filters keep their existing options. System permission and biometric surfaces retain their Android appearance.

[Porcelain exploration](docs/design/porcelain.md) and [Eclipse exploration](docs/design/eclipse.md) remain reference directions.

## Visual refinements

- **Navigation Bar.** Settings → General opens a live, interactive preview. The initial settings are Frosted glass, Balanced strength, Auto color, 35 blur, 30% opacity, 90% height, 70% width, 8 dp position and round ends. Blur and opacity range from 0 to 100, height from 70 to 150%, width from 50 to 100% and position from 0 to 32 dp. Numeric controls preview before Apply. Cancel restores the previous value and Reset returns to the approved setting.
- **Materials.** Flutter clips the blur to the capsule and retains a readable tint across the opacity range. Reduced motion and unsupported platforms use the tinted surface. Private Vault applies the chosen color and geometry over its protected native surface without blurring or sampling it. Minimum touch targets and system navigation insets take precedence over nominal dimensions.
- **Credential enrollment.** Fullscreen native setup shares the authentication heading, input alignment and Android safe insets. The independent App Lock and Vault credential owners continue to verify and store their existing credential formats.
- **Selection and private dialogs.** Use full-size icon targets, a clearly weighted selection count and separate destructive emphasis. Secure Vault album forms resize for the keyboard and scroll when content outgrows the window. Use Cancel and an explicit action label for confirmations. Nuvia adds its own permanent-deletion warning before Android consent in the Recycle Bin.
- **Vault originals.** A move stages and verifies the encrypted file and catalog entry before asking Android for write consent. Nuvia revalidates the original and the encrypted copy, then conditionally sends the original to Android’s recoverable Recycle Bin. Denied access, identity mismatches and interrupted moves can leave a verified Vault copy and a public original. The interface reports that outcome. MediaStore does not provide a compare-and-permanently-delete operation.


## Interface personalization and playback

- **Interface font.** Manrope remains the default. System default follows the platform sans-serif. The included families are Manrope, Google Sans, Roboto, Varela Round, Fredoka SemiBold (600) and Plus Jakarta Sans. The shared setting selects the family in Flutter and native views. Removed and unknown values resolve to Manrope. Varela Round has a single published weight. Fredoka uses 600 throughout, with size and color providing hierarchy. Original SIL OFL notices are included for the bundled fonts. Roboto, Varela Round, Fredoka and Plus Jakarta Sans come from the official [Google Fonts repository](https://github.com/google/fonts/tree/5026800714d07231937d92eb4cceabf06e05d74e).
- **Interface scale.** Flutter and native controls use the persisted 85–120% multiplier in 5% steps. Text is scaled before Android accessibility scaling. Settings rows, icons, dialogs, navigation, selection, authentication and viewer controls adapt while preserving touch targets of at least 48 dp. Gallery columns, media aspect ratios and the separate navigation geometry settings remain independent.
- **Video controls.** The seek capsule holds elapsed and total time with a 48 dp scrubbing area. A separate transport capsule emphasizes a silver playback button and keeps secondary controls in reach. Speed and fullscreen move into Video options when available width cannot fit all controls. Surfaces use tint and a restrained border over video.
- **Media actions.** Photos and videos share the anchored viewer bubble. Playback speed and track selectors open from their transport controls. The protected Vault viewer uses the same window for its overflow.
- **Rotate video.** The control cycles original orientation, 90°, 180° and 270°. Video options can restore the original. Media3 handles metadata orientation. The app applies the additional viewing transform without changing the file or recreating the player. The original angle uses the platform surface. Rotated angles use a texture in the same window, so HDR presentation depends on the device’s texture path.
- **Autoplay.** One pending request belongs to a fresh public video. It starts playback when that player is ready and the viewer is foregrounded and authorized. Manual playback or replacement cancels the pending request. Re-entering an already opened player does not create a new request.

## Nuvia Fluid Motion

- Use the pressed control's measured bounds. Clamp the destination to safe insets and available space above the keyboard. Use a compact bubble for short actions, a floating panel for related controls, a scrolling details panel for longer information and a centered card for confirmations. Authentication and editing use dedicated screens.
- Reveal the rounded surface outward from the anchor over 310 ms with the cubic curve (0.30, 1.12, 0.40, 1.00). Stagger the content slightly after the shape. Reverse toward the same anchor over 190 ms. When changing direction, start from the current progress. Keep the document behind the overlay mounted and restore interaction after dismissal.
- A dialog that spans its own protected window animates inside that window. Project anchors outside that window to the nearest edge of the panel. Use centered geometry for a missing anchor. Android permission, media consent, biometric, wallpaper and external app interfaces retain their platform presentation.
- Search expands from the toolbar control as the field takes focus. Gallery option segments move one indicator between choices and wrap at larger text sizes. Use the existing visible-tile reflow for grid density changes and stable media identities for scrolling. Selection effects are limited to the items being changed.
- Keep the interface scale and OS text size independent. Draw shapes and update opacity without relaying out the panel every frame. Respect Nuvia reduced motion and the system animation setting. Preserve accessible labels and 48 dp interactive targets.
- The Photos header uses the scripted vector wordmark from the approved source. Draw the stems and diagonal, followed by the orange dot, staggered lettering and a brief sheen. Play once for a fresh Photos session, then keep the vector static. Render the completed artwork immediately for reduced motion.
- Vault dialogs keep screenshot protection, autofill and content capture restrictions. Locking revokes authorization, clears private views and thumbnails, then briefly animates a lock glyph on an opaque protected surface. Private metadata retains its clipboard restrictions and private thumbnails never leave authorized rendering surfaces.


### Vault and haptics

Vault toolbar menus start at the measured Add, More or selection control. Their top edge aligns with the button when space permits. The clip shape, close glyph and first visible rows share one animation, and the button returns at the end of dismissal. Search opens an editable field in the same toolbar row, keeps the visible grid mounted and cancels superseded encrypted-catalog queries. Dismissing an uncommitted search restores the earlier page. Inline panels hold screenshot protection for their entire lifetime and leave the window's underlying protection policy in force on close.

Haptic feedback is enabled by default and can be changed under General. Flutter and native views use Android touch feedback through the same preference gate, with one event per intentional action. An operating-system setting can suppress touch feedback. PIN and pattern entry offer the same feedback on submission without emitting a pulse for each credential input.


### Approved Fluid V3

- Gallery options align with the filter button and fit within a 266 dp panel at standard text sizes. Four primary sort segments share an animated indicator. Sort details retains the explicit date-taken, date-added, filename and size directions. Grouping and density remain in the same panel. Text and targets adapt independently on narrow screens.
- Gallery options open over 288 ms and close over 208 ms along the same measured path. The shape grows from the pressed control, then reveals the rows and restores the source at the end of closing. Album collections and Settings child pages share 300/245 ms directional transitions. Reduced motion shows the destination immediately.
- The native editor uses a black canvas, a compact toolbar and two tools, Crop and Rotate. The crop preview uses edge handles and a three-by-three guide. Saving publishes a separate MediaStore copy from the selected original pixels. Large output is sampled to bound memory.
- The Vault browsing header uses compact vertical overflow, and both Add and More open anchored panels in the authenticated window. Search expands inline above the existing grid. Nested album navigation keeps the current page visible until the requested page is ready. Locking and authorization loss clear protected content immediately.
- Viewer dismissal starts at the dragged position and settles toward the source thumbnail when its geometry and preview are still valid. Android owns the app-to-launcher transition, including predictive Back where supported. Media surfaces and launcher motion require device validation.
