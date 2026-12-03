# Stage 8D public photo Lens handoff

The two HyperOS Gallery references show the overflow collapsing before Google Lens loads the viewed photo and begins visual search. Neither recording shows the return to the viewer. Nuvia reuses its source-anchored overflow collapse and starts the external activity when the menu is removed. Reduced motion skips the spatial transition. Back, a layout change or leaving the viewer can interrupt the pending action. Google and Android own the external transition and results.

## Receiver selection

Nuvia looks for an exported, enabled and unprotected `ACTION_SEND` receiver for the actual photo MIME type. It tries the standalone Google Lens package first and Lens-specific components in the Google app second. Android checks the package's signing lineage against Google's production certificate before Nuvia selects an explicit component. No chooser or confirmation is needed on this direct path.

The exported share receiver approach follows the [auto-lens compatibility reference](https://github.com/unspecworks/auto-lens/blob/main/app/src/main/java/works/unspec/autolens/LensShare.java). [Chromium's Lens deep link](https://chromium.googlesource.com/chromium/src/+/5ce55c161eed982e49ceb58e0d3265ef58c14238/chrome/android/java/src/org/chromium/chrome/browser/share/LensUtils.java) uses an undocumented, version-gated Google app protocol. This build uses the Android image-sharing contract. Google app versions, signing lineages, device policies and supported image types can affect availability. Android can verify that an activity accepted the launch. Search, network access and results are handled by Google Lens.

When no compatible receiver is exposed, the overflow shows **Google Lens via sharing**. If a receiver disappears or cannot be launched, Nuvia offers the same fallback explicitly. The user must choose to share before an Android chooser appears.

## Access and resource handling

The viewer rechecks its current public MediaStore creation identity, App Lock and foreground state. Existing media-management work verifies that the row remains readable and is outside the Recycle Bin. The explicit intent grants temporary read access to one URI. With location removal enabled, the granted URI is the existing bounded, sanitized JPEG copy. Unsupported sanitization formats and failures keep the original from being shared. The copy uses the existing expiry and cleanup policy. No image is decoded for handoff.

The action is available from the public gallery photo viewer. Private Vault, Recycle Bin, video and external Open with sessions are outside this path. Existing App Lock foreground enforcement and the viewer's persisted identity and zoom state govern the return.

## POCO F6 validation

1. Open a synthetic public photo and zoom or pan. Tap **Google Lens** in the overflow. Check the reverse collapse, correct photo and automatic search without a chooser. Navigate back and check that the original photo and framing return when allowed.
2. Repeat with the standalone package and with only the Google app enabled. Disable compatible receivers to verify **Google Lens via sharing**, then cancel the fallback and confirm that no app opened. With a receiver present, go offline and check how Lens handles unavailable results.
3. Enable location removal and try a synthetic JPEG containing GPS metadata, a non-JPEG and a large photo. Confirm the JPEG handed off is sanitized and there is no original-file fallback. Try rapid taps and background the viewer during the handoff.
4. Repeat with reduced motion. Enable App Lock and check the existing lock policy on return. Confirm that private media, videos and Recycle Bin items have no Lens action. Revoke public media access before handoff and verify that the image stays in Nuvia.
