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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.LaunchableAppInfo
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
    onOpenBatterySettings: () -> Unit,
    onSetTapApp: (String, String?) -> Unit,
    onSetWidgetZone: (WidgetKind, Int) -> Unit,
    onEditPosition: (WidgetKind) -> Unit,
    onRebuildAll: () -> Unit,
    contentPadding: PaddingValues
) {
    var pickingSlot by remember { mutableStateOf<TapActionSlot?>(null) }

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
                    text = "تنظیمات ویجت‌ها",
                    style = MaterialTheme.typography.headlineMedium,
                    color = PearlWhite
                )
                Text(
                    text = "انتخاب برنامه‌ی هر ویجت، پس‌زمینه، آب‌وهوا و دسترسی‌ها",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PearlWhite.copy(alpha = 0.78f)
                )
            }
        }

        // کارت ۱: برنامه‌ای که با ضربه روی هر ویجت باز می‌شود (ساعت، آلارم، بادصبا و...)
        item {
            FrostedPanel(title = "برنامه‌ی هر ویجت هنگام لمس", icon = Icons.Rounded.TouchApp) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MainViewModel.TAP_SLOTS.forEach { slot ->
                        val currentLabel = state.tapAppLabels[slot.actionKey] ?: "پیش‌فرض"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0x1EFFFFFF))
                                .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(16.dp))
                                .testTag("tap_app_slot_${slot.actionKey}")
                                .clickable { pickingSlot = slot }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = slot.titleFa,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    color = PearlWhite
                                )
                                Text(
                                    text = slot.subtitleFa,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PearlWhite.copy(alpha = 0.7f)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = currentLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = GlassCyan,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Rounded.OpenInNew,
                                    contentDescription = null,
                                    tint = GlassCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // کارت ۲: راهنمای شفاف‌سازی سایر ویجت‌های گوشی
        item {
            FrostedPanel(title = "تم شیشه مایع برای سایر ویجت‌های گوشی", icon = Icons.Rounded.Layers) {
                Text(
                    text = "اندروید به دلیل امنیت اجازه نمی‌دهد یک برنامه ظاهر ویجت برنامه‌های دیگر را مستقیم تغییر دهد؛ اما یک ویجت قاب شیشه‌ای آزاد به برنامه اضافه شده است.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PearlWhite.copy(alpha = 0.88f)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "در لانچر هوشمند، ویجت قاب شیشه‌ای آزاد را هم‌اندازه‌ی ویجت مورد نظرتان کنید و از منوی چیدمان، آن را پشت ویجت دیگر قرار دهید تا همان افکت شکست نور و تاری روی آن هم بیفتد.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = GlassCyan.copy(alpha = 0.92f)
                )
            }
        }

        // کارت ۳: پس‌زمینه شیشه مایع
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
                                "والپیپر پیش‌فرض فعال است"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = PearlWhite
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "برای تطبیق کامل شکست نور، همان تصویر پس‌زمینه‌ی گوشی خودتان را انتخاب کنید.",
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

        // کارت ۴: آب‌وهوای رایگان
        item {
            FrostedPanel(title = "منبع آب‌وهوای رایگان", icon = Icons.Rounded.WbSunny) {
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
                        Text("موقعیت", color = PearlWhite)
                    }
                }
            }
        }

        // کارت ۵: دسترسی‌ها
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
                        "فعال — کنترل پخش‌کننده آماده است"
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

        // کارت ۶: زنده نگه‌داشتن همیشه-فعال ویجت‌ها و باتری
        item {
            FrostedPanel(title = "زنده نگه داشتن ویجت‌ها", icon = Icons.Rounded.BatterySaver) {
                Text(
                    text = "ساعت، تاریخ شمسی نیمه‌شب، آب‌وهوا، آلارم، موزیک، باتری، رم و حافظه به‌صورت خودکار و منظم به‌روزرسانی می‌شوند.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PearlWhite.copy(alpha = 0.88f)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "برای جلوگیری از متوقف شدن ویجت‌ها در گوشی‌های سامسونگ، در صفحه‌ی بهینه‌سازی باتری، این برنامه را روی حالت بدون محدودیت بگذارید.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = GlassCyan.copy(alpha = 0.9f)
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onOpenBatterySettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("battery_optimization_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BatterySaver,
                        contentDescription = null,
                        tint = GlassCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("تنظیم باتری بدون محدودیت", color = PearlWhite)
                }
            }
        }

        // کارت ۷: جایگاه عمودی برش والپیپر
        item {
            FrostedPanel(title = "جایگاه ویجت روی صفحه (برش دقیق)", icon = Icons.Rounded.Info) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    WidgetKind.entries.forEach { kind ->
                        val selected = state.widgetZones[kind] ?: kind.defaultZone
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = kind.titleFa,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = PearlWhite
                                )
                                TextButton(
                                    onClick = { onEditPosition(kind) },
                                    modifier = Modifier.testTag("settings_crop_${kind.key}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.OpenWith,
                                        contentDescription = null,
                                        tint = GlassCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("تنظیم با دست", color = GlassCyan)
                                }
                            }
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
                                            .background(if (isSel) GlassCyan else Color(0x22FFFFFF))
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

        // دکمه بازسازی همه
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

        // کارت ۸: درباره برنامه
        item {
            FrostedPanel(
                title = stringResource(R.string.about_title),
                icon = Icons.Rounded.Code
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0x1EFFFFFF))
                        .border(1.dp, GlassCyan.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                        .padding(vertical = 18.dp, horizontal = 16.dp)
                        .testTag("about_credit_card"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = PearlWhite
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.about_role),
                        style = MaterialTheme.typography.bodyMedium,
                        color = PearlWhite.copy(alpha = 0.78f)
                    )
                    Text(
                        text = stringResource(R.string.about_author),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = GlassCyan
                    )
                }
            }
        }
    }

    pickingSlot?.let { slot ->
        AppPickerDialog(
            title = "انتخاب برنامه برای ${slot.titleFa}",
            apps = state.installedApps,
            onDismiss = { pickingSlot = null },
            onResetDefault = {
                onSetTapApp(slot.actionKey, null)
                pickingSlot = null
            },
            onSelectApp = { app ->
                onSetTapApp(slot.actionKey, app.packageName)
                pickingSlot = null
            }
        )
    }
}

@Composable
private fun AppPickerDialog(
    title: String,
    apps: List<LaunchableAppInfo>,
    onDismiss: () -> Unit,
    onResetDefault: () -> Unit,
    onSelectApp: (LaunchableAppInfo) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filtered = remember(apps, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) apps
        else apps.filter { it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0F1D35),
        titleContentColor = PearlWhite,
        textContentColor = PearlWhite,
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("جستجو در برنامه‌ها…") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GlassCyan,
                        unfocusedBorderColor = GlassBorder,
                        focusedTextColor = PearlWhite,
                        unfocusedTextColor = PearlWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectApp(app) }
                                .padding(vertical = 10.dp, horizontal = 4.dp)
                        ) {
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = PearlWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = app.packageName,
                                style = MaterialTheme.typography.labelMedium,
                                color = PearlWhite.copy(alpha = 0.55f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        HorizontalDivider(color = Color(0x1FFFFFFF))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onResetDefault) {
                Text("حالت پیش‌فرض", color = GlassCyan, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("بستن", color = PearlWhite.copy(alpha = 0.72f))
            }
        }
    )
}

@Composable
private fun FrostedPanel(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = GlassSurfaceStrong.copy(alpha = 0.68f),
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
