package com.zeyad.iosliquidsettings

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/**
 * v3.0 Deep iOS 26/27 Liquid Glass Settings Overhaul for HyperOS 4:
 * - Precision 24x24 SVG SF-Symbol Squircle icons.
 * - Top Circular Apple Account Card ("Zeyad Saber" / "Apple Account, iCloud+, and more")
 *   injected cleanly above the main Settings list with smooth scroll sync.
 * - Zero-overlap About screen hero ("iOS 26" + "Powered by Zeyad", hiding ALL original HyperOS logos).
 * - Deep Wi-Fi & Bluetooth inner redesign: replaces giant blue connected Wi-Fi block with clean
 *   iOS white/dark card + blue checkmark + iOS Blue (i) info buttons on networks & devices.
 */
object IosSettingsStyler {

    private const val TAG_STYLED_LIST = 0x5A710001
    private const val TAG_WRAPPED_KEY = 0x5A710004
    private const val TAG_TOP_ACCOUNT_CARD = 0x5A710007
    private const val TAG_HERO_FIXED = 0x5A710008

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
        val actName = activity.javaClass.name
        val isMainSettings = actName.contains("MiuiSettings")

        try {
            activity.window.setBackgroundDrawable(ColorDrawable(groupedBg))
            @Suppress("DEPRECATION")
            activity.window.statusBarColor = Color.TRANSPARENT
            @Suppress("DEPRECATION")
            activity.window.navigationBarColor = groupedBg
        } catch (_: Throwable) {
        }

        // Detect sub-page type from visible title or activity class
        val pageTitle = findVisibleTitle(root, activity).lowercase()
        val isWifiPage = pageTitle.contains("wi-fi") || pageTitle.contains("wifi") || pageTitle.contains("واي فاي")
        val isBluetoothPage = pageTitle.contains("bluetooth") || pageTitle.contains("بلوتوث")
        val isAboutPage = pageTitle.contains("about") || pageTitle.contains("zeyad 18") ||
            actName.contains("MyDevice", ignoreCase = true) || actName.contains("Device", ignoreCase = true)

        traverseAndStyle(root, activity, dark, groupedBg, isMainSettings, isWifiPage, isBluetoothPage, isAboutPage)

        if (isAboutPage || hasHyperOsHeroText(root)) {
            fixAboutHeroBanner(root, activity, dark)
        }
    }

    private fun findVisibleTitle(view: View, ctx: Context): String {
        if (view is TextView && view.visibility == View.VISIBLE) {
            val resName = safeResourceEntryName(ctx, view.id)
            if (resName == "action_bar_title_expand" || resName == "action_bar_title") {
                val t = view.text?.toString()?.trim() ?: ""
                if (t.isNotEmpty()) return t
            }
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                val found = findVisibleTitle(view.getChildAt(i), ctx)
                if (found.isNotEmpty()) return found
            }
        }
        return ""
    }

    private fun hasHyperOsHeroText(view: View): Boolean {
        if (view is TextView) {
            val t = view.text?.toString()?.lowercase() ?: ""
            if (t.contains("hyperos") || t.contains("26.5 • powered by zeyad") || t == "ios 26") {
                return true
            }
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                if (hasHyperOsHeroText(view.getChildAt(i))) return true
            }
        }
        return false
    }

    /**
     * Fixes the overlapping "Xiaomi HyperOS" / "iOS 26.5" hero logo on About Phone:
     * Hides ALL original HyperOS logo ImageViews & duplicate TextViews and renders ONE
     * clean "iOS 26" + "Powered by Zeyad" hero block.
     */
    private fun fixAboutHeroBanner(root: View, ctx: Context, dark: Boolean) {
        val heroLogoViews = ArrayList<View>()
        findAboutLogoViews(root, ctx, heroLogoViews)
        if (heroLogoViews.isEmpty()) return

        var heroParent: ViewGroup? = null
        for (v in heroLogoViews) {
            val p = v.parent as? ViewGroup
            if (heroParent == null && p != null) heroParent = p
            // Hide every overlapping HyperOS logo view cleanly
            v.visibility = View.GONE
        }

        val parent = heroParent ?: return
        if (parent.getTag(TAG_HERO_FIXED) == dark) return
        parent.setTag(TAG_HERO_FIXED, dark)

        // Remove any previously injected hero
        for (i in parent.childCount - 1 downTo 0) {
            if (parent.getChildAt(i).tag == "ios26_zeyad_hero") {
                parent.removeViewAt(i)
            }
        }

        val heroBox = LinearLayout(ctx).apply {
            tag = "ios26_zeyad_hero"
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(ctx, 16f).toInt(), dp(ctx, 28f).toInt(), dp(ctx, 16f).toInt(), dp(ctx, 16f).toInt())
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        heroBox.addView(TextView(ctx).apply {
            text = "iOS 26"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 44f)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            letterSpacing = -0.03f
            gravity = Gravity.CENTER
            setTextColor(if (dark) Color.WHITE else Color.parseColor("#111318"))
        })

        heroBox.addView(TextView(ctx).apply {
            text = "Powered by Zeyad"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            letterSpacing = 0.02f
            gravity = Gravity.CENTER
            setTextColor(if (dark) Color.parseColor("#B0B4C0") else Color.parseColor("#4A5060"))
            setPadding(dp(ctx, 14f).toInt(), dp(ctx, 5f).toInt(), dp(ctx, 14f).toInt(), dp(ctx, 5f).toInt())
            background = LiquidGlassSurfaceDrawable(
                cornerRadiusPx = dp(ctx, 16f),
                isDarkMode = dark,
                elevationPx = dp(ctx, 2f),
                isCardMode = false
            )
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(ctx, 8f).toInt()
            }
        })

        parent.addView(heroBox, 0)
    }

    private fun findAboutLogoViews(view: View, ctx: Context, out: MutableList<View>) {
        val resName = safeResourceEntryName(ctx, view.id)
        if (view.tag == "ios26_zeyad_hero") return

        if (view is ImageView &&
            (resName.contains("hyperos", ignoreCase = true) ||
                resName.contains("miui_logo", ignoreCase = true) ||
                resName.contains("os_logo", ignoreCase = true) ||
                resName.contains("logo_img", ignoreCase = true) ||
                resName.contains("os_name", ignoreCase = true))
        ) {
            out.add(view)
            return
        }

        if (view is TextView) {
            val t = view.text?.toString()?.trim()?.lowercase() ?: ""
            if (t == "xiaomi hyperos" || t == "ios 26" || t == "26.5 • powered by zeyad" || t == "26.5" || t == "4.0.2.0") {
                out.add(view)
                return
            }
        }

        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                findAboutLogoViews(view.getChildAt(i), ctx, out)
            }
        }
    }

    private fun traverseAndStyle(
        view: View,
        ctx: Context,
        dark: Boolean,
        groupedBg: Int,
        isMainSettings: Boolean,
        isWifiPage: Boolean,
        isBluetoothPage: Boolean,
        isAboutPage: Boolean
    ) {
        val cls = view.javaClass.name
        val resName = safeResourceEntryName(ctx, view.id)

        if (resName.contains("search", ignoreCase = true) ||
            cls.contains("OverlayMask", ignoreCase = true) ||
            cls.contains("SearchMode", ignoreCase = true) ||
            cls.contains("SearchActionMode", ignoreCase = true)
        ) {
            return
        }

        if (resName == "action_bar_overlay_layout" && view.parent?.javaClass?.name?.contains("Decor") == true) {
            view.setBackgroundColor(groupedBg)
        }

        // Authentic iOS Blue Back button on sub-pages
        if (view is ImageView && (resName == "up" || resName.contains("back") || resName == "home")) {
            view.setColorFilter(IOS_BLUE)
        }

        if (view is TextView && view.tag != "ios26_zeyad_hero") {
            val mapped = IosNameMapper.mapName(view.text, isMainSettings)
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
            if (isMainSettings && resName == "scroll_headers") {
                injectTopAccountHeaderCard(view, ctx, dark)
            }
            attachRecyclerWatcher(view, ctx, isMainSettings, isWifiPage, isBluetoothPage)
            styleVisibleChildren(view, ctx, dark, isMainSettings, isWifiPage, isBluetoothPage)
            return
        }

        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                traverseAndStyle(
                    view.getChildAt(i),
                    ctx,
                    dark,
                    groupedBg,
                    isMainSettings,
                    isWifiPage,
                    isBluetoothPage,
                    isAboutPage
                )
            }
        }
    }

    /**
     * Injects an authentic iOS Circular Apple Account Card right at the top of Main Settings
     * above "About" & "Wi-Fi", synced smoothly with scroll_headers scroll offset.
     */
    private fun injectTopAccountHeaderCard(scrollHeaders: ViewGroup, ctx: Context, dark: Boolean) {
        val springParent = scrollHeaders.parent as? ViewGroup ?: return
        val hostParent = springParent.parent as? ViewGroup ?: return

        val existing = hostParent.findViewWithTag<View>("ios_top_account_card")
        if (existing != null) {
            if (existing.getTag(TAG_TOP_ACCOUNT_CARD) == dark) return
            hostParent.removeView(existing)
        }

        val cardHeightPx = dp(ctx, 82f).toInt()
        val extraTopPad = cardHeightPx + dp(ctx, 18f).toInt()
        if (scrollHeaders.paddingTop < extraTopPad) {
            scrollHeaders.setPadding(
                scrollHeaders.paddingLeft,
                scrollHeaders.paddingTop + extraTopPad,
                scrollHeaders.paddingRight,
                scrollHeaders.paddingBottom
            )
            scrollHeaders.clipToPadding = false
        }

        val card = LinearLayout(ctx).apply {
            tag = "ios_top_account_card"
            setTag(TAG_TOP_ACCOUNT_CARD, dark)
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val hPad = dp(ctx, 16f).toInt()
            val vPad = dp(ctx, 12f).toInt()
            setPadding(hPad, vPad, hPad, vPad)
            background = LiquidGlassSurfaceDrawable(
                cornerRadiusPx = dp(ctx, 22f),
                isDarkMode = dark,
                elevationPx = dp(ctx, 3f),
                isCardMode = true
            )
            isClickable = true
            isFocusable = true
            setOnClickListener {
                try {
                    val intent = Intent(Settings.ACTION_SYNC_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    ctx.startActivity(intent)
                } catch (_: Throwable) {
                }
            }
        }

        // Circular Apple Account Avatar ("Z")
        val avatarSize = dp(ctx, 54f).toInt()
        val avatar = TextView(ctx).apply {
            text = "Z"
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(Color.WHITE)
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#5AC8FA"), Color.parseColor("#007AFF"))
            ).apply {
                shape = GradientDrawable.OVAL
            }
            layoutParams = LinearLayout.LayoutParams(avatarSize, avatarSize).apply {
                marginEnd = dp(ctx, 14f).toInt()
            }
        }
        card.addView(avatar)

        // Name + Subtitle
        val textCol = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        textCol.addView(TextView(ctx).apply {
            text = "Zeyad Saber"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 19.5f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(if (dark) Color.WHITE else Color.parseColor("#000000"))
        })
        textCol.addView(TextView(ctx).apply {
            text = "Apple Account, iCloud+, and more"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(IOS_GRAY_VALUE)
            setPadding(0, dp(ctx, 2f).toInt(), 0, 0)
        })
        card.addView(textCol)

        // Subtle iOS chevron
        card.addView(TextView(ctx).apply {
            text = "›"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            setTextColor(if (dark) Color.parseColor("#545458") else Color.parseColor("#C7C7CC"))
        })

        val lp = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            cardHeightPx
        ).apply {
            leftMargin = dp(ctx, 16f).toInt()
            rightMargin = dp(ctx, 16f).toInt()
            topMargin = springParent.top + dp(ctx, 8f).toInt()
        }
        hostParent.addView(card, lp)

        // Keep card synced with scroll_headers vertical scroll offset
        val syncCardPosition = {
            try {
                val offset = scrollHeaders.javaClass
                    .getMethod("computeVerticalScrollOffset")
                    .invoke(scrollHeaders) as? Int ?: 0
                card.translationY = -offset.toFloat()
                card.alpha = (1f - (offset / dp(ctx, 120f))).coerceIn(0f, 1f)
                card.visibility = if (card.alpha <= 0.02f) View.INVISIBLE else View.VISIBLE
            } catch (_: Throwable) {
            }
        }

        scrollHeaders.viewTreeObserver.addOnScrollChangedListener { syncCardPosition() }
        scrollHeaders.post {
            val updatedTop = springParent.top + dp(ctx, 8f).toInt()
            (card.layoutParams as? ViewGroup.MarginLayoutParams)?.let { mlp ->
                if (mlp.topMargin != updatedTop) {
                    mlp.topMargin = updatedTop
                    card.layoutParams = mlp
                }
            }
            syncCardPosition()
        }
    }

    private fun attachRecyclerWatcher(
        rv: ViewGroup,
        ctx: Context,
        isMainSettings: Boolean,
        isWifiPage: Boolean,
        isBluetoothPage: Boolean
    ) {
        if (rv.getTag(TAG_STYLED_LIST) == true) return
        rv.setTag(TAG_STYLED_LIST, true)

        rv.setOnHierarchyChangeListener(object : ViewGroup.OnHierarchyChangeListener {
            override fun onChildViewAdded(parent: View?, child: View?) {
                if (child != null) {
                    val currentDark = isDarkMode(ctx)
                    child.post {
                        styleSettingsRow(child, ctx, currentDark, isMainSettings, isWifiPage, isBluetoothPage)
                    }
                }
            }

            override fun onChildViewRemoved(parent: View?, child: View?) = Unit
        })

        rv.viewTreeObserver.addOnScrollChangedListener {
            val currentDark = isDarkMode(ctx)
            styleVisibleChildren(rv, ctx, currentDark, isMainSettings, isWifiPage, isBluetoothPage)
        }
    }

    private fun styleVisibleChildren(
        rv: ViewGroup,
        ctx: Context,
        dark: Boolean,
        isMainSettings: Boolean,
        isWifiPage: Boolean,
        isBluetoothPage: Boolean
    ) {
        for (i in 0 until rv.childCount) {
            styleSettingsRow(rv.getChildAt(i), ctx, dark, isMainSettings, isWifiPage, isBluetoothPage)
        }
    }

    fun styleSettingsRow(
        row: View,
        ctx: Context,
        dark: Boolean,
        isMainSettings: Boolean,
        isWifiPage: Boolean,
        isBluetoothPage: Boolean
    ) {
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
                    val mapped = IosNameMapper.mapName(v.text, isMainSettings)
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
                    if (idName.contains("arrow") || idName.contains("right") || idName.contains("chevron") ||
                        idName.contains("detail") || idName.contains("info")
                    ) {
                        chevronIcon = v
                    } else if (idName.contains("refresh") || idName.contains("scan") || idName.contains("progress") ||
                        vCls.contains("Progress") || v.isClickable
                    ) {
                        // Never wrap interactive refresh/scan buttons
                    } else if (idName == "icon" && (w <= 0 || w < dp(ctx, 52f))) {
                        leadingIcon = v
                    }
                }
            }
        }

        val titleStr = primaryTitle?.text?.toString()?.trim() ?: ""
        if (titleStr.isEmpty()) return

        val subStr = secondaryText?.text?.toString()?.trim()?.lowercase() ?: ""
        val isConnectedWifiCard = isWifiPage &&
            (subStr.contains("connected") || subStr.contains("متصل") || subStr.contains("no internet"))

        // Deep Wi-Fi Inner Redesign: transform HyperOS giant solid-blue connected card -> iOS clean card + blue checkmark + (i)
        if (isConnectedWifiCard) {
            row.background = GradientDrawable().apply {
                setColor(if (dark) Color.parseColor("#1C1C1E") else Color.WHITE)
                cornerRadius = dp(ctx, 18f)
            }
            primaryTitle?.setTextColor(if (dark) Color.WHITE else Color.parseColor("#000000"))
            secondaryText?.setTextColor(IOS_GRAY_VALUE)
            leadingIcon?.let { iv ->
                iv.clearColorFilter()
                iv.setImageDrawable(IosCheckmarkDrawable(IOS_BLUE))
            }
            chevronIcon?.let { iv ->
                iv.clearColorFilter()
                iv.setImageDrawable(IosInfoCircleDrawable(IOS_BLUE))
            }
            return
        }

        // Deep Wi-Fi & Bluetooth device rows: replace gray arrow with authentic iOS Blue (i) info circle
        if ((isWifiPage || isBluetoothPage) && chevronIcon != null && !hasSwitchOrControl) {
            val isNetworkOrDeviceRow = leadingIcon != null || subStr.contains("saved") ||
                subStr.contains("connecting") || subStr.contains("paired")
            if (isNetworkOrDeviceRow) {
                chevronIcon?.let { iv ->
                    iv.clearColorFilter()
                    iv.setImageDrawable(IosInfoCircleDrawable(IOS_BLUE))
                }
            }
        }

        val isAccount = IosNameMapper.isAccountRow(titleStr)

        // Category / Section headers -> crisp transparent uppercase iOS labels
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

        // Typography refinement
        primaryTitle?.let { tv ->
            val currentSizeSp = tv.textSize / ctx.resources.displayMetrics.scaledDensity
            if (currentSizeSp in 13f..22f) {
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16.5f)
                tv.typeface = Typeface.create("sans-serif", Typeface.NORMAL)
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
            val mapped = IosNameMapper.mapName(tv.text, isMainSettings)
            if (mapped != null) tv.text = mapped
            tv.setTextColor(IOS_GRAY_VALUE)
        }

        if (!isWifiPage && !isBluetoothPage) {
            chevronIcon?.setColorFilter(
                if (dark) Color.parseColor("#545458") else Color.parseColor("#C7C7CC")
            )
        }

        // Precision SVG SF-Symbol Squircle icons on Main Settings rows
        if (isMainSettings) {
            leadingIcon?.let { iv ->
                if (iv.visibility == View.VISIBLE) {
                    val lastKey = iv.getTag(TAG_WRAPPED_KEY) as? String
                    if (lastKey != titleStr || iv.drawable !is IosSquircleIconDrawable) {
                        val iconKind = SvgPathRenderer.resolveIcon(titleStr)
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
                        iv.setImageDrawable(IosSquircleIconDrawable(iconKind, topCol, botCol))
                        iv.setTag(TAG_WRAPPED_KEY, titleStr)
                    }
                }
            }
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

    /** Crisp iOS Blue (i) info button drawable for Wi-Fi networks & Bluetooth devices. */
    private class IosInfoCircleDrawable(private val accent: Int) : Drawable() {
        private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            style = Paint.Style.STROKE
            strokeWidth = 3.2f
        }
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            style = Paint.Style.FILL
            strokeCap = Paint.Cap.ROUND
        }

        override fun draw(canvas: Canvas) {
            val b = bounds
            if (b.width() <= 0 || b.height() <= 0) return
            val side = minOf(b.width(), b.height()).toFloat()
            val r = side * 0.40f
            val cx = b.centerX().toFloat()
            val cy = b.centerY().toFloat()
            ringPaint.strokeWidth = (side * 0.065f).coerceAtLeast(2.2f)
            canvas.drawCircle(cx, cy, r, ringPaint)
            canvas.drawCircle(cx, cy - r * 0.36f, r * 0.11f, fillPaint)
            fillPaint.strokeWidth = (side * 0.085f).coerceAtLeast(2.4f)
            fillPaint.style = Paint.Style.STROKE
            canvas.drawLine(cx, cy - r * 0.08f, cx, cy + r * 0.42f, fillPaint)
            fillPaint.style = Paint.Style.FILL
        }

        override fun setAlpha(alpha: Int) {
            ringPaint.alpha = alpha
            fillPaint.alpha = alpha
        }

        override fun setColorFilter(cf: ColorFilter?) {
            ringPaint.colorFilter = cf
            fillPaint.colorFilter = cf
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    /** Crisp iOS Blue checkmark drawable for the active connected Wi-Fi network. */
    private class IosCheckmarkDrawable(private val accent: Int) : Drawable() {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        override fun draw(canvas: Canvas) {
            val b = bounds
            if (b.width() <= 0 || b.height() <= 0) return
            val side = minOf(b.width(), b.height()).toFloat()
            val cx = b.centerX().toFloat()
            val cy = b.centerY().toFloat()
            p.strokeWidth = (side * 0.10f).coerceAtLeast(3.0f)
            val path = android.graphics.Path().apply {
                moveTo(cx - side * 0.28f, cy + side * 0.02f)
                lineTo(cx - side * 0.07f, cy + side * 0.24f)
                lineTo(cx + side * 0.30f, cy - side * 0.22f)
            }
            canvas.drawPath(path, p)
        }

        override fun setAlpha(alpha: Int) { p.alpha = alpha }
        override fun setColorFilter(cf: ColorFilter?) { p.colorFilter = cf }
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }
}
