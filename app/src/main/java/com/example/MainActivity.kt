package com.example

import android.Manifest
import android.app.SearchManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.Settings
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.WidgetUpdateHelper
import com.example.ui.GlassWidgetsShowcase
import com.example.ui.MainViewModel
import com.example.ui.SettingsSection
import com.example.ui.WidgetKind
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassCyan
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.PearlWhite
import com.example.widgets.AlarmWidgetProvider
import com.example.widgets.CalendarWidgetProvider
import com.example.widgets.ClockWeatherWidgetProvider
import com.example.widgets.DeviceCareWidgetProvider
import com.example.widgets.GoogleSearchWidgetProvider
import com.example.widgets.MusicWidgetProvider
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LiquidGlassTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    LiquidGlassAppRoot()
                }
            }
        }
    }
}

@Composable
private fun LiquidGlassAppRoot(vm: MainViewModel = viewModel()) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val state by vm.uiState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    BackHandler(enabled = selectedTab != 0) {
        selectedTab = 0
    }

    // هنگام بازگشت از تنظیمات دسترسی اعلان‌ها، وضعیت بلافاصله به‌روز می‌شود
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.refreshPermissionsAndTelemetry()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearStatus()
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) vm.saveCustomWallpaper(uri)
    }

    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        vm.refreshPermissionsAndTelemetry()
        WidgetUpdateHelper.updateAllWidgets(context)
        scope.launch {
            snackbarHostState.showSnackbar(
                if (granted) "دسترسی تقویم فعال شد." else "دسترسی تقویم رد شد."
            )
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            vm.fetchWeatherByGps()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("برای موقعیت خودکار، دسترسی مکان لازم است.")
            }
        }
    }

    fun launchSafe(intent: Intent, fallbackMsg: String) {
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
            scope.launch { snackbarHostState.showSnackbar(fallbackMsg) }
        }
    }

    fun pinWidget(kind: WidgetKind) {
        val cls = when (kind) {
            WidgetKind.CLOCK_WEATHER -> ClockWeatherWidgetProvider::class.java
            WidgetKind.CALENDAR -> CalendarWidgetProvider::class.java
            WidgetKind.MUSIC -> MusicWidgetProvider::class.java
            WidgetKind.ALARM -> AlarmWidgetProvider::class.java
            WidgetKind.DEVICE_CARE -> DeviceCareWidgetProvider::class.java
            WidgetKind.SEARCH -> GoogleSearchWidgetProvider::class.java
        }
        val ok = WidgetUpdateHelper.requestPinWidget(context, cls)
        if (!ok) {
            scope.launch {
                snackbarHostState.showSnackbar(
                    "برای افزودن «${kind.titleFa}»، در صفحه اصلی یا Smart Launcher انگشت خود را نگه دارید و از بخش Widgets آن را انتخاب کنید."
                )
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // پس‌زمینه تمام‌صفحه والپیپر (پیش‌فرض Aurora یا انتخاب‌شده از گالری)
        val wpBitmap = state.wallpaperBitmap
        if (wpBitmap != null && !wpBitmap.isRecycled) {
            Image(
                bitmap = wpBitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(R.drawable.img_default_wallpaper_1797694066639),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // هاله ظریف تاریک برای خوانایی بی‌نقص متن سفید
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x52060D1B),
                            Color(0x330A1628),
                            Color(0x88060D1B)
                        )
                    )
                )
        )

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                Box(
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .border(width = 0.75.dp, color = GlassBorder.copy(alpha = 0.45f), shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                ) {
                    NavigationBar(
                        containerColor = Color(0xBB0A1628),
                        contentColor = PearlWhite,
                        windowInsets = WindowInsets(0, 0, 0, 0)
                    ) {
                        NavigationBarItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == 0) Icons.Rounded.Widgets else Icons.Outlined.Widgets,
                                    contentDescription = "ویجت‌ها"
                                )
                            },
                            label = { Text("ویجت‌ها") },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MidnightNavy,
                                selectedTextColor = GlassCyan,
                                indicatorColor = GlassCyan,
                                unselectedIconColor = PearlWhite.copy(alpha = 0.7f),
                                unselectedTextColor = PearlWhite.copy(alpha = 0.7f)
                            ),
                            modifier = Modifier.testTag("tab_widgets")
                        )
                        NavigationBarItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == 1) Icons.Rounded.Tune else Icons.Outlined.Tune,
                                    contentDescription = "تنظیمات"
                                )
                            },
                            label = { Text("تنظیمات") },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MidnightNavy,
                                selectedTextColor = GlassCyan,
                                indicatorColor = GlassCyan,
                                unselectedIconColor = PearlWhite.copy(alpha = 0.7f),
                                unselectedTextColor = PearlWhite.copy(alpha = 0.7f)
                            ),
                            modifier = Modifier.testTag("tab_settings")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp)
                ) {
                    if (selectedTab == 0) {
                        GlassWidgetsShowcase(
                            state = state,
                            onRefreshAll = vm::rebuildAllWidgets,
                            onPinWidget = ::pinWidget,
                            onCycleZone = { kind ->
                                val nextZone = ((state.widgetZones[kind] ?: kind.defaultZone) + 1) % 5
                                vm.setWidgetZone(kind, nextZone)
                            },
                            onMediaAction = vm::sendMediaAction,
                            onOpenClock = {
                                launchSafe(Intent(AlarmClock.ACTION_SHOW_ALARMS), "اپ ساعت پیدا نشد.")
                            },
                            onOpenCalendar = {
                                launchSafe(
                                    Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR),
                                    "اپ تقویم پیدا نشد."
                                )
                            },
                            onOpenDeviceCare = {
                                val intent = context.packageManager.getLaunchIntentForPackage("com.samsung.android.lool")
                                    ?: Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)
                                launchSafe(intent, "بخش مراقبت از دستگاه در دسترس نیست.")
                            },
                            onOpenSearch = { voice ->
                                val intent = if (voice) {
                                    Intent(RecognizerIntent.ACTION_WEB_SEARCH)
                                } else {
                                    val g = Intent(SearchManager.INTENT_ACTION_GLOBAL_SEARCH).apply {
                                        setPackage("com.google.android.googlequicksearchbox")
                                    }
                                    if (g.resolveActivity(context.packageManager) != null) g
                                    else Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))
                                }
                                launchSafe(intent, "سرویس جستجو در دسترس نیست.")
                            },
                            contentPadding = innerPadding
                        )
                    } else {
                        SettingsSection(
                            state = state,
                            onPickWallpaper = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onResetWallpaper = vm::resetToDefaultWallpaper,
                            onCityQueryChange = vm::updateCityQuery,
                            onSaveCity = vm::saveCityAndFetchWeather,
                            onRequestGpsWeather = {
                                if (ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    ) == PackageManager.PERMISSION_GRANTED
                                ) {
                                    vm.fetchWeatherByGps()
                                } else {
                                    locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                }
                            },
                            onRequestCalendarPermission = {
                                calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                            },
                            onOpenNotificationSettings = {
                                launchSafe(
                                    Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS),
                                    "صفحه تنظیمات اعلان‌ها باز نشد."
                                )
                            },
                            onSetWidgetZone = vm::setWidgetZone,
                            onRebuildAll = vm::rebuildAllWidgets,
                            contentPadding = innerPadding
                        )
                    }
                }
            }
        }
    }
}
