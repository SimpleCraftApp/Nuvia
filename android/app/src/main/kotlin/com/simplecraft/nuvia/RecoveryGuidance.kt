package com.simplecraft.nuvia

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.Window
import android.view.WindowManager

internal fun showRecoveryGuidance(host: Activity) {
    val dialog = Dialog(host)
    dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
    val style = VaultStyle(host)
    val panel = v4Confirmation(host, host.getString(R.string.recovery_options),
        host.getString(R.string.recovery_guidance_body), VaultGlyph.KEY, host.getString(R.string.action_close), cancelLabel = null, cancel = dialog::dismiss, confirm = dialog::dismiss)
    panel.background = style.panel(style.raised, 24)
    panel.clipToOutline = true
    dialog.setContentView(panel)
    dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
    dialog.show()
    dialog.fitAdaptivePane(host, null, style.dp(460), style.dp(32))
}
