package com.aylinlabs.nuvia

import android.app.Activity
import android.app.AlertDialog
import android.view.WindowManager

internal fun showRecoveryGuidance(host: Activity) {
    val dialog = AlertDialog.Builder(host).setTitle("Recovery options").setMessage(
        "Use the PIN or pattern for the lock shown. Previously enabled biometric recovery can replace that lock’s credential when its Keystore key is available. Unlock and credential recovery are separate settings.\n\n" +
        "Keep the current installation if you lose access. Uninstalling or clearing app data can destroy the local vault and its keys. Android or HyperOS credentials cannot reset a Nuvia lock.\n\n" +
        "To recover media from an earlier encrypted backup, set up an empty Private Vault on another device and restore with the key or passphrase for that backup. A backup restores only its contents. Nuvia cannot retrieve a lost backup key."
    ).setPositiveButton("Close", null).create()
    dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    dialog.show()
}
