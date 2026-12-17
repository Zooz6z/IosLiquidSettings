package com.zeyad.iosliquidsettings

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.LayerDrawable
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView

/**
 * Applies authentic iOS 26/27 Liquid Glass Settings visuals to HyperOS 4 com.android.settings
 * without colliding with IosLiquidSwitch (never touches SlidingButton/SlidingSwitch/SeekBar).
 */
object IosSettingsStyler {

    private const val TAG_STYLED_LIST = 0x5A710001
    private const val TAG_STYLED_ROW = 0x5A710002
    private const val TAG_STYLED_SEARCH = 0x5A710003
    private const val TAG_WRAPPED_ICON = 0x5A710004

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

        // 1. Root & structural HyperOS 4 Settings containers -> Apple systemGroupedBackground
        if (cls.contains("ActionBarOverlayLayout") ||
            cls.contains("NestedHeaderLayout") ||
            cls.contains("SpringBackLayout") ||
            resName == "action_bar_overlay_layout" ||
            resName == "nestedheaderlayout" ||
            resName == "springbacklayout"
        ) {
            view.setBackgroundColor(groupedBg)
        }

        // 2. ActionBarContainer -> clean iOS translucent canvas header
        if (cls.contains("ActionBarContainer") || resName == "action_bar_container") {
            val headerColor = if (dark) Color.argb(235, 0, 0, 0) else Color.argb(238, 242, 242, 247)
            view.setBackgroundColor(headerColor)
            view.elevation = 0f
        }

        // 3. Large & collapsed iOS ActionBar titles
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
            // Rename any text already set before hook attached
            val mapped = IosNameMapper.mapName(view.text)
            if (mapped != null) {
                view.text = mapped
            }
        }

        // 4. Floating Liquid Glass Search Pill (SearchModeStubView / SearchActionModeView)
        if (cls.contains("SearchModeStubView") ||
            cls.contains("SearchActionModeView") ||
            resName == "header_view" ||
            resName == "search_panel"
        ) {
            styleSearchContainer(view, ctx, dark)
        }

        // 5. RecyclerView (main scroll_headers + sub-page preference lists)
        if (cls.contains("RecyclerView") && view is ViewGroup) {
            view.setBackgroundColor(groupedBg)
            view.clipToPadding = false
            attachRecyclerWatcher(view, ctx, dark)
            for (i in 0 until view.childCount) {
                styleSettingsRow(view.getChildAt(i), ctx, dark)
            }
            return
        }

        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                traverseAndStyle(view.getChildAt(i), ctx, dark, groupedBg)
            }
        }
    }

    private fun styleSearchContainer(container: View, ctx: Context, dark: Boolean) {
        if (container.getTag(TAG_STYLED_SEARCH) == dark) return
        container.setTag(TAG_STYLED_SEARCH, dark)

        // Find the inner search box or style the container directly
        val target: View = if (container is ViewGroup && container.childCount > 0) {
            findSearchBoxTarget(container) ?: container
        } else {
            container
        }

        val radius = dp(ctx, 20f)
        val elev = dp(ctx, 4f)
        target.background = LiquidGlassSurfaceDrawable(
            cornerRadiusPx = radius,
            isDarkMode = dark,
            elevationPx = elev,
            isCardMode = false
        )

        if (container is ViewGroup) {
            styleSearchTextChildren(container, dark)
        }
    }

    private fun findSearchBoxTarget(group: ViewGroup): View? {
        for (i in 0 until group.childCount) {
            val child = group.getChildAt(i)
            val name = child.javaClass.simpleName
            if (child is EditText || name.contains("Search", ignoreCase = true) || child.background != null) {
                if (child is ViewGroup) return child
                return group
            }
        }
        return group
    }

    private fun styleSearchTextChildren(group: ViewGroup, dark: Boolean) {
        val hintColor = if (dark) Color.parseColor("#8E8E93") else Color.parseColor("#7A7A80")
        val textColor = if (dark) Color.WHITE else Color.parseColor("#111318")
        for (i in 0 until group.childCount) {
            val c = group.getChildAt(i)
            if (c is TextView) {
                c.setTextColor(textColor)
                c.setHintTextColor(hintColor)
                val mapped = IosNameMapper.mapName(c.text)
                if (mapped != null) c.text = mapped
                val mappedHint = IosNameMapper.mapName(c.hint)
                if (mappedHint != null) c.hint = mappedHint
            } else if (c is ViewGroup) {
                styleSearchTextChildren(c, dark)
            }
        }
    }

    private fun attachRecyclerWatcher(rv: ViewGroup, ctx: Context, dark: Boolean) {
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
    }

    fun styleSettingsRow(row: View, ctx: Context, dark: Boolean) {
        // Never touch switches/sliders directly (owned by IosLiquidSwitch)
        val cls = row.javaClass.name
        if (cls.contains("SlidingButton") || cls.contains("SlidingSwitch") || cls.contains("SeekBar")) {
            return
        }

        // Collect title + summary TextViews and leading icon ImageView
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
        val isAccount = IosNameMapper.isAccountRow(titleStr)

        // Typography refinement (clean iOS SF-style hierarchy)
        primaryTitle?.let { tv ->
            val currentSizeSp = tv.textSize / ctx.resources.displayMetrics.scaledDensity
            if (currentSizeSp in 13f..20f) {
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
            tv.setTextColor(if (dark) Color.parseColor("#8E8E93") else Color.parseColor("#8E8E93"))
        }

        // Subtle iOS chevron tint
        chevronIcon?.setColorFilter(
            if (dark) Color.parseColor("#545458") else Color.parseColor("#C7C7CC")
        )

        // Wrap leading icon into authentic iOS Squircle tile (skip account avatar)
        leadingIcon?.let { iv ->
            if (!isAccount && iv.visibility == View.VISIBLE && iv.drawable != null &&
                iv.drawable !is IosSquircleIconDrawable
            ) {
                val alreadyKey = iv.getTag(TAG_WRAPPED_ICON) as? String
                if (alreadyKey != titleStr) {
                    val (topCol, botCol) = IosNameMapper.getIosIconGradient(titleStr)
                    val rawDrawable = iv.drawable.constantState?.newDrawable()?.mutate() ?: iv.drawable
                    val iconPx = dp(ctx, 30f).toInt()
                    iv.layoutParams?.let { lp ->
                        if (lp.width > 0 && lp.height > 0) {
                            lp.width = iconPx
                            lp.height = iconPx
                            iv.layoutParams = lp
                        }
                    }
                    iv.setPadding(0, 0, 0, 0)
                    iv.setImageDrawable(IosSquircleIconDrawable(rawDrawable, topCol, botCol))
                    iv.setTag(TAG_WRAPPED_ICON, titleStr)
                }
            }
        }

        // Apple Account card gets elevated Liquid Glass card treatment
        if (isAccount) {
            row.background = LiquidGlassSurfaceDrawable(
                cornerRadiusPx = dp(ctx, 22f),
                isDarkMode = dark,
                elevationPx = dp(ctx, 3f),
                isCardMode = true
            )
            row.setTag(TAG_STYLED_ROW, dark)
            return
        }

        // Inset grouped card + hairline divider polish for normal preference rows
        if (row.getTag(TAG_STYLED_ROW) != dark && primaryTitle != null) {
            val isCategoryHeader = (leadingIcon == null && secondaryText == null &&
                (primaryTitle?.textSize ?: 0f) / ctx.resources.displayMetrics.scaledDensity < 14.5f)
            if (!isCategoryHeader) {
                row.background = IosGroupedRowDrawable(
                    isDarkMode = dark,
                    cornerRadiusPx = dp(ctx, 18f),
                    dividerInsetStartPx = if (leadingIcon != null) dp(ctx, 58f) else dp(ctx, 18f),
                    hairlinePx = dp(ctx, 0.55f).coerceAtLeast(1f)
                )
            } else {
                row.setBackgroundColor(Color.TRANSPARENT)
                primaryTitle?.setTextColor(Color.parseColor("#8E8E93"))
            }
            row.setTag(TAG_STYLED_ROW, dark)
        }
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

    /**
     * Clean iOS inset-grouped row background with subtle bottom hairline divider
     * starting after the icon column (exact Apple Settings look).
     */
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

            // Crisp iOS hairline separator at bottom inset past the squircle icon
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

        override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {
            bgPaint.colorFilter = colorFilter
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT
    }
}
