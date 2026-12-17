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
 * Interactive iOS 26 Liquid Glass Web UI Control Center inside the module app.
 * Lets the user toggle Settings UI, Status Bar UI, 5G badge, Bluetooth hide, Dual-SIM signal,
 * clean Wi-Fi, iOS Battery Pill, and iOS Clock on/off at any time with a live preview.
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
        fun getAllPrefsJson(): String {
            val keys = listOf(
                ModulePrefs.KEY_ENABLE_SETTINGS,
                ModulePrefs.KEY_ENABLE_STATUSBAR,
                ModulePrefs.KEY_SB_FORCE_5G,
                ModulePrefs.KEY_SB_HIDE_BT,
                ModulePrefs.KEY_SB_IOS_SIGNAL,
                ModulePrefs.KEY_SB_IOS_WIFI,
                ModulePrefs.KEY_SB_IOS_BATTERY,
                ModulePrefs.KEY_SB_IOS_CLOCK
            )
            return keys.joinToString(prefix = "{", postfix = "}") { k ->
                "\"$k\":${prefs.getBoolean(k, true)}"
            }
        }

        @JavascriptInterface
        fun setPref(key: String, value: Boolean) {
            prefs.edit().putBoolean(key, value).apply()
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
        val sep = if (dark) "rgba(255,255,255,0.08)" else "rgba(0,0,0,0.06)"
        val statusBadgeBg = if (active) "rgba(52, 199, 89, 0.16)" else "rgba(255, 149, 0, 0.16)"
        val statusBadgeCol = if (active) "#34C759" else "#FF9500"
        val statusBadgeText = if (active) "LSPosed / Vector Active" else "فعّل الموديول في Vector (Settings + System UI)"

        return """
<!DOCTYPE html>
<html lang="ar" dir="rtl">
<head>
<meta charset="utf-8" />
<meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1, user-scalable=no" />
<style>
  * { box-sizing: border-box; -webkit-tap-highlight-color: transparent; }
  body {
    margin: 0; padding: 20px 16px 40px;
    font-family: -apple-system, BlinkMacSystemFont, "SF Pro Display", "Segoe UI", Roboto, sans-serif;
    background: $bg;
    color: $text;
    background-image: radial-gradient(circle at 15% 10%, rgba(0,122,255,0.14), transparent 45%),
                      radial-gradient(circle at 85% 25%, rgba(52,199,89,0.10), transparent 45%);
  }
  .header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 14px; }
  .title { font-size: 26px; font-weight: 800; letter-spacing: -0.5px; }
  .ver { font-size: 12px; font-weight: 700; color: #007AFF; background: rgba(0,122,255,0.12); padding: 4px 10px; border-radius: 999px; }
  .badge {
    display: inline-block; font-size: 12px; font-weight: 600;
    background: $statusBadgeBg; color: $statusBadgeCol;
    padding: 6px 12px; border-radius: 999px; margin-bottom: 16px;
  }
  .preview-shell {
    direction: ltr;
    background: linear-gradient(135deg, #1b2a4a 0%, #0f172a 100%);
    color: #fff;
    border-radius: 22px;
    padding: 12px 18px;
    margin-bottom: 18px;
    box-shadow: 0 10px 28px rgba(0,0,0,0.18);
    border: 1px solid rgba(255,255,255,0.14);
  }
  .preview-label { font-size: 11px; opacity: 0.7; margin-bottom: 8px; display: flex; justify-content: space-between; }
  .sb-bar { display: flex; justify-content: space-between; align-items: center; height: 24px; }
  .sb-clock { font-size: 15px; font-weight: 700; letter-spacing: -0.3px; }
  .sb-right { display: flex; align-items: center; gap: 6px; }
  .sb-5g { font-size: 12px; font-weight: 800; letter-spacing: -0.2px; }
  .sb-batt {
    display: inline-flex; align-items: center; justify-content: center;
    background: #34C759; color: #fff; font-size: 10.5px; font-weight: 800;
    height: 15px; min-width: 30px; padding: 0 5px; border-radius: 5px; position: relative;
  }
  .sb-batt::after {
    content: ""; position: absolute; right: -3px; top: 4.5px; width: 2px; height: 6px;
    border-radius: 0 2px 2px 0; background: #34C759;
  }
  .section-title { font-size: 13px; font-weight: 700; color: $sub; margin: 16px 8px 8px; }
  .card {
    background: $card;
    backdrop-filter: blur(22px);
    -webkit-backdrop-filter: blur(22px);
    border: 1px solid $border;
    border-radius: 22px;
    overflow: hidden;
    box-shadow: 0 8px 24px rgba(0,0,0,0.06);
  }
  .row {
    display: flex; align-items: center; justify-content: space-between;
    padding: 14px 16px; border-bottom: 1px solid $sep;
  }
  .row:last-child { border-bottom: none; }
  .row-text { padding-left: 12px; }
  .row-title { font-size: 15.5px; font-weight: 600; }
  .row-sub { font-size: 12px; color: $sub; margin-top: 2px; }
  .switch { position: relative; display: inline-block; width: 51px; height: 31px; flex-shrink: 0; }
  .switch input { opacity: 0; width: 0; height: 0; }
  .slider {
    position: absolute; cursor: pointer; inset: 0;
    background: rgba(120,120,128,0.28); border-radius: 999px; transition: .22s;
  }
  .slider:before {
    content: ""; position: absolute; height: 27px; width: 27px; left: 2px; bottom: 2px;
    background: #fff; border-radius: 50%; box-shadow: 0 2px 6px rgba(0,0,0,0.22); transition: .22s;
  }
  input:checked + .slider { background: #34C759; }
  input:checked + .slider:before { transform: translateX(20px); }
  .note {
    margin-top: 16px; font-size: 12.5px; color: $sub; line-height: 1.6;
    background: $card; border-radius: 16px; padding: 12px 14px; border: 1px solid $border;
  }
</style>
</head>
<body>
  <div class="header">
    <div class="title">iOS Liquid Control</div>
    <div class="ver">v5.0</div>
  </div>
  <div class="badge">$statusBadgeText</div>

  <div class="preview-shell">
    <div class="preview-label"><span>Live Status Bar Preview</span><span>Zeyad 18 Pro Max</span></div>
    <div class="sb-bar">
      <div class="sb-clock" id="pv-clock">12:56</div>
      <div class="sb-right">
        <span id="pv-bt" style="font-size:12px;display:none;">ᛒ</span>
        <svg id="pv-sig" width="18" height="13" viewBox="0 0 18 13" fill="white">
          <rect x="0" y="6" width="3" height="4" rx="1.2"/>
          <rect x="4.5" y="4" width="3" height="6" rx="1.2"/>
          <rect x="9" y="2" width="3" height="8" rx="1.2"/>
          <rect x="13.5" y="0" width="3" height="10" rx="1.2"/>
          <circle cx="1.5" cy="12" r="1" opacity="0.75"/>
          <circle cx="6" cy="12" r="1" opacity="0.75"/>
          <circle cx="10.5" cy="12" r="1" opacity="0.75"/>
          <circle cx="15" cy="12" r="1" opacity="0.75"/>
        </svg>
        <span class="sb-5g" id="pv-5g">5G</span>
        <svg id="pv-wifi" width="16" height="12" viewBox="0 0 16 12" fill="none" stroke="white" stroke-width="1.8" stroke-linecap="round">
          <path d="M2 4.2 C5.3 1.2, 10.7 1.2, 14 4.2"/>
          <path d="M4.6 7 C6.5 5.2, 9.5 5.2, 11.4 7"/>
          <circle cx="8" cy="10" r="1.2" fill="white" stroke="none"/>
        </svg>
        <span class="sb-batt" id="pv-batt">100⚡</span>
      </div>
    </div>
  </div>

  <div class="section-title">التحكم الرئيسي (Master Controls)</div>
  <div class="card">
    <div class="row">
      <div class="row-text">
        <div class="row-title">إعدادات الآيفون (iOS 26 Settings)</div>
        <div class="row-sub">الأيقونات، الواي فاي، البلوتوث، ومواصفات Zeyad 18 Pro Max</div>
      </div>
      <label class="switch"><input type="checkbox" id="enable_settings_ui"><span class="slider"></span></label>
    </div>
    <div class="row">
      <div class="row-text">
        <div class="row-title">شريط الحالة العلوي (iOS 26 Status Bar)</div>
        <div class="row-sub">تحويل شريط الحالة العلوي في SystemUI لشكل الآيفون بالكامل</div>
      </div>
      <label class="switch"><input type="checkbox" id="enable_statusbar_ui"><span class="slider"></span></label>
    </div>
  </div>

  <div class="section-title">تخصيص شريط الحالة (Status Bar Elements)</div>
  <div class="card">
    <div class="row">
      <div class="row-text">
        <div class="row-title">إظهار علامة 5G</div>
        <div class="row-sub">عرض مؤشر 5G بخط الآيفون العريض بجانب الشبكة</div>
      </div>
      <label class="switch"><input type="checkbox" id="statusbar_force_5g"><span class="slider"></span></label>
    </div>
    <div class="row">
      <div class="row-text">
        <div class="row-title">إخفاء أيقونة البلوتوث فوق</div>
        <div class="row-sub">مثل الآيفون الحقيقي (تظهر في Control Center فقط)</div>
      </div>
      <label class="switch"><input type="checkbox" id="statusbar_hide_bt"><span class="slider"></span></label>
    </div>
    <div class="row">
      <div class="row-text">
        <div class="row-title">أبراج شبكة الآيفون (Dual SIM)</div>
        <div class="row-sub">4 شرط مدوّرة + 4 نقط للشريحة التانية بدل 5 شرط شاومي</div>
      </div>
      <label class="switch"><input type="checkbox" id="statusbar_ios_signal"><span class="slider"></span></label>
    </div>
    <div class="row">
      <div class="row-text">
        <div class="row-title">أيقونة Wi-Fi نظيفة</div>
        <div class="row-sub">3 أقواس ناعمة مع إخفاء أسهم الرفع والتحميل</div>
      </div>
      <label class="switch"><input type="checkbox" id="statusbar_ios_wifi"><span class="slider"></span></label>
    </div>
    <div class="row">
      <div class="row-text">
        <div class="row-title">بطارية الآيفون المدوّرة</div>
        <div class="row-sub">كبسولة البطارية برقم النسبة جواها وعلامة شحن مدمجة</div>
      </div>
      <label class="switch"><input type="checkbox" id="statusbar_ios_battery"><span class="slider"></span></label>
    </div>
    <div class="row">
      <div class="row-text">
        <div class="row-title">خط ساعة الآيفون</div>
        <div class="row-sub">تفعيل خط SF Pro العريض المتناسق للساعة</div>
      </div>
      <label class="switch"><input type="checkbox" id="statusbar_ios_clock"><span class="slider"></span></label>
    </div>
  </div>

  <div class="note">
    💡 <b>ملاحظة سريعة:</b> بعد تفعيل <b>System UI</b> مع <b>Settings</b> جوه Vector / LSPosed، التغييرات بتتطبق فوراً تلقائياً (ولو عايز إعادة تحميل سريعة للإعدادات اقفلها وافتحها).
  </div>

<script>
  const keys = [
    "enable_settings_ui", "enable_statusbar_ui", "statusbar_force_5g",
    "statusbar_hide_bt", "statusbar_ios_signal", "statusbar_ios_wifi",
    "statusbar_ios_battery", "statusbar_ios_clock"
  ];
  function syncPreview(state) {
    const sbOn = state.enable_statusbar_ui;
    document.getElementById("pv-5g").style.display = (sbOn && state.statusbar_force_5g) ? "inline" : "none";
    document.getElementById("pv-bt").style.display = (sbOn && state.statusbar_hide_bt) ? "none" : "inline";
    document.getElementById("pv-sig").style.opacity = (sbOn && state.statusbar_ios_signal) ? "1" : "0.4";
    document.getElementById("pv-wifi").style.opacity = (sbOn && state.statusbar_ios_wifi) ? "1" : "0.4";
    document.getElementById("pv-batt").style.opacity = (sbOn && state.statusbar_ios_battery) ? "1" : "0.4";
    document.getElementById("pv-clock").style.fontWeight = (sbOn && state.statusbar_ios_clock) ? "800" : "400";
  }
  const state = JSON.parse(IosBridge.getAllPrefsJson());
  keys.forEach(k => {
    const el = document.getElementById(k);
    el.checked = !!state[k];
    el.addEventListener("change", () => {
      state[k] = el.checked;
      IosBridge.setPref(k, el.checked);
      syncPreview(state);
      IosBridge.showToast("تم الحفظ ✓");
    });
  });
  syncPreview(state);
</script>
</body>
</html>
        """.trimIndent()
    }
}
