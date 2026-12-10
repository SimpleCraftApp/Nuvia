package com.simplecraft.nuvia

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View
import androidx.core.graphics.PathParser

internal enum class VaultGlyph(private val shape: String) {
    KEY("M14,6 A4,4 0,1 1,18,10 L13,15 L10,15 L10,18 L6,18 L6,14 L14,6 M17,7 L17.1,7"),
    PIN("M7,5 H7.1 M12,5 H12.1 M17,5 H17.1 M7,10 H7.1 M12,10 H12.1 M17,10 H17.1 M7,15 H7.1 M12,15 H12.1 M17,15 H17.1 M12,20 H12.1"),
    PATTERN("M5,5 H5.1 M12,5 H12.1 M19,5 H19.1 M5,12 H5.1 M12,12 H12.1 M19,12 H19.1 M5,19 H5.1 M12,19 H12.1 M19,19 H19.1 M5,5 L12,12 L19,5"),
    SHARE("M8,12 L16,7 M8,12 L16,17 M8,12 A2,2 0,1 1,4,12 A2,2 0,1 1,8,12 M20,6 A2,2 0,1 1,16,6 A2,2 0,1 1,20,6 M20,18 A2,2 0,1 1,16,18 A2,2 0,1 1,20,18"),
    DELETE("M4,7 H20 M9,7 V4 H15 V7 M6,7 L7,20 H17 L18,7 M10,10 V17 M14,10 V17"),
    SHIELD("M12,3 L19,6 V11 C19,16 16,19 12,21 C8,19 5,16 5,11 V6 Z"),
    LOCK("M7,11 V8 A5,5 0,0 1,17,8 V11 M5,11 H19 V21 H5 Z M12,15 V17"),
    CLOCK("M12,3 A9,9 0,1 1,11.9,3 M12,7 V12 L15,14"),
    VAULT("M4,5 H20 V19 H4 Z M8,9 H16 V15 H8 Z M12,10 V14 M10,12 H14"),
    CROP("M6,3 V18 H21 M3,6 H18 V21"),
    ROTATE_LEFT("M4,10 H9 M4,10 L8,5 M4,10 A8,8 0,1 1,8,19"),
    ROTATE_RIGHT("M20,10 H15 M20,10 L16,5 M20,10 A8,8 0,1 0,16,19"),
    ADD("M12,5 V19 M5,12 H19"),
    COPY("M9,9 H20 V20 H9 Z M5,15 V6 Q5,4 7,4 H16"),
    MOVE("M4,12 H19 M13,6 L19,12 L13,18"),
    FAVORITE("M12,20 L4.8,12.8 C0,8 6.3,2.5 12,8 C17.7,2.5 24,8 19.2,12.8 Z"),
    INFO("M12,3 A9,9 0,1 1,11.9,3 M12,11 V16 M12,8 H12.1"),
    UPLOAD("M12,16 V4 M7,9 L12,4 L17,9 M5,16 V20 H19 V16"),
    DOWNLOAD("M12,4 V16 M7,11 L12,16 L17,11 M5,16 V20 H19 V16"),
    CHECK("M5,12 L10,17 L19,7"),
    ARROW("M6,18 L18,6 M9,6 H18 V15"),
    MORE("M5,12 H5.1 M12,12 H12.1 M19,12 H19.1"),
    MORE_VERTICAL("M12,5 H12.1 M12,12 H12.1 M12,19 H12.1"),
    EDIT("M5,16 L5,20 H9 L20,9 L16,5 L5,16 M14,7 L18,11"),
    SEARCH("M10,4 A6,6 0,1 1,9.9,4 M14,14 L20,20"),
    SORT("M5,6 H19 M5,12 H15 M5,18 H11"),
    PREVIOUS("M18,5 L9,12 L18,19 M6,5 V19"),
    NEXT("M6,5 L15,12 L6,19 M18,5 V19"),
    ASPECT("M3,5 H21 V19 H3 Z M6,12 V8 H10 M14,16 H18 V12"),
    SCREEN_PORTRAIT("M7,3 H17 V21 H7 Z M11,18 H13"),
    SCREEN_LANDSCAPE("M3,7 H21 V17 H3 Z M18,11 V13"),
    BRIGHTNESS("M12,8 A4,4 0,1 1,11.9,8 M12,2 V5 M12,19 V22 M2,12 H5 M19,12 H22 M5,5 L7,7 M17,17 L19,19 M5,19 L7,17 M17,7 L19,5"),
    VOLUME("M3,9 H7 L12,5 V19 L7,15 H3 Z M15,9 Q18,12 15,15 M18,6 Q23,12 18,18"),
    VOLUME_MUTED("M3,9 H7 L12,5 V19 L7,15 H3 Z M16,9 L21,15 M21,9 L16,15"),
    REPEAT("M19,8 H7 Q4,8 4,11 M16,5 L19,8 L16,11 M5,16 H17 Q20,16 20,13 M8,13 L5,16 L8,19"),
    REWIND("M5,8 L3,5 M3,5 V10 H8 M3,10 A8,8 0,1 1,5 18 M9,12 L10,11 V17 M13,12 Q15,10 17,12 V16 Q15,18 13,16 Z"),
    FORWARD("M19,8 L21,5 M21,5 V10 H16 M21,10 A8,8 0,1 0,19 18 M8,12 L9,11 V17 M12,12 Q14,10 16,12 V16 Q14,18 12,16 Z"),
    SUBTITLES("M3,6 H21 V18 H3 Z M6,11 H11 M13,11 H18 M6,14 H9 M11,14 H18"),
    CHEVRON("M9,5 L16,12 L9,19"),
    BACK("M15,5 L8,12 L15,19 M8,12 H21"),
    CLOSE("M6,6 L18,18 M18,6 L6,18"),
    FINGERPRINT("M3 11a9 9 0 0 1 18-1m-1 4c0 3-.6 5-1.5 7M6 13v-2a6 6 0 0 1 12 0v3c0 3-.6 5-2 8M4 15c0 2-.4 3-1 4m4 1a14 14 0 0 0 2-7v-2a3 3 0 1 1 6 0v3c0 3-.8 6-2 8m-2-2a19 19 0 0 0 1-8"),
    BACKSPACE("M9,5 H21 V19 H9 L2,12 Z M12,9 L17,15 M17,9 L12,15"),
    PHOTOS("M6,4 H18 Q21,4 21,7 V17 Q21,20 18,20 H6 Q3,20 3,17 V7 Q3,4 6,4 Z M4,16 L9,11 L13,15 L17,10 L20,15 M16.35,8 A1.35,1.35 0,1 1,13.65,8 A1.35,1.35 0,1 1,16.35,8"),
    ALBUMS("M6,6 H18 Q21.5,6 21.5,9.5 V17.5 Q21.5,21 18,21 H6 Q2.5,21 2.5,17.5 V9.5 Q2.5,6 6,6 Z M6,2.8 H18");

    fun drawable(size: Int): android.graphics.drawable.Drawable {
        val path = requireNotNull(PathParser.createPathFromPathData(shape))
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 1.8f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        return object : android.graphics.drawable.Drawable() {
            override fun getIntrinsicWidth() = size
            override fun getIntrinsicHeight() = size
            override fun draw(canvas: Canvas) {
                val checkpoint = canvas.save()
                canvas.translate(bounds.left.toFloat(), bounds.top.toFloat())
                canvas.scale(bounds.width() / 24f, bounds.height() / 24f)
                canvas.drawPath(path, line)
                canvas.restoreToCount(checkpoint)
            }
            override fun setAlpha(alpha: Int) { line.alpha = alpha }
            override fun setColorFilter(filter: android.graphics.ColorFilter?) { line.colorFilter = filter }
            @Deprecated("Required Drawable API")
            override fun getOpacity() = android.graphics.PixelFormat.TRANSLUCENT
        }
    }

    fun view(context: Context, color: Int, size: Int = 22): View {
        val shape = requireNotNull(PathParser.createPathFromPathData(this.shape))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = if (this@VaultGlyph == MORE_VERTICAL) 3.3f else 1.7f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        return object : View(context) {
            override fun onDraw(canvas: Canvas) {
                val edge = minOf(width.toFloat(), height.toFloat(), size * resources.displayMetrics.density)
                canvas.save()
                canvas.translate((width - edge) / 2f, (height - edge) / 2f)
                canvas.scale(edge / 24f, edge / 24f)
                canvas.drawPath(shape, paint)
                canvas.restore()
            }
        }.apply { importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO }
    }
}
