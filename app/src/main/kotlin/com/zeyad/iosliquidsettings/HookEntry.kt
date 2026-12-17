package com.zeyad.iosliquidsettings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.widget.TextView
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage

class HookEntry : IXposedHookLoadPackage {

    companion object {
        private const val SETTINGS_PKG = "com.android.settings"
        private const val SYSTEMUI_PKG = "com.android.systemui"
        private val inRename = ThreadLocal.withInitial { false }

        fun isMainSettingsContext(context: Context?): Boolean {
            var ctx = context
            var depth = 0
            while (ctx != null && depth < 8) {
                if (ctx is Activity) {
                    return ctx.javaClass.name.contains("MiuiSettings")
                }
                ctx = (ctx as? ContextWrapper)?.baseContext
                depth++
            }
            return true
        }
    }

    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        when (lpparam.packageName) {
            SETTINGS_PKG -> {
                hookSettingsNames()
                hookSettingsActivities()
            }
            SYSTEMUI_PKG -> {
                IosStatusBarHook.init(lpparam)
            }
        }
    }

    private fun hookSettingsNames() {
        try {
            XposedHelpers.findAndHookMethod(
                TextView::class.java,
                "setText",
                CharSequence::class.java,
                TextView.BufferType::class.java,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        if (!ModulePrefs.enableSettingsUi()) return
                        if (inRename.get() == true) return
                        val raw = param.args[0] as? CharSequence ?: return
                        val tv = param.thisObject as? TextView
                        val isMain = isMainSettingsContext(tv?.context)
                        val mapped = IosNameMapper.mapName(raw, isMain) ?: return
                        inRename.set(true)
                        try {
                            param.args[0] = mapped
                        } finally {
                            inRename.set(false)
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log("IosLiquidSettings: setText hook error: ${t.message}")
        }
    }

    private fun hookSettingsActivities() {
        try {
            XposedHelpers.findAndHookMethod(
                Activity::class.java,
                "onResume",
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        if (!ModulePrefs.enableSettingsUi()) return
                        val activity = param.thisObject as? Activity ?: return
                        if (activity.packageName != SETTINGS_PKG) return
                        activity.window?.decorView?.post {
                            try {
                                IosSettingsStyler.styleActivity(activity)
                            } catch (t: Throwable) {
                                XposedBridge.log("IosLiquidSettings: styleActivity error: ${t.message}")
                            }
                        }
                    }
                }
            )

            XposedHelpers.findAndHookMethod(
                Activity::class.java,
                "onWindowFocusChanged",
                Boolean::class.javaPrimitiveType,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        if (!ModulePrefs.enableSettingsUi()) return
                        val hasFocus = param.args[0] as? Boolean ?: false
                        if (!hasFocus) return
                        val activity = param.thisObject as? Activity ?: return
                        if (activity.packageName != SETTINGS_PKG) return
                        activity.window?.decorView?.postDelayed({
                            try {
                                IosSettingsStyler.styleActivity(activity)
                            } catch (_: Throwable) {
                            }
                        }, 120L)
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log("IosLiquidSettings: Activity hook error: ${t.message}")
        }
    }
}
