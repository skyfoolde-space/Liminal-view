package com.foundfootage.render_gl

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.opengl.GLES30.*
import android.opengl.GLUtils
import com.foundfootage.render_core.Overlay
import com.foundfootage.render_core.OverlayKind
import com.foundfootage.render_core.Size
import java.util.Locale

internal fun title(overlay: Overlay, us: Long, captured: String?): String? =
    when (overlay.kind) {
        OverlayKind.NONE -> null
        OverlayKind.CUSTOM_DATE -> overlay.customDate
        OverlayKind.CAPTURE_DATE -> captured
        OverlayKind.REC -> "REC"
        OverlayKind.ELAPSED -> (us / 1_000_000).let {
            String.format(Locale.ROOT, "%02d:%02d:%02d", it / 3600, it / 60 % 60, it % 60)
        }
    }

/** A small glyph strip. No bitmap allocation on frames with an unchanged title. */
internal class Titles {
    private val texture = makeTexture()
    private var last: String? = null
    private var width = 1
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textSize = 48f
        color = Color.rgb(245, 238, 212)
        setShadowLayer(2f, 2f, 2f, Color.BLACK)
    }

    init {
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, 1, 1, 0, GL_RGBA, GL_UNSIGNED_BYTE, null as java.nio.Buffer?)
    }

    fun supply(program: Program, size: Size, text: String?) {
        program.texture("uMark", texture, 2)
        if (text == null) {
            program.quad("uMarkBox", 0f, 0f, 0f, 0f)
            return
        }
        if (last != text) {
            last = text
            width = paint.measureText(text).toInt() + 16
            val bitmap = Bitmap.createBitmap(width, 64, Bitmap.Config.ARGB_8888)
            Canvas(bitmap).drawText(text, 6f, 48f, paint)
            GLUtils.texImage2D(GL_TEXTURE_2D, 0, bitmap, 0)
            bitmap.recycle()
        }
        val scale = minOf(size.width, size.height) * .058f
        val w = scale * width / 64f / size.width
        program.quad("uMarkBox", .94f - w, .065f, w, scale / size.height)
    }
}
