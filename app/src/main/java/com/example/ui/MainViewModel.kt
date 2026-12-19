package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.CalendarEventSummary
import com.example.core.DeviceCareStats
import com.example.core.DeviceMetricsReader
import com.example.core.JalaliDate
import com.example.core.LiquidGlassRenderer
import com.example.core.NextAlarmInfo
import com.example.core.PersianUtils
import com.example.core.PrefsManager
import com.example.core.WeatherRepository
import com.example.core.WeatherSnapshot
import com.example.core.WidgetUpdateHelper
import com.example.service.MediaNotificationService
import com.example.service.MusicState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.FileOutputStream

enum class WidgetKind(val key: String, val titleFa: String, val defaultZone: Int, val cellSize: String) {
    CLOCK_WEATHER(PrefsManager.KEY_CLOCK_WEATHER, "ساعت و آب‌وهوا", 0, "۴×۲"),
    CALENDAR(PrefsManager.KEY_CALENDAR, "تقویم شمسی", 1, "۴×۲"),
    MUSIC(PrefsManager.KEY_MUSIC, "موزیک پلیر", 2, "۴×۲"),
    ALARM(PrefsManager.KEY_ALARM, "آلارم", 3, "۲×۲"),
    DEVICE_CARE(PrefsManager.KEY_DEVICE_CARE, "مراقبت از گوشی", 3, "۴×۱"),
    SEARCH(PrefsManager.KEY_SEARCH, "سرچ گوگل", 4, "۴×۱")
}

data class GlassAppUiState(
    val jalali: JalaliDate = PersianUtils.gregorianToJalali(),
    val weather: WeatherSnapshot = WeatherSnapshot("تهران", 18, 21, 10, 10, 1, true, 0L),
    val events: List<CalendarEventSummary> = emptyList(),
    val musicState: MusicState = MusicState(
        title = "در انتظار پخش موزیک",
        artist = "دسترسی اعلان را فعال کنید",
        isPlaying = false,
        hasActiveSession = false,
        hasPermission = false,
        albumArt = null,
        packageName = null
    ),
    val alarmInfo: NextAlarmInfo = NextAlarmInfo(false, "خاموش", "آلارمی فعال نیست"),
    val deviceCare: DeviceCareStats = DeviceCareStats(85, false, 3.2, 6.0, 48, 128),
    val hasCalendarPermission: Boolean = false,
    val hasMusicPermission: Boolean = false,
    val hasCustomWallpaper: Boolean = false,
    val isAgslSupported: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
    val widgetZones: Map<WidgetKind, Int> = WidgetKind.entries.associateWith { it.defaultZone },
    val wallpaperBitmap: Bitmap? = null,
    val glassBitmaps: Map<WidgetKind, Bitmap> = emptyMap(),
    val cityQuery: String = "تهران",
    val isLoadingWeather: Boolean = false,
    val isRenderingGlass: Boolean = false,
    val statusMessage: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val prefs = PrefsManager(appContext)

    private val _uiState = MutableStateFlow(
        GlassAppUiState(
            weather = prefs.getWeatherSnapshot(),
            cityQuery = prefs.cityName,
            hasCustomWallpaper = prefs.hasCustomWallpaper(),
            hasCalendarPermission = DeviceMetricsReader.hasCalendarPermission(appContext),
            hasMusicPermission = MediaNotificationService.isNotificationAccessEnabled(appContext),
            widgetZones = WidgetKind.entries.associateWith {
                prefs.getWidgetZone(it.key, it.defaultZone)
            }
        )
    )
    val uiState: StateFlow<GlassAppUiState> = _uiState.asStateFlow()

    init {
        refreshAll(fetchRemoteWeather = true)
    }

    fun refreshPermissionsAndTelemetry() {
        val hasCal = DeviceMetricsReader.hasCalendarPermission(appContext)
        val hasMusic = MediaNotificationService.isNotificationAccessEnabled(appContext)
        _uiState.update {
            it.copy(
                jalali = PersianUtils.gregorianToJalali(),
                hasCalendarPermission = hasCal,
                hasMusicPermission = hasMusic,
                events = if (hasCal) DeviceMetricsReader.readUpcomingEvents(appContext, 2) else emptyList(),
                musicState = MediaNotificationService.getMusicState(appContext),
                alarmInfo = DeviceMetricsReader.readNextAlarm(appContext),
                deviceCare = DeviceMetricsReader.readDeviceCare(appContext)
            )
        }
    }

    fun refreshAll(fetchRemoteWeather: Boolean = true) {
        refreshPermissionsAndTelemetry()
        renderPreviewBitmaps()
        if (fetchRemoteWeather) {
            fetchWeather()
        }
    }

    fun updateCityQuery(query: String) {
        _uiState.update { it.copy(cityQuery = query) }
    }

    fun saveCityAndFetchWeather() {
        val city = _uiState.value.cityQuery.trim()
        if (city.isEmpty()) {
            setStatus("نام شهر را وارد کنید.")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingWeather = true, statusMessage = "در حال جستجوی $city…") }
            val result = WeatherRepository.searchCityAndSave(appContext, city)
            result.onSuccess { snapshot ->
                WidgetUpdateHelper.updateAllWidgets(appContext)
                _uiState.update {
                    it.copy(
                        weather = snapshot,
                        cityQuery = snapshot.cityName,
                        isLoadingWeather = false,
                        statusMessage = "آب‌وهوای ${snapshot.cityName} به‌روزرسانی شد."
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoadingWeather = false,
                        statusMessage = err.message ?: "خطا در اتصال به سرویس آب‌وهوا."
                    )
                }
            }
        }
    }

    fun fetchWeather() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingWeather = true) }
            val result = WeatherRepository.fetchAndSaveWeather(appContext)
            result.onSuccess { snapshot ->
                WidgetUpdateHelper.updateAllWidgets(appContext)
                _uiState.update {
                    it.copy(
                        weather = snapshot,
                        isLoadingWeather = false
                    )
                }
            }.onFailure {
                _uiState.update {
                    it.copy(isLoadingWeather = false)
                }
            }
        }
    }

    @Suppress("MissingPermission")
    fun fetchWeatherByGps() {
        try {
            val lm = appContext.getSystemService(Application.LOCATION_SERVICE) as LocationManager
            val loc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                ?: lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
                ?: lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            if (loc != null) {
                prefs.latitude = loc.latitude
                prefs.longitude = loc.longitude
                prefs.cityName = "موقعیت فعلی"
                _uiState.update {
                    it.copy(
                        cityQuery = "موقعیت فعلی",
                        statusMessage = "در حال دریافت آب‌وهوای موقعیت فعلی…"
                    )
                }
                viewModelScope.launch {
                    val result = WeatherRepository.fetchAndSaveWeather(appContext)
                    result.onSuccess { snapshot ->
                        WidgetUpdateHelper.updateAllWidgets(appContext)
                        _uiState.update {
                            it.copy(
                                weather = snapshot,
                                statusMessage = "آب‌وهوا بر اساس موقعیت فعلی به‌روز شد."
                            )
                        }
                    }.onFailure {
                        setStatus("خطا در دریافت آب‌وهوا؛ اتصال اینترنت را بررسی کنید.")
                    }
                }
            } else {
                setStatus("موقعیت فعلی در دسترس نبود؛ نام شهر را دستی وارد کنید.")
            }
        } catch (_: SecurityException) {
            setStatus("دسترسی موقعیت مکانی فعال نیست.")
        }
    }

    fun saveCustomWallpaper(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isRenderingGlass = true, statusMessage = "در حال اعمال والپیپر جدید…") }
            val saved = withContext(Dispatchers.IO) {
                try {
                    appContext.contentResolver.openInputStream(uri)?.use { input ->
                        val bmp = BitmapFactory.decodeStream(input) ?: return@use false
                        FileOutputStream(prefs.getWallpaperFile()).use { out ->
                            bmp.compress(Bitmap.CompressFormat.JPEG, 92, out)
                        }
                        bmp.recycle()
                        prefs.wallpaperVersion += 1
                        true
                    } ?: false
                } catch (_: Exception) {
                    false
                }
            }
            if (saved) {
                LiquidGlassRenderer.clearCache()
                WidgetUpdateHelper.updateAllWidgets(appContext)
                _uiState.update {
                    it.copy(
                        hasCustomWallpaper = true,
                        statusMessage = "والپیپر ثبت شد و شکست نور همه ویجت‌ها بازسازی شد."
                    )
                }
                renderPreviewBitmaps()
            } else {
                _uiState.update {
                    it.copy(
                        isRenderingGlass = false,
                        statusMessage = "خواندن تصویر انتخاب‌شده ممکن نبود."
                    )
                }
            }
        }
    }

    fun resetToDefaultWallpaper() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val file = prefs.getWallpaperFile()
                if (file.exists()) file.delete()
                prefs.wallpaperVersion += 1
            }
            LiquidGlassRenderer.clearCache()
            WidgetUpdateHelper.updateAllWidgets(appContext)
            _uiState.update {
                it.copy(
                    hasCustomWallpaper = false,
                    statusMessage = "والپیپر پیش‌فرض شیشه مایع بازگردانی شد."
                )
            }
            renderPreviewBitmaps()
        }
    }

    fun setWidgetZone(kind: WidgetKind, zone: Int) {
        val clamped = zone.coerceIn(0, 4)
        prefs.setWidgetZone(kind.key, clamped)
        _uiState.update { state ->
            state.copy(
                widgetZones = state.widgetZones.toMutableMap().apply { put(kind, clamped) },
                statusMessage = "موقعیت «${kind.titleFa}» روی ${zoneLabel(clamped)} تنظیم شد."
            )
        }
        LiquidGlassRenderer.clearCache()
        WidgetUpdateHelper.updateAllWidgets(appContext)
        renderPreviewBitmaps()
    }

    fun rebuildAllWidgets() {
        LiquidGlassRenderer.clearCache()
        refreshPermissionsAndTelemetry()
        renderPreviewBitmaps()
        fetchWeather()
        WidgetUpdateHelper.updateAllWidgets(appContext)
        setStatus("همه ۶ ویجت با افکت تازه به‌روزرسانی شدند.")
    }

    fun sendMediaAction(action: String) {
        val controller = MediaNotificationService.getActiveController(appContext)
        if (controller == null) {
            setStatus("ابتدا یک موزیک پخش کنید یا دسترسی اعلان را فعال کنید.")
            return
        }
        when (action) {
            "prev" -> controller.transportControls.skipToPrevious()
            "next" -> controller.transportControls.skipToNext()
            "toggle" -> {
                if (controller.playbackState?.state == android.media.session.PlaybackState.STATE_PLAYING) {
                    controller.transportControls.pause()
                } else {
                    controller.transportControls.play()
                }
            }
        }
        viewModelScope.launch {
            kotlinx.coroutines.delay(250)
            refreshPermissionsAndTelemetry()
            MediaNotificationService.notifyMusicWidget(appContext)
        }
    }

    fun clearStatus() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun setStatus(msg: String) {
        _uiState.update { it.copy(statusMessage = msg) }
    }

    private fun renderPreviewBitmaps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRenderingGlass = true) }
            val result = withContext(Dispatchers.Default) {
                val wp = LiquidGlassRenderer.loadWallpaperPreview(appContext, 900)
                val zones = _uiState.value.widgetZones
                val rendered = mapOf(
                    WidgetKind.CLOCK_WEATHER to LiquidGlassRenderer.renderWidgetBackground(
                        appContext, 320, 148, zones[WidgetKind.CLOCK_WEATHER] ?: 0
                    ),
                    WidgetKind.CALENDAR to LiquidGlassRenderer.renderWidgetBackground(
                        appContext, 320, 134, zones[WidgetKind.CALENDAR] ?: 1
                    ),
                    WidgetKind.MUSIC to LiquidGlassRenderer.renderWidgetBackground(
                        appContext, 320, 128, zones[WidgetKind.MUSIC] ?: 2
                    ),
                    WidgetKind.ALARM to LiquidGlassRenderer.renderWidgetBackground(
                        appContext, 160, 118, zones[WidgetKind.ALARM] ?: 3
                    ),
                    WidgetKind.DEVICE_CARE to LiquidGlassRenderer.renderWidgetBackground(
                        appContext, 320, 96, zones[WidgetKind.DEVICE_CARE] ?: 3
                    ),
                    WidgetKind.SEARCH to LiquidGlassRenderer.renderWidgetBackground(
                        appContext, 320, 62, zones[WidgetKind.SEARCH] ?: 4, isPill = true
                    )
                )
                wp to rendered
            }
            _uiState.update {
                it.copy(
                    wallpaperBitmap = result.first,
                    glassBitmaps = result.second,
                    isRenderingGlass = false
                )
            }
        }
    }

    companion object {
        val ZONE_LABELS = listOf("بالا", "بالا-وسط", "وسط", "پایین-وسط", "پایین")

        fun zoneLabel(index: Int): String = ZONE_LABELS.getOrElse(index) { "وسط" }
    }
}
