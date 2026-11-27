package com.aylinlabs.nuvia

import android.app.Activity
import android.app.AlertDialog
import android.view.WindowManager

internal fun showRecoveryGuidance(host: Activity) {
    val dialog = AlertDialog.Builder(host).setTitle("Recovery options").setMessage(
        "Use the PIN or pattern for the lock shown. An already enabled strong biometric may still open that lock. Changing a credential or creating a backup requires the existing Nuvia credential.\n\n" +
        "Keep the current installation if you lose access. Uninstalling or clearing app data can destroy the local vault and its keys. Android or HyperOS credentials cannot reset a Nuvia lock.\n\n" +
        "To recover media from an earlier encrypted backup, set up an empty Private Vault on another device and restore with the backup passphrase. Only items in that file can be recovered. If you lose both local access and a usable backup, Nuvia has no recovery key."
    ).setPositiveButton("Close", null).create()
    dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    dialog.show()
}
