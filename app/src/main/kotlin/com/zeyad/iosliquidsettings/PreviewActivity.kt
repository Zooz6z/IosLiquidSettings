package com.zeyad.iosliquidsettings

import android.annotation.SuppressLint
import android.app.Activity
import android.content.SharedPreferences
import android.graphics.Color
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebSettings
import android.webkit.WebView
import android.widget.Toast

/**
 * Interactive iOS 26 Liquid Glass Web UI Control Center for Settings (v5.3).
 */
class PreviewActivity : Activity() {

    private lateinit var prefs: SharedPreferences
    private var worldReadableActive: Boolean = false

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val dark = IosSettingsStyler.isDarkMode(this)
        try {
            @Suppress("DEPRECATION")
            window.statusBarColor = if (dark) Color.parseColor("#0B0C10") else Color.parseColor("#EEF1F6")
            @Suppress("DEPRECATION")
            window.navigationBarColor = if (dark) Color.parseColor("#0B0C10") else Color.parseColor("#EEF1F6")
        } catch (_: Throwable) {
        }

        val (sp, wr) = ModulePrefs.openWritablePrefs(this)
        prefs = sp
        worldReadableActive = wr

        val webView = WebView(this).apply {
            setBackgroundColor(if (dark) Color.parseColor("#0B0C10") else Color.parseColor("#EEF1F6"))
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.cacheMode = WebSettings.LOAD_NO_CACHE
            addJavascriptInterface(ControlBridge(), "IosBridge")
        }

        webView.loadDataWithBaseURL(
            "https://ios-liquid.local/",
            buildControlHtml(dark, worldReadableActive),
            "text/html",
            "UTF-8",
            null
        )
        setContentView(webView)
    }

    inner class ControlBridge {
        @JavascriptInterface
        fun isSettingsEnabled(): Boolean = prefs.getBoolean(ModulePrefs.KEY_ENABLE_SETTINGS, true)

        @JavascriptInterface
        fun setSettingsEnabled(value: Boolean) {
            prefs.edit().putBoolean(ModulePrefs.KEY_ENABLE_SETTINGS, value).apply()
        }

        @JavascriptInterface
        fun showToast(msg: String) {
            runOnUiThread {
                Toast.makeText(this@PreviewActivity, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun buildControlHtml(dark: Boolean, active: Boolean): String {
        val bg = if (dark) "#0B0C10" else "#EEF1F6"
        val card = if (dark) "rgba(28, 28, 32, 0.78)" else "rgba(255, 255, 255, 0.84)"
        val border = if (dark) "rgba(255,255,255,0.10)" else "rgba(255,255,255,0.95)"
        val text = if (dark) "#F5F7FA" else "#111318"
        val sub = if (dark) "#9A9FA8" else "#6E6E73"
        val statusBadgeBg = if (active) "rgba(52, 199, 89, 0.16)" else "rgba(255, 149, 0, 0.16)"
        val statusBadgeCol = if (active) "#34C759" else "#FF9500"
        val statusBadgeText = if (active) "LSPosed / Vector Active" else "فعّل الموديول في Vector على Settings"

        return """
<!DOCTYPE html>
<html lang="ar" dir="rtl">
<head>
<meta charset="utf-8" />
<meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1, user-scalable=no" />
<style>
  * { box-sizing: border-box; -webkit-tap-highlight-color: transparent; }
  body {
    margin: 0; padding: 24px 16px 40px;
    font-family: -apple-system, BlinkMacSystemFont, "SF Pro Display", "Segoe UI", Roboto, sans-serif;
    background: $bg; color: $text;
    background-image: radial-gradient(circle at 15% 10%, rgba(0,122,255,0.14), transparent 45%),
                      radial-gradient(circle at 85% 25%, rgba(52,199,89,0.10), transparent 45%);
  }
  .header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 14px; }
  .title { font-size: 26px; font-weight: 800; letter-spacing: -0.5px; }
  .ver { font-size: 12px; font-weight: 700; color: #007AFF; background: rgba(0,122,255,0.12); padding: 4px 10px; border-radius: 999px; }
  .badge {
    display: inline-block; font-size: 12px; font-weight: 600;
    background: $statusBadgeBg; color: $statusBadgeCol;
    padding: 6px 12px; border-radius: 999px; margin-bottom: 18px;
  }
  .card {
    background: $card; backdrop-filter: blur(22px); -webkit-backdrop-filter: blur(22px);
    border: 1px solid $border; border-radius: 22px; overflow: hidden;
    box-shadow: 0 8px 24px rgba(0,0,0,0.06); margin-bottom: 16px;
  }
  .row { display: flex; align-items: center; justify-content: space-between; padding: 16px; }
  .row-text { padding-left: 12px; }
  .row-title { font-size: 16px; font-weight: 600; }
  .row-sub { font-size: 12.5px; color: $sub; margin-top: 3px; }
  .switch { position: relative; display: inline-block; width: 51px; height: 31px; flex-shrink: 0; }
  .switch input { opacity: 0; width: 0; height: 0; }
  .slider { position: absolute; cursor: pointer; inset: 0; background: rgba(120,120,128,0.28); border-radius: 999px; transition: .22s; }
  .slider:before {
    content: ""; position: absolute; height: 27px; width: 27px; left: 2px; bottom: 2px;
    background: #fff; border-radius: 50%; box-shadow: 0 2px 6px rgba(0,0,0,0.22); transition: .22s;
  }
  input:checked + .slider { background: #34C759; }
  input:checked + .slider:before { transform: translateX(20px); }
  .specs { padding: 14px 16px; font-size: 13px; color: $sub; line-height: 1.8; }
  .specs b { color: $text; }
</style>
</head>
<body>
  <div class="header">
    <div class="title">iOS Liquid Settings</div>
    <div class="ver">v5.5</div>
  </div>
  <div class="badge">$statusBadgeText</div>

  <div class="card">
    <div class="row">
      <div class="row-text">
        <div class="row-title">تفعيل إعدادات الآيفون (iOS 26 Settings)</div>
        <div class="row-sub">الأيقونات، الواي فاي، البلوتوث، ومواصفات Zeyad 18 Pro Max</div>
      </div>
      <label class="switch"><input type="checkbox" id="enable_settings_ui"><span class="slider"></span></label>
    </div>
  </div>

  <div class="card">
    <div class="specs">
      <div><b>Device:</b> Zeyad 18 Pro Max</div>
      <div><b>Memory (RAM):</b> 24 GB</div>
      <div><b>Storage:</b> 1 TB</div>
      <div><b>Chip:</b> Apple A20 Pro (2nm)</div>
      <div><b>OS:</b> iOS 26.5 (23F80)</div>
    </div>
  </div>

<script>
  const el = document.getElementById("enable_settings_ui");
  el.checked = !!IosBridge.isSettingsEnabled();
  el.addEventListener("change", () => {
    IosBridge.setSettingsEnabled(el.checked);
    IosBridge.showToast(el.checked ? "تم التفعيل ✓" : "تم الإيقاف ✓");
  });
</script>
</body>
</html>
        """.trimIndent()
    }
}
