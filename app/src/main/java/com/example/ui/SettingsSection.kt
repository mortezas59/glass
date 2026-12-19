package com.example.ui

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassCyan
import com.example.ui.theme.GlassSurfaceStrong
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.PearlWhite

@Composable
fun SettingsSection(
    state: GlassAppUiState,
    onPickWallpaper: () -> Unit,
    onResetWallpaper: () -> Unit,
    onCityQueryChange: (String) -> Unit,
    onSaveCity: () -> Unit,
    onRequestGpsWeather: () -> Unit,
    onRequestCalendarPermission: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onSetWidgetZone: (WidgetKind, Int) -> Unit,
    onRebuildAll: () -> Unit,
    contentPadding: PaddingValues
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_list"),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                Text(
                    text = "تنظیمات ساده",
                    style = MaterialTheme.typography.headlineMedium,
                    color = PearlWhite
                )
                Text(
                    text = "بدون اسلایدر و پیچیدگی — فقط پس‌زمینه، شهر و دسترسی‌ها",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PearlWhite.copy(alpha = 0.78f)
                )
            }
        }

        // کارت ۱: پس‌زمینه شیشه مایع
        item {
            FrostedPanel(title = "پس‌زمینه شیشه مایع", icon = Icons.Rounded.Image) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 62.dp, height = 96.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                            .background(Color(0x33000000))
                    ) {
                        val bmp = state.wallpaperBitmap
                        if (bmp != null && !bmp.isRecycled) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = stringResource(R.string.cd_wallpaper_preview),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (state.hasCustomWallpaper) {
                                "والپیپر شخصی شما فعال است"
                            } else {
                                "والپیپر پیش‌فرض Aurora فعال است"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = PearlWhite
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "برای تطبیق کامل شکست نور روی صفحه اصلی سامسونگ یا Smart Launcher، همان تصویر پس‌زمینه گوشی را انتخاب کنید.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PearlWhite.copy(alpha = 0.76f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onPickWallpaper,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GlassCyan,
                            contentColor = MidnightNavy
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pick_wallpaper_button")
                    ) {
                        Text("انتخاب عکس", fontWeight = FontWeight.SemiBold)
                    }
                    if (state.hasCustomWallpaper) {
                        OutlinedButton(
                            onClick = onResetWallpaper,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("reset_wallpaper_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = null,
                                tint = PearlWhite,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("پیش‌فرض", color = PearlWhite)
                        }
                    }
                }
            }
        }

        // کارت ۲: آب‌وهوای رایگان Open-Meteo
        item {
            FrostedPanel(title = "منبع آب‌وهوا (رایگان Open-Meteo)", icon = Icons.Rounded.WbSunny) {
                OutlinedTextField(
                    value = state.cityQuery,
                    onValueChange = onCityQueryChange,
                    label = { Text("نام شهر (فارسی یا انگلیسی)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSaveCity() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GlassCyan,
                        unfocusedBorderColor = GlassBorder,
                        focusedTextColor = PearlWhite,
                        unfocusedTextColor = PearlWhite,
                        focusedLabelColor = GlassCyan,
                        unfocusedLabelColor = PearlWhite.copy(alpha = 0.7f),
                        cursorColor = GlassCyan
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("city_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onSaveCity,
                        enabled = !state.isLoadingWeather,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GlassCyan,
                            contentColor = MidnightNavy
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("save_city_button")
                    ) {
                        Text(
                            if (state.isLoadingWeather) "در حال دریافت…" else "ثبت و دریافت",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    OutlinedButton(
                        onClick = onRequestGpsWeather,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("gps_weather_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = null,
                            tint = GlassCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("GPS", color = PearlWhite)
                    }
                }
            }
        }

        // کارت ۳: دسترسی‌ها
        item {
            FrostedPanel(title = "دسترسی‌های سیستم", icon = Icons.Rounded.CheckCircle) {
                PermissionRow(
                    icon = Icons.Rounded.CalendarMonth,
                    title = "تقویم گوشی",
                    subtitle = if (state.hasCalendarPermission) {
                        "فعال — رویدادهای پیش‌رو نمایش داده می‌شوند"
                    } else {
                        "برای نمایش رویدادها روی ویجت تقویم"
                    },
                    granted = state.hasCalendarPermission,
                    actionLabel = "فعال‌سازی",
                    testTag = "perm_calendar_button",
                    onAction = onRequestCalendarPermission
                )
                Spacer(modifier = Modifier.height(10.dp))
                PermissionRow(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "دسترسی موزیک (اعلان‌ها)",
                    subtitle = if (state.hasMusicPermission) {
                        "فعال — کنترل Spotify و Samsung Music آماده است"
                    } else {
                        "برای خواندن نام آهنگ، کاور و دکمه‌های کنترل"
                    },
                    granted = state.hasMusicPermission,
                    actionLabel = "باز کردن",
                    testTag = "perm_music_button",
                    onAction = onOpenNotificationSettings
                )
            }
        }

        // کارت ۴: جایگاه عمودی برش والپیپر برای هر ویجت (چیپ‌های انتخاب سریع)
        item {
            FrostedPanel(title = "جایگاه ویجت روی صفحه (برش دقیق)", icon = Icons.Rounded.Info) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    WidgetKind.entries.forEach { kind ->
                        val selected = state.widgetZones[kind] ?: kind.defaultZone
                        Column {
                            Text(
                                text = kind.titleFa,
                                style = MaterialTheme.typography.labelLarge,
                                color = PearlWhite
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                MainViewModel.ZONE_LABELS.forEachIndexed { idx, label ->
                                    val isSel = selected == idx
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .height(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (isSel) GlassCyan else Color(0x22FFFFFF)
                                            )
                                            .border(
                                                1.dp,
                                                if (isSel) GlassCyan else Color(0x44FFFFFF),
                                                RoundedCornerShape(12.dp)
                                            )
                                            .clickable { onSetWidgetZone(kind, idx) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
                                            ),
                                            color = if (isSel) MidnightNavy else PearlWhite,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // دکمه بازسازی همه ویجت‌ها
        item {
            Button(
                onClick = onRebuildAll,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0x387DD3FC),
                    contentColor = PearlWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .border(1.dp, GlassCyan.copy(alpha = 0.7f), RoundedCornerShape(26.dp))
                    .testTag("rebuild_all_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = GlassCyan,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("بازسازی و به‌روزرسانی همه ویجت‌ها", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun FrostedPanel(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = GlassSurfaceStrong.copy(alpha = 0.64f),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, GlassBorder, RoundedCornerShape(24.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = GlassCyan,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = PearlWhite
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    testTag: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x1EFFFFFF))
            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (granted) EmeraldOk else AmberWarn,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = PearlWhite
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = PearlWhite.copy(alpha = 0.74f)
            )
        }
        if (granted) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "فعال",
                tint = EmeraldOk,
                modifier = Modifier
                    .padding(horizontal = 10.dp)
                    .size(22.dp)
            )
        } else {
            TextButton(
                onClick = onAction,
                modifier = Modifier.testTag(testTag)
            ) {
                Text(actionLabel, color = GlassCyan, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
