package com.example.core

import android.content.Context
import android.content.SharedPreferences
import java.io.File

data class WeatherSnapshot(
    val cityName: String,
    val tempC: Int,
    val highC: Int,
    val lowC: Int,
    val rainProb: Int,
    val weatherCode: Int,
    val isDay: Boolean,
    val updatedAtMillis: Long
)

class PrefsManager(private val context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("liquid_glass_prefs", Context.MODE_PRIVATE)

    var cityName: String
        get() = prefs.getString("city_name", "تهران") ?: "تهران"
        set(value) = prefs.edit().putString("city_name", value).apply()

    var latitude: Double
        get() = Double.fromBits(prefs.getLong("lat", java.lang.Double.doubleToRawLongBits(35.6944)))
        set(value) = prefs.edit().putLong("lat", java.lang.Double.doubleToRawLongBits(value)).apply()

    var longitude: Double
        get() = Double.fromBits(prefs.getLong("lon", java.lang.Double.doubleToRawLongBits(51.4215)))
        set(value) = prefs.edit().putLong("lon", java.lang.Double.doubleToRawLongBits(value)).apply()

    var weatherTemp: Int
        get() = prefs.getInt("w_temp", 18)
        set(value) = prefs.edit().putInt("w_temp", value).apply()

    var weatherHigh: Int
        get() = prefs.getInt("w_high", 21)
        set(value) = prefs.edit().putInt("w_high", value).apply()

    var weatherLow: Int
        get() = prefs.getInt("w_low", 10)
        set(value) = prefs.edit().putInt("w_low", value).apply()

    var weatherRainProb: Int
        get() = prefs.getInt("w_rain", 10)
        set(value) = prefs.edit().putInt("w_rain", value).apply()

    var weatherCode: Int
        get() = prefs.getInt("w_code", 1)
        set(value) = prefs.edit().putInt("w_code", value).apply()

    var isDay: Boolean
        get() = prefs.getBoolean("w_is_day", true)
        set(value) = prefs.edit().putBoolean("w_is_day", value).apply()

    var weatherUpdatedAt: Long
        get() = prefs.getLong("w_updated_at", 0L)
        set(value) = prefs.edit().putLong("w_updated_at", value).apply()

    var wallpaperVersion: Int
        get() = prefs.getInt("wallpaper_version", 0)
        set(value) = prefs.edit().putInt("wallpaper_version", value).apply()

    fun getWallpaperFile(): File = File(context.filesDir, "custom_wallpaper.jpg")

    fun hasCustomWallpaper(): Boolean = getWallpaperFile().exists()

    fun getWeatherSnapshot(): WeatherSnapshot = WeatherSnapshot(
        cityName = cityName,
        tempC = weatherTemp,
        highC = weatherHigh,
        lowC = weatherLow,
        rainProb = weatherRainProb,
        weatherCode = weatherCode,
        isDay = isDay,
        updatedAtMillis = weatherUpdatedAt
    )

    fun getWidgetZone(widgetKey: String, defaultZone: Int): Int =
        prefs.getInt("zone_$widgetKey", defaultZone).coerceIn(0, 4)

    fun setWidgetZone(widgetKey: String, zone: Int) {
        prefs.edit().putInt("zone_$widgetKey", zone.coerceIn(0, 4)).apply()
    }

    companion object {
        const val KEY_CLOCK_WEATHER = "clock_weather"
        const val KEY_CALENDAR = "calendar"
        const val KEY_MUSIC = "music"
        const val KEY_ALARM = "alarm"
        const val KEY_DEVICE_CARE = "device_care"
        const val KEY_SEARCH = "search"
    }
}
