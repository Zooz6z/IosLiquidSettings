package com.zeyad.iosliquidsettings

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView

/**
 * Applies authentic iOS 26/27 Liquid Glass Settings visuals to HyperOS 4 com.android.settings
 * without colliding with IosLiquidSwitch or existing floating search bar modules.
 *
 * v1.1 Fixes:
 * - Never paints opaque background on overlay SpringBackLayout (search_result_spring_back),
 *   fixing the blank settings screen in HyperOS 4.
 * - Leaves user's existing floating Search bar untouched.
 * - Handles RecyclerView view recycling cleanly via scroll/layout listeners + original glyph cache.
 */
object IosSettingsStyler {

    private const val TAG_STYLED_LIST = 0x5A710001
    private const val TAG_STYLED_ROW = 0x5A710002
    private const val TAG_WRAPPED_KEY = 0x5A710004
    private const val TAG_ORIG_GLYPH = 0x5A710005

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

        try {
            activity.window.setBackgroundDrawable(ColorDrawable(groupedBg))
            @Suppress("DEPRECATION")
            activity.window.statusBarColor = Color.TRANSPARENT
            @Suppress("DEPRECATION")
            activity.window.navigationBarColor = groupedBg
        } catch (_: Throwable) {
        }

        traverseAndStyle(root, activity, dark, groupedBg)
    }

    private fun traverseAndStyle(view: View, ctx: Context, dark: Boolean, groupedBg: Int) {
        val cls = view.javaClass.name
        val resName = safeResourceEntryName(ctx, view.id)

        // Never paint opaque backgrounds on search overlay layers!
        if (resName.contains("search", ignoreCase = true) ||
            cls.contains("OverlayMask", ignoreCase = true) ||
            cls.contains("SearchMode", ignoreCase = true) ||
            cls.contains("SearchActionMode", ignoreCase = true)
        ) {
            return
        }

        // Only tint the root overlay layout, never sibling SpringBackLayouts
        if (resName == "action_bar_overlay_layout" && view.parent?.javaClass?.name?.contains("Decor") == true) {
            view.setBackgroundColor(groupedBg)
        }

        // Large & collapsed iOS ActionBar titles
        if (view is TextView) {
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
            val mapped = IosNameMapper.mapName(view.text)
            if (mapped != null) {
                view.text = mapped
            }
        }

        // Main settings list (scroll_headers) or sub-page preference RecyclerView
        if (cls.contains("RecyclerView") && view is ViewGroup) {
            if (resName == "scroll_headers" || view.id == android.R.id.list || resName == "recycler_view") {
                view.setBackgroundColor(groupedBg)
            }
            attachRecyclerWatcher(view, ctx)
            styleVisibleChildren(view, ctx, dark)
            return
        }

        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                traverseAndStyle(view.getChildAt(i), ctx, dark, groupedBg)
            }
        }
    }

    private fun attachRecyclerWatcher(rv: ViewGroup, ctx: Context) {
        if (rv.getTag(TAG_STYLED_LIST) == true) return
        rv.setTag(TAG_STYLED_LIST, true)

        rv.setOnHierarchyChangeListener(object : ViewGroup.OnHierarchyChangeListener {
            override fun onChildViewAdded(parent: View?, child: View?) {
                if (child != null) {
                    val currentDark = isDarkMode(ctx)
                    child.post {
                        styleSettingsRow(child, ctx, currentDark)
                    }
                }
            }

            override fun onChildViewRemoved(parent: View?, child: View?) = Unit
        })

        // Re-apply on scroll/layout so recycled ViewHolders get updated iOS icons & names
        rv.viewTreeObserver.addOnScrollChangedListener {
            val currentDark = isDarkMode(ctx)
            styleVisibleChildren(rv, ctx, currentDark)
        }
    }

    private fun styleVisibleChildren(rv: ViewGroup, ctx: Context, dark: Boolean) {
        for (i in 0 until rv.childCount) {
            styleSettingsRow(rv.getChildAt(i), ctx, dark)
        }
    }

    fun styleSettingsRow(row: View, ctx: Context, dark: Boolean) {
        val cls = row.javaClass.name
        if (cls.contains("SlidingButton") || cls.contains("SlidingSwitch") || cls.contains("SeekBar")) {
            return
        }

        var primaryTitle: TextView? = null
        var secondaryText: TextView? = null
        var leadingIcon: ImageView? = null
        var chevronIcon: ImageView? = null

        collectRowElements(row) { v ->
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
                    if (idName.contains("arrow") || idName.contains("right") || idName.contains("chevron")) {
                        chevronIcon = v
                    } else if (idName == "icon" || leadingIcon == null) {
                        if (w <= 0 || w < dp(ctx, 56f)) {
                            leadingIcon = v
                        }
                    }
                }
            }
        }

        val titleStr = primaryTitle?.text?.toString()?.trim() ?: ""
        if (titleStr.isEmpty()) return

        val isAccount = IosNameMapper.isAccountRow(titleStr)

        // Typography refinement (clean iOS SF-style hierarchy)
        primaryTitle?.let { tv ->
            val currentSizeSp = tv.textSize / ctx.resources.displayMetrics.scaledDensity
            if (currentSizeSp in 13f..21f) {
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, if (isAccount) 19f else 16.5f)
                tv.typeface = if (isAccount) {
                    Typeface.create("sans-serif-medium", Typeface.BOLD)
                } else {
                    Typeface.create("sans-serif", Typeface.NORMAL)
                }
                tv.setTextColor(if (dark) Color.WHITE else Color.parseColor("#000000"))
            }
        }

        secondaryText?.let { tv ->
            val mapped = IosNameMapper.mapName(tv.text)
            if (mapped != null) tv.text = mapped
            tv.setTextColor(Color.parseColor("#8E8E93"))
        }

        chevronIcon?.setColorFilter(
            if (dark) Color.parseColor("#545458") else Color.parseColor("#C7C7CC")
        )

        // Wrap leading icon into authentic iOS Squircle tile (skip account avatar)
        leadingIcon?.let { iv ->
            if (!isAccount && iv.visibility == View.VISIBLE && iv.drawable != null) {
                val lastKey = iv.getTag(TAG_WRAPPED_KEY) as? String
                val currentDrawable = iv.drawable
                if (currentDrawable !is IosSquircleIconDrawable) {
                    // Fresh glyph from MIUIX -> cache and wrap
                    val raw = currentDrawable.constantState?.newDrawable()?.mutate() ?: currentDrawable
                    iv.setTag(TAG_ORIG_GLYPH, raw)
                    applySquircle(iv, raw, titleStr, ctx)
                } else if (lastKey != titleStr) {
                    // Recycled row with new title -> re-tint tile with cached glyph
                    val cached = iv.getTag(TAG_ORIG_GLYPH) as? Drawable
                    if (cached != null) {
                        applySquircle(iv, cached, titleStr, ctx)
                    }
                }
            }
        }

        // Apple Account card gets elevated Liquid Glass card treatment
        if (isAccount) {
            if (row.getTag(TAG_STYLED_ROW) != "account_$dark") {
                row.background = LiquidGlassSurfaceDrawable(
                    cornerRadiusPx = dp(ctx, 22f),
                    isDarkMode = dark,
                    elevationPx = dp(ctx, 3f),
                    isCardMode = true
                )
                row.setTag(TAG_STYLED_ROW, "account_$dark")
            }
            return
        }

        // Keep HyperOS card grouping intact when already card-shaped, or apply clean iOS row surface
        val styleKey = "row_${dark}_${leadingIcon != null}"
        if (row.getTag(TAG_STYLED_ROW) != styleKey) {
            val isCategoryHeader = (leadingIcon == null && secondaryText == null &&
                (primaryTitle?.textSize ?: 0f) / ctx.resources.displayMetrics.scaledDensity < 14.5f)
            if (isCategoryHeader) {
                row.setBackgroundColor(Color.TRANSPARENT)
                primaryTitle?.setTextColor(Color.parseColor("#8E8E93"))
            } else {
                row.background = IosGroupedRowDrawable(
                    isDarkMode = dark,
                    cornerRadiusPx = dp(ctx, 18f),
                    dividerInsetStartPx = if (leadingIcon != null) dp(ctx, 58f) else dp(ctx, 18f),
                    hairlinePx = dp(ctx, 0.55f).coerceAtLeast(1f)
                )
            }
            row.setTag(TAG_STYLED_ROW, styleKey)
        }
    }

    private fun applySquircle(iv: ImageView, rawGlyph: Drawable, titleStr: String, ctx: Context) {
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
        iv.setImageDrawable(IosSquircleIconDrawable(rawGlyph, topCol, botCol))
        iv.setTag(TAG_WRAPPED_KEY, titleStr)
    }

    private fun collectRowElements(view: View, visitor: (View) -> Unit) {
        val cls = view.javaClass.name
        if (cls.contains("SlidingButton") || cls.contains("SlidingSwitch") || cls.contains("SeekBar")) {
            return
        }
        visitor(view)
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

    private class IosGroupedRowDrawable(
        isDarkMode: Boolean,
        private val cornerRadiusPx: Float,
        private val dividerInsetStartPx: Float,
        private val hairlinePx: Float
    ) : Drawable() {

        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = if (isDarkMode) Color.parseColor("#1C1C1E") else Color.parseColor("#FFFFFF")
        }

        private val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = if (isDarkMode) Color.parseColor("#38383A") else Color.parseColor("#E5E5EA")
        }

        override fun draw(canvas: Canvas) {
            val b = bounds
            if (b.width() <= 0 || b.height() <= 0) return

            canvas.drawRoundRect(
                b.left.toFloat(),
                b.top.toFloat(),
                b.right.toFloat(),
                b.bottom.toFloat(),
                cornerRadiusPx,
                cornerRadiusPx,
                bgPaint
            )

            val y = b.bottom - hairlinePx
            if (b.width() > dividerInsetStartPx + 24f) {
                canvas.drawRect(
                    b.left + dividerInsetStartPx,
                    y,
                    b.right - 16f,
                    b.bottom.toFloat(),
                    dividerPaint
                )
            }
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
}
