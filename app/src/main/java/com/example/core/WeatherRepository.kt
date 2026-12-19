package com.example.core

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.roundToInt

object WeatherRepository {

    suspend fun searchCityAndSave(context: Context, query: String): Result<WeatherSnapshot> =
        withContext(Dispatchers.IO) {
            try {
                val trimmed = query.trim()
                if (trimmed.isEmpty()) return@withContext Result.failure(IllegalArgumentException("نام شهر خالی است"))
                val encoded = URLEncoder.encode(trimmed, "UTF-8")
                val url =
                    "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=fa&format=json"
                val json = fetchJson(url)
                    ?: return@withContext Result.failure(IllegalStateException("عدم دسترسی به سرویس مکان‌یابی"))
                val results = json.optJSONArray("results")
                if (results == null || results.length() == 0) {
                    return@withContext Result.failure(IllegalStateException("شهر «$trimmed» پیدا نشد"))
                }

                val first = results.getJSONObject(0)
                val prefs = PrefsManager(context)
                prefs.cityName = first.optString("name", trimmed)
                prefs.latitude = first.getDouble("latitude")
                prefs.longitude = first.getDouble("longitude")
                fetchAndSaveWeather(context)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun fetchAndSaveWeather(context: Context): Result<WeatherSnapshot> =
        withContext(Dispatchers.IO) {
            try {
                val prefs = PrefsManager(context)
                val url = "https://api.open-meteo.com/v1/forecast" +
                    "?latitude=${prefs.latitude}&longitude=${prefs.longitude}" +
                    "&current=temperature_2m,weather_code,is_day" +
                    "&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
                    "&timezone=auto&forecast_days=1"

                val json = fetchJson(url)
                    ?: return@withContext Result.failure(IllegalStateException("خطا در دریافت اطلاعات آب‌وهوا"))
                val current = json.getJSONObject("current")
                val daily = json.getJSONObject("daily")

                prefs.weatherTemp = current.getDouble("temperature_2m").roundToInt()
                prefs.weatherCode = current.getInt("weather_code")
                prefs.isDay = current.optInt("is_day", 1) == 1

                prefs.weatherHigh = daily.getJSONArray("temperature_2m_max").getDouble(0).roundToInt()
                prefs.weatherLow = daily.getJSONArray("temperature_2m_min").getDouble(0).roundToInt()
                val rainArr = daily.optJSONArray("precipitation_probability_max")
                prefs.weatherRainProb =
                    if (rainArr != null && !rainArr.isNull(0)) rainArr.getInt(0) else 0
                prefs.weatherUpdatedAt = System.currentTimeMillis()
                Result.success(prefs.getWeatherSnapshot())
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun fetchJson(urlStr: String): JSONObject? {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = 9000
            readTimeout = 9000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
        }
        return try {
            if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                JSONObject(body)
            } else {
                null
            }
        } finally {
            conn.disconnect()
        }
    }

    fun getWeatherDescriptionFa(code: Int, isDay: Boolean): String = when (code) {
        0 -> if (isDay) "آسمان صاف" else "شب صاف"
        1 -> "عمدتاً صاف"
        2 -> "نیمه‌ابری"
        3 -> "ابری"
        45, 48 -> "مه‌آلود"
        51, 53, 55 -> "نم‌نم باران"
        61, 63, 65, 80, 81, 82 -> "بارانی"
        71, 73, 75, 77, 85, 86 -> "برفی"
        95, 96, 99 -> "رعدوبرق"
        else -> "ملایم"
    }
}
