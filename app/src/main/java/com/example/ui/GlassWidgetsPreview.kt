package com.example.ui

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.PersianUtils
import com.example.core.WeatherRepository
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassCyan
import com.example.ui.theme.PearlWhite
import com.example.widgets.ClockWeatherWidgetProvider
import kotlinx.coroutines.delay
import java.util.Calendar

@Composable
fun GlassWidgetsShowcase(
    state: GlassAppUiState,
    onRefreshAll: () -> Unit,
    onPinWidget: (WidgetKind) -> Unit,
    onEditPosition: (WidgetKind) -> Unit,
    onMediaAction: (String) -> Unit,
    onOpenClock: () -> Unit,
    onOpenAlarm: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenDeviceCare: () -> Unit,
    onOpenSearch: (Boolean) -> Unit,
    contentPadding: PaddingValues
) {
    fun styleFor(kind: WidgetKind) = state.widgetStyles[kind] ?: state.glassStyle
    fun shadowFor(s: com.example.core.GlassStyleConfig) =
        if (s.showTextShadow) Shadow(Color(0x77000000), blurRadius = 8f) else Shadow.None

    var currentTimeText by remember {
        mutableStateOf(PersianUtils.formatTime(Calendar.getInstance()))
    }
    LaunchedEffect(Unit) {
        while (true) {
            currentTimeText = PersianUtils.formatTime(Calendar.getInstance())
            delay(15_000L)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("showcase_list"),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            HeaderBanner(
                isAgslSupported = state.isAgslSupported,
                isBusy = state.isRenderingGlass || state.isLoadingWeather,
                onRefreshAll = onRefreshAll
            )
        }

        // ۱. ساعت و آب‌وهوا
        item {
            val s = styleFor(WidgetKind.CLOCK_WEATHER)
            val fgColor = Color(s.textIconColor)
            val txtShadow = shadowFor(s)
            val isMinimal = s.layoutVariant == 1
            val scale = s.textScale
            WidgetCardFrame(
                kind = WidgetKind.CLOCK_WEATHER,
                zoneIndex = state.widgetZones[WidgetKind.CLOCK_WEATHER] ?: 0,
                onCycleZone = { onEditPosition(WidgetKind.CLOCK_WEATHER) },
                onPin = { onPinWidget(WidgetKind.CLOCK_WEATHER) }
            ) {
                GlassSurfaceHost(
                    bitmap = state.glassBitmaps[WidgetKind.CLOCK_WEATHER],
                    height = 148.dp,
                    cornerRadius = s.cornerRadiusDp.dp,
                    onClick = onOpenClock
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentTimeText,
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = (40f * scale).sp,
                                    shadow = txtShadow
                                ),
                                color = fgColor
                            )
                            Text(
                                text = state.jalali.shortDate,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = (15f * scale).sp,
                                    shadow = txtShadow
                                ),
                                color = fgColor.copy(alpha = 0.94f)
                            )
                            if (!isMinimal) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = state.weather.cityName,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = (13f * scale).sp),
                                    color = fgColor.copy(alpha = 0.78f)
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${PersianUtils.toPersianDigits(state.weather.tempC)}°",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = (32f * scale).sp,
                                        shadow = txtShadow
                                    ),
                                    color = fgColor
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    painter = painterResource(
                                        ClockWeatherWidgetProvider.getWeatherIcon(
                                            state.weather.weatherCode,
                                            state.weather.isDay
                                        )
                                    ),
                                    contentDescription = stringResource(R.string.cd_weather_icon),
                                    tint = Color.Unspecified,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                            Text(
                                text = WeatherRepository.getWeatherDescriptionFa(
                                    state.weather.weatherCode,
                                    state.weather.isDay
                                ),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = (13f * scale).sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = fgColor
                            )
                            if (!isMinimal) {
                                Text(
                                    text = "↑${PersianUtils.toPersianDigits(state.weather.highC)}°  ↓${PersianUtils.toPersianDigits(state.weather.lowC)}°  •  ${PersianUtils.toPersianDigits(state.weather.rainProb)}٪",
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = (11f * scale).sp),
                                    color = fgColor.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // ۲. تقویم شمسی (باز کردن بادصبا)
        item {
            val s = styleFor(WidgetKind.CALENDAR)
            val fgColor = Color(s.textIconColor)
            val accent = Color(s.accentColor)
            val txtShadow = shadowFor(s)
            val isMinimal = s.layoutVariant == 1
            val scale = s.textScale
            WidgetCardFrame(
                kind = WidgetKind.CALENDAR,
                zoneIndex = state.widgetZones[WidgetKind.CALENDAR] ?: 1,
                onCycleZone = { onEditPosition(WidgetKind.CALENDAR) },
                onPin = { onPinWidget(WidgetKind.CALENDAR) }
            ) {
                GlassSurfaceHost(
                    bitmap = state.glassBitmaps[WidgetKind.CALENDAR],
                    height = 132.dp,
                    cornerRadius = s.cornerRadiusDp.dp,
                    onClick = onOpenCalendar
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = PersianUtils.toPersianDigits(state.jalali.day),
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = (36f * scale).sp,
                                    lineHeight = (40f * scale).sp,
                                    shadow = txtShadow
                                ),
                                color = fgColor
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.jalali.weekDayName,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = (16f * scale).sp,
                                        shadow = txtShadow
                                    ),
                                    color = fgColor
                                )
                                Text(
                                    text = state.jalali.monthYear,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = (13f * scale).sp),
                                    color = fgColor.copy(alpha = 0.84f)
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = stringResource(R.string.cd_calendar_icon),
                                tint = accent,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        val eventLine = when {
                            !state.hasCalendarPermission -> stringResource(R.string.widget_calendar_no_perm)
                            state.events.isEmpty() -> stringResource(R.string.widget_calendar_empty)
                            else -> state.events[0].formattedLine
                        }
                        Text(
                            text = eventLine,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = (13f * scale).sp),
                            color = fgColor.copy(alpha = 0.92f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!isMinimal) {
                            state.events.getOrNull(1)?.let { second ->
                                Text(
                                    text = second.formattedLine,
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = (12f * scale).sp),
                                    color = fgColor.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // ۳. موزیک پلیر
        item {
            val s = styleFor(WidgetKind.MUSIC)
            val fgColor = Color(s.textIconColor)
            val cardFg = Color(s.cardTextIconColor)
            val accent = Color(s.accentColor)
            val txtShadow = shadowFor(s)
            val isMinimal = s.layoutVariant == 1
            val scale = s.textScale
            WidgetCardFrame(
                kind = WidgetKind.MUSIC,
                zoneIndex = state.widgetZones[WidgetKind.MUSIC] ?: 2,
                onCycleZone = { onEditPosition(WidgetKind.MUSIC) },
                onPin = { onPinWidget(WidgetKind.MUSIC) }
            ) {
                GlassSurfaceHost(
                    bitmap = state.glassBitmaps[WidgetKind.MUSIC],
                    height = 128.dp,
                    cornerRadius = s.cornerRadiusDp.dp,
                    onClick = { onMediaAction("toggle") }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(s.cardTintColor))
                                .border(1.dp, Color(s.cardStrokeColor), RoundedCornerShape(18.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            val art = state.musicState.albumArt
                            if (art != null) {
                                Image(
                                    bitmap = art.asImageBitmap(),
                                    contentDescription = stringResource(R.string.cd_album_art),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = stringResource(R.string.cd_album_art),
                                    tint = cardFg,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.musicState.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = (15f * scale).sp,
                                    shadow = txtShadow
                                ),
                                color = fgColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!isMinimal) {
                                Text(
                                    text = state.musicState.artist,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = (12f * scale).sp),
                                    color = fgColor.copy(alpha = 0.8f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Start
                                ) {
                                    IconButton(
                                        onClick = { onMediaAction("prev") },
                                        modifier = Modifier.testTag("music_prev_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SkipPrevious,
                                            contentDescription = stringResource(R.string.cd_prev_track),
                                            tint = cardFg,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onMediaAction("toggle") },
                                        modifier = Modifier.testTag("music_play_pause_button")
                                    ) {
                                        Icon(
                                            imageVector = if (state.musicState.isPlaying) {
                                                Icons.Rounded.Pause
                                            } else {
                                                Icons.Rounded.PlayArrow
                                            },
                                            contentDescription = stringResource(R.string.cd_play_pause),
                                            tint = accent,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onMediaAction("next") },
                                        modifier = Modifier.testTag("music_next_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SkipNext,
                                            contentDescription = stringResource(R.string.cd_next_track),
                                            tint = cardFg,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // ۴. آلارم
        item {
            val s = styleFor(WidgetKind.ALARM)
            val fgColor = Color(s.textIconColor)
            val accent = Color(s.accentColor)
            val txtShadow = shadowFor(s)
            val isMinimal = s.layoutVariant == 1
            val scale = s.textScale
            WidgetCardFrame(
                kind = WidgetKind.ALARM,
                zoneIndex = state.widgetZones[WidgetKind.ALARM] ?: 3,
                onCycleZone = { onEditPosition(WidgetKind.ALARM) },
                onPin = { onPinWidget(WidgetKind.ALARM) }
            ) {
                GlassSurfaceHost(
                    bitmap = state.glassBitmaps[WidgetKind.ALARM],
                    height = 112.dp,
                    cornerRadius = s.cornerRadiusDp.dp,
                    onClick = onOpenAlarm
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Alarm,
                                    contentDescription = stringResource(R.string.cd_alarm_icon),
                                    tint = accent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.widget_alarm_next),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = (13f * scale).sp),
                                    color = fgColor.copy(alpha = 0.85f)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = state.alarmInfo.timeText,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = (26f * scale).sp,
                                    shadow = txtShadow
                                ),
                                color = fgColor
                            )
                        }
                        if (!isMinimal) {
                            Text(
                                text = state.alarmInfo.subText,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = (12f * scale).sp),
                                color = fgColor.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }

        // ۵. مراقبت از گوشی
        item {
            val s = styleFor(WidgetKind.DEVICE_CARE)
            val fgColor = Color(s.textIconColor)
            val accent = Color(s.accentColor)
            val isMinimal = s.layoutVariant == 1
            val scale = s.textScale
            WidgetCardFrame(
                kind = WidgetKind.DEVICE_CARE,
                zoneIndex = state.widgetZones[WidgetKind.DEVICE_CARE] ?: 3,
                onCycleZone = { onEditPosition(WidgetKind.DEVICE_CARE) },
                onPin = { onPinWidget(WidgetKind.DEVICE_CARE) }
            ) {
                GlassSurfaceHost(
                    bitmap = state.glassBitmaps[WidgetKind.DEVICE_CARE],
                    height = 104.dp,
                    cornerRadius = s.cornerRadiusDp.dp,
                    onClick = onOpenDeviceCare
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        CareMetricItem(
                            icon = Icons.Rounded.BatteryChargingFull,
                            label = if (isMinimal) null else stringResource(R.string.widget_care_battery),
                            value = state.deviceCare.batteryLabel,
                            fgColor = fgColor,
                            accent = accent,
                            scale = scale,
                            cd = stringResource(R.string.cd_battery_icon)
                        )
                        CareMetricItem(
                            icon = Icons.Rounded.Memory,
                            label = if (isMinimal) null else stringResource(R.string.widget_care_ram),
                            value = state.deviceCare.ramLabel,
                            fgColor = fgColor,
                            accent = accent,
                            scale = scale,
                            cd = stringResource(R.string.cd_ram_icon)
                        )
                        CareMetricItem(
                            icon = Icons.Rounded.Storage,
                            label = if (isMinimal) null else stringResource(R.string.widget_care_storage),
                            value = state.deviceCare.storageLabel,
                            fgColor = fgColor,
                            accent = accent,
                            scale = scale,
                            cd = stringResource(R.string.cd_storage_icon)
                        )
                    }
                }
            }
        }

        // ۶. سرچ گوگل
        item {
            val s = styleFor(WidgetKind.SEARCH)
            val fgColor = Color(s.textIconColor)
            val cardFg = Color(s.cardTextIconColor)
            val accent = Color(s.accentColor)
            val txtShadow = shadowFor(s)
            val isMinimal = s.layoutVariant == 1
            val scale = s.textScale
            WidgetCardFrame(
                kind = WidgetKind.SEARCH,
                zoneIndex = state.widgetZones[WidgetKind.SEARCH] ?: 4,
                onCycleZone = { onEditPosition(WidgetKind.SEARCH) },
                onPin = { onPinWidget(WidgetKind.SEARCH) }
            ) {
                GlassSurfaceHost(
                    bitmap = state.glassBitmaps[WidgetKind.SEARCH],
                    height = 62.dp,
                    cornerRadius = 31.dp,
                    onClick = { onOpenSearch(false) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 18.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = stringResource(R.string.cd_search_icon),
                            tint = cardFg,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        if (!isMinimal) {
                            Text(
                                text = stringResource(R.string.widget_search_hint),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = (15f * scale).sp,
                                    shadow = txtShadow
                                ),
                                color = fgColor.copy(alpha = 0.92f),
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                        IconButton(
                            onClick = { onOpenSearch(true) },
                            modifier = Modifier.testTag("search_voice_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = stringResource(R.string.cd_mic_icon),
                                tint = accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }

        // ۷. قاب شیشه‌ای آزاد (برای تم‌سازی سایر ویجت‌های گوشی!)
        item {
            val s = styleFor(WidgetKind.GLASS_FRAME)
            val fgColor = Color(s.textIconColor)
            val accent = Color(s.accentColor)
            val txtShadow = shadowFor(s)
            WidgetCardFrame(
                kind = WidgetKind.GLASS_FRAME,
                zoneIndex = state.widgetZones[WidgetKind.GLASS_FRAME] ?: 2,
                onCycleZone = { onEditPosition(WidgetKind.GLASS_FRAME) },
                onPin = { onPinWidget(WidgetKind.GLASS_FRAME) }
            ) {
                GlassSurfaceHost(
                    bitmap = state.glassBitmaps[WidgetKind.GLASS_FRAME],
                    height = 96.dp,
                    cornerRadius = s.cornerRadiusDp.dp,
                    onClick = { onPinWidget(WidgetKind.GLASS_FRAME) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "پس‌زمینه برای سایر ویجت‌ها",
                                style = MaterialTheme.typography.titleMedium.copy(shadow = txtShadow),
                                color = fgColor
                            )
                            Text(
                                text = "در لانچر هوشمند این قاب خالی را پشت هر ویجت دیگری قرار دهید",
                                style = MaterialTheme.typography.labelMedium,
                                color = fgColor.copy(alpha = 0.82f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderBanner(
    isAgslSupported: Boolean,
    isBusy: Boolean,
    onRefreshAll: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    color = PearlWhite
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = Color(0x337DD3FC),
                    modifier = Modifier.border(1.dp, Color(0x667DD3FC), CircleShape)
                ) {
                    Text(
                        text = if (isAgslSupported) "AGSL" else "Glass",
                        style = MaterialTheme.typography.labelMedium,
                        color = GlassCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = stringResource(R.string.app_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = PearlWhite.copy(alpha = 0.78f)
            )
        }

        AnimatedVisibility(visible = isBusy) {
            CircularProgressIndicator(
                color = GlassCyan,
                strokeWidth = 2.dp,
                modifier = Modifier
                    .padding(horizontal = 6.dp)
                    .size(20.dp)
            )
        }

        Surface(
            shape = CircleShape,
            color = Color(0x33FFFFFF),
            modifier = Modifier
                .border(1.dp, GlassBorder, CircleShape)
                .clip(CircleShape)
                .testTag("refresh_all_icon_button")
                .clickable(onClick = onRefreshAll)
        ) {
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.cd_refresh),
                    tint = PearlWhite,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun WidgetCardFrame(
    kind: WidgetKind,
    zoneIndex: Int,
    onCycleZone: () -> Unit,
    onPin: () -> Unit,
    content: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = kind.titleFa,
                    style = MaterialTheme.typography.labelLarge,
                    color = PearlWhite
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = kind.cellSize,
                    style = MaterialTheme.typography.labelMedium,
                    color = PearlWhite.copy(alpha = 0.6f)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0x28FFFFFF))
                        .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(14.dp))
                        .testTag("zone_chip_${kind.key}")
                        .clickable(onClick = onCycleZone)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = MainViewModel.zoneLabel(zoneIndex),
                        style = MaterialTheme.typography.labelMedium,
                        color = PearlWhite.copy(alpha = 0.9f)
                    )
                }

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0x337DD3FC))
                        .border(1.dp, Color(0x777DD3FC), RoundedCornerShape(14.dp))
                        .testTag("pin_widget_${kind.key}")
                        .clickable(onClick = onPin)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.cd_add_widget),
                            tint = GlassCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "افزودن",
                            style = MaterialTheme.typography.labelMedium,
                            color = GlassCyan
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        content()
    }
}

@Composable
private fun GlassSurfaceHost(
    bitmap: Bitmap?,
    height: Dp,
    cornerRadius: Dp,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .shadow(14.dp, shape, ambientColor = Color(0x44000000), spotColor = Color(0x44000000))
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        if (bitmap != null && !bitmap.isRecycled) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = stringResource(R.string.cd_glass_bg),
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0x55E0F2FE), Color(0x441E293B), Color(0x557DD3FC))
                        )
                    )
                    .border(1.5.dp, GlassBorder, shape)
            )
        }
        content()
    }
}

@Composable
private fun CareMetricItem(
    icon: ImageVector,
    label: String?,
    value: String,
    fgColor: Color,
    accent: Color,
    scale: Float,
    cd: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            imageVector = icon,
            contentDescription = cd,
            tint = accent,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = (11f * scale).sp),
                color = fgColor.copy(alpha = 0.78f)
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = (14f * scale).sp),
            color = fgColor
        )
    }
}
