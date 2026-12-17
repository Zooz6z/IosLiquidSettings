package com.zeyad.iosliquidsettings

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.os.SystemClock
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage

/**
 * Crash-safe HyperOS 4 (com.android.systemui) iOS 26 Status Bar Engine (v5.2):
 * - Hooks ViewGroup.dispatchDraw(Canvas) with ultra-fast reference identity check against
 *   MiuiBatteryMeterView (fixes NoSuchMethodError when MiuiBatteryMeterView inherits dispatchDraw!).
 * - Renders authentic iOS 26 Battery Pill (level inside + integrated charging bolt, zero detached bolt).
 * - Hooks StatusBarIconControllerImpl.setIconVisibility to hide Bluetooth icon when enabled.
 * - Walks the live Status Bar container cleanly (rate-limited) to apply:
 *   1) Authentic iOS Dual-SIM 4-bar + 4-dot signal bars
 *   2) Crisp bold "5G" badge right beside the signal cluster
 *   3) Smooth 3-arc iOS Wi-Fi icon with up/down traffic arrows hidden
 *   4) Bold iOS tabular Clock typography
 */
object IosStatusBarHook {

    private const val TAG_LAST_SCAN_MS = 0x5A720001
    private const val TAG_IOS_SIGNAL_COLOR = 0x5A720002
    private const val TAG_IOS_WIFI_COLOR = 0x5A720003
    private const val TAG_5G_BADGE = "ios_5g_badge"

    fun init(lpparam: XC_LoadPackage.LoadPackageParam) {
        XposedBridge.log("IosLiquidSettings v5.2: Initializing SystemUI hooks")
        hookBluetoothSlot(lpparam.classLoader)
        hookMiuiBatteryMeterView(lpparam.classLoader)
    }

    private fun hookBluetoothSlot(cl: ClassLoader) {
        val candidates = listOf(
            "com.android.systemui.statusbar.phone.ui.StatusBarIconControllerImpl",
            "com.android.systemui.statusbar.phone.StatusBarIconControllerImpl"
        )
        for (clsName in candidates) {
            try {
                val cls = XposedHelpers.findClassIfExists(clsName, cl) ?: continue
                XposedBridge.hookAllMethods(cls, "setIconVisibility", object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        if (!ModulePrefs.enableStatusBarUi() || !ModulePrefs.hideBluetooth()) return
                        val slot = param.args.firstOrNull() as? String ?: return
                        if (slot.equals("bluetooth", ignoreCase = true) && param.args.size >= 2 && param.args[1] is Boolean) {
                            param.args[1] = false
                        }
                    }
                })
                XposedBridge.log("IosLiquidSettings v5.2: Hooked $clsName.setIconVisibility")
                break
            } catch (t: Throwable) {
                XposedBridge.log("IosLiquidSettings: StatusBarIconController hook skipped ($clsName): ${t.message}")
            }
        }
    }

    private fun hookMiuiBatteryMeterView(cl: ClassLoader) {
        try {
            val batteryCls = XposedHelpers.findClassIfExists(
                "com.android.systemui.statusbar.views.MiuiBatteryMeterView",
                cl
            )
            if (batteryCls == null) {
                XposedBridge.log("IosLiquidSettings v5.2: MiuiBatteryMeterView class not found!")
                return
            }

            // Hook ViewGroup.dispatchDraw with O(1) class identity check so it ALWAYS fires
            // even if MiuiBatteryMeterView inherits dispatchDraw without overriding it!
            XposedHelpers.findAndHookMethod(
                ViewGroup::class.java,
                "dispatchDraw",
                Canvas::class.java,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        if (!batteryCls.isInstance(param.thisObject)) return
                        if (!ModulePrefs.enableStatusBarUi()) return

                        val view = param.thisObject as? View ?: return
                        val canvas = param.args[0] as? Canvas ?: return
                        val darkInt = safeGetInt(view, "mDark", 0)
                        // In HyperOS 4 MiuiBatteryMeterView: mDark == 1 => dark icons on light bg; mDark == 0 => white icons on dark bg
                        val useDarkIcons = darkInt == 1
                        val iconColor = if (useDarkIcons) Color.parseColor("#111318") else Color.WHITE

                        scheduleSiblingStatusBarPass(view, iconColor)

                        if (!ModulePrefs.iosBattery()) return

                        val level = safeGetInt(view, "mLevel", 100).coerceIn(0, 100)
                        val charging = safeGetBool(view, "mCharging", false)
                        val powerSave = safeGetBool(view, "mPowerSave", false)

                        drawIosBatteryPill(view, canvas, level, charging, powerSave, useDarkIcons)
                        param.result = null
                    }
                }
            )
            XposedBridge.log("IosLiquidSettings v5.2: Hooked ViewGroup.dispatchDraw for MiuiBatteryMeterView")
        } catch (t: Throwable) {
            XposedBridge.log("IosLiquidSettings: MiuiBatteryMeterView hook error: ${t.message}")
        }
    }

    private fun scheduleSiblingStatusBarPass(batteryView: View, iconColor: Int) {
        val now = SystemClock.uptimeMillis()
        val last = (batteryView.getTag(TAG_LAST_SCAN_MS) as? Long) ?: 0L
        if (now - last < 450L) return
        batteryView.setTag(TAG_LAST_SCAN_MS, now)

        batteryView.post {
            try {
                styleStatusBarAncestry(batteryView, iconColor)
            } catch (_: Throwable) {
            }
        }
    }

    private fun styleStatusBarAncestry(batteryView: View, iconColor: Int) {
        val ctx = batteryView.context ?: return
        var root: ViewGroup = (batteryView.parent as? ViewGroup) ?: return
        var depth = 0
        while (depth < 6) {
            val p = root.parent as? ViewGroup ?: break
            val pName = safeResName(ctx, p.id)
            if (pName.contains("status_bar", ignoreCase = true) || pName.contains("phone_status_bar", ignoreCase = true)) {
                root = p
                break
            }
            if (p.height > dp(ctx, 110f)) break
            root = p
            depth++
        }

        val wantSignal = ModulePrefs.iosSignal()
        val wantWifi = ModulePrefs.iosWifi()
        val want5g = ModulePrefs.force5g()
        val wantClock = ModulePrefs.iosClock()
        val wantHideBt = ModulePrefs.hideBluetooth()

        val mobileSignals = ArrayList<ImageView>()
        val wifiSignals = ArrayList<ImageView>()
        val clocks = ArrayList<TextView>()
        var mobileClusterParent: ViewGroup? = null

        walk(root) { v ->
            val resName = safeResName(ctx, v.id).lowercase()
            val parentCls = v.parent?.javaClass?.name?.lowercase() ?: ""

            // Hide Xiaomi Wi-Fi & Mobile traffic arrows (up/down)
            if (wantWifi && (resName.contains("wifi_in") || resName.contains("wifi_out") ||
                    resName.contains("wifi_inout") || resName.contains("wifi_activity") ||
                    resName.contains("wifi_standard") || resName.contains("wifi_ap"))
            ) {
                v.visibility = View.GONE
                return@walk
            }
            if (wantSignal && (resName.contains("mobile_in") || resName.contains("mobile_out") ||
                    resName.contains("mobile_inout") || resName.contains("mobile_roaming"))
            ) {
                v.visibility = View.GONE
                return@walk
            }
            if (wantHideBt && (resName.contains("bluetooth") || v.contentDescription?.toString()?.contains("bluetooth", ignoreCase = true) == true)) {
                v.visibility = View.GONE
                return@walk
            }

            if (v is ImageView) {
                when {
                    resName == "mobile_signal" || resName.contains("mobile_signal") ||
                        (parentCls.contains("mobile") && resName.contains("signal")) -> {
                        mobileSignals.add(v)
                        if (mobileClusterParent == null) {
                            mobileClusterParent = (v.parent as? ViewGroup)?.parent as? ViewGroup ?: (v.parent as? ViewGroup)
                        }
                    }
                    resName == "wifi_signal" || resName.contains("wifi_signal") ||
                        (parentCls.contains("wifi") && resName.contains("signal")) -> {
                        wifiSignals.add(v)
                    }
                    want5g && (resName == "mobile_type_image" || resName == "mobile_type") -> {
                        v.visibility = View.GONE
                    }
                }
            } else if (v is TextView && v.tag != TAG_5G_BADGE) {
                if (wantClock && (resName == "clock" || resName.contains("clock"))) {
                    clocks.add(v)
                } else if (want5g && (resName == "mobile_type" || resName.contains("mobile_type"))) {
                    v.text = "5G"
                    v.setTextColor(iconColor)
                    v.typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                    v.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                    v.visibility = View.VISIBLE
                }
            }
        }

        // 1) Style iOS Clock
        if (wantClock) {
            for (c in clocks) {
                c.typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                c.letterSpacing = -0.02f
            }
        }

        // 2) Style iOS Clean 3-Arc Wi-Fi Icon
        if (wantWifi) {
            val wifiW = dp(ctx, 16.5f).toInt()
            val wifiH = dp(ctx, 12.5f).toInt()
            for (iv in wifiSignals) {
                val prevCol = iv.getTag(TAG_IOS_WIFI_COLOR) as? Int
                if (prevCol != iconColor || iv.drawable !is IosWifiStatusDrawable) {
                    iv.clearColorFilter()
                    iv.imageTintList = null
                    iv.setImageDrawable(IosWifiStatusDrawable(iconColor, wifiW, wifiH))
                    iv.setTag(TAG_IOS_WIFI_COLOR, iconColor)
                }
            }
        }

        // 3) Style iOS Dual-SIM 4-Bar (+ 4-dot) Signal
        if (wantSignal && mobileSignals.isNotEmpty()) {
            val isDualSim = mobileSignals.size >= 2
            val sigW = dp(ctx, 17.5f).toInt()
            val sigH = dp(ctx, 12.5f).toInt()
            val primarySig = mobileSignals[0]
            val prevCol = primarySig.getTag(TAG_IOS_SIGNAL_COLOR) as? Int
            if (prevCol != iconColor || primarySig.drawable !is IosSignalBarsDrawable) {
                primarySig.clearColorFilter()
                primarySig.imageTintList = null
                primarySig.setImageDrawable(IosSignalBarsDrawable(iconColor, sigW, sigH, isDualSim))
                primarySig.setTag(TAG_IOS_SIGNAL_COLOR, iconColor)
            }
            for (i in 1 until mobileSignals.size) {
                mobileSignals[i].visibility = View.GONE
            }
        }

        // 4) Inject / Sync crisp "5G" badge right beside the signal bars
        val badgeHost = (batteryView.parent as? ViewGroup) ?: mobileClusterParent
        if (badgeHost != null) {
            val existingBadge = badgeHost.findViewWithTag<TextView>(TAG_5G_BADGE)
            if (want5g) {
                val badge = existingBadge ?: TextView(ctx).apply {
                    tag = TAG_5G_BADGE
                    text = "5G"
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.2f)
                    typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                    letterSpacing = -0.02f
                    gravity = Gravity.CENTER_VERTICAL
                    val hPad = dp(ctx, 3f).toInt()
                    setPadding(hPad, 0, hPad, 0)
                    val lp = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    val batIdx = badgeHost.indexOfChild(batteryView)
                    if (batIdx > 0) {
                        badgeHost.addView(this, batIdx, lp)
                    } else {
                        badgeHost.addView(this, lp)
                    }
                }
                badge.setTextColor(iconColor)
                badge.visibility = View.VISIBLE
            } else {
                existingBadge?.visibility = View.GONE
            }
        }
    }

    private fun drawIosBatteryPill(
        view: View,
        canvas: Canvas,
        level: Int,
        charging: Boolean,
        powerSave: Boolean,
        useDarkIcons: Boolean
    ) {
        val ctx = view.context
        val w = view.width.toFloat()
        val h = view.height.toFloat()
        if (w <= 0f || h <= 0f) return

        val pillW = dp(ctx, 26.5f).coerceAtMost(w - dp(ctx, 5f))
        val pillH = dp(ctx, 13.5f).coerceAtMost(h - dp(ctx, 4f))
        val nubW = dp(ctx, 1.8f)
        val nubGap = dp(ctx, 1.2f)
        val totalW = pillW + nubGap + nubW

        val left = (w - totalW) * 0.5f
        val top = (h - pillH) * 0.5f
        val bodyRect = RectF(left, top, left + pillW, top + pillH)
        val radius = dp(ctx, 4.0f)

        val fgBase = if (useDarkIcons) Color.parseColor("#111318") else Color.WHITE
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = if (useDarkIcons) Color.argb(65, 17, 19, 24) else Color.argb(95, 255, 255, 255)
        }

        canvas.drawRoundRect(bodyRect, radius, radius, trackPaint)

        val fillColor = when {
            charging -> Color.parseColor("#34C759")
            powerSave -> Color.parseColor("#FFCC00")
            level <= 20 -> Color.parseColor("#FF3B30")
            else -> fgBase
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = fillColor
        }
        val fillFraction = (level / 100f).coerceIn(0.12f, 1f)
        canvas.save()
        val clipPath = Path().apply { addRoundRect(bodyRect, radius, radius, Path.Direction.CW) }
        canvas.clipPath(clipPath)
        canvas.drawRect(bodyRect.left, bodyRect.top, bodyRect.left + bodyRect.width() * fillFraction, bodyRect.bottom, fillPaint)
        canvas.restore()

        val nubH = pillH * 0.36f
        val nubRect = RectF(
            bodyRect.right + nubGap,
            bodyRect.centerY() - nubH * 0.5f,
            bodyRect.right + nubGap + nubW,
            bodyRect.centerY() + nubH * 0.5f
        )
        val nubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = if (level >= 98 && charging) fillColor else trackPaint.color
        }
        canvas.drawRoundRect(nubRect, nubW * 0.6f, nubW * 0.6f, nubPaint)

        val textColor = when {
            charging -> Color.WHITE
            powerSave -> Color.parseColor("#111318")
            level <= 20 -> Color.WHITE
            useDarkIcons -> Color.WHITE
            else -> Color.parseColor("#111318")
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            textSize = pillH * 0.72f
        }
        val label = if (charging) "$level⚡" else "$level"
        val ty = bodyRect.centerY() - (textPaint.descent() + textPaint.ascent()) * 0.5f
        canvas.drawText(label, bodyRect.centerX(), ty, textPaint)
    }

    private fun walk(view: View, visitor: (View) -> Unit) {
        visitor(view)
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                walk(view.getChildAt(i), visitor)
            }
        }
    }

    private fun safeGetInt(obj: Any, field: String, fallback: Int): Int {
        return try {
            XposedHelpers.getIntField(obj, field)
        } catch (_: Throwable) {
            fallback
        }
    }

    private fun safeGetBool(obj: Any, field: String, fallback: Boolean): Boolean {
        return try {
            XposedHelpers.getBooleanField(obj, field)
        } catch (_: Throwable) {
            fallback
        }
    }

    private fun safeResName(ctx: Context, id: Int): String {
        if (id == View.NO_ID || id == 0) return ""
        return try {
            ctx.resources.getResourceEntryName(id)
        } catch (_: Throwable) {
            ""
        }
    }

    private fun dp(ctx: Context, v: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, ctx.resources.displayMetrics)

    private class IosSignalBarsDrawable(
        private val color: Int,
        private val wPx: Int,
        private val hPx: Int,
        private val dualSim: Boolean
    ) : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = this@IosSignalBarsDrawable.color
            style = Paint.Style.FILL
        }

        override fun getIntrinsicWidth(): Int = wPx
        override fun getIntrinsicHeight(): Int = hPx

        override fun draw(canvas: Canvas) {
            val b = bounds
            if (b.width() <= 0 || b.height() <= 0) return
            val w = b.width().toFloat()
            val h = b.height().toFloat()
            val barCount = 4
            val gap = w * 0.09f
            val barW = (w - gap * (barCount - 1)) / barCount
            val r = barW * 0.45f

            val topAreaH = if (dualSim) h * 0.72f else h
            val heights = floatArrayOf(0.36f, 0.56f, 0.78f, 1.0f)

            paint.alpha = 255
            for (i in 0 until barCount) {
                val x = b.left + i * (barW + gap)
                val bh = topAreaH * heights[i]
                val rect = RectF(x, b.top + topAreaH - bh, x + barW, b.top + topAreaH)
                canvas.drawRoundRect(rect, r, r, paint)
            }

            if (dualSim) {
                val dotR = (h * 0.095f).coerceAtLeast(1.4f)
                val dotY = b.bottom - dotR
                paint.alpha = 200
                for (i in 0 until barCount) {
                    val cx = b.left + i * (barW + gap) + barW * 0.5f
                    canvas.drawCircle(cx, dotY, dotR, paint)
                }
            }
        }

        override fun setAlpha(alpha: Int) { paint.alpha = alpha }
        override fun setColorFilter(cf: ColorFilter?) { paint.colorFilter = cf }
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    private class IosWifiStatusDrawable(
        private val color: Int,
        private val wPx: Int,
        private val hPx: Int
    ) : Drawable() {
        private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = this@IosWifiStatusDrawable.color
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = this@IosWifiStatusDrawable.color
            style = Paint.Style.FILL
        }

        override fun getIntrinsicWidth(): Int = wPx
        override fun getIntrinsicHeight(): Int = hPx

        override fun draw(canvas: Canvas) {
            val b = bounds
            if (b.width() <= 0 || b.height() <= 0) return
            val h = b.height().toFloat()
            val cx = b.centerX().toFloat()
            val cy = b.bottom - h * 0.14f

            arcPaint.strokeWidth = (h * 0.135f).coerceAtLeast(2.2f)
            val radii = floatArrayOf(h * 0.78f, h * 0.52f)
            for (rad in radii) {
                val oval = RectF(cx - rad, cy - rad, cx + rad, cy + rad)
                canvas.drawArc(oval, -135f, 90f, false, arcPaint)
            }
            canvas.drawCircle(cx, cy, (h * 0.12f).coerceAtLeast(2.0f), dotPaint)
        }

        override fun setAlpha(alpha: Int) { arcPaint.alpha = alpha; dotPaint.alpha = alpha }
        override fun setColorFilter(cf: ColorFilter?) { arcPaint.colorFilter = cf; dotPaint.colorFilter = cf }
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }
}
