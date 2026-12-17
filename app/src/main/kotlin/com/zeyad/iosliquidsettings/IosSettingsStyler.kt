package com.zeyad.iosliquidsettings

import android.app.Activity
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.provider.Settings
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.CompoundButton
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.cos
import kotlin.math.sin

/**
 * v4.2 Pixel-Locked iOS 26 Settings Engine for HyperOS 4:
 * - Zero ghost transparency / zero overlap on scroll: Top Account Card & Wi-Fi/BT Hero Cards
 *   track RecyclerView's actual first-child top coordinate pixel-for-pixel at solid alpha=1.0,
 *   scrolling cleanly off-screen instead of fading behind text.
 * - Smart real-time state awareness: Bluetooth discoverable caption ONLY shows when Bluetooth
 *   is actually ON (checks BluetoothManager + live toggle state).
 * - Immediate Connected Wi-Fi transformation on first paint (no waiting for scroll): recursively
 *   strips the giant solid blue HyperOS box, injects a crisp large iOS Blue checkmark (✓) on the
 *   left, tints lock/signal dark, and puts a crisp iOS Blue (i) info button on the right.
 * - Never touches section header refresh buttons (fixes blue (i) on Bluetooth "OTHER DEVICES").
 */
object IosSettingsStyler {

    private const val TAG_STYLED_LIST = 0x5A710001
    private const val TAG_WRAPPED_KEY = 0x5A710004
    private const val TAG_TOP_CARD_DARK = 0x5A710007
    private const val TAG_HERO_FIXED = 0x5A710008
    private const val TAG_ORIG_PAD_TOP = 0x5A710009
    private const val TAG_SUB_HERO_DARK = 0x5A71000A
    private const val TAG_PAD_LOCKED = 0x5A71000B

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

        val pageTitle = findVisibleTitle(root, activity).lowercase()
        val isWifiPage = !isMainSettings && (
            pageTitle.contains("wi-fi") || pageTitle.contains("wifi") || pageTitle.contains("واي فاي") ||
                containsKeywordText(root, "connectivity assist") || containsKeywordText(root, "other networks") ||
                containsKeywordText(root, "available networks")
            )
        val isBluetoothPage = !isMainSettings && !isWifiPage && (
            pageTitle.contains("bluetooth") || pageTitle.contains("بلوتوث") ||
                containsKeywordText(root, "other devices") || containsKeywordText(root, "available devices")
            )
        val isAboutPage = !isMainSettings && (
            pageTitle.contains("about") || pageTitle.contains("zeyad 18") ||
                actName.contains("MyDevice", ignoreCase = true) || hasHyperOsHeroText(root)
            )

        traverseAndStyle(root, activity, dark, groupedBg, isMainSettings, isWifiPage, isBluetoothPage)

        if (isAboutPage) {
            fixAboutHeroBanner(root, activity, dark)
        }

        // Extra delayed pass so async-bound Wi-Fi/Bluetooth rows (like the connected Wi-Fi card)
        // get transformed immediately on open without needing the user to scroll!
        if (isWifiPage || isBluetoothPage) {
            root.postDelayed({
                try {
                    traverseAndStyle(root, activity, dark, groupedBg, isMainSettings, isWifiPage, isBluetoothPage)
                } catch (_: Throwable) {
                }
            }, 220L)
        }
    }

    private fun isBluetoothCurrentlyEnabled(ctx: Context, root: View): Boolean {
        // 1. Check live toggle switch inside Bluetooth settings if present
        findFirstSwitch(root)?.let { sw -> return sw.isChecked }
        // 2. Fallback to system BluetoothManager
        return try {
            val bm = ctx.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            bm?.adapter?.isEnabled == true
        } catch (_: Throwable) {
            false
        }
    }

    private fun findFirstSwitch(view: View): CompoundButton? {
        if (view is CompoundButton) return view
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                val found = findFirstSwitch(view.getChildAt(i))
                if (found != null) return found
            }
        }
        return null
    }

    private fun findVisibleTitle(view: View, ctx: Context): String {
        if (view is TextView && view.visibility == View.VISIBLE) {
            val resName = safeResourceEntryName(ctx, view.id)
            if (resName == "action_bar_title_expand" || resName == "action_bar_title" || resName == "action_bar_title_medium") {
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

    private fun containsKeywordText(view: View, keyword: String): Boolean {
        if (view is TextView && view.visibility == View.VISIBLE) {
            val t = view.text?.toString()?.lowercase() ?: ""
            if (t.contains(keyword)) return true
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                if (containsKeywordText(view.getChildAt(i), keyword)) return true
            }
        }
        return false
    }

    private fun hasHyperOsHeroText(view: View): Boolean {
        if (view is TextView) {
            val t = view.text?.toString()?.lowercase() ?: ""
            if (t.contains("hyperos") || t == "ios 26" || t == "26.5") return true
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                if (hasHyperOsHeroText(view.getChildAt(i))) return true
            }
        }
        return false
    }

    private fun fixAboutHeroBanner(root: View, ctx: Context, dark: Boolean) {
        val heroLogoViews = ArrayList<View>()
        findAboutLogoViews(root, ctx, heroLogoViews)
        if (heroLogoViews.isEmpty()) return

        var heroParent: ViewGroup? = null
        for (v in heroLogoViews) {
            val p = v.parent as? ViewGroup
            if (heroParent == null && p != null) heroParent = p
            v.visibility = View.GONE
        }

        val parent = heroParent ?: return
        val existingHero = parent.findViewWithTag<View>("ios26_zeyad_hero")
        val heroBox: LinearLayout
        if (existingHero is LinearLayout && parent.getTag(TAG_HERO_FIXED) == dark) {
            heroBox = existingHero
        } else {
            if (existingHero != null) parent.removeView(existingHero)
            parent.setTag(TAG_HERO_FIXED, dark)

            heroBox = LinearLayout(ctx).apply {
                tag = "ios26_zeyad_hero"
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(ctx, 16f).toInt(), dp(ctx, 26f).toInt(), dp(ctx, 16f).toInt(), dp(ctx, 16f).toInt())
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
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                letterSpacing = 0.02f
                gravity = Gravity.CENTER
                setTextColor(if (dark) Color.parseColor("#B8BCC8") else Color.parseColor("#4A5060"))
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

        val scroller = findFirstScroller(root)
        if (scroller != null) {
            val fadeDist = dp(ctx, 110f)
            val syncHero = {
                try {
                    val y = getVerticalScrollOffset(scroller)
                    heroBox.translationY = -y * 0.85f
                    val a = (1f - y / fadeDist).coerceIn(0f, 1f)
                    heroBox.alpha = a
                    heroBox.visibility = if (a <= 0.03f) View.INVISIBLE else View.VISIBLE
                } catch (_: Throwable) {
                }
            }
            scroller.viewTreeObserver.addOnScrollChangedListener { syncHero() }
            syncHero()
        }
    }

    private fun findFirstScroller(view: View): View? {
        val cls = view.javaClass.name
        if (cls.contains("RecyclerView") || cls.contains("ScrollView")) return view
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                val found = findFirstScroller(view.getChildAt(i))
                if (found != null) return found
            }
        }
        return null
    }

    private fun getVerticalScrollOffset(view: View): Int {
        return try {
            if (view.javaClass.name.contains("RecyclerView")) {
                view.javaClass.getMethod("computeVerticalScrollOffset").invoke(view) as? Int ?: view.scrollY
            } else {
                view.scrollY
            }
        } catch (_: Throwable) {
            view.scrollY
        }
    }

    private fun findAboutLogoViews(view: View, ctx: Context, out: MutableList<View>) {
        if (view.tag == "ios26_zeyad_hero") return
        val resName = safeResourceEntryName(ctx, view.id)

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
            if (t == "xiaomi hyperos" || t == "ios 26" || t == "26.5" || t == "4.0.2.0") {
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
        isBluetoothPage: Boolean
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

        // Authentic iOS 26 floating circular white Liquid Glass Back button (<) on sub-pages
        if (!isMainSettings && view is ImageView && (resName == "up" || resName.contains("back") || resName == "home")) {
            view.setColorFilter(if (dark) Color.WHITE else Color.parseColor("#111318"))
            view.background = LiquidGlassSurfaceDrawable(
                cornerRadiusPx = dp(ctx, 22f),
                isDarkMode = dark,
                elevationPx = dp(ctx, 2.5f),
                isCardMode = false
            )
            val p = dp(ctx, 8f).toInt()
            view.setPadding(p, p, p, p)
        }

        if (view is TextView && view.tag != "ios26_zeyad_hero" && view.tag != "ios_sub_hero_text") {
            val mapped = IosNameMapper.mapName(view.text, isMainSettings)
            if (mapped != null) {
                view.text = mapped
            }
            when (resName) {
                "action_bar_title_expand" -> {
                    if (isWifiPage || isBluetoothPage) {
                        view.alpha = 0f
                    } else {
                        view.alpha = 1f
                        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 33f)
                        view.typeface = Typeface.create("sans-serif", Typeface.BOLD)
                        view.letterSpacing = -0.025f
                        view.setTextColor(if (dark) Color.WHITE else Color.parseColor("#000000"))
                    }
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

        if (cls.contains("RecyclerView") && view is ViewGroup) {
            if (resName == "scroll_headers" || view.id == android.R.id.list || resName == "recycler_view") {
                view.setBackgroundColor(groupedBg)
            }
            if (isMainSettings && resName == "scroll_headers") {
                injectTopAccountHeaderCard(view, ctx, dark)
            } else if (isWifiPage) {
                injectSubPageHeroCard(
                    rv = view,
                    ctx = ctx,
                    dark = dark,
                    iconKind = SvgPathRenderer.IconKind.WIFI,
                    title = "Wi-Fi",
                    description = "Connect to Wi-Fi, view available networks, and manage settings for joining networks and nearby hotspots. Learn more...",
                    centered = false,
                    isBluetooth = false
                )
            } else if (isBluetoothPage) {
                injectSubPageHeroCard(
                    rv = view,
                    ctx = ctx,
                    dark = dark,
                    iconKind = SvgPathRenderer.IconKind.BLUETOOTH,
                    title = "Bluetooth",
                    description = "Connect to accessories you can use for activities such as streaming music, making phone calls, and gaming. Learn more...",
                    centered = true,
                    isBluetooth = true
                )
            }
            attachRecyclerWatcher(view, ctx, isMainSettings, isWifiPage, isBluetoothPage)
            styleVisibleChildren(view, ctx, dark, isMainSettings, isWifiPage, isBluetoothPage)
            return
        }

        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                traverseAndStyle(view.getChildAt(i), ctx, dark, groupedBg, isMainSettings, isWifiPage, isBluetoothPage)
            }
        }
    }

    private fun lockMinTopPadding(rv: ViewGroup, minPadTop: Int) {
        val enforce = {
            if (rv.paddingTop < minPadTop) {
                rv.setPadding(rv.paddingLeft, minPadTop, rv.paddingRight, rv.paddingBottom)
                rv.clipToPadding = false
            }
        }
        enforce()
        if (rv.getTag(TAG_PAD_LOCKED) != minPadTop) {
            rv.setTag(TAG_PAD_LOCKED, minPadTop)
            rv.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> enforce() }
        }
    }

    /**
     * Pixel-locks an injected header card directly above RecyclerView's first child (index 0)
     * at solid alpha=1.0 (zero ghost transparency / zero overlap ever!).
     */
    private fun bindHeaderCardToRecyclerFirstChild(rv: ViewGroup, card: View, gapPx: Int) {
        val rvLoc = IntArray(2)
        val parentLoc = IntArray(2)

        val sync = {
            val parent = card.parent as? ViewGroup
            if (parent != null && rv.childCount > 0 && card.height > 0) {
                val firstChild = rv.getChildAt(0)
                val scrollOffset = getVerticalScrollOffset(rv)
                // If scrolled past the top item, hide card cleanly off-screen
                if (scrollOffset > card.height + gapPx + 40) {
                    card.visibility = View.GONE
                } else {
                    rv.getLocationInWindow(rvLoc)
                    parent.getLocationInWindow(parentLoc)
                    val rvTopInParent = rvLoc[1] - parentLoc[1]
                    val targetTop = rvTopInParent + firstChild.top - card.height - gapPx
                    card.y = targetTop.toFloat()
                    card.alpha = 1.0f
                    card.visibility = if (targetTop + card.height <= 0) View.GONE else View.VISIBLE
                }
            }
        }

        rv.viewTreeObserver.addOnPreDrawListener {
            try {
                sync()
            } catch (_: Throwable) {
            }
            true
        }
        rv.post { sync() }
    }

    private fun injectTopAccountHeaderCard(scrollHeaders: ViewGroup, ctx: Context, dark: Boolean) {
        val springParent = scrollHeaders.parent as? ViewGroup ?: return
        val hostParent = springParent.parent as? ViewGroup ?: return

        val existing = hostParent.findViewWithTag<View>("ios_top_account_card")
        if (existing != null && existing.getTag(TAG_TOP_CARD_DARK) == dark) return
        if (existing != null) hostParent.removeView(existing)

        val origPadTop = (scrollHeaders.getTag(TAG_ORIG_PAD_TOP) as? Int) ?: scrollHeaders.paddingTop.also {
            scrollHeaders.setTag(TAG_ORIG_PAD_TOP, it)
        }

        val cardHeightPx = dp(ctx, 88f).toInt()
        val gapPx = dp(ctx, 14f).toInt()
        lockMinTopPadding(scrollHeaders, origPadTop + cardHeightPx + gapPx + dp(ctx, 6f).toInt())

        val card = LinearLayout(ctx).apply {
            tag = "ios_top_account_card"
            setTag(TAG_TOP_CARD_DARK, dark)
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val hPad = dp(ctx, 16f).toInt()
            val vPad = dp(ctx, 12f).toInt()
            setPadding(hPad, vPad, hPad, vPad)
            background = GradientDrawable().apply {
                setColor(if (dark) Color.parseColor("#1C1C1E") else Color.WHITE)
                cornerRadius = dp(ctx, 24f)
            }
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

        val avatarSize = dp(ctx, 56f).toInt()
        card.addView(View(ctx).apply {
            background = IosAppleAccountAvatarDrawable()
            layoutParams = LinearLayout.LayoutParams(avatarSize, avatarSize).apply {
                marginEnd = dp(ctx, 14f).toInt()
            }
        })

        val textCol = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        textCol.addView(TextView(ctx).apply {
            text = "Zeyad Saber"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(if (dark) Color.WHITE else Color.parseColor("#000000"))
        })
        textCol.addView(TextView(ctx).apply {
            text = "Apple Account, iCloud+, and more"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            maxLines = 2
            setTextColor(IOS_GRAY_VALUE)
            setPadding(0, dp(ctx, 2f).toInt(), 0, 0)
        })
        card.addView(textCol)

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
        }
        hostParent.addView(card, lp)

        bindHeaderCardToRecyclerFirstChild(scrollHeaders, card, gapPx)
    }

    private fun injectSubPageHeroCard(
        rv: ViewGroup,
        ctx: Context,
        dark: Boolean,
        iconKind: SvgPathRenderer.IconKind,
        title: String,
        description: String,
        centered: Boolean,
        isBluetooth: Boolean
    ) {
        val parent = rv.parent as? ViewGroup ?: return
        val hostParent = (parent.parent as? ViewGroup) ?: parent

        val cardTag = "ios_sub_hero_${title.lowercase()}"
        val existing = hostParent.findViewWithTag<View>(cardTag)
        if (existing != null && existing.getTag(TAG_SUB_HERO_DARK) == dark) {
            // Update smart Bluetooth discoverable caption visibility dynamically!
            if (isBluetooth) {
                val cap = existing.findViewWithTag<View>("bt_discoverable_caption")
                val btOn = isBluetoothCurrentlyEnabled(ctx, rv)
                cap?.visibility = if (btOn) View.VISIBLE else View.GONE
            }
            return
        }
        if (existing != null) hostParent.removeView(existing)

        val origPadTop = (rv.getTag(TAG_ORIG_PAD_TOP) as? Int) ?: rv.paddingTop.also {
            rv.setTag(TAG_ORIG_PAD_TOP, it)
        }

        val wrapper = LinearLayout(ctx).apply {
            tag = cardTag
            setTag(TAG_SUB_HERO_DARK, dark)
            orientation = LinearLayout.VERTICAL
        }

        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = if (centered) Gravity.CENTER_HORIZONTAL else Gravity.START
            val pad = dp(ctx, 18f).toInt()
            setPadding(pad, pad, pad, pad)
            background = GradientDrawable().apply {
                setColor(if (dark) Color.parseColor("#1C1C1E") else Color.WHITE)
                cornerRadius = dp(ctx, 24f)
            }
        }

        val iconSize = dp(ctx, 56f).toInt()
        card.addView(ImageView(ctx).apply {
            setImageDrawable(
                IosSquircleIconDrawable(
                    iconKind,
                    Color.parseColor("#1A8CFF"),
                    Color.parseColor("#007AFF")
                )
            )
            layoutParams = LinearLayout.LayoutParams(iconSize, iconSize).apply {
                bottomMargin = dp(ctx, 10f).toInt()
            }
        })

        card.addView(TextView(ctx).apply {
            tag = "ios_sub_hero_text"
            text = title
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 21f)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(if (dark) Color.WHITE else Color.parseColor("#000000"))
            gravity = if (centered) Gravity.CENTER else Gravity.START
        })

        val spannable = SpannableString(description)
        val lmIdx = description.indexOf("Learn more...")
        if (lmIdx >= 0) {
            spannable.setSpan(
                ForegroundColorSpan(IOS_BLUE),
                lmIdx,
                description.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        card.addView(TextView(ctx).apply {
            tag = "ios_sub_hero_text"
            text = spannable
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(if (dark) Color.parseColor("#AEAEB2") else Color.parseColor("#6E6E73"))
            setLineSpacing(dp(ctx, 2f), 1.0f)
            gravity = if (centered) Gravity.CENTER else Gravity.START
            setPadding(0, dp(ctx, 5f).toInt(), 0, 0)
        })

        wrapper.addView(card)

        // Smart Bluetooth discoverable caption: ONLY visible when Bluetooth is actually ON!
        if (isBluetooth) {
            val btOn = isBluetoothCurrentlyEnabled(ctx, rv)
            wrapper.addView(TextView(ctx).apply {
                tag = "bt_discoverable_caption"
                text = "This iPhone is discoverable as \"${IosNameMapper.DEVICE_MODEL_NAME}\" while Bluetooth Settings is open."
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                setTextColor(IOS_GRAY_VALUE)
                setPadding(dp(ctx, 12f).toInt(), dp(ctx, 8f).toInt(), dp(ctx, 12f).toInt(), 0)
                visibility = if (btOn) View.VISIBLE else View.GONE
            })
        }

        val lp = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            leftMargin = dp(ctx, 16f).toInt()
            rightMargin = dp(ctx, 16f).toInt()
        }
        hostParent.addView(wrapper, lp)

        val gapPx = dp(ctx, 14f).toInt()
        val fallbackH = dp(ctx, 198f).toInt()
        lockMinTopPadding(rv, origPadTop + fallbackH + gapPx)

        wrapper.post {
            val realH = wrapper.height
            if (realH > 0) {
                lockMinTopPadding(rv, origPadTop + realH + gapPx + dp(ctx, 4f).toInt())
            }
        }

        bindHeaderCardToRecyclerFirstChild(rv, wrapper, gapPx)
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
                    // Extra delayed check for async Wi-Fi connected card binding
                    if (isWifiPage || isBluetoothPage) {
                        child.postDelayed({
                            styleSettingsRow(child, ctx, isDarkMode(ctx), isMainSettings, isWifiPage, isBluetoothPage)
                        }, 160L)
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

        val allTexts = ArrayList<TextView>()
        val allImages = ArrayList<ImageView>()
        var primaryTitle: TextView? = null
        var secondaryText: TextView? = null
        var leadingIcon: ImageView? = null
        var rightArrowIcon: ImageView? = null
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
                    allTexts.add(v)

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
                    if (idName.contains("refresh") || idName.contains("scan") || idName.contains("progress") ||
                        vCls.contains("Progress")
                    ) {
                        return@collectRowElements
                    }
                    if (v.visibility == View.VISIBLE) {
                        allImages.add(v)
                    }
                    val w = v.layoutParams?.width ?: v.width
                    if (idName.contains("arrow") || idName.contains("right") || idName.contains("chevron") ||
                        idName.contains("detail") || idName.contains("info") || idName.contains("preference_detail")
                    ) {
                        rightArrowIcon = v
                    } else if (idName == "icon" && (w <= 0 || w < dp(ctx, 52f))) {
                        leadingIcon = v
                    }
                }
            }
        }

        val titleStr = primaryTitle?.text?.toString()?.trim() ?: ""
        if (titleStr.isEmpty()) return

        // NEVER treat section headers ("Other Devices", "Other Networks", "My Devices") as device rows!
        val isSectionHeader = (
            titleStr.equals("Other Networks", ignoreCase = true) ||
                titleStr.equals("My Devices", ignoreCase = true) ||
                titleStr.equals("Other Devices", ignoreCase = true) ||
                titleStr.equals("More Settings", ignoreCase = true) ||
                titleStr.equals("Display & Wake", ignoreCase = true) ||
                titleStr.equals("Customize", ignoreCase = true)
            )

        if (isSectionHeader) {
            row.setBackgroundColor(Color.TRANSPARENT)
            primaryTitle?.let { tv ->
                tv.isAllCaps = false
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                tv.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                tv.setTextColor(IOS_GRAY_LABEL)
            }
            return
        }

        val joinedTexts = allTexts.joinToString(" ") { it.text?.toString()?.lowercase() ?: "" }
        val isConnectedWifi = !isMainSettings && (
            joinedTexts.contains("connected") || joinedTexts.contains("checking for internet") ||
                joinedTexts.contains("no internet") || joinedTexts.contains("متصل")
            )

        // Exact iOS 26 Connected Wi-Fi Row: white/dark card + large iOS Blue checkmark (✓) on left + dark lock + iOS Blue (i) on right
        if (isConnectedWifi && (isWifiPage || allImages.isNotEmpty())) {
            stripNestedBackgrounds(row)
            row.background = GradientDrawable().apply {
                setColor(if (dark) Color.parseColor("#1C1C1E") else Color.WHITE)
                cornerRadius = dp(ctx, 20f)
            }
            val primaryColor = if (dark) Color.WHITE else Color.parseColor("#000000")
            allTexts.forEachIndexed { idx, tv ->
                tv.setTextColor(if (idx == 0) primaryColor else IOS_GRAY_VALUE)
            }

            // Inject or update a real crisp blue checkmark ImageView on the left of the row!
            val leftIcon = leadingIcon ?: allImages.minByOrNull { it.left }
            if (leftIcon != null) {
                leftIcon.clearColorFilter()
                leftIcon.setImageDrawable(IosCheckmarkDrawable(IOS_BLUE))
                leftIcon.visibility = View.VISIBLE
                val checkPx = dp(ctx, 24f).toInt()
                leftIcon.layoutParams?.let { lp ->
                    lp.width = checkPx
                    lp.height = checkPx
                    leftIcon.layoutParams = lp
                }
            }

            // Rightmost icon -> crisp iOS Blue (i) info circle; middle icons (lock/signal) -> dark charcoal
            val sortedImgs = allImages.sortedBy { it.left }
            if (sortedImgs.size >= 2) {
                val rightIv = sortedImgs.last()
                rightIv.clearColorFilter()
                rightIv.setImageDrawable(IosInfoCircleDrawable(IOS_BLUE))
                val infoPx = dp(ctx, 24f).toInt()
                rightIv.layoutParams?.let { lp ->
                    lp.width = infoPx
                    lp.height = infoPx
                    rightIv.layoutParams = lp
                }
                for (i in 1 until sortedImgs.size - 1) {
                    sortedImgs[i].setColorFilter(if (dark) Color.WHITE else Color.parseColor("#1C1C1E"))
                }
            }
            return
        }

        // Wi-Fi networks & Bluetooth devices -> rightmost arrow becomes crisp iOS Blue (i) circle
        if ((isWifiPage || isBluetoothPage) && !hasSwitchOrControl && allImages.isNotEmpty()) {
            val isNetworkOrDevice = leadingIcon != null || joinedTexts.contains("saved") ||
                joinedTexts.contains("connecting") || joinedTexts.contains("paired")
            if (isNetworkOrDevice && titleStr != "Other..." && titleStr != "More Options" && titleStr != "Connectivity Assist") {
                val targetInfoIv = rightArrowIcon ?: allImages.maxByOrNull { it.left }
                if (targetInfoIv != null && targetInfoIv != leadingIcon) {
                    targetInfoIv.clearColorFilter()
                    targetInfoIv.setImageDrawable(IosInfoCircleDrawable(IOS_BLUE))
                    val infoPx = dp(ctx, 24f).toInt()
                    targetInfoIv.layoutParams?.let { lp ->
                        if (lp.width > 0 && lp.height > 0) {
                            lp.width = infoPx
                            lp.height = infoPx
                            targetInfoIv.layoutParams = lp
                        }
                    }
                }
            }
        }

        // Generic compact category headers
        val isCompactHeader = (
            leadingIcon == null &&
                !hasSwitchOrControl &&
                rightArrowIcon == null &&
                secondaryText == null &&
                titleStr != "Other..." &&
                titleStr != "أخرى..." &&
                row.height in 1..dp(ctx, 46f).toInt()
            )
        if (isCompactHeader) {
            row.setBackgroundColor(Color.TRANSPARENT)
            primaryTitle?.let { tv ->
                tv.isAllCaps = false
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                tv.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                tv.setTextColor(IOS_GRAY_LABEL)
            }
            return
        }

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
            rightArrowIcon?.setColorFilter(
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

    private fun stripNestedBackgrounds(view: View) {
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                val child = view.getChildAt(i)
                if (child !is ImageView && child !is TextView) {
                    child.background = null
                    child.backgroundTintList = null
                    stripNestedBackgrounds(child)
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

    private class IosAppleAccountAvatarDrawable : Drawable() {
        private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        private val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#007AFF")
            style = Paint.Style.FILL
        }
        private val letterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }

        override fun draw(canvas: Canvas) {
            val b = bounds
            if (b.width() <= 0 || b.height() <= 0) return
            val side = minOf(b.width(), b.height()).toFloat()
            val cx = b.centerX().toFloat()
            val cy = b.centerY().toFloat()

            val outerR = side * 0.44f
            dotPaint.color = Color.parseColor("#64B5FF")
            for (i in 0 until 18) {
                val a = Math.toRadians(i * 20.0)
                canvas.drawCircle(cx + (outerR * cos(a)).toFloat(), cy + (outerR * sin(a)).toFloat(), side * 0.032f, dotPaint)
            }
            val innerR = side * 0.34f
            dotPaint.color = Color.parseColor("#9AD1FF")
            for (i in 0 until 12) {
                val a = Math.toRadians(i * 30.0 + 15.0)
                canvas.drawCircle(cx + (innerR * cos(a)).toFloat(), cy + (innerR * sin(a)).toFloat(), side * 0.025f, dotPaint)
            }
            canvas.drawCircle(cx, cy, side * 0.23f, centerPaint)
            letterPaint.textSize = side * 0.25f
            val ty = cy - (letterPaint.descent() + letterPaint.ascent()) * 0.5f
            canvas.drawText("Z", cx, ty, letterPaint)
        }

        override fun setAlpha(alpha: Int) { dotPaint.alpha = alpha; centerPaint.alpha = alpha }
        override fun setColorFilter(cf: ColorFilter?) { dotPaint.colorFilter = cf; centerPaint.colorFilter = cf }
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    private class IosInfoCircleDrawable(private val accent: Int) : Drawable() {
        private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            style = Paint.Style.STROKE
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
            val r = side * 0.42f
            val cx = b.centerX().toFloat()
            val cy = b.centerY().toFloat()
            ringPaint.strokeWidth = (side * 0.075f).coerceAtLeast(2.4f)
            canvas.drawCircle(cx, cy, r, ringPaint)
            canvas.drawCircle(cx, cy - r * 0.36f, r * 0.12f, fillPaint)
            fillPaint.strokeWidth = (side * 0.09f).coerceAtLeast(2.6f)
            fillPaint.style = Paint.Style.STROKE
            canvas.drawLine(cx, cy - r * 0.06f, cx, cy + r * 0.42f, fillPaint)
            fillPaint.style = Paint.Style.FILL
        }

        override fun setAlpha(alpha: Int) { ringPaint.alpha = alpha; fillPaint.alpha = alpha }
        override fun setColorFilter(cf: ColorFilter?) { ringPaint.colorFilter = cf; fillPaint.colorFilter = cf }
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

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
            p.strokeWidth = (side * 0.13f).coerceAtLeast(4.0f)
            val path = Path().apply {
                moveTo(cx - side * 0.32f, cy + side * 0.02f)
                lineTo(cx - side * 0.07f, cy + side * 0.28f)
                lineTo(cx + side * 0.35f, cy - side * 0.26f)
            }
            canvas.drawPath(path, p)
        }

        override fun setAlpha(alpha: Int) { p.alpha = alpha }
        override fun setColorFilter(cf: ColorFilter?) { p.colorFilter = cf }
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }
}
