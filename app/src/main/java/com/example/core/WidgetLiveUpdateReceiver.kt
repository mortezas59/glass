package com.example.core

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * گیرنده‌ی به‌روزرسانی همیشه-زنده برای ساعت، تاریخ شمسی نیمه‌شب، آلارم،
 * وضعیت شارژ/باتری، راه‌اندازی مجدد گوشی و دوره‌های منظم ۱۵ دقیقه‌ای آب‌وهوا.
 */
class WidgetLiveUpdateReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val shouldFetchWeather = action == ACTION_PERIODIC_LIVE_REFRESH ||
            action == Intent.ACTION_BOOT_COMPLETED

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (action == Intent.ACTION_BOOT_COMPLETED || action == ACTION_PERIODIC_LIVE_REFRESH) {
                    WidgetUpdateHelper.scheduleLiveRefresh(context)
                }
                if (shouldFetchWeather) {
                    val prefs = PrefsManager(context)
                    val ageMs = System.currentTimeMillis() - prefs.weatherUpdatedAt
                    // حداکثر هر ۱۴ دقیقه یک‌بار از سرور رایگان آب‌وهوا استعلام بگیر
                    if (ageMs >= 14 * 60 * 1000L || action == Intent.ACTION_BOOT_COMPLETED) {
                        WeatherRepository.fetchAndSaveWeather(context)
                    }
                }
                WidgetUpdateHelper.updateAllWidgets(context)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_PERIODIC_LIVE_REFRESH = "com.example.ACTION_PERIODIC_LIVE_REFRESH"
    }
}
