package com.example.core

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.Settings
import android.speech.RecognizerIntent

data class LaunchableAppInfo(
    val packageName: String,
    val label: String
)

object AppLaunchHelper {

    val BADESABA_PACKAGES = listOf(
        "com.mobiliha.badesaba.play",
        "com.mobiliha.badesaba"
    )
    const val SAMSUNG_CLOCK_PACKAGE = "com.sec.android.app.clockpackage"
    const val SAMSUNG_DEVICE_CARE_PACKAGE = "com.samsung.android.lool"
    const val GOOGLE_SEARCH_PACKAGE = "com.google.android.googlequicksearchbox"

    fun loadInstalledApps(context: Context): List<LaunchableAppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        return pm.queryIntentActivities(intent, 0)
            .map { info ->
                LaunchableAppInfo(
                    packageName = info.activityInfo.packageName,
                    label = info.loadLabel(pm).toString()
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun getAppLabel(context: Context, packageName: String?): String? {
        if (packageName.isNullOrBlank()) return null
        return try {
            val pm = context.packageManager
            val appInfo = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(appInfo).toString()
        } catch (_: Exception) {
            null
        }
    }

    fun defaultLabelForAction(context: Context, actionKey: String): String {
        val customPkg = PrefsManager(context).getTapAppPackage(actionKey)
        if (!customPkg.isNullOrBlank()) {
            getAppLabel(context, customPkg)?.let { return it }
        }
        return when (actionKey) {
            PrefsManager.TAP_CLOCK -> {
                if (isPackageInstalled(context, SAMSUNG_CLOCK_PACKAGE)) "ساعت سامسونگ"
                else "ساعت گوشی"
            }
            PrefsManager.TAP_ALARM -> "آلارم گوشی"
            PrefsManager.TAP_CALENDAR -> {
                if (BADESABA_PACKAGES.any { isPackageInstalled(context, it) }) "بادصبا"
                else "بادصبا (در حال انتظار نصب)"
            }
            PrefsManager.TAP_WEATHER -> "به‌روزرسانی آب‌وهوا"
            PrefsManager.TAP_MUSIC -> "پخش‌کننده‌ی فعال"
            PrefsManager.TAP_DEVICE_CARE -> {
                if (isPackageInstalled(context, SAMSUNG_DEVICE_CARE_PACKAGE)) "مراقبت از دستگاه"
                else "تنظیمات حافظه"
            }
            PrefsManager.TAP_SEARCH -> "جستجوی گوگل"
            else -> "پیش‌فرض"
        }
    }

    fun resolveIntent(context: Context, actionKey: String, activeMusicPackage: String? = null): Intent {
        val prefs = PrefsManager(context)
        val customPkg = prefs.getTapAppPackage(actionKey)
        if (!customPkg.isNullOrBlank()) {
            context.packageManager.getLaunchIntentForPackage(customPkg)?.let {
                return it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        val fallback = when (actionKey) {
            PrefsManager.TAP_CLOCK -> {
                context.packageManager.getLaunchIntentForPackage(SAMSUNG_CLOCK_PACKAGE)
                    ?: Intent(AlarmClock.ACTION_SHOW_ALARMS)
            }
            PrefsManager.TAP_ALARM -> {
                Intent(AlarmClock.ACTION_SHOW_ALARMS)
            }
            PrefsManager.TAP_CALENDAR -> {
                val badesabaIntent = BADESABA_PACKAGES.firstNotNullOfOrNull { pkg ->
                    context.packageManager.getLaunchIntentForPackage(pkg)
                }
                badesabaIntent ?: Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR)
            }
            PrefsManager.TAP_MUSIC -> {
                activeMusicPackage?.let { context.packageManager.getLaunchIntentForPackage(it) }
                    ?: Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC)
            }
            PrefsManager.TAP_DEVICE_CARE -> {
                context.packageManager.getLaunchIntentForPackage(SAMSUNG_DEVICE_CARE_PACKAGE)
                    ?: Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)
            }
            PrefsManager.TAP_SEARCH -> {
                val g = Intent(SearchManager.INTENT_ACTION_GLOBAL_SEARCH).apply {
                    setPackage(GOOGLE_SEARCH_PACKAGE)
                }
                if (g.resolveActivity(context.packageManager) != null) g
                else Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))
            }
            PrefsManager.TAP_VOICE -> {
                Intent(RecognizerIntent.ACTION_WEB_SEARCH)
            }
            else -> {
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            }
        }
        return fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return try {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        } catch (_: Exception) {
            false
        }
    }
}
