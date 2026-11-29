# Stage 7D.3 media management

New PIN enrollment, credential changes, and biometric recovery offer a 4-digit PIN or pattern. The stored format and authenticator still support existing 6-digit PINs. App Lock and Private Vault remain separate.

Recycle Bin groups accessible media by expiry and uses the bounded gallery thumbnail loader. If the Android provider withholds the thumbnail or file, the tile shows a media-type icon and the viewer reports the item unavailable. The viewer opens a bounded window of up to 80 loaded entries, validates the trashed identity before reading, and offers Restore, Delete permanently, and Media details. Android owns retention and consent. Select all and empty use batches of at most 2,000 items.

## Verified vault import

Vault import verifies and publishes the encrypted copy before reporting completion. The public original stays in place. Stage 5F finding F01 remains open for a destructive move. Android's delete request binds a URI to a consent prompt and can execute the deletion before Nuvia receives the activity result. Nuvia cannot use that result to recheck the original bytes or private publication immediately before deletion. A safely resumable move would also need a durable per-item journal and reconciliation across permission changes, interruptions, and ambiguous commits. [Stage 5F audit](stage-5f-security-audit.md) · [Android MediaStore deletion consent](https://developer.android.com/reference/android/provider/MediaStore#createDeleteRequest(android.content.ContentResolver,%20java.util.Collection%3Candroid.net.Uri%3E))

## POCO F6 checks

Use disposable media. Check a legacy PIN before switching it to a new PIN or pattern. Check recovery opt-in and cancellation independently for each lock. Move disposable photos and videos to the Recycle Bin, check thumbnails and expiry, swipe between available items, then cancel and approve restore and permanent deletion in separate runs. Verify that expired or restored entries cannot be acted on as trashed media. Open a private photo or video, check the Favorite, Organize, and Media details buttons, and confirm screenshot protection follows the existing private settings. Verify encrypted copies with the public originals still present. Confirm cancel, background, and retry behavior with disposable sources.
