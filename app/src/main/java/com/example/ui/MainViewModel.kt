package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppLaunchHelper
import com.example.core.CalendarEventSummary
import com.example.core.DeviceCareStats
import com.example.core.DeviceMetricsReader
import com.example.core.GlassPreset
import com.example.core.GlassStyleConfig
import com.example.core.JalaliDate
import com.example.core.LaunchableAppInfo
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.FileOutputStream

enum class WidgetKind(
    val key: String,
    val titleFa: String,
    val defaultZone: Int,
    val cellSize: String
) {
    CLOCK_WEATHER(PrefsManager.KEY_CLOCK_WEATHER, "ساعت و آب‌وهوا", 0, "۴×۲"),
    CALENDAR(PrefsManager.KEY_CALENDAR, "تقویم شمسی", 1, "۴×۲"),
    MUSIC(PrefsManager.KEY_MUSIC, "موزیک پلیر", 2, "۴×۲"),
    ALARM(PrefsManager.KEY_ALARM, "آلارم", 3, "۲×۲"),
    DEVICE_CARE(PrefsManager.KEY_DEVICE_CARE, "مراقبت از گوشی", 3, "۴×۱"),
    SEARCH(PrefsManager.KEY_SEARCH, "سرچ گوگل", 4, "۴×۱"),
    GLASS_FRAME(PrefsManager.KEY_GLASS_FRAME, "قاب شیشه‌ای آزاد", 2, "۴×۲")
}

data class TapActionSlot(
    val actionKey: String,
    val titleFa: String,
    val subtitleFa: String
)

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
    val glassStyle: GlassStyleConfig = GlassStyleConfig.DEFAULT,
    val studioPreviewBitmap: Bitmap? = null,
    val widgetZones: Map<WidgetKind, Int> = WidgetKind.entries.associateWith { it.defaultZone },
    val tapAppLabels: Map<String, String> = emptyMap(),
    val installedApps: List<LaunchableAppInfo> = emptyList(),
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
    private var liveRenderJob: Job? = null
    private var widgetBroadcastJob: Job? = null

    private val _uiState = MutableStateFlow(
        GlassAppUiState(
            weather = prefs.getWeatherSnapshot(),
            cityQuery = prefs.cityName,
            glassStyle = prefs.getGlassStyle(),
            hasCustomWallpaper = prefs.hasCustomWallpaper(),
            hasCalendarPermission = DeviceMetricsReader.hasCalendarPermission(appContext),
            hasMusicPermission = MediaNotificationService.isNotificationAccessEnabled(appContext),
            widgetZones = WidgetKind.entries.associateWith {
                prefs.getWidgetZone(it.key, it.defaultZone)
            },
            tapAppLabels = TAP_SLOTS.associate { slot ->
                slot.actionKey to AppLaunchHelper.defaultLabelForAction(appContext, slot.actionKey)
            }
        )
    )
    val uiState: StateFlow<GlassAppUiState> = _uiState.asStateFlow()

    init {
        refreshAll(fetchRemoteWeather = true)
        loadInstalledAppsAsync()
    }

    private fun loadInstalledAppsAsync() {
        viewModelScope.launch(Dispatchers.IO) {
            val apps = AppLaunchHelper.loadInstalledApps(appContext)
            _uiState.update { it.copy(installedApps = apps) }
        }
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
                deviceCare = DeviceMetricsReader.readDeviceCare(appContext),
                tapAppLabels = TAP_SLOTS.associate { slot ->
                    slot.actionKey to AppLaunchHelper.defaultLabelForAction(appContext, slot.actionKey)
                }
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

    fun updateGlassStyle(transform: (GlassStyleConfig) -> GlassStyleConfig) {
        val updated = transform(_uiState.value.glassStyle)
        _uiState.update { it.copy(glassStyle = updated) }
        prefs.saveGlassStyle(updated)

        // رندر سریع پیش‌نمایش زنده در استودیو
        liveRenderJob?.cancel()
        liveRenderJob = viewModelScope.launch {
            delay(18)
            val preview = withContext(Dispatchers.Default) {
                LiquidGlassRenderer.renderWidgetBackground(
                    context = appContext,
                    widthDp = 340,
                    heightDp = 164,
                    zoneIndex = 2,
                    styleOverride = updated,
                    useCache = false
                )
            }
            _uiState.update { it.copy(studioPreviewBitmap = preview) }
        }

        // به‌روزرسانی بافرشده‌ی تمام ویجت‌های صفحه اصلی و کارت‌های پیش‌نمایش
        widgetBroadcastJob?.cancel()
        widgetBroadcastJob = viewModelScope.launch {
            delay(240)
            LiquidGlassRenderer.clearCache()
            renderPreviewBitmaps(includeStudio = false)
            WidgetUpdateHelper.updateAllWidgets(appContext)
        }
    }

    fun applyPreset(preset: GlassPreset) {
        updateGlassStyle { preset.config }
        setStatus("طرح «${preset.labelFa}» اعمال شد.")
    }

    fun resetAllGlassStyle() {
        updateGlassStyle { GlassStyleConfig.DEFAULT }
        setStatus("همه تنظیمات شیشه به حالت پیش‌فرض بازگشت.")
    }

    fun setTapActionApp(actionKey: String, packageName: String?) {
        prefs.setTapAppPackage(actionKey, packageName)
        val label = AppLaunchHelper.defaultLabelForAction(appContext, actionKey)
        _uiState.update { state ->
            state.copy(
                tapAppLabels = state.tapAppLabels.toMutableMap().apply { put(actionKey, label) },
                statusMessage = "برنامه‌ی بازشونده روی «$label» تنظیم شد."
            )
        }
        WidgetUpdateHelper.updateAllWidgets(appContext)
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
                    statusMessage = "والپیپر پیش‌فرض بازگردانی شد."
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
        renderPreviewBitmaps(includeStudio = false)
    }

    fun rebuildAllWidgets() {
        LiquidGlassRenderer.clearCache()
        refreshPermissionsAndTelemetry()
        renderPreviewBitmaps()
        fetchWeather()
        WidgetUpdateHelper.updateAllWidgets(appContext)
        setStatus("همه ویجت‌ها با افکت تازه بازسازی شدند.")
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
            delay(250)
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

    private fun renderPreviewBitmaps(includeStudio: Boolean = true) {
        viewModelScope.launch {
            _uiState.update { it.copy(isRenderingGlass = true) }
            val result = withContext(Dispatchers.Default) {
                val wp = LiquidGlassRenderer.loadWallpaperPreview(appContext, 900)
                val zones = _uiState.value.widgetZones
                val style = _uiState.value.glassStyle
                val rendered = mapOf(
                    WidgetKind.CLOCK_WEATHER to LiquidGlassRenderer.renderWidgetBackground(
                        appContext, 320, 148, zones[WidgetKind.CLOCK_WEATHER] ?: 0, styleOverride = style
                    ),
                    WidgetKind.CALENDAR to LiquidGlassRenderer.renderWidgetBackground(
                        appContext, 320, 134, zones[WidgetKind.CALENDAR] ?: 1, styleOverride = style
                    ),
                    WidgetKind.MUSIC to LiquidGlassRenderer.renderWidgetBackground(
                        appContext, 320, 128, zones[WidgetKind.MUSIC] ?: 2, styleOverride = style
                    ),
                    WidgetKind.ALARM to LiquidGlassRenderer.renderWidgetBackground(
                        appContext, 160, 118, zones[WidgetKind.ALARM] ?: 3, styleOverride = style
                    ),
                    WidgetKind.DEVICE_CARE to LiquidGlassRenderer.renderWidgetBackground(
                        appContext, 320, 96, zones[WidgetKind.DEVICE_CARE] ?: 3, styleOverride = style
                    ),
                    WidgetKind.SEARCH to LiquidGlassRenderer.renderWidgetBackground(
                        appContext, 320, 62, zones[WidgetKind.SEARCH] ?: 4, isPill = true, styleOverride = style
                    ),
                    WidgetKind.GLASS_FRAME to LiquidGlassRenderer.renderWidgetBackground(
                        appContext, 320, 110, zones[WidgetKind.GLASS_FRAME] ?: 2, styleOverride = style
                    )
                )
                val studio = if (includeStudio) {
                    LiquidGlassRenderer.renderWidgetBackground(
                        appContext, 340, 164, 2, styleOverride = style, useCache = false
                    )
                } else {
                    _uiState.value.studioPreviewBitmap
                }
                Triple(wp, rendered, studio)
            }
            _uiState.update {
                it.copy(
                    wallpaperBitmap = result.first,
                    glassBitmaps = result.second,
                    studioPreviewBitmap = result.third,
                    isRenderingGlass = false
                )
            }
        }
    }

    companion object {
        val ZONE_LABELS = listOf("بالا", "بالا-وسط", "وسط", "پایین-وسط", "پایین")

        val TAP_SLOTS = listOf(
            TapActionSlot(PrefsManager.TAP_CLOCK, "ویجت ساعت", "پیش‌فرض: ساعت گوشی"),
            TapActionSlot(PrefsManager.TAP_ALARM, "ویجت آلارم", "پیش‌فرض: آلارم گوشی"),
            TapActionSlot(PrefsManager.TAP_CALENDAR, "ویجت تقویم", "پیش‌فرض: بادصبا"),
            TapActionSlot(PrefsManager.TAP_WEATHER, "بخش آب‌وهوا", "پیش‌فرض: به‌روزرسانی دما"),
            TapActionSlot(PrefsManager.TAP_MUSIC, "ویجت موزیک", "پیش‌فرض: پخش‌کننده‌ی فعال"),
            TapActionSlot(PrefsManager.TAP_DEVICE_CARE, "مراقبت از گوشی", "پیش‌فرض: مراقبت سامسونگ"),
            TapActionSlot(PrefsManager.TAP_SEARCH, "سرچ گوگل", "پیش‌فرض: جستجوی گوگل")
        )

        fun zoneLabel(index: Int): String = ZONE_LABELS.getOrElse(index) { "وسط" }
    }
}
