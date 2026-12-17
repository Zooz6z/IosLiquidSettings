package com.zeyad.iosliquidsettings

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView

/**
 * v2.0 Deep iOS 26/27 Liquid Glass Settings Overhaul for HyperOS 4 (Main + ALL Sub-Pages).
 * - Renders pure Apple SF-Symbol vector icons inside iOS Squircle tiles (fixes blank white squares).
 * - Preserves HyperOS 4's native card grouping while polishing typography, headers, chevrons,
 *   iOS Blue back/action controls, and full iPhone 18 Pro Max About screen spoofing.
 * - Never paints opaque backgrounds on search overlay SpringBackLayouts.
 * - Never touches user's existing floating Search bar or IosLiquidSwitch widgets.
 */
object IosSettingsStyler {

    private const val TAG_STYLED_LIST = 0x5A710001
    private const val TAG_WRAPPED_KEY = 0x5A710004
    private const val TAG_STYLED_CARD = 0x5A710006

    private val IOS_BLUE = Color.parseColor("#007AFF")
    private val IOS_GRAY_LABEL = Color.parseColor("#6E6E73")
    private val IOS_GRAY_VALUE = Color.parseColor("#8E8E93")

    fun isDarkMode(context: Context): Boolean {
        val mask = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return mask == Configuration.UI_MODE_NIGHT_YES
    }

    fun dp(context: Context, value: Float): Float {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value,
            context.resources.displayMetrics
        )
    }

    fun styleActivity(activity: Activity) {
        val root = activity.window?.decorView ?: return
        val dark = isDarkMode(activity)
        val groupedBg = if (dark) Color.parseColor("#000000") else Color.parseColor("#F2F2F7")
        val isMainSettings = activity.javaClass.name.contains("MiuiSettings")

        try {
            activity.window.setBackgroundDrawable(ColorDrawable(groupedBg))
            @Suppress("DEPRECATION")
            activity.window.statusBarColor = Color.TRANSPARENT
            @Suppress("DEPRECATION")
            activity.window.navigationBarColor = groupedBg
        } catch (_: Throwable) {
        }

        traverseAndStyle(root, activity, dark, groupedBg, isMainSettings)
    }

    private fun traverseAndStyle(
        view: View,
        ctx: Context,
        dark: Boolean,
        groupedBg: Int,
        isMainSettings: Boolean
    ) {
        val cls = view.javaClass.name
        val resName = safeResourceEntryName(ctx, view.id)

        // Never touch search overlay layers or user's existing floating search pill
        if (resName.contains("search", ignoreCase = true) ||
            cls.contains("OverlayMask", ignoreCase = true) ||
            cls.contains("SearchMode", ignoreCase = true) ||
            cls.contains("SearchActionMode", ignoreCase = true)
        ) {
            return
        }

        // Only tint the root overlay layout
        if (resName == "action_bar_overlay_layout" && view.parent?.javaClass?.name?.contains("Decor") == true) {
            view.setBackgroundColor(groupedBg)
        }

        // Style sub-page Back button in authentic iOS Blue
        if (view is ImageView && (resName == "up" || resName.contains("back") || resName == "home")) {
            view.setColorFilter(IOS_BLUE)
        }

        // Replace Xiaomi HyperOS hero logo banner in About Phone with crisp iOS 26.5 branding
        if (view is ImageView && !isMainSettings &&
            (resName.contains("hyperos", ignoreCase = true) ||
                resName.contains("miui_logo", ignoreCase = true) ||
                resName.contains("os_logo", ignoreCase = true) ||
                resName.contains("logo_img", ignoreCase = true))
        ) {
            view.setImageDrawable(IosHeroLogoDrawable(dark))
        }

        // ActionBar titles & standalone text elements (including About iPhone hero banner)
        if (view is TextView) {
            val mapped = IosNameMapper.mapName(view.text)
            if (mapped != null) {
                view.text = mapped
            }
            when (resName) {
                "action_bar_title_expand" -> {
                    view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 33f)
                    view.typeface = Typeface.create("sans-serif", Typeface.BOLD)
                    view.letterSpacing = -0.025f
                    view.setTextColor(if (dark) Color.WHITE else Color.parseColor("#000000"))
                }
                "action_bar_title", "action_bar_title_medium" -> {
                    view.typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                    view.setTextColor(if (dark) Color.WHITE else Color.parseColor("#000000"))
                }
            }
            // iOS Blue for action links ("Other...", "Refresh", etc.)
            val txt = view.text?.toString()?.trim() ?: ""
            if (txt == "Other..." || txt == "أخرى..." || txt == "Refresh") {
                view.setTextColor(IOS_BLUE)
            }
        }

        // Main settings list (scroll_headers) AND all sub-page RecyclerViews
        if (cls.contains("RecyclerView") && view is ViewGroup) {
            if (resName == "scroll_headers" || view.id == android.R.id.list || resName == "recycler_view") {
                view.setBackgroundColor(groupedBg)
            }
            attachRecyclerWatcher(view, ctx, isMainSettings)
            styleVisibleChildren(view, ctx, dark, isMainSettings)
            return
        }

        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                traverseAndStyle(view.getChildAt(i), ctx, dark, groupedBg, isMainSettings)
            }
        }
    }

    private fun attachRecyclerWatcher(rv: ViewGroup, ctx: Context, isMainSettings: Boolean) {
        if (rv.getTag(TAG_STYLED_LIST) == true) return
        rv.setTag(TAG_STYLED_LIST, true)

        rv.setOnHierarchyChangeListener(object : ViewGroup.OnHierarchyChangeListener {
            override fun onChildViewAdded(parent: View?, child: View?) {
                if (child != null) {
                    val currentDark = isDarkMode(ctx)
                    child.post {
                        styleSettingsRow(child, ctx, currentDark, isMainSettings)
                    }
                }
            }

            override fun onChildViewRemoved(parent: View?, child: View?) = Unit
        })

        rv.viewTreeObserver.addOnScrollChangedListener {
            val currentDark = isDarkMode(ctx)
            styleVisibleChildren(rv, ctx, currentDark, isMainSettings)
        }
    }

    private fun styleVisibleChildren(rv: ViewGroup, ctx: Context, dark: Boolean, isMainSettings: Boolean) {
        for (i in 0 until rv.childCount) {
            styleSettingsRow(rv.getChildAt(i), ctx, dark, isMainSettings)
        }
    }

    fun styleSettingsRow(row: View, ctx: Context, dark: Boolean, isMainSettings: Boolean) {
        val cls = row.javaClass.name
        if (cls.contains("SlidingButton") || cls.contains("SlidingSwitch") || cls.contains("SeekBar")) {
            return
        }

        var primaryTitle: TextView? = null
        var secondaryText: TextView? = null
        var leadingIcon: ImageView? = null
        var chevronIcon: ImageView? = null
        var hasSwitchOrControl = false

        collectRowElements(row) { v ->
            val vCls = v.javaClass.name
            if (vCls.contains("SlidingButton") || vCls.contains("SlidingSwitch") || vCls.contains("SeekBar")) {
                hasSwitchOrControl = true
                return@collectRowElements
            }
            when (v) {
                is TextView -> {
                    val mapped = IosNameMapper.mapName(v.text)
                    if (mapped != null) v.text = mapped

                    val idName = safeResourceEntryName(ctx, v.id)
                    if (idName == "title" || primaryTitle == null) {
                        if (primaryTitle == null || idName == "title") {
                            if (primaryTitle != null && primaryTitle != v && secondaryText == null) {
                                secondaryText = primaryTitle
                            }
                            primaryTitle = v
                        } else if (secondaryText == null) {
                            secondaryText = v
                        }
                    } else if (secondaryText == null) {
                        secondaryText = v
                    }
                }
                is ImageView -> {
                    val idName = safeResourceEntryName(ctx, v.id)
                    val w = v.layoutParams?.width ?: v.width
                    // Skip refresh buttons, progress spinners, and chevron arrows
                    if (idName.contains("arrow") || idName.contains("right") || idName.contains("chevron")) {
                        chevronIcon = v
                    } else if (idName.contains("refresh") || idName.contains("scan") || idName.contains("progress") ||
                        vCls.contains("Progress") || v.isClickable
                    ) {
                        // Do not wrap interactive buttons like Bluetooth Refresh!
                    } else if (idName == "icon" && (w <= 0 || w < dp(ctx, 52f))) {
                        leadingIcon = v
                    }
                }
            }
        }

        val titleStr = primaryTitle?.text?.toString()?.trim() ?: ""
        if (titleStr.isEmpty()) return

        val isAccount = IosNameMapper.isAccountRow(titleStr)

        // Detect section / category headers (no icon, no switch, no chevron, compact height or uppercase)
        val isCategoryHeader = (
            leadingIcon == null &&
                !hasSwitchOrControl &&
                chevronIcon == null &&
                secondaryText == null &&
                !isAccount &&
                titleStr != "Other..." &&
                titleStr != "أخرى..." &&
                (row.height in 1..dp(ctx, 50f).toInt() || titleStr == titleStr.uppercase())
            )

        if (isCategoryHeader) {
            row.setBackgroundColor(Color.TRANSPARENT)
            primaryTitle?.let { tv ->
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                tv.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                tv.letterSpacing = 0.04f
                tv.setTextColor(IOS_GRAY_LABEL)
                if (tv.text.toString().all { it.code < 128 }) {
                    tv.isAllCaps = true
                }
            }
            return
        }

        // iOS typography for normal & account rows
        primaryTitle?.let { tv ->
            val currentSizeSp = tv.textSize / ctx.resources.displayMetrics.scaledDensity
            if (currentSizeSp in 13f..22f) {
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, if (isAccount) 19f else 16.5f)
                tv.typeface = if (isAccount) {
                    Typeface.create("sans-serif-medium", Typeface.BOLD)
                } else {
                    Typeface.create("sans-serif", Typeface.NORMAL)
                }
                val isActionLink = (titleStr == "Other..." || titleStr == "أخرى...")
                tv.setTextColor(
                    when {
                        isActionLink -> IOS_BLUE
                        dark -> Color.WHITE
                        else -> Color.parseColor("#000000")
                    }
                )
            }
        }

        secondaryText?.let { tv ->
            val mapped = IosNameMapper.mapName(tv.text)
            if (mapped != null) tv.text = mapped
            tv.setTextColor(IOS_GRAY_VALUE)
        }

        chevronIcon?.setColorFilter(
            if (dark) Color.parseColor("#545458") else Color.parseColor("#C7C7CC")
        )

        // Render crisp pure-vector Apple SF-Symbol Squircle icons on Main Settings rows
        if (isMainSettings) {
            leadingIcon?.let { iv ->
                if (!isAccount && iv.visibility == View.VISIBLE) {
                    val lastKey = iv.getTag(TAG_WRAPPED_KEY) as? String
                    if (lastKey != titleStr || iv.drawable !is IosSquircleIconDrawable) {
                        val glyph = IosSfIcons.resolveGlyph(titleStr)
                        val (topCol, botCol) = IosNameMapper.getIosIconGradient(titleStr)
                        val iconPx = dp(ctx, 30f).toInt()
                        iv.layoutParams?.let { lp ->
                            if (lp.width > 0 && lp.height > 0) {
                                lp.width = iconPx
                                lp.height = iconPx
                                iv.layoutParams = lp
                            }
                        }
                        iv.setPadding(0, 0, 0, 0)
                        iv.clearColorFilter()
                        iv.setImageDrawable(IosSquircleIconDrawable(glyph, topCol, botCol))
                        iv.setTag(TAG_WRAPPED_KEY, titleStr)
                    }
                }
            }
        }

        // Apple Account card gets elevated Liquid Glass treatment
        if (isAccount && row.getTag(TAG_STYLED_CARD) != dark) {
            row.background = LiquidGlassSurfaceDrawable(
                cornerRadiusPx = dp(ctx, 22f),
                isDarkMode = dark,
                elevationPx = dp(ctx, 3f),
                isCardMode = true
            )
            row.setTag(TAG_STYLED_CARD, dark)
        }
    }

    private fun collectRowElements(view: View, visitor: (View) -> Unit) {
        visitor(view)
        val cls = view.javaClass.name
        if (cls.contains("SlidingButton") || cls.contains("SlidingSwitch") || cls.contains("SeekBar")) {
            return
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                collectRowElements(view.getChildAt(i), visitor)
            }
        }
    }

    private fun safeResourceEntryName(ctx: Context, id: Int): String {
        if (id == View.NO_ID || id == 0) return ""
        return try {
            ctx.resources.getResourceEntryName(id)
        } catch (_: Throwable) {
            ""
        }
    }

    private class IosHeroLogoDrawable(private val isDarkMode: Boolean) : android.graphics.drawable.Drawable() {
        private val textPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = android.graphics.Paint.Align.CENTER
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            color = if (isDarkMode) Color.WHITE else Color.parseColor("#111318")
        }

        override fun draw(canvas: android.graphics.Canvas) {
            val b = bounds
            if (b.width() <= 0 || b.height() <= 0) return
            textPaint.textSize = (b.height() * 0.62f).coerceIn(48f, 128f)
            val y = b.centerY() - (textPaint.descent() + textPaint.ascent()) * 0.5f
            canvas.drawText("iOS 26.5", b.centerX().toFloat(), y, textPaint)
        }

        override fun setAlpha(alpha: Int) { textPaint.alpha = alpha }
        override fun setColorFilter(cf: android.graphics.ColorFilter?) { textPaint.colorFilter = cf }
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT
    }
}
