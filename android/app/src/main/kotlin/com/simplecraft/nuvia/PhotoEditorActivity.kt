package com.simplecraft.nuvia

import android.animation.ValueAnimator
import android.app.Activity
import android.app.ActivityOptions
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.provider.MediaStore
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.WindowCompat
import java.io.DataInputStream
import java.io.IOException
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.roundToInt

/** Public still-image editor. The only writable URI is its own new pending MediaStore row. */
class PhotoEditorActivity : androidx.fragment.app.FragmentActivity() {
    override fun attachBaseContext(base: android.content.Context) = super.attachBaseContext(GalleryPreferences.localized(base))
    private val gate by lazy { AppLockGate(this, ::showEditor, ::conceal) }
    private val style by lazy { VaultStyle(this) }
    private val worker = Executors.newSingleThreadExecutor()
    private val store by lazy { MediaRepository(contentResolver, FavoriteStore.get(this)) }
    private var signal: CancellationSignal? = null
    private var preview: Bitmap? = null
    private var sourceSize: PhotoSize? = null
    private var active = false
    private var restoredCrop: Bundle? = null
    private var rotateMode = false
    private var presetLabel = getString(R.string.text_freeform)
    private val reducedMotion by lazy { NuviaVisualTheme.reducedMotion(this) }
    private lateinit var tools: LinearLayout
    private lateinit var modeLabel: TextView
    private lateinit var measure: TextView
    private lateinit var cropTool: Button
    private lateinit var rotateTool: Button
    private lateinit var uri: Uri
    private lateinit var identity: FavoriteIdentity
    private lateinit var crop: CropCanvas
    private lateinit var status: TextView
    private lateinit var save: View

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        restoredCrop = savedInstanceState?.getBundle("crop")
        rotateMode = savedInstanceState?.getBoolean("rotateMode") == true
        presetLabel = savedInstanceState?.getString("presetLabel") ?: getString(R.string.text_freeform)
        val input = intent.data
        if (input == null || GalleryBridge.mediaKind(input) != MediaKind.IMAGE) { finish(); return }
        uri = input
        identity = FavoriteIdentity(input.toString(), intent.longOrNull("added"), intent.longOrNull("generation"))
        WindowCompat.setDecorFitsSystemWindows(window, false)
        // Install an opaque, empty content view before asking Android to style the decor.
        setAdaptiveContentView(View(this).apply { setBackgroundColor(EDITOR_SURFACE) })
        style.applySystemBars(window)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        if (Build.VERSION.SDK_INT < 35) {
            window.statusBarColor = EDITOR_SURFACE
            window.navigationBarColor = EDITOR_TOOLS
        }
        if (Build.VERSION.SDK_INT >= 34) {
            overrideActivityTransition(Activity.OVERRIDE_TRANSITION_CLOSE,
                if (reducedMotion) 0 else R.anim.viewer_window_hold,
                if (reducedMotion) 0 else R.anim.editor_exit)
        }
        gate.create()
    }

    override fun onStart() { super.onStart(); if (!isFinishing) gate.start() }
    override fun onResume() {
        super.onResume()
        if (isFinishing) return
        active = true
        gate.resume()
        if (!gate.allowed) return
        if (!::crop.isInitialized || preview == null && signal?.isCanceled != false) {
            showEditor()
        } else if (preview != null && signal == null) {
            save.isEnabled = true
        }
    }
    override fun onPause() {
        active = false
        signal?.cancel()
        gate.pause()
        super.onPause()
    }
    override fun onStop() { gate.stop(); super.onStop() }
    override fun onSaveInstanceState(state: Bundle) {
        if (::crop.isInitialized) state.putBundle("crop", crop.saveState())
        state.putBoolean("rotateMode", rotateMode)
        state.putString("presetLabel", presetLabel)
        super.onSaveInstanceState(state)
    }

    override fun finish() {
        super.finish()
        if (Build.VERSION.SDK_INT < 34) {
            @Suppress("DEPRECATION")
            overridePendingTransition(if (reducedMotion) 0 else R.anim.viewer_window_hold,
                if (reducedMotion) 0 else R.anim.editor_exit)
        }
    }

    override fun onDestroy() {
        conceal()
        gate.destroy()
        worker.shutdownNow()
        super.onDestroy()
    }

    private fun conceal() {
        signal?.cancel()
        signal = null
        if (::crop.isInitialized) crop.bitmap = null
        preview?.recycle()
        preview = null
    }

    private fun showEditor() {
        if (!active || !gate.allowed || isFinishing) return
        val existing = preview
        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(EDITOR_SURFACE)
            applySecurityInsets()
        }
        val title = style.text(getString(R.string.copy_edit_photo), 14f, EDITOR_INK, true).apply {
            gravity = Gravity.CENTER
            isAccessibilityHeading = true
        }
        val stacked = resources.configuration.fontScale * style.factor > 1.36f
        if (stacked) controls.addView(title, LinearLayout.LayoutParams(-1, -2))
        controls.addView(LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPaddingRelative(style.dp(9), style.dp(3), style.dp(9), style.dp(4))
            addView(editorButton(getString(R.string.action_cancel), ::finish))
            if (!stacked) addView(title, LinearLayout.LayoutParams(0, -2, 1f))
            else addView(View(this@PhotoEditorActivity), LinearLayout.LayoutParams(0, 1, 1f))
            save = editorButton(getString(R.string.text_save_a_copy), ::saveCopy).apply {
                styleEditorButton(this, true)
                isEnabled = existing != null
            }
            addView(save)
        })
        val edit = if (::crop.isInitialized) crop.saveState() else restoredCrop
        restoredCrop = null
        crop = CropCanvas(this, reducedMotion, ::updateMeasure).apply {
            bitmap = existing
            showGuides = !rotateMode
            if (edit != null) restoreState(edit)
        }
        controls.addView(crop, LinearLayout.LayoutParams(-1, 0, 1f))
        status = style.text(if (existing == null) getString(R.string.text_opening_photo) else "", 12f, EDITOR_MUTED).apply {
            visibility = if (existing == null) View.VISIBLE else View.GONE
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            setPaddingRelative(style.dp(16), style.dp(4), style.dp(16), style.dp(5))
        }
        controls.addView(status)
        controls.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(EDITOR_TOOLS)
            setPadding(style.dp(10), style.dp(5), style.dp(10), style.dp(10))
            addView(LinearLayout(this@PhotoEditorActivity).apply {
                setPaddingRelative(style.dp(5), 0, style.dp(5), 0)
                modeLabel = style.text("", 11f, EDITOR_MUTED, true)
                measure = style.text("", 11f, EDITOR_MUTED, true)
                addView(modeLabel, LinearLayout.LayoutParams(0, -2, 1f))
                addView(measure)
            })
            addView(HorizontalScrollView(this@PhotoEditorActivity).apply {
                isHorizontalScrollBarEnabled = false
                isFillViewport = true
                tools = LinearLayout(this@PhotoEditorActivity).apply { gravity = Gravity.CENTER }
                addView(tools, android.widget.FrameLayout.LayoutParams(-2, -2))
            })
            addView(View(this@PhotoEditorActivity).apply { setBackgroundColor(0xff30333b.toInt()) },
                LinearLayout.LayoutParams(-1, style.dp(1)).apply { topMargin = style.dp(4); bottomMargin = style.dp(4) })
            addView(LinearLayout(this@PhotoEditorActivity).apply {
                gravity = Gravity.CENTER
                cropTool = editorButton(getString(R.string.text_crop), { changeTool(false) }, VaultGlyph.CROP)
                rotateTool = editorButton(getString(R.string.text_rotate), { changeTool(true) }, VaultGlyph.ROTATE_RIGHT)
                addView(cropTool, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = style.dp(8) })
                addView(rotateTool)
            })
        })
        updateTools()
        setAdaptiveContentView(controls)
        controls.requestApplyInsets()
        gate.contentChanged()
        if (existing == null) openPreview()
    }

    private fun styleEditorButton(button: Button, selected: Boolean) {
        button.isSelected = selected
        val ink = if (selected) EDITOR_ON else EDITOR_INK
        button.setTextColor(ink)
        button.compoundDrawableTintList = android.content.res.ColorStateList.valueOf(ink)
        button.background = style.flatRipple(if (selected) EDITOR_ACCENT else EDITOR_TOOLS, 10)
    }

    private fun editorButton(label: String, action: () -> Unit, glyph: VaultGlyph? = null) =
        style.button(label, click = action).apply {
            minWidth = style.dp(48)
            minimumWidth = style.dp(48)
            setPaddingRelative(style.dp(5), style.dp(2), style.dp(5), style.dp(2))
            textSize = 12f * style.factor
            styleEditorButton(this, false)
            if (glyph != null) {
                val drawable = glyph.drawable(style.dp(17))
                setCompoundDrawablesWithIntrinsicBounds(drawable, null, null, null)
                compoundDrawablePadding = style.dp(4)
            }
        }

    private fun changeTool(rotate: Boolean) {
        if (rotateMode == rotate) return
        rotateMode = rotate
        crop.showGuides = !rotate
        NuviaHaptics.perform(window.decorView)
        updateTools()
    }

    private fun updateTools() {
        tools.removeAllViews()
        if (rotateMode) {
            tools.addView(editorButton(getString(R.string.text_left_90), { turn(-1) }, VaultGlyph.ROTATE_LEFT))
            tools.addView(editorButton(getString(R.string.text_right_90), { turn(1) }, VaultGlyph.ROTATE_RIGHT))
            tools.addView(editorButton(getString(R.string.text_reset), { turn(-crop.turns) }))
        } else {
            for (label in listOf(getString(R.string.text_freeform), getString(R.string.text_original), "1:1", "4:3", "16:9", getString(R.string.text_reset))) {
                tools.addView(editorButton(label, { choosePreset(label) }).apply {
                    styleEditorButton(this, label == presetLabel)
                })
            }
        }
        styleEditorButton(cropTool, !rotateMode)
        styleEditorButton(rotateTool, rotateMode)
        modeLabel.text = if (rotateMode) getString(R.string.text_orientation) else getString(R.string.text_aspect_ratio)
        updateMeasure()
    }

    private fun choosePreset(label: String) {
        if (preview == null || signal != null) return
        presetLabel = if (label == getString(R.string.text_reset)) getString(R.string.text_freeform) else label
        crop.preset(when (label) {
            getString(R.string.text_original) -> crop.imageRatio()
            "1:1" -> 1f
            "4:3" -> 4f / 3f
            "16:9" -> 16f / 9f
            else -> null
        })
        NuviaHaptics.perform(window.decorView)
        updateTools()
    }

    private fun turn(step: Int) {
        if (preview == null || signal != null || step == 0) return
        // Restore the original orientation via the shortest rotation.
        crop.rotate(if (step == -3) 1 else step)
        NuviaHaptics.perform(window.decorView)
        updateMeasure()
    }

    private fun updateMeasure() {
        if (!::measure.isInitialized || !::crop.isInitialized) return
        val source = sourceSize
        measure.text = if (rotateMode) "${crop.turns * 90}°" else if (source != null && preview != null) {
            val width = if (crop.turns % 2 == 0) source.width else source.height
            val height = if (crop.turns % 2 == 0) source.height else source.width
            "${(width * crop.selection.width).roundToInt()} × ${(height * crop.selection.height).roundToInt()}"
        } else ""
    }

    private fun reportStatus(message: String) {
        status.text = message
        status.visibility = if (message.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun openPreview() {
        val operation = CancellationSignal()
        signal = operation
        worker.execute {
            val result = runCatching {
                verify(operation)
                var original: PhotoSize? = null
                val bitmap = decodePhoto(uri, 1536, 1_500_000, operation) { original = it }
                bitmap to requireNotNull(original)
            }
            runOnUiThread {
                if (signal !== operation || !active || !gate.allowed || isFinishing) {
                    result.getOrNull()?.first?.recycle()
                    if (signal === operation) signal = null
                    return@runOnUiThread
                }
                signal = null
                preview = result.getOrNull()?.first
                sourceSize = result.getOrNull()?.second
                crop.bitmap = preview
                save.isEnabled = preview != null
                updateMeasure()
                reportStatus(if (preview != null) "" else getString(R.string.text_this_photo_cannot_be_edited))
            }
        }
    }

    private fun verify(operation: CancellationSignal) {
        operation.throwIfCanceled()
        require(store.favoriteIdentity(uri, operation) == identity)
        require(canEditPhoto(contentResolver, uri))
    }

    private fun decodePhoto(source: Uri, edge: Int, pixels: Int, operation: CancellationSignal,
                            header: (PhotoSize) -> Unit = {}): Bitmap {
        val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(contentResolver, source)) { decoder, info, _ ->
            operation.throwIfCanceled()
            require(!info.isAnimated && info.mimeType in listOf("image/jpeg", "image/png"))
            val original = PhotoSize(info.size.width, info.size.height)
            header(original)
            val size = PhotoSampling.target(original, PhotoSize(edge, edge), edge, pixels)
            decoder.setTargetSize(size.width, size.height)
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        if (operation.isCanceled) {
            bitmap.recycle()
            operation.throwIfCanceled()
        }
        return bitmap
    }

    private fun saveCopy() {
        if (!active || !gate.allowed || preview == null || signal != null) return
        val bounds = sourceSize ?: return
        val operation = CancellationSignal()
        signal = operation
        val turns = crop.turns
        val selection = crop.selection.source(turns)
        save.isEnabled = false
        val color = preview?.colorSpace
        reportStatus(getString(R.string.text_saving_a_copy))
        worker.execute {
            val result = runCatching {
                verify(operation)
                val result = decodeEdit(selection, turns, bounds, color, operation)
                try { publishCopy(result, operation) } finally { result.recycle() }
            }
            runOnUiThread {
                if (signal !== operation) return@runOnUiThread
                signal = null
                if (!active || !gate.allowed || isFinishing) return@runOnUiThread
                val output = result.getOrNull()
                if (output != null) {
                    NuviaHaptics.perform(window.decorView, "confirm")
                    setResult(RESULT_OK, Intent().setData(output))
                    android.widget.Toast.makeText(this, getString(R.string.text_copy_saved_in_pictures_nuvia), android.widget.Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    NuviaHaptics.perform(window.decorView, "error")
                    reportStatus(getString(R.string.text_could_not_save_a_copy))
                    save.isEnabled = true
                }
            }
        }
    }

    private fun decodeEdit(selection: EditCrop, turns: Int, bounds: PhotoSize,
                           color: android.graphics.ColorSpace?, operation: CancellationSignal): Bitmap {
        val region = runCatching {
            contentResolver.openFileDescriptor(uri, "r", operation)?.let { PhotoRegion.open(it, bounds, color) }
        }.getOrNull()
        region?.use { decoder ->
            operation.throwIfCanceled()
            val raw = decoder.orientation.rawRect(PhotoRect(selection.left.toDouble(), selection.top.toDouble(),
                selection.right.toDouble(), selection.bottom.toDouble()))
            val tile = EditCrop(raw.left.toFloat(), raw.top.toFloat(), raw.right.toFloat(), raw.bottom.toFloat())
                .pixels(decoder.raw)
            val part = decoder.decode(tile, editSample(tile))
            if (part != null) {
                val matrix = Matrix()
                val from = floatArrayOf(0f, 0f, part.width.toFloat(), 0f, 0f, part.height.toFloat())
                val oriented = decoder.orientation.orientedSize(PhotoSize(part.width, part.height))
                val to = listOf(decoder.orientation.fromRaw(0.0, 0.0), decoder.orientation.fromRaw(1.0, 0.0),
                    decoder.orientation.fromRaw(0.0, 1.0)).flatMap {
                    listOf((it.x * oriented.width).toFloat(), (it.y * oriented.height).toFloat())
                }.toFloatArray()
                matrix.setPolyToPoly(from, 0, to, 0, 3)
                matrix.postRotate(turns * 90f)
                return transformCopy(part, PhotoTile(0, 0, part.width, part.height), matrix)
            }
        }

        // Providers and codecs without region decoding still get a bounded source decode.
        val original = decodePhoto(uri, 5120, 8_000_000, operation)
        return transformCopy(original, selection.pixels(PhotoSize(original.width, original.height)),
            Matrix().apply { postRotate(turns * 90f) })
    }

    private fun transformCopy(source: Bitmap, tile: PhotoTile, matrix: Matrix): Bitmap {
        var output: Bitmap? = null
        try {
            return Bitmap.createBitmap(source, tile.left, tile.top, tile.right - tile.left,
                tile.bottom - tile.top, matrix, true).also { output = it }
        } finally {
            if (output !== source) source.recycle()
        }
    }

    private fun publishCopy(bitmap: Bitmap, operation: CancellationSignal): Uri {
        verify(operation)
        val png = contentResolver.getType(uri) == "image/png"
        val type = if (png) "image/png" else "image/jpeg"
        val ext = if (png) "png" else "jpg"
        val destination = contentResolver.insert(MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
            ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "Nuvia edit ${System.currentTimeMillis()}.$ext")
                put(MediaStore.MediaColumns.MIME_TYPE, type)
                put(MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/Nuvia")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }) ?: throw IOException()
        var complete = false
        try {
            contentResolver.openOutputStream(destination)?.use { output ->
                if (!bitmap.compress(if (png) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG, 95, output)) {
                    throw IOException()
                }
            } ?: throw IOException()
            verify(operation)
            complete = contentResolver.update(destination, ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }, null, null) == 1
            if (!complete) throw IOException()
        } finally {
            if (!complete) runCatching { contentResolver.delete(destination, null, null) }
        }
        return destination
    }

    private fun Intent.longOrNull(key: String) = if (hasExtra(key)) getLongExtra(key, -1) else null

    companion object {
        private const val EDITOR_SURFACE = 0xff0c0d10.toInt()
        private const val EDITOR_TOOLS = 0xff14161b.toInt()
        private const val EDITOR_INK = 0xffeff1f5.toInt()
        private const val EDITOR_MUTED = 0xffbbc2ce.toInt()
        private const val EDITOR_ACCENT = 0xffe0e4ed.toInt()
        private const val EDITOR_ON = 0xff1b2028.toInt()

        @Suppress("DEPRECATION")
        internal fun open(activity: Activity, item: FavoriteIdentity, request: Int) {
            val reduce = NuviaVisualTheme.reducedMotion(activity)
            val transition = ActivityOptions.makeCustomAnimation(activity,
                if (reduce) 0 else R.anim.editor_enter, if (reduce) 0 else R.anim.viewer_window_hold)
            activity.startActivityForResult(launch(activity, item), request, transition.toBundle())
        }

        internal fun launch(context: Context, identity: FavoriteIdentity) = Intent(context, PhotoEditorActivity::class.java).apply {
            data = Uri.parse(identity.uri)
            identity.added?.let { putExtra("added", it) }
            identity.generation?.let { putExtra("generation", it) }
        }
    }
}

/** PNG is eligible only after checking that it is static, including on codecs that ignore APNG. */
internal fun canEditPhoto(resolver: android.content.ContentResolver, uri: Uri): Boolean = runCatching {
    when (resolver.getType(uri)) {
        "image/jpeg" -> true
        "image/png" -> resolver.openInputStream(uri)?.use { stream ->
            val data = DataInputStream(stream)
            if (data.readLong() != 0x89504e470d0a1a0aUL.toLong()) return@use false
            var remaining = 1_048_576L
            while (remaining > 8) {
                val length = data.readInt()
                val tag = data.readInt()
                if (length < 0) return@use false
                if (tag == 0x6163544c) return@use false // acTL
                if (tag == 0x49444154) return@use true // IDAT
                val skip = length.toLong() + 4
                if (skip > remaining - 8) return@use false
                var left = skip
                while (left > 0) {
                    val consumed = data.skip(left)
                    if (consumed == 0L) {
                        if (data.read() < 0) return@use false
                        left--
                    } else left -= consumed
                }
                remaining -= skip + 8
            }
            false
        } == true
        else -> false
    }
}.getOrDefault(false)

private class CropCanvas(context: Context, private val reduced: Boolean,
                         private val changed: () -> Unit) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val bounds = RectF()
    private val area = RectF()
    private val corners = FloatArray(8)
    private val imageRect = RectF()
    private val handles = android.graphics.Path()
    private var shownAngle = 0f
    private var drawnSelection = EditCrop()
    private var motion: ValueAnimator? = null
    var showGuides = true
        set(value) { field = value; invalidate() }
    var bitmap: Bitmap? = null
        set(value) { field = value; invalidate() }
    var turns = 0
        private set
    var selection = EditCrop()
        private set
    private var ratio: Float? = null
    private var drag = -1
    private var lastX = 0f
    private var lastY = 0f

    init {
        contentDescription = context.getString(R.string.copy_crop_preview)
        setBackgroundColor(0xff0c0d10.toInt())
        isFocusable = true
    }

    fun imageRatio(): Float {
        val image = bitmap ?: return 1f
        return if (turns % 2 == 0) image.width.toFloat() / image.height else image.height.toFloat() / image.width
    }

    fun preset(value: Float?) {
        ratio = value
        val from = drawnSelection
        selection = if (value == null) EditCrop() else EditCrop.centered(value, imageRatio())
        val target = selection
        animateCanvas(225L) { progress ->
            fun lerp(a: Float, b: Float) = a + (b - a) * progress
            drawnSelection = EditCrop(lerp(from.left, target.left), lerp(from.top, target.top),
                lerp(from.right, target.right), lerp(from.bottom, target.bottom))
            shownAngle = turns * 90f
        }
    }

    fun saveState() = Bundle().apply {
        putInt("turns", turns)
        putFloatArray("bounds", floatArrayOf(selection.left, selection.top, selection.right, selection.bottom))
        ratio?.let { putFloat("ratio", it) }
    }

    fun restoreState(state: Bundle) {
        turns = state.getInt("turns").mod(4)
        val values = state.getFloatArray("bounds")
        if (values != null && values.size == 4 && values.all { it in 0f..1f } &&
            values[0] < values[2] && values[1] < values[3]) {
            selection = EditCrop(values[0], values[1], values[2], values[3])
        }
        ratio = state.getFloat("ratio").takeIf { it.isFinite() && it > 0f }
        shownAngle = turns * 90f
        drawnSelection = selection
        invalidate()
    }

    fun rotate(step: Int) {
        val start = shownAngle
        val target = turns * 90f + step * 90f
        turns = (turns + step).mod(4)
        selection = selection.source(-step)
        drawnSelection = selection
        if (step % 2 != 0) ratio = ratio?.let { 1f / it }
        val adjusted = start + (target - start + 540f).mod(360f) - 180f
        val end = if (adjusted == start - 180f && step > 0) start + 180f else adjusted
        animateCanvas(275L) { progress -> shownAngle = start + (end - start) * progress }
    }

    private fun animateCanvas(duration: Long, draw: (Float) -> Unit) {
        motion?.cancel()
        changed()
        if (reduced) {
            draw(1f)
            invalidate()
        } else motion = ValueAnimator.ofFloat(0f, 1f).apply {
            this.duration = duration
            interpolator = NativeFluidMotion.closing()
            addUpdateListener { draw(it.animatedValue as Float); invalidate() }
            start()
        }
    }

    override fun onDetachedFromWindow() {
        motion?.end()
        motion = null
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        val image = bitmap ?: return
        if (width == 0 || height == 0 || image.isRecycled) return
        val pad = resources.displayMetrics.density * 23f
        val radians = Math.toRadians(shownAngle.toDouble())
        val c = abs(cos(radians)).toFloat()
        val sine = abs(sin(radians)).toFloat()
        val projectedWidth = image.width * c + image.height * sine
        val projectedHeight = image.width * sine + image.height * c
        val fit = minOf((width - pad * 2).coerceAtLeast(1f) / projectedWidth,
            (height - pad * 2).coerceAtLeast(1f) / projectedHeight)
        val span = projectedWidth * fit
        val tall = projectedHeight * fit
        bounds.set((width - span) / 2, (height - tall) / 2, (width + span) / 2, (height + tall) / 2)
        canvas.save()
        canvas.translate(bounds.centerX(), bounds.centerY())
        canvas.rotate(shownAngle)
        val halfWidth = image.width * fit / 2f
        val halfHeight = image.height * fit / 2f
        imageRect.set(-halfWidth, -halfHeight, halfWidth, halfHeight)
        paint.color = Color.WHITE
        canvas.drawBitmap(image, null, imageRect, paint)
        canvas.restore()
        if (!showGuides) return
        val crop = drawnSelection
        area.set(bounds.left + crop.left * span, bounds.top + crop.top * tall,
            bounds.left + crop.right * span, bounds.top + crop.bottom * tall)
        paint.color = 0x77000000
        canvas.save()
        canvas.clipOutRect(area)
        canvas.drawRect(bounds, paint)
        canvas.restore()
        val density = resources.displayMetrics.density
        paint.color = 0x70ffffff
        paint.strokeWidth = density
        for (part in 1..2) {
            val x = area.left + area.width() * part / 3
            val y = area.top + area.height() * part / 3
            canvas.drawLine(x, area.top, x, area.bottom, paint)
            canvas.drawLine(area.left, y, area.right, y, paint)
        }
        paint.color = Color.WHITE
        paint.style = Paint.Style.STROKE
        canvas.drawRect(area, paint)
        corners[0] = area.left; corners[1] = area.top
        corners[2] = area.right; corners[3] = area.top
        corners[4] = area.left; corners[5] = area.bottom
        corners[6] = area.right; corners[7] = area.bottom
        paint.strokeWidth = density * 2.5f
        val length = minOf(13 * density, area.width() / 3, area.height() / 3)
        handles.rewind()
        for (i in 0..3) {
            val x = corners[i * 2]
            val y = corners[i * 2 + 1]
            handles.moveTo(x + if (i % 2 == 0) length else -length, y)
            handles.lineTo(x, y)
            handles.lineTo(x, y + if (i < 2) length else -length)
        }
        canvas.drawPath(handles, paint)
        paint.style = Paint.Style.FILL
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!showGuides || bitmap == null || bounds.width() <= 0 || bounds.height() <= 0) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                motion?.end()
                val reach = resources.displayMetrics.density * 24
                drag = (0..3).firstOrNull { abs(corners[it * 2] - event.x) < reach &&
                    abs(corners[it * 2 + 1] - event.y) < reach } ?: if (area.contains(event.x, event.y)) 4 else -1
                if (drag < 0) return false
                lastX = event.x; lastY = event.y
            }
            MotionEvent.ACTION_MOVE -> if (drag >= 0) {
                if (drag == 4) {
                    selection = selection.move((event.x - lastX) / bounds.width(), (event.y - lastY) / bounds.height())
                } else resize((event.x - bounds.left) / bounds.width(), (event.y - bounds.top) / bounds.height())
                lastX = event.x; lastY = event.y
                drawnSelection = selection
                changed()
                invalidate()
            }
            MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_UP -> drag = -1
        }
        return true
    }

    override fun onKeyDown(keyCode: Int, event: android.view.KeyEvent): Boolean {
        if (!showGuides || bitmap == null) return super.onKeyDown(keyCode, event)
        val dx = when (keyCode) {
            android.view.KeyEvent.KEYCODE_DPAD_LEFT -> -.02f
            android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> .02f
            else -> 0f
        }
        val dy = when (keyCode) {
            android.view.KeyEvent.KEYCODE_DPAD_UP -> -.02f
            android.view.KeyEvent.KEYCODE_DPAD_DOWN -> .02f
            else -> 0f
        }
        if (dx == 0f && dy == 0f) return super.onKeyDown(keyCode, event)
        motion?.end()
        if (event.isShiftPressed) {
            drag = 3
            resize(selection.right + dx, selection.bottom + dy)
            drag = -1
        } else selection = selection.move(dx, dy)
        drawnSelection = selection
        changed()
        invalidate()
        return true
    }

    private fun resize(x: Float, y: Float) {
        val fromRight = drag % 2 == 1
        val fromBottom = drag >= 2
        val fixedX = if (fromRight) selection.left else selection.right
        val fixedY = if (fromBottom) selection.top else selection.bottom
        val sx = if (fromRight) 1 else -1
        val sy = if (fromBottom) 1 else -1
        val maxW = if (fromRight) 1 - fixedX else fixedX
        val maxH = if (fromBottom) 1 - fixedY else fixedY
        val aspect = ratio?.div(imageRatio())
        var w = ((x - fixedX) * sx).coerceIn(minOf(.04f, maxW), maxW)
        var h = ((y - fixedY) * sy).coerceIn(minOf(.04f, maxH), maxH)
        if (aspect != null) {
            w = minOf(maxOf(w, h * aspect), maxW, maxH * aspect)
            h = w / aspect
        }
        val movingX = fixedX + w * sx
        val movingY = fixedY + h * sy
        selection = EditCrop(minOf(fixedX, movingX), minOf(fixedY, movingY),
            maxOf(fixedX, movingX), maxOf(fixedY, movingY))
    }
}
