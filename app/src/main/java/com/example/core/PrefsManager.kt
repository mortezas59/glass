package com.example.core

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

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
        val y = zoneToYFraction(zone)
        prefs.edit()
            .putInt("zone_$widgetKey", zone.coerceIn(0, 4))
            .putFloat("crop_x_$widgetKey", 0.5f)
            .putFloat("crop_y_$widgetKey", y)
            .apply()
    }

    fun getWidgetCropRect(widgetKey: String, defaultZone: Int): WidgetCropRect {
        val defY = zoneToYFraction(getWidgetZone(widgetKey, defaultZone))
        val x = prefs.getFloat("crop_x_$widgetKey", 0.5f).coerceIn(0.0f, 1.0f)
        val y = prefs.getFloat("crop_y_$widgetKey", defY).coerceIn(0.0f, 1.0f)
        return WidgetCropRect(x, y)
    }

    fun setWidgetCropRect(widgetKey: String, rect: WidgetCropRect) {
        val zone = (rect.yFraction * 4f).toInt().coerceIn(0, 4)
        prefs.edit()
            .putFloat("crop_x_$widgetKey", rect.xFraction.coerceIn(0f, 1f))
            .putFloat("crop_y_$widgetKey", rect.yFraction.coerceIn(0f, 1f))
            .putInt("zone_$widgetKey", zone)
            .apply()
    }

    fun getTapAppPackage(actionKey: String): String? =
        prefs.getString("tap_pkg_$actionKey", null)?.takeIf { it.isNotBlank() }

    fun setTapAppPackage(actionKey: String, packageName: String?) {
        val editor = prefs.edit()
        if (packageName.isNullOrBlank()) editor.remove("tap_pkg_$actionKey")
        else editor.putString("tap_pkg_$actionKey", packageName)
        editor.apply()
    }

    // استایل اصلی (Global)
    fun getGlassStyle(): GlassStyleConfig {
        val raw = prefs.getString("g_style_json", null)
        if (!raw.isNullOrBlank()) {
            try {
                return GlassStyleConfig.fromJson(JSONObject(raw))
            } catch (_: Exception) {
            }
        }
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
            .putString("g_style_json", style.toJson().toString())
            .apply()
    }

    // استایل مستقل برای هر ویجت (اختیاری)
    fun hasWidgetCustomStyle(widgetKey: String): Boolean =
        prefs.getBoolean("custom_style_enabled_$widgetKey", false)

    fun setWidgetCustomStyleEnabled(widgetKey: String, enabled: Boolean) {
        val editor = prefs.edit().putBoolean("custom_style_enabled_$widgetKey", enabled)
        if (enabled && prefs.getString("custom_style_json_$widgetKey", null).isNullOrBlank()) {
            editor.putString("custom_style_json_$widgetKey", getGlassStyle().toJson().toString())
        }
        editor.apply()
    }

    fun getEffectiveWidgetStyle(widgetKey: String): GlassStyleConfig {
        if (!hasWidgetCustomStyle(widgetKey)) return getGlassStyle()
        val raw = prefs.getString("custom_style_json_$widgetKey", null) ?: return getGlassStyle()
        return try {
            GlassStyleConfig.fromJson(JSONObject(raw))
        } catch (_: Exception) {
            getGlassStyle()
        }
    }

    fun saveWidgetCustomStyle(widgetKey: String, style: GlassStyleConfig) {
        prefs.edit()
            .putBoolean("custom_style_enabled_$widgetKey", true)
            .putString("custom_style_json_$widgetKey", style.toJson().toString())
            .apply()
    }

    // طرح‌های ذخیره‌شده‌ی کاربر
    fun getSavedPresets(): List<SavedGlassPreset> {
        val raw = prefs.getString("saved_presets_json", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.getJSONObject(i)
                    val id = item.optString("id")
                    val name = item.optString("name")
                    val cfg = item.optJSONObject("config") ?: continue
                    if (id.isNotBlank() && name.isNotBlank()) {
                        add(SavedGlassPreset(id, name, GlassStyleConfig.fromJson(cfg)))
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun addSavedPreset(name: String, config: GlassStyleConfig): List<SavedGlassPreset> {
        val cleanName = name.trim().ifEmpty { "طرح من" }
        val updated = getSavedPresets().toMutableList().apply {
            add(0, SavedGlassPreset(UUID.randomUUID().toString(), cleanName, config))
        }.take(20)
        persistSavedPresets(updated)
        return updated
    }

    fun deleteSavedPreset(id: String): List<SavedGlassPreset> {
        val updated = getSavedPresets().filterNot { it.id == id }
        persistSavedPresets(updated)
        return updated
    }

    private fun persistSavedPresets(list: List<SavedGlassPreset>) {
        val arr = JSONArray()
        list.forEach { preset ->
            arr.put(
                JSONObject().apply {
                    put("id", preset.id)
                    put("name", preset.name)
                    put("config", preset.config.toJson())
                }
            )
        }
        prefs.edit().putString("saved_presets_json", arr.toString()).apply()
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

        fun zoneToYFraction(zone: Int): Float = when (zone.coerceIn(0, 4)) {
            0 -> 0.14f
            1 -> 0.32f
            2 -> 0.50f
            3 -> 0.68f
            else -> 0.86f
        }
    }
}
