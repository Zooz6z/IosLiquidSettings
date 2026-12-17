package com.zeyad.iosliquidsettings

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class PreviewActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val dark = IosSettingsStyler.isDarkMode(this)
        val bg = if (dark) Color.parseColor("#000000") else Color.parseColor("#F2F2F7")
        val primaryText = if (dark) Color.WHITE else Color.parseColor("#000000")
        val secondaryText = Color.parseColor("#8E8E93")

        val scroll = ScrollView(this).apply {
            setBackgroundColor(bg)
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val pad = dp(20f)
            setPadding(pad, dp(48f), pad, dp(36f))
        }

        // Large iOS Title
        root.addView(TextView(this).apply {
            text = "Settings"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 34f)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(primaryText)
            letterSpacing = -0.025f
        })

        // Floating Liquid Glass Search Pill preview
        root.addView(TextView(this).apply {
            text = "Search"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setTextColor(secondaryText)
            setPadding(dp(18f), dp(12f), dp(18f), dp(12f))
            background = LiquidGlassSurfaceDrawable(
                cornerRadiusPx = dp(20f).toFloat(),
                isDarkMode = dark,
                elevationPx = dp(4f).toFloat(),
                isCardMode = false
            )
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(12f)
                bottomMargin = dp(18f)
            }
        })

        // Status Card
        val statusCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18f), dp(16f), dp(18f), dp(16f))
            background = LiquidGlassSurfaceDrawable(
                cornerRadiusPx = dp(22f).toFloat(),
                isDarkMode = dark,
                elevationPx = dp(3f).toFloat(),
                isCardMode = true
            )
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(18f)
            }
        }
        statusCard.addView(TextView(this).apply {
            text = "iOS Liquid Settings v1.0"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(primaryText)
        })
        statusCard.addView(TextView(this).apply {
            text = "Enable this module in Vector / LSPosed for Settings (com.android.settings), then force-stop Settings to apply iOS 26/27 Liquid Glass cards, squircle icons, and authentic iPhone names."
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(secondaryText)
            setPadding(0, dp(6f), 0, 0)
        })
        root.addView(statusCard)

        // Preview Grouped Card
        val previewCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = LiquidGlassSurfaceDrawable(
                cornerRadiusPx = dp(20f).toFloat(),
                isDarkMode = dark,
                elevationPx = dp(2f).toFloat(),
                isCardMode = true
            )
        }
        val items = listOf(
            Triple("Wi-Fi", "Connected", "#007AFF"),
            Triple("Bluetooth", "On", "#007AFF"),
            Triple("Cellular", "", "#34C759"),
            Triple("Personal Hotspot", "Off", "#34C759"),
            Triple("Notifications", "", "#FF3B30"),
            Triple("Sounds & Haptics", "", "#FF2D55"),
            Triple("General", "", "#8E8E93"),
            Triple("Face ID & Passcode", "", "#34C759")
        )
        items.forEachIndexed { idx, (name, value, hex) ->
            previewCard.addView(buildPreviewRow(name, value, hex, primaryText, secondaryText))
            if (idx < items.lastIndex) {
                previewCard.addView(View(this).apply {
                    setBackgroundColor(if (dark) Color.parseColor("#38383A") else Color.parseColor("#E5E5EA"))
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        1
                    ).apply {
                        marginStart = dp(58f)
                    }
                })
            }
        }
        root.addView(previewCard)

        scroll.addView(root)
        setContentView(scroll)
    }

    private fun buildPreviewRow(
        title: String,
        value: String,
        hexColor: String,
        primaryText: Int,
        secondaryText: Int
    ): View {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16f), dp(12f), dp(16f), dp(12f))

            addView(View(context).apply {
                background = GradientDrawable().apply {
                    setColor(Color.parseColor(hexColor))
                    cornerRadius = dp(7f).toFloat()
                }
                layoutParams = LinearLayout.LayoutParams(dp(28f), dp(28f)).apply {
                    marginEnd = dp(14f)
                }
            })

            addView(TextView(context).apply {
                text = title
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                setTextColor(primaryText)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })

            if (value.isNotEmpty()) {
                addView(TextView(context).apply {
                    text = value
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                    setTextColor(secondaryText)
                    setPadding(0, 0, dp(8f), 0)
                })
            }

            addView(TextView(context).apply {
                text = "›"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
                setTextColor(Color.parseColor("#C7C7CC"))
            })
        }
    }

    private fun dp(v: Float): Int = IosSettingsStyler.dp(this, v).toInt()
}
