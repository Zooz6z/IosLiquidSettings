package com.zeyad.iosliquidsettings

import android.graphics.Color
import java.util.Locale

/**
 * Maps HyperOS / Xiaomi / Android Settings strings to authentic Apple iPhone (iOS 26/27)
 * Settings names in both English and Arabic, and provides official iOS Squircle icon colors.
 */
object IosNameMapper {

    // Exact normalized lowercase English HyperOS -> iPhone iOS Settings names
    private val exactMapEn: Map<String, String> = mapOf(
        "about phone" to "About iPhone",
        "my device" to "iPhone",
        "xiaomi hyperos" to "iOS 26",
        "hyperos" to "iOS 26",
        "system apps updater" to "Software Update",
        "system update" to "Software Update",
        "mobile networks" to "Cellular",
        "sim cards & mobile networks" to "Cellular",
        "sim cards and mobile networks" to "Cellular",
        "portable hotspot" to "Personal Hotspot",
        "hotspot" to "Personal Hotspot",
        "more connectivity options" to "AirDrop & Continuity",
        "connection & sharing" to "AirDrop & Continuity",
        "interconnectivity" to "AirDrop & Continuity",
        "xiaomi interconnectivity" to "AirDrop & Continuity",
        "display & brightness" to "Display & Brightness",
        "display" to "Display & Brightness",
        "always-on display & lock screen" to "Always On & Lock Screen",
        "lock screen" to "Lock Screen",
        "home screen" to "Home Screen & App Library",
        "wallpapers & personalization" to "Wallpaper",
        "personalization" to "Wallpaper",
        "wallpapers" to "Wallpaper",
        "themes" to "Appearance",
        "sound & vibration" to "Sounds & Haptics",
        "sound and vibration" to "Sounds & Haptics",
        "notifications & status bar" to "Notifications",
        "notifications & control center" to "Notifications",
        "do not disturb" to "Focus",
        "fingerprints, face data, and screen lock" to "Face ID & Passcode",
        "passwords & security" to "Face ID & Passcode",
        "passwords, passkeys & accounts" to "Passwords",
        "privacy protection" to "Privacy & Security",
        "privacy" to "Privacy & Security",
        "safety & emergency" to "Emergency SOS",
        "battery & performance" to "Battery",
        "additional settings" to "General",
        "digital wellbeing & parental controls" to "Screen Time",
        "digital wellbeing" to "Screen Time",
        "special features" to "Multitasking & Gestures",
        "xiaomi account" to "Apple Account",
        "mi account" to "Apple Account",
        "sign in to your xiaomi account" to "Sign in to your iPhone",
        "accounts & sync" to "iCloud & Accounts",
        "location" to "Location Services",
        "storage" to "iPhone Storage",
        "developer options" to "Developer",
        "search settings" to "Search",
        "search in settings" to "Search",
        "feedback" to "Analytics & Improvements",
        "services & feedback" to "AppleCare & Support",
        "xiaomi cloud" to "iCloud",
        "mi cloud" to "iCloud"
    )

    // Exact Arabic HyperOS -> iPhone iOS Arabic Settings names
    private val exactMapAr: Map<String, String> = mapOf(
        "حول الهاتف" to "حول الـ iPhone",
        "جهازي" to "الـ iPhone",
        "محدث تطبيقات النظام" to "تحديث البرامج",
        "تحديث تطبيقات النظام" to "تحديث البرامج",
        "تحديث النظام" to "تحديث البرامج",
        "بطاقات sim والشبكات الخلوية" to "خلوي",
        "شبكات الجوال" to "خلوي",
        "شبكات الهاتف المحمول" to "خلوي",
        "نقطة اتصال محمولة" to "نقطة الاتصال الشخصية",
        "نقطة الاتصال المحمولة" to "نقطة الاتصال الشخصية",
        "المزيد من خيارات الاتصال" to "الإرسال السريع والاستمرارية",
        "الاتصال والمشاركة" to "الإرسال السريع والاستمرارية",
        "الترابط البيني" to "الإرسال السريع والاستمرارية",
        "الشاشة والسطوع" to "شاشة العرض والإضاءة",
        "العرض" to "شاشة العرض والإضاءة",
        "الشاشة الدائمة وشاشة القفل" to "التشغيل دوماً وشاشة القفل",
        "الشاشة الرئيسية" to "الشاشة الرئيسية ومكتبة التطبيقات",
        "الخلفيات والتخصيص" to "خلفية الشاشة",
        "التخصيص" to "خلفية الشاشة",
        "السمات" to "المظهر",
        "الصوت والاهتزاز" to "الأصوات والحس اللمسي",
        "الإشعارات وشريط الحالة" to "الإشعارات",
        "الإشعارات ومركز التحكم" to "الإشعارات",
        "عدم الإزعاج" to "التركيز",
        "البصمات وبيانات الوجه وقفل الشاشة" to "بصمة الوجه ورمز الدخول",
        "كلمات المرور والأمان" to "بصمة الوجه ورمز الدخول",
        "حماية الخصوصية" to "الخصوصية والأمن",
        "الخصوصية" to "الخصوصية والأمن",
        "الأمان والطوارئ" to "طوارئ SOS",
        "البطارية والأداء" to "البطارية",
        "الإعدادات الإضافية" to "عام",
        "الرفاهية الرقمية والرقابة الأبوية" to "مدة استخدام الجهاز",
        "الميزات الخاصة" to "تعدد المهام والإيماءات",
        "حساب xiaomi" to "حساب Apple",
        "حساب شاومي" to "حساب Apple",
        "تسجيل الدخول إلى حساب xiaomi" to "تسجيل الدخول إلى iPhone",
        "الحسابات والمزامنة" to "iCloud والحسابات",
        "الموقع" to "خدمات الموقع",
        "إمكانية الوصول" to "تسهيلات الاستخدام",
        "التخزين" to "مساحة تخزين iPhone",
        "خيارات المطور" to "المطور",
        "البحث في الإعدادات" to "بحث",
        "سحابة xiaomi" to "iCloud",
        "الخدمات والتعليقات" to "الدعم و AppleCare"
    )

    fun mapName(raw: CharSequence?): String? {
        if (raw == null) return null
        val trimmed = raw.toString().trim()
        if (trimmed.isEmpty() || trimmed.length > 64) return null

        val key = trimmed.lowercase(Locale.ROOT)
        exactMapEn[key]?.let { if (it != trimmed) return it }
        exactMapAr[key]?.let { if (it != trimmed) return it }

        return null
    }

    fun isAccountRow(title: String): Boolean {
        val k = title.lowercase(Locale.ROOT)
        return k.contains("apple account") ||
            k.contains("xiaomi account") ||
            k.contains("mi account") ||
            k.contains("sign in to your") ||
            k.contains("حساب apple") ||
            k.contains("حساب xiaomi") ||
            k.contains("تسجيل الدخول")
    }

    /**
     * Returns the official Apple iOS Settings squircle tile color pair (top, bottom)
     * for a given row title.
     */
    fun getIosIconGradient(title: String?): Pair<Int, Int> {
        val k = title?.trim()?.lowercase(Locale.ROOT) ?: ""
        return when {
            k.contains("wi-fi") || k.contains("wifi") || k.contains("واي فاي") ->
                Pair(Color.parseColor("#1A8CFF"), Color.parseColor("#007AFF"))
            k.contains("bluetooth") || k.contains("بلوتوث") ->
                Pair(Color.parseColor("#1A8CFF"), Color.parseColor("#007AFF"))
            k.contains("cellular") || k.contains("mobile") || k.contains("sim") || k.contains("خلوي") || k.contains("جوال") ->
                Pair(Color.parseColor("#42D968"), Color.parseColor("#28B84C"))
            k.contains("hotspot") || k.contains("نقطة الاتصال") ->
                Pair(Color.parseColor("#42D968"), Color.parseColor("#28B84C"))
            k.contains("vpn") || k.contains("airdrop") || k.contains("continuity") || k.contains("الإرسال السريع") ->
                Pair(Color.parseColor("#1A8CFF"), Color.parseColor("#007AFF"))
            k.contains("notification") || k.contains("إشعارات") ->
                Pair(Color.parseColor("#FF4F45"), Color.parseColor("#FF3B30"))
            k.contains("sound") || k.contains("haptic") || k.contains("صوت") || k.contains("أصوات") ->
                Pair(Color.parseColor("#FF4267"), Color.parseColor("#FF2D55"))
            k.contains("focus") || k.contains("disturb") || k.contains("تركيز") ->
                Pair(Color.parseColor("#6E6CE8"), Color.parseColor("#5856D6"))
            k.contains("screen time") || k.contains("wellbeing") || k.contains("مدة استخدام") ->
                Pair(Color.parseColor("#6E6CE8"), Color.parseColor("#5856D6"))
            k.contains("general") || k.contains("about") || k.contains("iphone") || k.contains("software") ||
                k.contains("storage") || k.contains("عام") || k.contains("حول") || k.contains("تحديث") || k.contains("تخزين") ->
                Pair(Color.parseColor("#9C9CA3"), Color.parseColor("#808087"))
            k.contains("display") || k.contains("brightness") || k.contains("شاشة العرض") || k.contains("الشاشة") ->
                Pair(Color.parseColor("#1A8CFF"), Color.parseColor("#007AFF"))
            k.contains("wallpaper") || k.contains("appearance") || k.contains("خلفية") || k.contains("المظهر") ->
                Pair(Color.parseColor("#4BC2F5"), Color.parseColor("#229ED9"))
            k.contains("lock screen") || k.contains("always on") || k.contains("شاشة القفل") ->
                Pair(Color.parseColor("#38B6FF"), Color.parseColor("#007AFF"))
            k.contains("accessibility") || k.contains("تسهيلات") ->
                Pair(Color.parseColor("#1A8CFF"), Color.parseColor("#007AFF"))
            k.contains("face id") || k.contains("passcode") || k.contains("security") || k.contains("بصمة") ->
                Pair(Color.parseColor("#42D968"), Color.parseColor("#28B84C"))
            k.contains("emergency") || k.contains("sos") || k.contains("طوارئ") ->
                Pair(Color.parseColor("#FF4F45"), Color.parseColor("#FF3B30"))
            k.contains("privacy") || k.contains("الخصوصية") ->
                Pair(Color.parseColor("#1A8CFF"), Color.parseColor("#007AFF"))
            k.contains("battery") || k.contains("بطارية") ->
                Pair(Color.parseColor("#42D968"), Color.parseColor("#28B84C"))
            k.contains("app") || k.contains("تطبيقات") ->
                Pair(Color.parseColor("#6E6CE8"), Color.parseColor("#5856D6"))
            k.contains("icloud") || k.contains("google") || k.contains("account") || k.contains("حساب") ->
                Pair(Color.parseColor("#4BC2F5"), Color.parseColor("#007AFF"))
            k.contains("location") || k.contains("موقع") ->
                Pair(Color.parseColor("#1A8CFF"), Color.parseColor("#007AFF"))
            k.contains("developer") || k.contains("مطور") ->
                Pair(Color.parseColor("#54545C"), Color.parseColor("#3A3A40"))
            else ->
                Pair(Color.parseColor("#6E9EFF"), Color.parseColor("#4B7BEC"))
        }
    }
}
