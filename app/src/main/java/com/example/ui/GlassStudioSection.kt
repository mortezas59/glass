package com.example.ui

import android.graphics.Color as AndroidColor
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.GlassEdgeStyle
import com.example.core.GlassPreset
import com.example.core.GlassStyleConfig
import com.example.core.PersianUtils
import com.example.core.SavedGlassPreset
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassCyan
import com.example.ui.theme.GlassSurfaceStrong
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.PearlWhite
import kotlin.math.roundToInt

private enum class ColorTarget(val titleFa: String) {
    BG_TINT("رنگ پس‌زمینه"),
    TEXT_ICON("رنگ متن و آیکون"),
    CARD_TINT("رنگ کارت و دکمه‌ها"),
    CARD_STROKE("رنگ حاشیه / خط دور"),
    CARD_TEXT("رنگ متن و آیکون دکمه‌ها"),
    ACCENT("رنگ تاکیدی")
}

@Composable
fun GlassStudioSection(
    state: GlassAppUiState,
    onSelectTarget: (WidgetKind?) -> Unit,
    onToggleCustomStyle: (WidgetKind, Boolean) -> Unit,
    onUpdateStyle: ((GlassStyleConfig) -> GlassStyleConfig) -> Unit,
    onApplyPreset: (GlassPreset) -> Unit,
    onSavePreset: (String) -> Unit,
    onApplySavedPreset: (SavedGlassPreset) -> Unit,
    onDeleteSavedPreset: (String) -> Unit,
    onOpenPositionEditor: (WidgetKind) -> Unit,
    onResetAll: () -> Unit,
    contentPadding: PaddingValues
) {
    val target = state.selectedStudioTarget
    val style = state.activeStudioStyle
    val isCustomActive = target == null || state.widgetCustomEnabled[target] == true
    var advancedExpanded by remember { mutableStateOf(true) }
    var activeColorTarget by remember { mutableStateOf<ColorTarget?>(null) }
    var showSavePresetDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("studio_list"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // سرصفحه
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "استودیوی شیشه مایع",
                        style = MaterialTheme.typography.headlineMedium,
                        color = PearlWhite
                    )
                    Text(
                        text = if (target == null) {
                            "هر اسلایدر را بکشید تا تغییر را زنده ببینید"
                        } else {
                            "در حال ویرایش: ${target.titleFa}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = PearlWhite.copy(alpha = 0.78f)
                    )
                }
                IconButton(
                    onClick = onResetAll,
                    modifier = Modifier.testTag("studio_reset_all_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = "بازنشانی همه",
                        tint = GlassCyan
                    )
                }
            }
        }

        // انتخاب هدف: همه‌ی ویجت‌ها یا یک ویجت مشخص
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TargetChip(
                    label = "همه‌ی ویجت‌ها",
                    selected = target == null,
                    hasDot = false,
                    testTag = "studio_target_all",
                    onClick = { onSelectTarget(null) }
                )
                WidgetKind.entries.forEach { kind ->
                    TargetChip(
                        label = kind.titleFa,
                        selected = target == kind,
                        hasDot = state.widgetCustomEnabled[kind] == true,
                        testTag = "studio_target_${kind.key}",
                        onClick = { onSelectTarget(kind) }
                    )
                }
            }
        }

        // پیش‌نمایش زنده بالای صفحه
        item {
            LiveStudioPreviewCard(state = state)
        }

        // کارت فعال‌سازی استایل مستقل و تنظیم جایگاه دقیق روی والپیپر (وقتی یک ویجت مشخص انتخاب شده)
        if (target != null) {
            item {
                StudioPanel {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "استایل اختصاصی «${target.titleFa}»",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = PearlWhite
                            )
                            Text(
                                text = if (isCustomActive) {
                                    "مستقل از تم عمومی تنظیم می‌شود"
                                } else {
                                    "در حال استفاده از تم عمومی همه‌ی ویجت‌ها"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = PearlWhite.copy(alpha = 0.72f)
                            )
                        }
                        Switch(
                            checked = state.widgetCustomEnabled[target] == true,
                            onCheckedChange = { onToggleCustomStyle(target, it) },
                            modifier = Modifier.testTag("switch_custom_style_${target.key}")
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { onOpenPositionEditor(target) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_position_editor_${target.key}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenWith,
                            contentDescription = null,
                            tint = GlassCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("تنظیم دقیق جایگاه روی والپیپر", color = PearlWhite)
                    }
                }
            }
        }

        // طرح‌های آماده (Presets) و ذخیره طرح شخصی
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = GlassCyan.copy(alpha = 0.25f),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .border(1.dp, GlassCyan, RoundedCornerShape(16.dp))
                            .clip(RoundedCornerShape(16.dp))
                            .testTag("save_current_preset_button")
                            .clickable { showSavePresetDialog = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkAdd,
                                contentDescription = "ذخیره طرح فعلی",
                                tint = GlassCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "ذخیره طرح",
                                style = MaterialTheme.typography.labelLarge,
                                color = GlassCyan
                            )
                        }
                    }

                    GlassPreset.entries.forEach { preset ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0x33FFFFFF),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                                .clip(RoundedCornerShape(16.dp))
                                .testTag("preset_${preset.name.lowercase()}")
                                .clickable { onApplyPreset(preset) }
                        ) {
                            Text(
                                text = preset.labelFa,
                                style = MaterialTheme.typography.labelLarge,
                                color = PearlWhite,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                if (state.savedPresets.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.savedPresets.forEach { saved ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0x287DD3FC),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .border(1.dp, GlassCyan.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onApplySavedPreset(saved) }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 12.dp, end = 4.dp)
                                ) {
                                    Text(
                                        text = saved.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = PearlWhite,
                                        modifier = Modifier.padding(vertical = 10.dp)
                                    )
                                    IconButton(
                                        onClick = { onDeleteSavedPreset(saved.id) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "حذف طرح ${saved.name}",
                                            tint = PearlWhite.copy(alpha = 0.72f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // بخش اول: پس‌زمینه (BACKGROUND)
        item {
            StudioPanel {
                SectionHeader("پس‌زمینه")
                ColorSettingRow(
                    title = "رنگ پس‌زمینه",
                    argbColor = style.bgTintColor,
                    onClick = { activeColorTarget = ColorTarget.BG_TINT }
                )
                HorizontalDivider(color = Color(0x22FFFFFF))
                ColorSettingRow(
                    title = "رنگ متن و آیکون",
                    argbColor = style.textIconColor,
                    onClick = { activeColorTarget = ColorTarget.TEXT_ICON }
                )
                HorizontalDivider(color = Color(0x22FFFFFF))
                SliderSettingRow(
                    title = "میزان تاری",
                    valueLabel = formatPercent(style.blurRadiusPercent),
                    value = style.blurRadiusPercent,
                    valueRange = 0f..100f,
                    onValueChange = { v -> onUpdateStyle { it.copy(blurRadiusPercent = v) } },
                    onReset = { onUpdateStyle { it.copy(blurRadiusPercent = GlassStyleConfig.DEFAULT.blurRadiusPercent) } },
                    testTag = "slider_blur"
                )

                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(color = Color(0x33FFFFFF))

                // سربخش تنظیمات پیشرفته (باز و بسته شونده)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clickable { advancedExpanded = !advancedExpanded }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "تنظیمات پیشرفته",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = GlassCyan
                    )
                    Icon(
                        imageVector = if (advancedExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = GlassCyan
                    )
                }

                AnimatedVisibility(visible = advancedExpanded) {
                    Column {
                        SliderSettingRow(
                            title = "شادابی رنگ پس‌زمینه",
                            valueLabel = formatSignedPercent(style.vibrancyPercent),
                            value = style.vibrancyPercent,
                            valueRange = -100f..100f,
                            onValueChange = { v -> onUpdateStyle { it.copy(vibrancyPercent = v) } },
                            onReset = { onUpdateStyle { it.copy(vibrancyPercent = GlassStyleConfig.DEFAULT.vibrancyPercent) } },
                            testTag = "slider_vibrancy"
                        )
                        HorizontalDivider(color = Color(0x22FFFFFF))

                        // انتخابگر نوع لبه شیشه (Glass edge)
                        Column(modifier = Modifier.padding(vertical = 10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "نوع لبه‌ی شیشه",
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                        color = PearlWhite
                                    )
                                    Text(
                                        text = style.glassEdgeStyle.labelFa,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = GlassCyan
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        onUpdateStyle { it.copy(glassEdgeStyle = GlassStyleConfig.DEFAULT.glassEdgeStyle) }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "بازنشانی نوع لبه",
                                        tint = PearlWhite.copy(alpha = 0.7f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                GlassEdgeStyle.entries.forEach { edge ->
                                    val selected = style.glassEdgeStyle == edge
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .height(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) GlassCyan else Color(0x22FFFFFF))
                                            .border(
                                                1.dp,
                                                if (selected) GlassCyan else Color(0x44FFFFFF),
                                                RoundedCornerShape(12.dp)
                                            )
                                            .testTag("edge_style_${edge.name.lowercase()}")
                                            .clickable { onUpdateStyle { it.copy(glassEdgeStyle = edge) } },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = edge.labelFa,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                            ),
                                            color = if (selected) MidnightNavy else PearlWhite
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = Color(0x22FFFFFF))

                        SliderSettingRow(
                            title = "شکست نور",
                            valueLabel = "${PersianUtils.toPersianDigits(style.refractionDp.roundToInt())} واحد",
                            value = style.refractionDp,
                            valueRange = 0f..40f,
                            onValueChange = { v -> onUpdateStyle { it.copy(refractionDp = v) } },
                            onReset = { onUpdateStyle { it.copy(refractionDp = GlassStyleConfig.DEFAULT.refractionDp) } },
                            testTag = "slider_refraction"
                        )
                        HorizontalDivider(color = Color(0x22FFFFFF))

                        SliderSettingRow(
                            title = "عمق شیشه",
                            valueLabel = "${PersianUtils.toPersianDigits(style.depthDp.roundToInt())} واحد",
                            value = style.depthDp,
                            valueRange = 10f..200f,
                            onValueChange = { v -> onUpdateStyle { it.copy(depthDp = v) } },
                            onReset = { onUpdateStyle { it.copy(depthDp = GlassStyleConfig.DEFAULT.depthDp) } },
                            testTag = "slider_depth"
                        )
                        HorizontalDivider(color = Color(0x22FFFFFF))

                        SliderSettingRow(
                            title = "پراکندگی رنگ",
                            valueLabel = "${PersianUtils.toPersianDigits(style.dispersionPercent.roundToInt())}٪",
                            value = style.dispersionPercent,
                            valueRange = 0f..100f,
                            onValueChange = { v -> onUpdateStyle { it.copy(dispersionPercent = v) } },
                            onReset = { onUpdateStyle { it.copy(dispersionPercent = GlassStyleConfig.DEFAULT.dispersionPercent) } },
                            testTag = "slider_dispersion"
                        )
                        HorizontalDivider(color = Color(0x22FFFFFF))

                        SliderSettingRow(
                            title = "نور لبه",
                            valueLabel = "${PersianUtils.toPersianDigits(style.edgeLightPercent.roundToInt())}٪",
                            value = style.edgeLightPercent,
                            valueRange = 0f..200f,
                            onValueChange = { v -> onUpdateStyle { it.copy(edgeLightPercent = v) } },
                            onReset = { onUpdateStyle { it.copy(edgeLightPercent = GlassStyleConfig.DEFAULT.edgeLightPercent) } },
                            testTag = "slider_edge_light"
                        )
                        HorizontalDivider(color = Color(0x22FFFFFF))

                        SliderSettingRow(
                            title = "گردی گوشه‌ها",
                            valueLabel = "${PersianUtils.toPersianDigits(style.cornerRadiusDp.roundToInt())} واحد",
                            value = style.cornerRadiusDp,
                            valueRange = 0f..40f,
                            onValueChange = { v -> onUpdateStyle { it.copy(cornerRadiusDp = v) } },
                            onReset = { onUpdateStyle { it.copy(cornerRadiusDp = GlassStyleConfig.DEFAULT.cornerRadiusDp) } },
                            testTag = "slider_corner_radius"
                        )
                    }
                }
            }
        }

        // بخش دوم: کارت‌ها و دکمه‌ها (CARDS AND BUTTONS)
        item {
            StudioPanel {
                SectionHeader("کارت‌ها و دکمه‌ها")
                ColorSettingRow(
                    title = "رنگ کارت و دکمه‌ها",
                    argbColor = style.cardTintColor,
                    onClick = { activeColorTarget = ColorTarget.CARD_TINT }
                )
                HorizontalDivider(color = Color(0x22FFFFFF))
                ColorSettingRow(
                    title = "خط دور / حاشیه",
                    argbColor = style.cardStrokeColor,
                    onClick = { activeColorTarget = ColorTarget.CARD_STROKE }
                )
                HorizontalDivider(color = Color(0x22FFFFFF))
                ColorSettingRow(
                    title = "رنگ متن و آیکون دکمه‌ها",
                    argbColor = style.cardTextIconColor,
                    onClick = { activeColorTarget = ColorTarget.CARD_TEXT }
                )
                HorizontalDivider(color = Color(0x22FFFFFF))
                ColorSettingRow(
                    title = "رنگ تاکیدی",
                    argbColor = style.accentColor,
                    onClick = { activeColorTarget = ColorTarget.ACCENT }
                )
                HorizontalDivider(color = Color(0x22FFFFFF))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "سایه‌ی نرم زیر متن‌ها",
                        style = MaterialTheme.typography.bodyLarge,
                        color = PearlWhite
                    )
                    Switch(
                        checked = style.showTextShadow,
                        onCheckedChange = { checked -> onUpdateStyle { it.copy(showTextShadow = checked) } }
                    )
                }
            }
        }

        // بخش سوم: چیدمان و اندازه‌ی متن
        item {
            StudioPanel {
                SectionHeader("چیدمان و متن")
                Text(
                    text = "سبک نمایش اطلاعات",
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = PearlWhite
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val variants = listOf(0 to "پرجزئیات", 1 to "مینیمال")
                    variants.forEach { (id, label) ->
                        val selected = style.layoutVariant == id
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .height(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) GlassCyan else Color(0x22FFFFFF))
                                .border(
                                    1.dp,
                                    if (selected) GlassCyan else Color(0x44FFFFFF),
                                    RoundedCornerShape(12.dp)
                                )
                                .testTag("layout_variant_$id")
                                .clickable { onUpdateStyle { it.copy(layoutVariant = id) } },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (selected) MidnightNavy else PearlWhite
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = Color(0x22FFFFFF))
                SliderSettingRow(
                    title = "اندازه‌ی متن ویجت‌ها",
                    valueLabel = "${PersianUtils.toPersianDigits((style.textScale * 100f).roundToInt())}٪",
                    value = style.textScale,
                    valueRange = 0.8f..1.3f,
                    onValueChange = { v -> onUpdateStyle { it.copy(textScale = v) } },
                    onReset = { onUpdateStyle { it.copy(textScale = 1.0f) } },
                    testTag = "slider_text_scale"
                )
            }
        }
    }

    activeColorTarget?.let { target ->
        val currentColor = when (target) {
            ColorTarget.BG_TINT -> style.bgTintColor
            ColorTarget.TEXT_ICON -> style.textIconColor
            ColorTarget.CARD_TINT -> style.cardTintColor
            ColorTarget.CARD_STROKE -> style.cardStrokeColor
            ColorTarget.CARD_TEXT -> style.cardTextIconColor
            ColorTarget.ACCENT -> style.accentColor
        }
        val allowTransparent = target in listOf(
            ColorTarget.BG_TINT,
            ColorTarget.CARD_TINT,
            ColorTarget.CARD_STROKE
        )
        ColorPickerDialog(
            title = target.titleFa,
            currentArgb = currentColor,
            allowTransparent = allowTransparent,
            onDismiss = { activeColorTarget = null },
            onSelect = { chosen ->
                onUpdateStyle { s ->
                    when (target) {
                        ColorTarget.BG_TINT -> s.copy(bgTintColor = chosen)
                        ColorTarget.TEXT_ICON -> s.copy(textIconColor = chosen)
                        ColorTarget.CARD_TINT -> s.copy(cardTintColor = chosen)
                        ColorTarget.CARD_STROKE -> s.copy(cardStrokeColor = chosen)
                        ColorTarget.CARD_TEXT -> s.copy(cardTextIconColor = chosen)
                        ColorTarget.ACCENT -> s.copy(accentColor = chosen)
                    }
                }
                activeColorTarget = null
            }
        )
    }
    if (showSavePresetDialog) {
        SavePresetDialog(
            onDismiss = { showSavePresetDialog = false },
            onSave = { name ->
                onSavePreset(name)
                showSavePresetDialog = false
            }
        )
    }
}

@Composable
private fun TargetChip(
    label: String,
    selected: Boolean,
    hasDot: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) GlassCyan else Color(0x28FFFFFF),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .border(
                1.dp,
                if (selected) GlassCyan else GlassBorder,
                RoundedCornerShape(18.dp)
            )
            .clip(RoundedCornerShape(18.dp))
            .testTag(testTag)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (hasDot) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (selected) MidnightNavy else GlassCyan)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) MidnightNavy else PearlWhite
            )
        }
    }
}

@Composable
private fun SavePresetDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0F1D35),
        titleContentColor = PearlWhite,
        textContentColor = PearlWhite,
        title = { Text("ذخیره‌ی طرح فعلی") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("نام طرح دلخواه") },
                singleLine = true,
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
                    .testTag("preset_name_input")
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(name) }) {
                Text("ذخیره", color = GlassCyan, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف", color = PearlWhite.copy(alpha = 0.72f))
            }
        }
    )
}

@Composable
private fun LiveStudioPreviewCard(state: GlassAppUiState) {
    val style = state.activeStudioStyle
    val textColor = Color(style.textIconColor)
    val cardTextColor = Color(style.cardTextIconColor)
    val cardTint = Color(style.cardTintColor)
    val cardStroke = Color(style.cardStrokeColor)
    val accent = Color(style.accentColor)
    val corner = style.cornerRadiusDp.dp
    val shadow = if (style.showTextShadow) Shadow(Color(0x77000000), blurRadius = 6f) else Shadow.None
    val scale = style.textScale

    val previewBmp = state.studioPreviewBitmap
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(166.dp)
            .clip(RoundedCornerShape(corner))
    ) {
        if (previewBmp != null && !previewBmp.isRecycled) {
            Image(
                bitmap = previewBmp.asImageBitmap(),
                contentDescription = "پیش‌نمایش زنده شیشه مایع",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x33FFFFFF))
                    .border(1.5.dp, GlassBorder, RoundedCornerShape(corner))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = state.selectedStudioTarget?.titleFa ?: "پس‌زمینه شیشه",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = (16f * scale).sp,
                        shadow = shadow
                    ),
                    color = textColor
                )
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = textColor, modifier = Modifier.size(22.dp))
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
                    Icon(Icons.Rounded.MoreVert, contentDescription = null, tint = textColor, modifier = Modifier.size(22.dp))
                }
            }

            // لایه‌ی کارت و دکمه‌ها
            if (style.layoutVariant == 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(cardTint)
                        .border(1.dp, cardStroke, RoundedCornerShape(20.dp))
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "کارت‌ها و دکمه‌ها",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = (15f * scale).sp,
                                shadow = shadow
                            ),
                            color = cardTextColor
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = cardTextColor, modifier = Modifier.size(22.dp))
                            Icon(Icons.Rounded.Work, contentDescription = null, tint = cardTextColor, modifier = Modifier.size(22.dp))
                            Icon(Icons.Rounded.SportsEsports, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioPanel(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = GlassSurfaceStrong.copy(alpha = 0.72f),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, GlassBorder, RoundedCornerShape(24.dp))
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            content()
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = PearlWhite.copy(alpha = 0.72f),
        modifier = Modifier.padding(bottom = 6.dp)
    )
}

@Composable
private fun ColorSettingRow(
    title: String,
    argbColor: Int,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = PearlWhite
        )
        ColorSwatchCircle(argbColor = argbColor, sizeDp = 30)
    }
}

@Composable
private fun ColorSwatchCircle(argbColor: Int, sizeDp: Int) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .border(1.5.dp, Color(0x99FFFFFF), CircleShape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cell = size.width / 4f
            for (row in 0..3) {
                for (col in 0..3) {
                    val isLight = (row + col) % 2 == 0
                    drawRect(
                        color = if (isLight) Color(0xFFE2E8F0) else Color(0xFF94A3B8),
                        topLeft = Offset(col * cell, row * cell),
                        size = Size(cell, cell)
                    )
                }
            }
            drawRect(color = Color(argbColor))
        }
    }
}

@Composable
private fun SliderSettingRow(
    title: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onReset: () -> Unit,
    testTag: String
) {
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = PearlWhite
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelLarge,
                color = GlassCyan
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Slider(
                value = value.coerceIn(valueRange.start, valueRange.endInclusive),
                onValueChange = onValueChange,
                valueRange = valueRange,
                colors = SliderDefaults.colors(
                    thumbColor = PearlWhite,
                    activeTrackColor = GlassCyan,
                    inactiveTrackColor = Color(0x33FFFFFF)
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag(testTag)
            )
            IconButton(onClick = onReset) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "بازنشانی $title",
                    tint = PearlWhite.copy(alpha = 0.72f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun ColorPickerDialog(
    title: String,
    currentArgb: Int,
    allowTransparent: Boolean,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit
) {
    val swatches = buildList {
        if (allowTransparent) add(AndroidColor.argb(0, 255, 255, 255))
        add(AndroidColor.WHITE)
        add(AndroidColor.argb(64, 255, 255, 255))
        add(AndroidColor.argb(128, 255, 255, 255))
        add(AndroidColor.parseColor("#7DD3FC"))
        add(AndroidColor.argb(90, 56, 189, 248))
        add(AndroidColor.parseColor("#A78BFA"))
        add(AndroidColor.argb(90, 167, 139, 250))
        add(AndroidColor.parseColor("#F472B6"))
        add(AndroidColor.parseColor("#34D399"))
        add(AndroidColor.parseColor("#FBBF24"))
        add(AndroidColor.argb(115, 10, 22, 40))
        add(AndroidColor.argb(180, 15, 23, 42))
        add(AndroidColor.parseColor("#0F172A"))
        add(AndroidColor.parseColor("#1E293B"))
        add(AndroidColor.argb(140, 224, 247, 250))
    }

    var alphaSlider by remember { mutableStateOf(AndroidColor.alpha(currentArgb).toFloat()) }
    var selectedBase by remember { mutableStateOf(currentArgb) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0F1D35),
        titleContentColor = PearlWhite,
        textContentColor = PearlWhite,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val rows = swatches.chunked(4)
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        rowItems.forEach { color ->
                            val isSel = selectedBase == color
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = if (isSel) 2.5.dp else 1.dp,
                                        color = if (isSel) GlassCyan else Color(0x55FFFFFF),
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        selectedBase = color
                                        alphaSlider = AndroidColor.alpha(color).toFloat()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                ColorSwatchCircle(argbColor = color, sizeDp = 40)
                                if (isSel) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = GlassCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                if (allowTransparent) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("شفافیت", style = MaterialTheme.typography.labelLarge)
                            Text(
                                "${PersianUtils.toPersianDigits(((alphaSlider / 255f) * 100f).roundToInt())}٪",
                                style = MaterialTheme.typography.labelLarge,
                                color = GlassCyan
                            )
                        }
                        Slider(
                            value = alphaSlider,
                            onValueChange = { alphaSlider = it },
                            valueRange = 0f..255f,
                            colors = SliderDefaults.colors(
                                thumbColor = PearlWhite,
                                activeTrackColor = GlassCyan,
                                inactiveTrackColor = Color(0x33FFFFFF)
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val out = if (allowTransparent) {
                        AndroidColor.argb(
                            alphaSlider.roundToInt().coerceIn(0, 255),
                            AndroidColor.red(selectedBase),
                            AndroidColor.green(selectedBase),
                            AndroidColor.blue(selectedBase)
                        )
                    } else {
                        selectedBase
                    }
                    onSelect(out)
                }
            ) {
                Text("اعمال", color = GlassCyan, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف", color = PearlWhite.copy(alpha = 0.7f))
            }
        }
    )
}

private fun formatPercent(value: Float): String {
    val label = if (value < 10f) String.format(java.util.Locale.US, "%.1f", value)
    else value.roundToInt().toString()
    return "${PersianUtils.toPersianDigits(label)}٪"
}

private fun formatSignedPercent(value: Float): String {
    val r = value.roundToInt()
    val sign = if (r > 0) "+" else ""
    return "$sign${PersianUtils.toPersianDigits(r)}٪"
}
