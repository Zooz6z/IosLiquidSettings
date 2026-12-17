package com.zeyad.iosliquidsettings

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure Canvas Apple SF-Symbol style vector glyphs for iOS 26/27 Settings icons.
 * Eliminates the white-box issue caused by tinting solid HyperOS bitmap icons.
 */
object IosSfIcons {

    enum class GlyphType {
        WIFI, BLUETOOTH, CELLULAR, HOTSPOT, VPN, AIRDROP,
        GENERAL, UPDATE, LOCK, BELL, HOME_GRID, SUN,
        SPEAKER, WALLPAPER, FACE_ID, SOS, PRIVACY, APPS,
        BATTERY, HOURGLASS, ACCOUNT, CLOUD, LOCATION,
        ACCESSIBILITY, DEVELOPER, INFO, DEFAULT_GEAR
    }

    fun resolveGlyph(title: String?): GlyphType {
        val k = title?.trim()?.lowercase(Locale.ROOT) ?: ""
        return when {
            k.contains("wi-fi") || k.contains("wifi") || k.contains("واي فاي") -> GlyphType.WIFI
            k.contains("bluetooth") || k.contains("بلوتوث") -> GlyphType.BLUETOOTH
            k.contains("hotspot") || k.contains("نقطة الاتصال") -> GlyphType.HOTSPOT
            k.contains("cellular") || k.contains("mobile") || k.contains("sim") || k.contains("خلوي") -> GlyphType.CELLULAR
            k.contains("vpn") -> GlyphType.VPN
            k.contains("airdrop") || k.contains("continuity") || k.contains("الإرسال السريع") || k.contains("sharing") -> GlyphType.AIRDROP
            k.contains("software update") || k.contains("updater") || k.contains("تحديث") -> GlyphType.UPDATE
            k.contains("about") || k.contains("iphone") || k.contains("حول") -> GlyphType.INFO
            k.contains("lock screen") || k.contains("always on") || k.contains("شاشة القفل") -> GlyphType.LOCK
            k.contains("notification") || k.contains("إشعارات") -> GlyphType.BELL
            k.contains("home screen") || k.contains("app library") || k.contains("الشاشة الرئيسية") -> GlyphType.HOME_GRID
            k.contains("display") || k.contains("brightness") || k.contains("شاشة العرض") -> GlyphType.SUN
            k.contains("sound") || k.contains("haptic") || k.contains("صوت") || k.contains("أصوات") -> GlyphType.SPEAKER
            k.contains("wallpaper") || k.contains("appearance") || k.contains("خلفية") || k.contains("المظهر") -> GlyphType.WALLPAPER
            k.contains("face id") || k.contains("passcode") || k.contains("بصمة") -> GlyphType.FACE_ID
            k.contains("emergency") || k.contains("sos") || k.contains("طوارئ") -> GlyphType.SOS
            k.contains("privacy") || k.contains("security") || k.contains("الخصوصية") || k.contains("الأمن") -> GlyphType.PRIVACY
            k.contains("battery") || k.contains("بطارية") -> GlyphType.BATTERY
            k.contains("screen time") || k.contains("wellbeing") || k.contains("مدة استخدام") -> GlyphType.HOURGLASS
            k.contains("app") || k.contains("تطبيقات") -> GlyphType.APPS
            k.contains("apple account") || k.contains("sign in") || k.contains("حساب apple") -> GlyphType.ACCOUNT
            k.contains("icloud") || k.contains("google") || k.contains("account") || k.contains("backup") -> GlyphType.CLOUD
            k.contains("location") || k.contains("موقع") -> GlyphType.LOCATION
            k.contains("accessibility") || k.contains("تسهيلات") -> GlyphType.ACCESSIBILITY
            k.contains("developer") || k.contains("مطور") -> GlyphType.DEVELOPER
            k.contains("general") || k.contains("عام") -> GlyphType.GENERAL
            else -> GlyphType.DEFAULT_GEAR
        }
    }

    fun drawGlyph(canvas: Canvas, type: GlyphType, cx: Float, cy: Float, size: Float) {
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = (size * 0.095f).coerceAtLeast(1.8f)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }

        val r = size * 0.5f

        when (type) {
            GlyphType.WIFI -> {
                val baseY = cy + r * 0.42f
                canvas.drawCircle(cx, baseY, r * 0.14f, fill)
                for (i in 1..3) {
                    val rad = r * (0.28f * i + 0.14f)
                    val oval = RectF(cx - rad, baseY - rad, cx + rad, baseY + rad)
                    canvas.drawArc(oval, -135f, 90f, false, stroke)
                }
            }

            GlyphType.BLUETOOTH -> {
                val p = Path().apply {
                    moveTo(cx - r * 0.34f, cy - r * 0.32f)
                    lineTo(cx + r * 0.34f, cy + r * 0.32f)
                    lineTo(cx, cy + r * 0.66f)
                    lineTo(cx, cy - r * 0.66f)
                    lineTo(cx + r * 0.34f, cy - r * 0.32f)
                    lineTo(cx - r * 0.34f, cy + r * 0.32f)
                }
                canvas.drawPath(p, stroke)
            }

            GlyphType.CELLULAR -> {
                // Antenna mast + two signal arcs
                canvas.drawLine(cx, cy - r * 0.15f, cx, cy + r * 0.58f, stroke)
                canvas.drawCircle(cx, cy - r * 0.18f, r * 0.12f, fill)
                for (i in 1..2) {
                    val rad = r * (0.30f * i + 0.08f)
                    val oval = RectF(cx - rad, cy - r * 0.18f - rad, cx + rad, cy - r * 0.18f + rad)
                    canvas.drawArc(oval, -45f, 90f, false, stroke)
                    canvas.drawArc(oval, 135f, 90f, false, stroke)
                }
            }

            GlyphType.HOTSPOT -> {
                val rad = r * 0.34f
                canvas.drawCircle(cx - r * 0.22f, cy, rad, stroke)
                canvas.drawCircle(cx + r * 0.22f, cy, rad, stroke)
            }

            GlyphType.VPN -> {
                val pill = RectF(cx - r * 0.72f, cy - r * 0.38f, cx + r * 0.72f, cy + r * 0.38f)
                stroke.strokeWidth = (size * 0.07f).coerceAtLeast(1.5f)
                canvas.drawRoundRect(pill, r * 0.36f, r * 0.36f, stroke)
                val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textAlign = Paint.Align.CENTER
                    textSize = size * 0.28f
                    typeface = Typeface.create("sans-serif", Typeface.BOLD)
                }
                canvas.drawText("VPN", cx, cy + tp.textSize * 0.36f, tp)
            }

            GlyphType.AIRDROP -> {
                val baseY = cy + r * 0.12f
                canvas.drawCircle(cx, baseY, r * 0.13f, fill)
                for (i in 1..3) {
                    val rad = r * (0.22f * i + 0.10f)
                    val oval = RectF(cx - rad, baseY - rad, cx + rad, baseY + rad)
                    canvas.drawArc(oval, -215f, 250f, false, stroke)
                }
            }

            GlyphType.UPDATE -> {
                val rad = r * 0.50f
                val oval = RectF(cx - rad, cy - rad, cx + rad, cy + rad)
                canvas.drawArc(oval, -60f, 300f, false, stroke)
                // Arrow head
                val ax = cx + rad * 0.5f
                val ay = cy - rad * 0.86f
                canvas.drawLine(ax, ay, ax - r * 0.22f, ay - r * 0.02f, stroke)
                canvas.drawLine(ax, ay, ax + r * 0.04f, ay - r * 0.24f, stroke)
            }

            GlyphType.INFO -> {
                canvas.drawCircle(cx, cy, r * 0.58f, stroke)
                canvas.drawCircle(cx, cy - r * 0.24f, r * 0.08f, fill)
                canvas.drawLine(cx, cy - r * 0.04f, cx, cy + r * 0.30f, stroke)
            }

            GlyphType.LOCK -> {
                val body = RectF(cx - r * 0.44f, cy - r * 0.06f, cx + r * 0.44f, cy + r * 0.56f)
                canvas.drawRoundRect(body, r * 0.16f, r * 0.16f, fill)
                val shackle = RectF(cx - r * 0.26f, cy - r * 0.52f, cx + r * 0.26f, cy + r * 0.06f)
                canvas.drawArc(shackle, 180f, 180f, false, stroke)
                canvas.drawLine(cx - r * 0.26f, cy - r * 0.23f, cx - r * 0.26f, cy - r * 0.04f, stroke)
                canvas.drawLine(cx + r * 0.26f, cy - r * 0.23f, cx + r * 0.26f, cy - r * 0.04f, stroke)
            }

            GlyphType.BELL -> {
                val p = Path().apply {
                    moveTo(cx, cy - r * 0.54f)
                    cubicTo(cx - r * 0.38f, cy - r * 0.52f, cx - r * 0.42f, cy - r * 0.05f, cx - r * 0.50f, cy + r * 0.26f)
                    lineTo(cx + r * 0.50f, cy + r * 0.26f)
                    cubicTo(cx + r * 0.42f, cy - r * 0.05f, cx + r * 0.38f, cy - r * 0.52f, cx, cy - r * 0.54f)
                    close()
                }
                canvas.drawPath(p, fill)
                canvas.drawCircle(cx, cy + r * 0.42f, r * 0.13f, fill)
            }

            GlyphType.HOME_GRID, GlyphType.APPS -> {
                val box = r * 0.40f
                val gap = r * 0.14f
                val cr = r * 0.12f
                canvas.drawRoundRect(RectF(cx - gap * 0.5f - box, cy - gap * 0.5f - box, cx - gap * 0.5f, cy - gap * 0.5f), cr, cr, fill)
                canvas.drawRoundRect(RectF(cx + gap * 0.5f, cy - gap * 0.5f - box, cx + gap * 0.5f + box, cy - gap * 0.5f), cr, cr, fill)
                canvas.drawRoundRect(RectF(cx - gap * 0.5f - box, cy + gap * 0.5f, cx - gap * 0.5f, cy + gap * 0.5f + box), cr, cr, fill)
                canvas.drawRoundRect(RectF(cx + gap * 0.5f, cy + gap * 0.5f, cx + gap * 0.5f + box, cy + gap * 0.5f + box), cr, cr, fill)
            }

            GlyphType.SUN -> {
                canvas.drawCircle(cx, cy, r * 0.26f, fill)
                for (i in 0 until 8) {
                    val ang = Math.toRadians(i * 45.0)
                    val x1 = cx + (r * 0.40f * cos(ang)).toFloat()
                    val y1 = cy + (r * 0.40f * sin(ang)).toFloat()
                    val x2 = cx + (r * 0.58f * cos(ang)).toFloat()
                    val y2 = cy + (r * 0.58f * sin(ang)).toFloat()
                    canvas.drawLine(x1, y1, x2, y2, stroke)
                }
            }

            GlyphType.SPEAKER -> {
                val p = Path().apply {
                    moveTo(cx - r * 0.52f, cy - r * 0.18f)
                    lineTo(cx - r * 0.22f, cy - r * 0.18f)
                    lineTo(cx + r * 0.08f, cy - r * 0.46f)
                    lineTo(cx + r * 0.08f, cy + r * 0.46f)
                    lineTo(cx - r * 0.22f, cy + r * 0.18f)
                    lineTo(cx - r * 0.52f, cy + r * 0.18f)
                    close()
                }
                canvas.drawPath(p, fill)
                val arc1 = RectF(cx + r * 0.06f, cy - r * 0.24f, cx + r * 0.34f, cy + r * 0.24f)
                val arc2 = RectF(cx + r * 0.10f, cy - r * 0.42f, cx + r * 0.56f, cy + r * 0.42f)
                canvas.drawArc(arc1, -50f, 100f, false, stroke)
                canvas.drawArc(arc2, -50f, 100f, false, stroke)
            }

            GlyphType.WALLPAPER -> {
                // Overlapping translucent-feel iOS wallpaper rings
                canvas.drawCircle(cx - r * 0.18f, cy - r * 0.14f, r * 0.32f, stroke)
                canvas.drawCircle(cx + r * 0.18f, cy + r * 0.14f, r * 0.32f, stroke)
                canvas.drawCircle(cx, cy, r * 0.14f, fill)
            }

            GlyphType.FACE_ID -> {
                val b = r * 0.52f
                val arm = r * 0.22f
                // 4 corners
                canvas.drawLine(cx - b, cy - b + arm, cx - b, cy - b, stroke)
                canvas.drawLine(cx - b, cy - b, cx - b + arm, cy - b, stroke)
                canvas.drawLine(cx + b - arm, cy - b, cx + b, cy - b, stroke)
                canvas.drawLine(cx + b, cy - b, cx + b, cy - b + arm, stroke)
                canvas.drawLine(cx - b, cy + b - arm, cx - b, cy + b, stroke)
                canvas.drawLine(cx - b, cy + b, cx - b + arm, cy + b, stroke)
                canvas.drawLine(cx + b - arm, cy + b, cx + b, cy + b, stroke)
                canvas.drawLine(cx + b, cy + b - arm, cx + b, cy + b, stroke)
                // Eyes + smile
                canvas.drawCircle(cx - r * 0.18f, cy - r * 0.14f, r * 0.07f, fill)
                canvas.drawCircle(cx + r * 0.18f, cy - r * 0.14f, r * 0.07f, fill)
                val smile = RectF(cx - r * 0.22f, cy - r * 0.04f, cx + r * 0.22f, cy + r * 0.26f)
                canvas.drawArc(smile, 20f, 140f, false, stroke)
            }

            GlyphType.SOS -> {
                val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textAlign = Paint.Align.CENTER
                    textSize = size * 0.34f
                    typeface = Typeface.create("sans-serif", Typeface.BOLD)
                }
                canvas.drawText("SOS", cx, cy + tp.textSize * 0.36f, tp)
            }

            GlyphType.PRIVACY -> {
                val p = Path().apply {
                    moveTo(cx, cy - r * 0.58f)
                    lineTo(cx + r * 0.46f, cy - r * 0.36f)
                    lineTo(cx + r * 0.42f, cy + r * 0.12f)
                    quadTo(cx + r * 0.34f, cy + r * 0.44f, cx, cy + r * 0.60f)
                    quadTo(cx - r * 0.34f, cy + r * 0.44f, cx - r * 0.42f, cy + r * 0.12f)
                    lineTo(cx - r * 0.46f, cy - r * 0.36f)
                    close()
                }
                canvas.drawPath(p, fill)
            }

            GlyphType.BATTERY -> {
                val body = RectF(cx - r * 0.62f, cy - r * 0.32f, cx + r * 0.46f, cy + r * 0.32f)
                canvas.drawRoundRect(body, r * 0.14f, r * 0.14f, stroke)
                val inner = RectF(cx - r * 0.50f, cy - r * 0.20f, cx + r * 0.24f, cy + r * 0.20f)
                canvas.drawRoundRect(inner, r * 0.08f, r * 0.08f, fill)
                canvas.drawRoundRect(RectF(cx + r * 0.52f, cy - r * 0.13f, cx + r * 0.64f, cy + r * 0.13f), r * 0.06f, r * 0.06f, fill)
            }

            GlyphType.HOURGLASS -> {
                val p = Path().apply {
                    moveTo(cx - r * 0.38f, cy - r * 0.52f)
                    lineTo(cx + r * 0.38f, cy - r * 0.52f)
                    lineTo(cx, cy)
                    lineTo(cx + r * 0.38f, cy + r * 0.52f)
                    lineTo(cx - r * 0.38f, cy + r * 0.52f)
                    lineTo(cx, cy)
                    close()
                }
                canvas.drawPath(p, stroke)
            }

            GlyphType.ACCOUNT -> {
                canvas.drawCircle(cx, cy - r * 0.22f, r * 0.22f, fill)
                val shoulders = RectF(cx - r * 0.44f, cy + r * 0.08f, cx + r * 0.44f, cy + r * 0.68f)
                canvas.drawArc(shoulders, 180f, 180f, true, fill)
            }

            GlyphType.CLOUD -> {
                canvas.drawCircle(cx - r * 0.24f, cy + r * 0.12f, r * 0.24f, fill)
                canvas.drawCircle(cx + r * 0.24f, cy + r * 0.14f, r * 0.22f, fill)
                canvas.drawCircle(cx, cy - r * 0.08f, r * 0.30f, fill)
                canvas.drawRect(cx - r * 0.26f, cy + r * 0.08f, cx + r * 0.26f, cy + r * 0.36f, fill)
            }

            GlyphType.LOCATION -> {
                val p = Path().apply {
                    moveTo(cx + r * 0.50f, cy - r * 0.48f)
                    lineTo(cx - r * 0.52f, cy - r * 0.04f)
                    lineTo(cx - r * 0.04f, cy + r * 0.06f)
                    lineTo(cx + r * 0.06f, cy + r * 0.54f)
                    close()
                }
                canvas.drawPath(p, fill)
            }

            GlyphType.ACCESSIBILITY -> {
                canvas.drawCircle(cx, cy, r * 0.58f, stroke)
                canvas.drawCircle(cx, cy - r * 0.24f, r * 0.10f, fill)
                canvas.drawLine(cx - r * 0.28f, cy - r * 0.04f, cx + r * 0.28f, cy - r * 0.04f, stroke)
                canvas.drawLine(cx, cy - r * 0.04f, cx - r * 0.16f, cy + r * 0.34f, stroke)
                canvas.drawLine(cx, cy - r * 0.04f, cx + r * 0.16f, cy + r * 0.34f, stroke)
            }

            GlyphType.DEVELOPER -> {
                val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textAlign = Paint.Align.CENTER
                    textSize = size * 0.34f
                    typeface = Typeface.create("monospace", Typeface.BOLD)
                }
                canvas.drawText("</>", cx, cy + tp.textSize * 0.36f, tp)
            }

            GlyphType.GENERAL, GlyphType.DEFAULT_GEAR -> {
                canvas.drawCircle(cx, cy, r * 0.30f, stroke)
                for (i in 0 until 8) {
                    val ang = Math.toRadians(i * 45.0)
                    val x1 = cx + (r * 0.36f * cos(ang)).toFloat()
                    val y1 = cy + (r * 0.36f * sin(ang)).toFloat()
                    val x2 = cx + (r * 0.56f * cos(ang)).toFloat()
                    val y2 = cy + (r * 0.56f * sin(ang)).toFloat()
                    canvas.drawLine(x1, y1, x2, y2, stroke)
                }
            }
        }
    }
}
