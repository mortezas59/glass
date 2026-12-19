package com.example.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.core.PersianUtils
import com.example.core.WidgetCropRect
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassCyan
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.PearlWhite
import kotlin.math.roundToInt

@Composable
fun WallpaperPositionDialog(
    kind: WidgetKind,
    wallpaperBitmap: Bitmap?,
    initialCrop: WidgetCropRect,
    onDismiss: () -> Unit,
    onSave: (WidgetCropRect) -> Unit
) {
    var centerX by remember(kind, initialCrop) { mutableFloatStateOf(initialCrop.xFraction.coerceIn(0.1f, 0.9f)) }
    var centerY by remember(kind, initialCrop) { mutableFloatStateOf(initialCrop.yFraction.coerceIn(0.08f, 0.92f)) }

    val (boxWidthFraction, boxHeightFraction) = when (kind) {
        WidgetKind.CLOCK_WEATHER -> 0.88f to 0.19f
        WidgetKind.CALENDAR -> 0.88f to 0.17f
        WidgetKind.MUSIC -> 0.88f to 0.16f
        WidgetKind.ALARM -> 0.46f to 0.15f
        WidgetKind.DEVICE_CARE -> 0.88f to 0.12f
        WidgetKind.SEARCH -> 0.88f to 0.08f
        WidgetKind.GLASS_FRAME -> 0.88f to 0.16f
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color(0xFF0E1B31),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, GlassBorder, RoundedCornerShape(26.dp))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenWith,
                        contentDescription = null,
                        tint = GlassCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "جایگاه دقیق «${kind.titleFa}»",
                        style = MaterialTheme.typography.titleMedium,
                        color = PearlWhite
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "کادر شیشه‌ای را روی همان نقطه‌ای که ویجت در صفحه اصلی قرار دارد بکشید تا شکست نور کاملاً هماهنگ شود.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PearlWhite.copy(alpha = 0.78f),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(14.dp))

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth(0.72f)
                        .aspectRatio(9f / 19.5f)
                        .clip(RoundedCornerShape(22.dp))
                        .border(1.5.dp, GlassBorder, RoundedCornerShape(22.dp))
                        .background(Color(0xFF08101E))
                ) {
                    val density = LocalDensity.current
                    val totalW = with(density) { maxWidth.toPx() }
                    val totalH = with(density) { maxHeight.toPx() }
                    val boxW = totalW * boxWidthFraction
                    val boxH = totalH * boxHeightFraction

                    if (wallpaperBitmap != null && !wallpaperBitmap.isRecycled) {
                        Image(
                            bitmap = wallpaperBitmap.asImageBitmap(),
                            contentDescription = "پیش‌نمایش والپیپر برای تنظیم جایگاه",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Image(
                            painter = painterResource(R.drawable.img_default_wallpaper_1797694066639),
                            contentDescription = "والپیپر پیش‌فرض",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // پرده ملایم برای دیده شدن واضح کادر انتخابی
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x33000000))
                    )

                    val minCenterX = (boxW * 0.5f) / totalW
                    val maxCenterX = 1f - minCenterX
                    val minCenterY = (boxH * 0.5f) / totalH
                    val maxCenterY = 1f - minCenterY

                    val clampedX = centerX.coerceIn(minCenterX, maxCenterX)
                    val clampedY = centerY.coerceIn(minCenterY, maxCenterY)
                    val offsetX = (clampedX * totalW - boxW * 0.5f).roundToInt()
                    val offsetY = (clampedY * totalH - boxH * 0.5f).roundToInt()

                    val boxRadius = if (kind == WidgetKind.SEARCH) 24.dp else 14.dp
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(offsetX, offsetY) }
                            .size(
                                width = with(density) { boxW.toDp() },
                                height = with(density) { boxH.toDp() }
                            )
                            .clip(RoundedCornerShape(boxRadius))
                            .background(Color(0x447DD3FC))
                            .border(2.dp, GlassCyan, RoundedCornerShape(boxRadius))
                            .testTag("wallpaper_crop_handle")
                            .pointerInput(totalW, totalH, boxW, boxH) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    centerX = (centerX + dragAmount.x / totalW).coerceIn(minCenterX, maxCenterX)
                                    centerY = (centerY + dragAmount.y / totalH).coerceIn(minCenterY, maxCenterY)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = kind.cellSize,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = PearlWhite
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "عمودی: ${PersianUtils.toPersianDigits((centerY * 100).roundToInt())}٪   •   افقی: ${PersianUtils.toPersianDigits((centerX * 100).roundToInt())}٪",
                    style = MaterialTheme.typography.labelMedium,
                    color = GlassCyan
                )
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("انصراف", color = PearlWhite.copy(alpha = 0.78f))
                    }
                    Button(
                        onClick = { onSave(WidgetCropRect(centerX, centerY)) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GlassCyan,
                            contentColor = MidnightNavy
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("save_crop_position_button")
                    ) {
                        Text("ثبت جایگاه", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
