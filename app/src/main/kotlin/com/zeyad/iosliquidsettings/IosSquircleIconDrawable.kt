package com.zeyad.iosliquidsettings

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable

/**
 * Authentic iOS 26/27 Squircle Settings tile with vertical gradient, top Liquid Glass
 * specular rim, and razor-sharp Apple SF-Symbol Canvas vector glyph (never white-boxed).
 */
class IosSquircleIconDrawable(
    private val glyphType: IosSfIcons.GlyphType,
    private val topColor: Int,
    private val bottomColor: Int
) : Drawable() {

    private val rect = RectF()
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.4f
    }

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.width() <= 0 || b.height() <= 0) return

        val side = minOf(b.width(), b.height()).toFloat()
        val left = b.centerX() - side * 0.5f
        val top = b.centerY() - side * 0.5f
        rect.set(left, top, left + side, top + side)

        val radius = side * 0.245f

        bgPaint.shader = LinearGradient(
            rect.left, rect.top, rect.left, rect.bottom,
            topColor, bottomColor, Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, radius, radius, bgPaint)

        // Subtle iOS 26 Liquid Glass inner top rim highlight
        rimPaint.shader = LinearGradient(
            rect.left, rect.top, rect.left, rect.bottom,
            Color.argb(135, 255, 255, 255),
            Color.argb(20, 255, 255, 255),
            Shader.TileMode.CLAMP
        )
        val inset = 0.8f
        canvas.drawRoundRect(
            rect.left + inset,
            rect.top + inset,
            rect.right - inset,
            rect.bottom - inset,
            radius - inset,
            radius - inset,
            rimPaint
        )

        // Render pure crisp vector SF-Symbol glyph centered inside the tile
        IosSfIcons.drawGlyph(canvas, glyphType, rect.centerX(), rect.centerY(), side * 0.72f)
    }

    override fun setAlpha(alpha: Int) {
        bgPaint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        bgPaint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
