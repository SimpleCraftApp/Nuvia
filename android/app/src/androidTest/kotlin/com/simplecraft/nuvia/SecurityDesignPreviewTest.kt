package com.simplecraft.nuvia

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.os.ParcelFileDescriptor
import android.view.View
import android.widget.LinearLayout
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Renders synthetic layouts offscreen. It never opens a vault, changes a secure window or renders a real secret. */
@RunWith(AndroidJUnit4::class)
class SecurityDesignPreviewTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val target get() = instrumentation.targetContext
    private val fixturePrefs = "nuvia-isolated-security-previews"

    @Test fun renderSyntheticNativeSecuritySurfaces() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("captureSecurity") == "true")
        fun row(title: String, value: String?, glyph: VaultGlyph) = Triple(title, value, glyph)
        fun capture(name: String, appearance: String, title: String, subtitle: String? = null,
                    content: LinearLayout.(VaultStyle, Context) -> Unit) {
            val prefs = target.getSharedPreferences(fixturePrefs, Context.MODE_PRIVATE)
            prefs.edit().putString("appearance", appearance).commit()
            val context = object : ContextWrapper(target) {
                override fun getSharedPreferences(name: String, mode: Int): SharedPreferences =
                    if (name == "nuvia_preferences") prefs else super.getSharedPreferences(name, mode)
            }
            lateinit var bitmap: Bitmap
            instrumentation.runOnMainSync {
                val style = VaultStyle(context)
                val root = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    setBackgroundColor(style.surface)
                    setPadding(style.dp(16), style.dp(34), style.dp(16), style.dp(16))
                    addView(style.text(title, 27f, strong = true).apply { letterSpacing = -.01f })
                    if (subtitle != null) addView(style.text(subtitle, 14f, style.secondary).apply {
                        setPadding(0, style.dp(6), 0, style.dp(10))
                    })
                    content(style, context)
                }
                val width = style.dp(360)
                val height = style.dp(720)
                root.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY))
                root.layout(0, 0, width, height)
                bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                root.draw(Canvas(bitmap))
            }
            try {
                val pipes = instrumentation.uiAutomation.executeShellCommandRw("dd of=/data/local/tmp/nuvia-security-$name.png")
                ParcelFileDescriptor.AutoCloseInputStream(pipes[0]).use { stdout ->
                    ParcelFileDescriptor.AutoCloseOutputStream(pipes[1]).use { input ->
                        assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, input))
                    }
                    assertEquals(-1, stdout.read())
                }
            } finally { bitmap.recycle() }
        }

        fun LinearLayout.rows(style: VaultStyle, vararg rows: Triple<String, String?, VaultGlyph>) {
            for ((title, detail, glyph) in rows) addView(style.setting(title, detail, glyph) {})
        }

        try {
            capture("app-lock-pin", "dark", "Unlock Nuvia", "Enter your App Lock PIN.") { style, context ->
                addView(VaultPinPad(context, style, 6) {}, LinearLayout.LayoutParams(-1, -2))
                rows(style, row("Use biometrics", null, VaultGlyph.SHIELD), row("Forgot PIN?", null, VaultGlyph.KEY))
            }
            capture("app-lock-pattern", "light", "Create pattern", "Choose a pattern you use only in Nuvia.") { style, context ->
                addView(VaultPatternPad(context, style, false) {}, LinearLayout.LayoutParams(-1, -2))
                addView(style.button("Cancel") {})
            }
            capture("vault-authentication", "amoled", "Unlock Private Vault", "Enter your Nuvia PIN.") { style, context ->
                addView(VaultPinPad(context, style, 4) {}, LinearLayout.LayoutParams(-1, -2))
                rows(style, row("Use biometrics", null, VaultGlyph.SHIELD), row("Forgot PIN?", null, VaultGlyph.KEY))
            }
            capture("forgot-credential", "dark", "Forgot PIN?",
                "Use your enrolled strong biometrics, then choose a new credential for this lock.") { style, _ ->
                addView(style.button("Authenticate with biometrics", true) {})
                addView(style.button("Back to unlock") {})
            }
            capture("vault-settings", "dark", "Private Vault") { style, _ ->
                addView(style.groupHeading("Access"))
                rows(style, row("Entrance method", "Folder", VaultGlyph.VAULT),
                    row("Change PIN or pattern", "Current method: 6-digit PIN", VaultGlyph.KEY),
                    row("Biometric unlock & recovery", "Credential recovery enabled", VaultGlyph.SHIELD))
                addView(style.groupHeading("Protection"))
                rows(style, row("Automatic locking", "Immediately", VaultGlyph.CLOCK),
                    row("Screenshot protection", "On", VaultGlyph.SHIELD))
                addView(style.groupHeading("Important information"))
                addView(style.infoPanel("Keep your vault credential safe",
                    "Enable recovery before losing your PIN or pattern. Biometric enrollment changes may invalidate recovery."))
                addView(style.groupHeading("Keep your memories protected"))
                rows(style, row("Go to Encrypted Backup", null, VaultGlyph.VAULT))
            }
            capture("app-lock-settings", "light", "App Lock") { style, _ ->
                addView(style.groupHeading("Access"))
                rows(style, row("Change PIN or pattern", "Current method: 6-digit PIN", VaultGlyph.KEY),
                    row("Biometric unlock & recovery", "Manage biometric access", VaultGlyph.SHIELD))
                addView(style.groupHeading("Protection"))
                rows(style, row("Automatic locking", "Immediately", VaultGlyph.CLOCK),
                    row("Recent-app preview protection", "On", VaultGlyph.SHIELD))
                addView(style.button("Disable App Lock") {})
                addView(style.groupHeading("Important information"))
                addView(style.infoPanel("Keep your App Lock credential safe", "Private Vault uses its own credential and biometric authorization."))
            }
            capture("encrypted-backup", "amoled", "Encrypted Backup") { style, _ ->
                addView(style.groupHeading("Backup status"))
                addView(style.infoPanel("Created and verified", "Example · Nov 28, 2026\nNo vault changes recorded."))
                addView(style.groupHeading("Backup & transfer"))
                rows(style, row("Create encrypted backup", "Protect a new file with a passphrase", VaultGlyph.UPLOAD),
                    row("Recovery key", "Generate a key for a new encrypted backup", VaultGlyph.KEY),
                    row("Verify backup", null, VaultGlyph.CHECK),
                    row("Restore encrypted backup", null, VaultGlyph.DOWNLOAD),
                    row("Transfer to another device", null, VaultGlyph.ARROW))
                addView(style.groupHeading("Important information"))
                addView(style.infoPanel("Keep the file and its key separate", "Store the encrypted backup and its recovery secret outside Nuvia."))
            }
            capture("recovery-key", "light", "Save your recovery key",
                "This key protects this new backup. Save it outside Nuvia before continuing.") { style, context ->
                addView(style.infoPanel("Recovery key", "•••• •••••••• ••••••••"))
                addView(style.button("Reveal key") {})
                addView(style.button("Copy recovery key") {})
                addView(android.widget.CheckBox(context).apply { text = "I saved the key outside Nuvia" })
                addView(style.button("Create encrypted backup", true) {})
                addView(style.button("Cancel") {})
            }
            capture("restore-backup", "dark", "Restore encrypted backup",
                "Enter the recovery key saved for this backup. Restore requires an empty destination vault.") { style, context ->
                addView(android.widget.EditText(context).apply {
                    hint = "Recovery key"
                    setHintTextColor(style.secondary)
                    setTextColor(style.ink)
                    inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
                })
                addView(style.button("Restore encrypted backup", true) {})
                addView(style.button("Cancel") {})
            }
            for ((name, albums) in listOf("vault-photos" to false, "vault-albums" to true)) {
                capture(name, "amoled", "Private Vault") { style, context ->
                    val actionRow = LinearLayout(context)
                    for ((glyph, label) in listOf(VaultGlyph.SEARCH to "Search", VaultGlyph.ADD to "Import",
                        VaultGlyph.MORE to "More options", VaultGlyph.LOCK to "Lock vault")) {
                        actionRow.addView(glyph.view(context, style.accent).apply {
                            contentDescription = label
                            background = style.panel(radius = 15)
                        }, LinearLayout.LayoutParams(style.dp(48), style.dp(48)).apply { marginEnd = style.dp(6) })
                    }
                    addView(actionRow, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = style.dp(12) })
                    val tileRows = if (albums) 2 else 3
                    repeat(tileRows) { tileRow ->
                        addView(LinearLayout(context).apply {
                            repeat(if (albums) 2 else 3) { tile ->
                                val offset = tileRow * 3 + tile
                                addView(object : View(context) {
                                    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
                                    override fun onDraw(canvas: Canvas) {
                                        val colors = intArrayOf(0xff283c55.toInt(), 0xff487467.toInt(), 0xffb88d6f.toInt())
                                        paint.shader = LinearGradient(0f, 0f, width.toFloat(), height.toFloat(),
                                            colors[offset % 3], colors[(offset + 1) % 3], Shader.TileMode.CLAMP)
                                        canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), style.dp(9).toFloat(),
                                            style.dp(9).toFloat(), paint)
                                    }
                                }, LinearLayout.LayoutParams(0, style.dp(if (albums) 132 else 98), 1f).apply {
                                    marginEnd = style.dp(if (albums) 8 else 3)
                                    bottomMargin = style.dp(if (albums) 8 else 3)
                                })
                            }
                        })
                    }
                    addView(View(context), LinearLayout.LayoutParams(1, 0, 1f))
                    addView(LinearLayout(context).apply {
                        background = style.panel(radius = 22)
                        addView(style.button("Photos", !albums) {}, LinearLayout.LayoutParams(0, -2, 1f))
                        addView(style.button("Albums", albums) {}, LinearLayout.LayoutParams(0, -2, 1f))
                    })
                }
            }
        } finally { target.deleteSharedPreferences(fixturePrefs) }
    }
}
