package com.simplecraft.nuvia

import android.content.ContextWrapper
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class OrbitCredentialTest {
    @Test fun enrolledPinLengthAndExplicitVerificationAreIndependent() {
        ActivityScenario.launch(AppLockSettingsActivity::class.java).use { scenario ->
            scenario.onActivity { host ->
                val style = VaultStyle(host)
                var submissions = 0
                val unlock = VaultPinPad(host, style, 6, orbit = true) {
                    assertEquals(6, it.size)
                    it.fill('\u0000')
                    submissions++
                }
                repeat(5) { buttons(unlock).first { it.text == "1" }.performClick() }
                assertEquals(0, submissions)
                repeat(2) { buttons(unlock).first { it.text == "1" }.performClick() }
                assertEquals(1, submissions)
                unlock.clear()

                val enrollment = VaultPinPad(host, style, 4) {
                    assertEquals(4, it.size)
                    it.fill('\u0000')
                    submissions++
                }
                repeat(4) { buttons(enrollment).first { it.text == "1" }.performClick() }
                assertEquals(1, submissions)
                buttons(enrollment).first { it.text == host.getString(R.string.text_continue) }.performClick()
                assertEquals(2, submissions)
                enrollment.clear()
            }
        }
    }

    @Test fun cancelledPatternDoesNotSubmitAndACompletedGestureSubmitsOnce() {
        ActivityScenario.launch(AppLockSettingsActivity::class.java).use { scenario ->
            scenario.onActivity { host ->
                var submissions = 0
                val pad = VaultPatternPad(host, VaultStyle(host), hideTrail = false, orbit = true) {
                    assertEquals(4, it.size)
                    it.fill('\u0000')
                    submissions++
                }
                measure(pad, 720, 740)
                val board = pad.getChildAt(0)
                val time = android.os.SystemClock.uptimeMillis()
                fun point(action: Int, x: Int, y: Int) {
                    val event = MotionEvent.obtain(time, time, action, board.width * (x + .5f) / 3,
                        board.height * (y + .5f) / 3, 0)
                    try { board.dispatchTouchEvent(event) } finally { event.recycle() }
                }
                fun path(end: Int) {
                    point(MotionEvent.ACTION_DOWN, 0, 0)
                    point(MotionEvent.ACTION_MOVE, 1, 0)
                    point(MotionEvent.ACTION_MOVE, 2, 0)
                    point(MotionEvent.ACTION_MOVE, 2, 1)
                    assertEquals(0, submissions)
                    point(end, 2, 1)
                }
                path(MotionEvent.ACTION_CANCEL)
                assertEquals(0, submissions)
                path(MotionEvent.ACTION_UP)
                assertEquals(1, submissions)
                pad.clear()
            }
        }
    }

    @Test fun recoveryHasItsOwnTargetBelowBiometrics() {
        ActivityScenario.launch(AppLockSettingsActivity::class.java).use { scenario ->
            scenario.onActivity { host ->
                val style = VaultStyle(host)
                for (domain in listOf(SecurityDomain.APP_LOCK, SecurityDomain.PRIVATE_VAULT)) {
                    for (pattern in listOf(true, false)) {
                        val surface = CredentialSurface(host, style, domain, "Test", orbit = true)
                        if (!pattern) surface.addCredential(VaultPinPad(host, style, 6, orbit = true) {})
                        surface.addFooter({}, {}, pattern)
                        measure(surface, style.dp(320), style.dp(300))
                        val actions = surface.actions
                        val footer = actions.getChildAt(actions.childCount - 1) as ViewGroup
                        val recovery = footer.getChildAt(footer.childCount - 1)
                        assertTrue(recovery.height >= style.dp(48))
                        if (pattern) {
                            val fingerprint = footer.getChildAt(0)
                            assertTrue(fingerprint.height >= style.dp(48))
                            assertTrue(recovery.top - fingerprint.bottom >= style.dp(12))
                        } else assertTrue((footer.layoutParams as ViewGroup.MarginLayoutParams).topMargin >= style.dp(18))
                    }
                }
            }
        }
    }

    @Test fun exportSyntheticNativePreviewViews() {
        ActivityScenario.launch(AppLockSettingsActivity::class.java).use { scenario ->
            scenario.onActivity { host ->
                val directory = File(host.filesDir, "orbit-preview").apply { mkdirs() }
                val look = host.getSharedPreferences("orbit-preview-appearance", 0)
                val context = object : ContextWrapper(host) {
                    override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences =
                        if (name == "nuvia_preferences") look else super.getSharedPreferences(name, mode)
                }
                val cases = listOf(
                    Triple("light", SecurityDomain.APP_LOCK, VaultMethod.PIN4),
                    Triple("dark", SecurityDomain.APP_LOCK, VaultMethod.PATTERN),
                    Triple("amoled", SecurityDomain.PRIVATE_VAULT, VaultMethod.PIN4),
                    Triple("light", SecurityDomain.PRIVATE_VAULT, VaultMethod.PATTERN)
                )
                val density = host.resources.displayMetrics.density
                for ((appearance, domain, method) in cases) {
                    look.edit().putString("appearance", appearance).apply()
                    val style = VaultStyle(context)
                    val vault = domain == SecurityDomain.PRIVATE_VAULT
                    val pattern = method == VaultMethod.PATTERN
                    val surface = CredentialSurface(host, style, domain,
                        host.getString(if (vault) R.string.unlock_private_vault else R.string.unlock_nuvia),
                        if (pattern) host.getString(R.string.enrolled_pattern_instructions) else
                            host.getString(if (vault) R.string.vault_pin_instructions else R.string.app_lock_pin_instructions, method.digits),
                        orbit = true)
                    val pad = appCredentialInput(host, style, method, false, orbit = true) { it.fill('\u0000') }
                    surface.addCredential(pad)
                    surface.addFooter({}, {}, pattern)
                    if (vault && !pattern) surface.message(host.getString(R.string.pin_mismatch), error = true)
                    val width = (390 * density).toInt()
                    val height = (760 * density).toInt()
                    measure(surface, width, height)
                    val image = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    try {
                        surface.draw(Canvas(image))
                        File(directory, "$appearance-${domain.name.lowercase()}-${method.name.lowercase()}.png")
                            .outputStream().use { assertTrue(image.compress(Bitmap.CompressFormat.PNG, 100, it)) }
                    } finally { image.recycle() }
                }
            }
        }
    }

    private fun measure(view: View, width: Int, height: Int) {
        view.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY))
        view.layout(0, 0, width, height)
    }

    private fun buttons(view: View): Sequence<Button> = sequence {
        if (view is Button) yield(view)
        if (view is ViewGroup) for (index in 0 until view.childCount) yieldAll(buttons(view.getChildAt(index)))
    }
}
