package com.aylinlabs.nuvia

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
import android.os.Bundle
import android.os.CancellationSignal
import android.provider.MediaStore
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.WindowCompat
import java.io.DataInputStream
import java.io.IOException
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor

/** Public still-image editor. The only writable URI is its own new pending MediaStore row. */
class PhotoEditorActivity : androidx.fragment.app.FragmentActivity() {
    private val gate by lazy { AppLockGate(this, ::showEditor, ::conceal) }
    private val style by lazy { VaultStyle(this) }
    private val worker = Executors.newSingleThreadExecutor()
    private val store by lazy { MediaRepository(contentResolver, FavoriteStore.get(this)) }
    private var signal: CancellationSignal? = null
    private var preview: Bitmap? = null
    private var active = false
    private var restoredCrop: Bundle? = null
    private lateinit var uri: Uri
    private lateinit var identity: FavoriteIdentity
    private lateinit var crop: CropCanvas
    private lateinit var status: TextView
    private lateinit var save: View

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        restoredCrop = savedInstanceState?.getBundle("crop")
        val input = intent.data
        if (input == null || GalleryBridge.mediaKind(input) != MediaKind.IMAGE) { finish(); return }
        uri = input
        identity = FavoriteIdentity(input.toString(), intent.longOrNull("added"), intent.longOrNull("generation"))
        WindowCompat.setDecorFitsSystemWindows(window, false)
        // Install an opaque, empty content view before asking Android to style the decor.
        setContentView(View(this).apply { setBackgroundColor(style.surface) })
        style.applySystemBars(window)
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
        super.onSaveInstanceState(state)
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
            setBackgroundColor(style.surface)
            applySecurityInsets()
        }
        controls.addView(LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(style.backButton(this@PhotoEditorActivity, ::finish))
            addView(style.text("Edit photo", 24f, strong = true),
                LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = style.uiDp(8) })
            save = style.button("Save a copy", emphasized = true, click = ::saveCopy).apply { isEnabled = existing != null }
            addView(save)
        }, LinearLayout.LayoutParams(-1, -2).apply { setMargins(style.uiDp(10), style.uiDp(8), style.uiDp(12), style.uiDp(6)) })
        val edit = if (::crop.isInitialized) crop.saveState() else restoredCrop
        restoredCrop = null
        crop = CropCanvas(this).apply {
            bitmap = existing
            if (edit != null) restoreState(edit)
        }
        controls.addView(crop, LinearLayout.LayoutParams(-1, 0, 1f))
        status = style.text(if (existing == null) "Opening photo…" else "Drag a corner to crop.", 13f, style.secondary).apply {
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            setPadding(style.uiDp(14), style.uiDp(5), style.uiDp(14), style.uiDp(5))
        }
        controls.addView(status)
        fun row(actions: List<Pair<String, () -> Unit>>) {
            controls.addView(HorizontalScrollView(this).apply {
                isHorizontalScrollBarEnabled = false
                addView(LinearLayout(this@PhotoEditorActivity).apply {
                    setPadding(style.uiDp(10), style.uiDp(4), style.uiDp(10), style.uiDp(6))
                    actions.forEach { (label, invoke) ->
                        addView(style.button(label) { if (preview != null && signal == null) invoke() },
                            LinearLayout.LayoutParams(-2, -2).apply { marginEnd = style.uiDp(8) })
                    }
                })
            })
        }
        row(listOf("Freeform" to { crop.preset(null) }, "Original ratio" to { crop.preset(crop.imageRatio()) },
            "1:1" to { crop.preset(1f) }, "4:3" to { crop.preset(4f / 3) }, "16:9" to { crop.preset(16f / 9) }))
        row(listOf("Rotate left" to { crop.rotate(-1) }, "Rotate right" to { crop.rotate(1) },
            "Reset rotation" to { crop.rotate(-crop.turns) }, "Reset crop" to { crop.preset(null) },
            "Cancel" to ::finish))
        setContentView(controls)
        controls.requestApplyInsets()
        gate.contentChanged()
        if (existing == null) openPreview()
    }

    private fun openPreview() {
        val operation = CancellationSignal()
        signal = operation
        worker.execute {
            val result = runCatching {
                verify(operation)
                decodePhoto(uri, 1536, 1_500_000, operation)
            }
            runOnUiThread {
                if (signal !== operation || !active || !gate.allowed || isFinishing) {
                    result.getOrNull()?.recycle()
                    if (signal === operation) signal = null
                    return@runOnUiThread
                }
                signal = null
                preview = result.getOrNull()
                crop.bitmap = preview
                save.isEnabled = preview != null
                status.text = if (preview != null) "Drag a corner to crop." else "This photo cannot be edited."
            }
        }
    }

    private fun verify(operation: CancellationSignal) {
        operation.throwIfCanceled()
        require(store.favoriteIdentity(uri, operation) == identity)
        require(canEditPhoto(contentResolver, uri))
    }

    private fun decodePhoto(source: Uri, edge: Int, pixels: Int, operation: CancellationSignal): Bitmap {
        val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(contentResolver, source)) { decoder, info, _ ->
            operation.throwIfCanceled()
            require(!info.isAnimated && info.mimeType in listOf("image/jpeg", "image/png"))
            val original = PhotoSize(info.size.width, info.size.height)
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
        val operation = CancellationSignal()
        signal = operation
        val turns = crop.turns
        val selection = crop.selection.source(turns)
        save.isEnabled = false
        status.text = "Saving a copy…"
        worker.execute {
            val result = runCatching {
                verify(operation)
                val original = decodePhoto(uri, 5120, 8_000_000, operation)
                try {
                    val left = floor(selection.left * original.width).toInt().coerceIn(0, original.width - 1)
                    val top = floor(selection.top * original.height).toInt().coerceIn(0, original.height - 1)
                    val right = ceil(selection.right * original.width).toInt().coerceIn(left + 1, original.width)
                    val bottom = ceil(selection.bottom * original.height).toInt().coerceIn(top + 1, original.height)
                    val result = Bitmap.createBitmap(original, left, top, right - left, bottom - top,
                        Matrix().apply { postRotate(turns * 90f) }, true)
                    try { publishCopy(result, operation) }
                    finally { if (result !== original) result.recycle() }
                } finally { original.recycle() }
            }
            runOnUiThread {
                if (signal !== operation) return@runOnUiThread
                signal = null
                if (!active || !gate.allowed || isFinishing) return@runOnUiThread
                val output = result.getOrNull()
                if (output != null) {
                    NuviaHaptics.perform(window.decorView, "confirm")
                    setResult(RESULT_OK, Intent().setData(output))
                    android.widget.Toast.makeText(this, "Copy saved in Pictures/Nuvia.", android.widget.Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    NuviaHaptics.perform(window.decorView, "error")
                    status.text = "Could not save a copy."
                    save.isEnabled = true
                }
            }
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

private class CropCanvas(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val bounds = RectF()
    private val area = RectF()
    private val corners = FloatArray(8)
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
        contentDescription = "Crop preview"
        setBackgroundColor(Color.BLACK)
    }

    fun imageRatio(): Float {
        val image = bitmap ?: return 1f
        return if (turns % 2 == 0) image.width.toFloat() / image.height else image.height.toFloat() / image.width
    }

    fun preset(value: Float?) {
        ratio = value
        selection = if (value == null) EditCrop() else EditCrop.centered(value, imageRatio())
        invalidate()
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
    }

    fun rotate(step: Int) {
        turns = (turns + step).mod(4)
        selection = selection.source(-step)
        if (step % 2 != 0) ratio = ratio?.let { 1f / it }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val image = bitmap ?: return
        if (width == 0 || height == 0 || image.isRecycled) return
        val aspect = imageRatio()
        val span = minOf(width.toFloat(), height * aspect)
        val tall = span / aspect
        bounds.set((width - span) / 2, (height - tall) / 2, (width + span) / 2, (height + tall) / 2)
        canvas.save()
        canvas.translate(bounds.centerX(), bounds.centerY())
        canvas.rotate(turns * 90f)
        val pictureWidth = if (turns % 2 == 0) span else tall
        val pictureHeight = if (turns % 2 == 0) tall else span
        paint.color = Color.WHITE
        canvas.drawBitmap(image, null, RectF(-pictureWidth / 2, -pictureHeight / 2, pictureWidth / 2, pictureHeight / 2), paint)
        canvas.restore()
        area.set(bounds.left + selection.left * span, bounds.top + selection.top * tall,
            bounds.left + selection.right * span, bounds.top + selection.bottom * tall)
        paint.color = 0xae000000.toInt()
        canvas.save()
        canvas.clipOutRect(area)
        canvas.drawRect(bounds, paint)
        canvas.restore()
        paint.color = Color.WHITE
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = resources.displayMetrics.density * 1.5f
        canvas.drawRect(area, paint)
        paint.style = Paint.Style.FILL
        val r = resources.displayMetrics.density * 4f
        val points = floatArrayOf(area.left, area.top, area.right, area.top, area.left, area.bottom, area.right, area.bottom)
        points.copyInto(corners)
        for (i in 0..3) canvas.drawCircle(corners[i * 2], corners[i * 2 + 1], r, paint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (bitmap == null || bounds.width() <= 0 || bounds.height() <= 0) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val reach = resources.displayMetrics.density * 28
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
                invalidate()
            }
            MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_UP -> drag = -1
        }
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
