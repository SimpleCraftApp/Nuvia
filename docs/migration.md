# Moving from a development installation

**Keep the old installation and its data intact until recovery has succeeded on another device.** A different certificate prevents an ordinary update, even when the name, package and version match. Do not try to overwrite an installation, disable signature checks, clear storage or uninstall to investigate an error.

## On the old device

1. Check free storage and power. Finish pending transfers. Give Nuvia access to all media you intend to preserve. Record counts by album and Favorites for both libraries, along with sample file sizes and any important settings. Avoid screenshots of private content.
2. Under Settings → Storage & backup, open Gallery backup & restore. Include all intended media and albums, Favorites and supported preferences. Keep a separate copy of irreplaceable originals including removable storage. Selected access, hidden folders, unsupported files and the Recycle Bin may leave items outside the archive.
3. Separately open Private Vault backup & restore and authenticate. Create a full encrypted Vault backup. Keep both the Gallery .npb and Vault .nvb files. A Vault passcode or biometric cannot replace either backup's own password or recovery key.
4. Use Check backup for each file with its matching secret. Compare counts and investigate skips or errors. Store the two secrets separately from the files. Copy verified archives to two safe locations outside app storage, including one off-device. Check file sizes and SHA-256 after copying. Checking alone is insufficient to prove recovery.

## On another device or isolated test installation

1. Verify the official certificate and release checksum. Grant appropriate local media access. Use a clean destination to avoid duplicate and naming conflicts. Restore the Gallery archive, including Favorites and supported preferences. Compare album membership, counts, dates, full-size files and representative original hashes.
2. Initialize a fresh Private Vault with a new local credential. It must be empty and have no pending transfers. Check and restore the Vault archive there. Compare nested albums, covers, Favorites, counts, metadata and original media. Open photos and videos, lock and unlock again. Stop if anything is missing. Never overwrite your only backup.
3. Recreate App Lock and Vault PINs or patterns, biometric access and recovery, auto-lock preferences and Android permissions. Recheck launcher icon, special accent choice and other device-specific settings. Gallery preferences cover selected appearance, navigation and playback options. App-private histories, credentials, device keys and permissions do not transfer.

There is no requirement to remove the old installation during this check. Keep it available until you independently confirm migration. A new signing key does not decrypt a Vault. Only the portable backup and its corresponding secret can move protected contents between installations.
