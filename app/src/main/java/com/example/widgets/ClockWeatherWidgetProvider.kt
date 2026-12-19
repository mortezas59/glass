package com.example.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.AlarmClock
import android.widget.RemoteViews
import com.example.R
import com.example.core.LiquidGlassRenderer
import com.example.core.PersianUtils
import com.example.core.PrefsManager
import com.example.core.WeatherRepository
import com.example.core.WidgetUpdateHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ClockWeatherWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_WEATHER) {
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    WeatherRepository.fetchAndSaveWeather(context)
                    WidgetUpdateHelper.updateAllWidgets(context)
                } finally {
                    pending.finish()
                }
            }
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { updateWidget(context, manager, it) }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        id: Int,
        newOptions: Bundle
    ) {
        updateWidget(context, manager, id)
    }

    companion object {
        const val ACTION_REFRESH_WEATHER = "com.example.ACTION_REFRESH_WEATHER"

        fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val (wDp, hDp) = WidgetUpdateHelper.getWidgetDimensionsDp(manager, widgetId, 320, 150)
            val prefs = PrefsManager(context)
            val bg = LiquidGlassRenderer.renderWidgetBackground(
                context = context,
                widthDp = wDp,
                heightDp = hDp,
                zoneIndex = prefs.getWidgetZone(PrefsManager.KEY_CLOCK_WEATHER, 0)
            )
            val jalali = PersianUtils.gregorianToJalali()

            val views = RemoteViews(context.packageName, R.layout.widget_clock_weather).apply {
                setImageViewBitmap(R.id.iv_glass_bg, bg)
                setTextViewText(R.id.tv_jalali_date, jalali.shortDate)
                setTextViewText(R.id.tv_city, prefs.cityName)
                setTextViewText(R.id.tv_temp, "${PersianUtils.toPersianDigits(prefs.weatherTemp)}°")
                setTextViewText(
                    R.id.tv_weather_desc,
                    WeatherRepository.getWeatherDescriptionFa(prefs.weatherCode, prefs.isDay)
                )
                setTextViewText(
                    R.id.tv_hi_lo,
                    "↑${PersianUtils.toPersianDigits(prefs.weatherHigh)}°  ↓${PersianUtils.toPersianDigits(prefs.weatherLow)}°  •  ${PersianUtils.toPersianDigits(prefs.weatherRainProb)}٪"
                )
                setImageViewResource(R.id.iv_weather_icon, getWeatherIcon(prefs.weatherCode, prefs.isDay))

                val clockIntent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                setOnClickPendingIntent(
                    R.id.clock_section,
                    PendingIntent.getActivity(context, 10, clockIntent, PendingIntent.FLAG_IMMUTABLE)
                )

                val refreshIntent = Intent(context, ClockWeatherWidgetProvider::class.java).apply {
                    action = ACTION_REFRESH_WEATHER
                }
                setOnClickPendingIntent(
                    R.id.weather_section,
                    PendingIntent.getBroadcast(
                        context,
                        11,
                        refreshIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )
            }
            manager.updateAppWidget(widgetId, views)
        }

        fun getWeatherIcon(code: Int, isDay: Boolean): Int = when (code) {
            0 -> if (isDay) R.drawable.ic_weather_sun else R.drawable.ic_weather_moon
            1, 2 -> R.drawable.ic_weather_partly
            3, 45, 48 -> R.drawable.ic_weather_cloud
            51, 53, 55, 61, 63, 65, 80, 81, 82 -> R.drawable.ic_weather_rain
            71, 73, 75, 77, 85, 86 -> R.drawable.ic_weather_snow
            95, 96, 99 -> R.drawable.ic_weather_storm
            else -> R.drawable.ic_weather_sun
        }
    }
}
