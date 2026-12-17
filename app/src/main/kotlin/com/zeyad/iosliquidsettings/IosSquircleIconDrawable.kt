package com.zeyad.iosliquidsettings

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable

/**
 * Wraps any HyperOS Settings icon drawable inside an authentic iOS 26/27 Squircle tile
 * with vertical gradient, top specular glass sheen, and crisp white glyph.
 */
class IosSquircleIconDrawable(
    private val glyph: Drawable?,
    private val topColor: Int,
    private val bottomColor: Int
) : Drawable() {

    private val rect = RectF()
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.2f
    }
    private val whiteFilter = PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN)

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.width() <= 0 || b.height() <= 0) return

        val side = minOf(b.width(), b.height()).toFloat()
        val left = b.centerX() - side * 0.5f
        val top = b.centerY() - side * 0.5f
        rect.set(left, top, left + side, top + side)

        // Authentic iOS squircle corner ratio (~24% of icon size)
        val radius = side * 0.245f

        bgPaint.shader = LinearGradient(
            rect.left, rect.top, rect.left, rect.bottom,
            topColor, bottomColor, Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, radius, radius, bgPaint)

        // Subtle iOS 26 Liquid Glass inner top rim highlight
        rimPaint.shader = LinearGradient(
            rect.left, rect.top, rect.left, rect.bottom,
            Color.argb(120, 255, 255, 255),
            Color.argb(18, 255, 255, 255),
            Shader.TileMode.CLAMP
        )
        val rimInset = 0.8f
        canvas.drawRoundRect(
            rect.left + rimInset,
            rect.top + rimInset,
            rect.right - rimInset,
            rect.bottom - rimInset,
            radius - rimInset,
            radius - rimInset,
            rimPaint
        )

        // Draw crisp white glyph centered at ~58% scale inside the squircle
        glyph?.let { g ->
            val pad = (side * 0.21f).toInt()
            g.setBounds(
                (rect.left + pad).toInt(),
                (rect.top + pad).toInt(),
                (rect.right - pad).toInt(),
                (rect.bottom - pad).toInt()
            )
            g.colorFilter = whiteFilter
            g.draw(canvas)
        }
    }

    override fun setAlpha(alpha: Int) {
        bgPaint.alpha = alpha
        glyph?.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        bgPaint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
