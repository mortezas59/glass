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

    fun getTapAppPackage(actionKey: String): String? =
        prefs.getString("tap_pkg_$actionKey", null)?.takeIf { it.isNotBlank() }

    fun setTapAppPackage(actionKey: String, packageName: String?) {
        val editor = prefs.edit()
        if (packageName.isNullOrBlank()) {
            editor.remove("tap_pkg_$actionKey")
        } else {
            editor.putString("tap_pkg_$actionKey", packageName)
        }
        editor.apply()
    }

    fun getGlassStyle(): GlassStyleConfig {
        val def = GlassStyleConfig.DEFAULT
        return GlassStyleConfig(
            bgTintColor = prefs.getInt("g_bg_tint", def.bgTintColor),
            textIconColor = prefs.getInt("g_text_icon", def.textIconColor),
            blurRadiusPercent = prefs.getFloat("g_blur", def.blurRadiusPercent),
            vibrancyPercent = prefs.getFloat("g_vibrancy", def.vibrancyPercent),
            glassEdgeStyle = GlassEdgeStyle.fromId(prefs.getInt("g_edge_style", def.glassEdgeStyle.id)),
            refractionDp = prefs.getFloat("g_refraction", def.refractionDp),
            depthDp = prefs.getFloat("g_depth", def.depthDp),
            dispersionPercent = prefs.getFloat("g_dispersion", def.dispersionPercent),
            edgeLightPercent = prefs.getFloat("g_edge_light", def.edgeLightPercent),
            cornerRadiusDp = prefs.getFloat("g_corner_radius", def.cornerRadiusDp),
            cardTintColor = prefs.getInt("g_card_tint", def.cardTintColor),
            cardStrokeColor = prefs.getInt("g_card_stroke", def.cardStrokeColor),
            cardTextIconColor = prefs.getInt("g_card_text", def.cardTextIconColor),
            accentColor = prefs.getInt("g_accent", def.accentColor),
            showTextShadow = prefs.getBoolean("g_shadow", def.showTextShadow)
        )
    }

    fun saveGlassStyle(style: GlassStyleConfig) {
        prefs.edit()
            .putInt("g_bg_tint", style.bgTintColor)
            .putInt("g_text_icon", style.textIconColor)
            .putFloat("g_blur", style.blurRadiusPercent)
            .putFloat("g_vibrancy", style.vibrancyPercent)
            .putInt("g_edge_style", style.glassEdgeStyle.id)
            .putFloat("g_refraction", style.refractionDp)
            .putFloat("g_depth", style.depthDp)
            .putFloat("g_dispersion", style.dispersionPercent)
            .putFloat("g_edge_light", style.edgeLightPercent)
            .putFloat("g_corner_radius", style.cornerRadiusDp)
            .putInt("g_card_tint", style.cardTintColor)
            .putInt("g_card_stroke", style.cardStrokeColor)
            .putInt("g_card_text", style.cardTextIconColor)
            .putInt("g_accent", style.accentColor)
            .putBoolean("g_shadow", style.showTextShadow)
            .apply()
    }

    companion object {
        const val KEY_CLOCK_WEATHER = "clock_weather"
        const val KEY_CALENDAR = "calendar"
        const val KEY_MUSIC = "music"
        const val KEY_ALARM = "alarm"
        const val KEY_DEVICE_CARE = "device_care"
        const val KEY_SEARCH = "search"
        const val KEY_GLASS_FRAME = "glass_frame"

        const val TAP_CLOCK = "clock"
        const val TAP_WEATHER = "weather"
        const val TAP_CALENDAR = "calendar"
        const val TAP_MUSIC = "music"
        const val TAP_ALARM = "alarm"
        const val TAP_DEVICE_CARE = "device_care"
        const val TAP_SEARCH = "search"
        const val TAP_VOICE = "voice"
    }
}
