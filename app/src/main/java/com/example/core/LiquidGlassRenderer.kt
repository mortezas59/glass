package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.RenderEffect
import android.graphics.RenderNode
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.hardware.HardwareBuffer
import android.media.ImageReader
import android.os.Build
import android.util.LruCache
import androidx.annotation.RequiresApi
import com.example.R
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object LiquidGlassRenderer {

    private val bitmapCache = object : LruCache<String, Bitmap>(24) {}

    fun clearCache() {
        bitmapCache.evictAll()
    }

    private const val LIQUID_GLASS_AGSL = """
        uniform shader uSharp;
        uniform shader uBlurred;
        uniform float2 uSize;
        uniform float uRadius;
        uniform float uBlurMix;
        uniform float uVibrancy;
        uniform float uEdgeStyle;
        uniform float uRefraction;
        uniform float uDepth;
        uniform float uDispersion;
        uniform float uEdgeLight;
        uniform float4 uTint;

        float sdRoundBox(float2 p, float2 b, float r) {
            float2 q = abs(p) - b + float2(r);
            return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - r;
        }

        float2 calcNormal(float2 p, float2 b, float r) {
            float eps = 1.5;
            float dx = sdRoundBox(p + float2(eps, 0.0), b, r) - sdRoundBox(p - float2(eps, 0.0), b, r);
            float dy = sdRoundBox(p + float2(0.0, eps), b, r) - sdRoundBox(p - float2(0.0, eps), b, r);
            float2 n = float2(dx, dy);
            float len = length(n);
            return len > 0.0001 ? n / len : float2(0.0);
        }

        half3 adjustVibrancy(half3 col, float amount) {
            float luma = dot(float3(col), float3(0.299, 0.587, 0.114));
            float satFactor = clamp(1.0 + amount, 0.0, 2.4);
            float3 sat = mix(float3(luma), float3(col), satFactor);
            return half3(clamp(sat, 0.0, 1.0));
        }

        half4 main(float2 fragCoord) {
            float2 halfSize = uSize * 0.5;
            float2 p = fragCoord - halfSize;
            float dist = sdRoundBox(p, halfSize - float2(2.0), uRadius);

            float alpha = 1.0 - smoothstep(-1.2, 1.2, dist);
            if (alpha <= 0.001) {
                return half4(0.0);
            }

            float innerDist = max(-dist, 0.0);
            float maxDim = min(uSize.x, uSize.y) * 0.48;
            float rimWidth = clamp(uDepth, 6.0, maxDim);
            float rimFactor = 1.0 - smoothstep(0.0, rimWidth, innerDist);

            // شکل انحنای لبه بر اساس نوع شیشه:
            // 0 = Lens, 1 = Prism, 2 = Soft, 3 = Flat
            float lensCurve = 0.0;
            if (uEdgeStyle < 0.5) {
                lensCurve = pow(max(rimFactor, 0.0001), 2.0);
            } else if (uEdgeStyle < 1.5) {
                float stepped = smoothstep(0.0, 0.85, rimFactor);
                lensCurve = pow(max(stepped, 0.0001), 1.35) * 1.25;
            } else if (uEdgeStyle < 2.5) {
                lensCurve = rimFactor * rimFactor * 0.65;
            } else {
                lensCurve = 0.0;
            }

            float2 normal = calcNormal(p, halfSize - float2(2.0), uRadius);

            // شکست نور (Refraction)
            float2 samplePos = clamp(
                fragCoord - normal * lensCurve * uRefraction,
                float2(1.0),
                uSize - float2(1.0)
            );

            // پراکندگی رنگی (Dispersion / Chromatic Aberration)
            float dispStrength = uDispersion * (uEdgeStyle > 0.5 && uEdgeStyle < 1.5 ? 1.65 : 1.0);
            float dispOffset = lensCurve * dispStrength;

            half3 blurredSample;
            half3 sharpSample;
            if (dispOffset > 0.05) {
                float2 rPos = clamp(samplePos + normal * dispOffset, float2(1.0), uSize - float2(1.0));
                float2 bPos = clamp(samplePos - normal * dispOffset, float2(1.0), uSize - float2(1.0));
                blurredSample = half3(uBlurred.eval(rPos).r, uBlurred.eval(samplePos).g, uBlurred.eval(bPos).b);
                sharpSample = half3(uSharp.eval(rPos).r, uSharp.eval(samplePos).g, uSharp.eval(bPos).b);
            } else {
                blurredSample = uBlurred.eval(samplePos).rgb;
                sharpSample = uSharp.eval(samplePos).rgb;
            }

            half3 baseCol = mix(sharpSample, blurredSample, half(clamp(uBlurMix, 0.0, 1.0)));

            // شادابی رنگ (Blur Vibrancy)
            baseCol = adjustVibrancy(baseCol, uVibrancy);

            // رنگ پس‌زمینه (Tint Color)
            baseCol = mix(baseCol, half3(uTint.rgb), half(clamp(uTint.a, 0.0, 0.92)));

            // درخشش لبه (Edge Light) از بالا-چپ و بازتاب پایین-راست
            float2 lightDir1 = normalize(float2(-0.72, -0.72));
            float2 lightDir2 = normalize(float2(0.72, 0.72));
            float spec1 = pow(max(dot(normal, lightDir1), 0.0001), 2.1);
            float spec2 = pow(max(dot(normal, lightDir2), 0.0001), 2.8) * 0.62;

            float strokeWidth = uEdgeStyle < 1.5 ? 5.0 : 3.5;
            float strokeBand = smoothstep(strokeWidth, 0.0, innerDist);
            float rimGlow = strokeBand * (0.24 + 0.76 * (spec1 + spec2)) * uEdgeLight;

            half3 rimColor = mix(half3(0.82, 0.95, 1.0), half3(1.0), half(spec1));
            baseCol = mix(baseCol, rimColor, half(clamp(rimGlow * 0.65, 0.0, 0.96)));

            // عمق سه‌بعدی ملایم نزدیک به لبه
            float depthShade = smoothstep(rimWidth, 4.0, innerDist) * (1.0 - strokeBand) * (0.04 + clamp(uDepth / 200.0, 0.0, 1.0) * 0.06);
            baseCol *= half(1.0 - depthShade);

            // خط ظریف سفید بیرونی برای تفکیک از پس‌زمینه
            float outerLine = smoothstep(2.2, 0.0, innerDist) * clamp(uEdgeLight * 0.35, 0.0, 0.7);
            baseCol = mix(baseCol, half3(1.0), half(outerLine));

            return half4(baseCol * half(alpha), half(alpha));
        }
    """

    fun loadWallpaperPreview(context: Context, maxSidePx: Int = 960): Bitmap {
        val prefs = PrefsManager(context)
        val file = prefs.getWallpaperFile()
        if (file.exists()) {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(opts, maxSidePx, maxSidePx * 2)
            }
            BitmapFactory.decodeFile(file.absolutePath, decodeOpts)?.let { return it }
        }
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(
            context.resources,
            R.drawable.img_default_wallpaper_1797694066639,
            opts
        )
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(opts, maxSidePx, maxSidePx * 2)
        }
        return BitmapFactory.decodeResource(
            context.resources,
            R.drawable.img_default_wallpaper_1797694066639,
            decodeOpts
        ) ?: createFallbackGradientBitmap(540, 1170)
    }

    fun renderWidgetBackground(
        context: Context,
        widthDp: Int,
        heightDp: Int,
        zoneIndex: Int,
        isPill: Boolean = false,
        styleOverride: GlassStyleConfig? = null,
        cropRect: WidgetCropRect? = null,
        useCache: Boolean = true
    ): Bitmap {
        val prefs = PrefsManager(context)
        val style = styleOverride ?: prefs.getGlassStyle()
        val density = context.resources.displayMetrics.density
        var w = (widthDp * density).roundToInt().coerceAtLeast(120)
        var h = (heightDp * density).roundToInt().coerceAtLeast(60)

        val maxSide = 680f
        val scaleDown = min(1f, maxSide / max(w, h))
        w = (w * scaleDown).roundToInt().coerceAtLeast(96)
        h = (h * scaleDown).roundToInt().coerceAtLeast(56)

        val cropKey = if (cropRect != null) {
            "cx${(cropRect.xFraction * 100).roundToInt()}_cy${(cropRect.yFraction * 100).roundToInt()}"
        } else {
            "z$zoneIndex"
        }
        val cacheKey = "${prefs.wallpaperVersion}_${w}x${h}_${cropKey}_p${isPill}_${style.cacheSignature()}"
        if (useCache) {
            bitmapCache.get(cacheKey)?.let { if (!it.isRecycled) return it }
        }

        val cropped = loadAndCropWallpaper(context, w, h, zoneIndex, cropRect)
        val maxRadius = min(w, h) * 0.49f
        val radius = if (isPill) {
            maxRadius
        } else {
            (style.cornerRadiusDp * density * scaleDown).coerceIn(0f, maxRadius)
        }

        val result = renderGlassBitmap(cropped, w, h, radius, style, density * scaleDown)
        cropped.recycle()

        if (useCache) {
            bitmapCache.put(cacheKey, result)
        }
        return result
    }

    private fun renderGlassBitmap(
        cropped: Bitmap,
        w: Int,
        h: Int,
        radius: Float,
        style: GlassStyleConfig,
        scaledDensity: Float
    ): Bitmap {
        val blurPx = ((style.blurRadiusPercent / 100f) * 28f).coerceAtLeast(0.01f)
        val blurMix = (style.blurRadiusPercent / 12f).coerceIn(0f, 1f)
        val vibrancy = (style.vibrancyPercent / 100f).coerceIn(-1f, 1f)
        val refractionPx = (style.refractionDp * scaledDensity * 1.45f).coerceIn(0f, 96f)
        val depthPx = (style.depthDp * scaledDensity * 0.35f).coerceIn(6f, min(w, h) * 0.48f)
        val dispersionPx = ((style.dispersionPercent / 100f) * 9.5f).coerceIn(0f, 12f)
        val edgeLight = (style.edgeLightPercent / 100f).coerceIn(0f, 2f)

        val tintA = Color.alpha(style.bgTintColor) / 255f
        val tintR = Color.red(style.bgTintColor) / 255f
        val tintG = Color.green(style.bgTintColor) / 255f
        val tintB = Color.blue(style.bgTintColor) / 255f

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try {
                val blurredHalf = if (blurPx > 0.4f) {
                    renderBlurPassApi33(cropped, w / 2, h / 2, blurPx)
                } else {
                    Bitmap.createScaledBitmap(cropped, (w / 2).coerceAtLeast(32), (h / 2).coerceAtLeast(32), true)
                }
                val out = renderShaderPassApi33(
                    sharp = cropped,
                    blurredHalf = blurredHalf,
                    w = w,
                    h = h,
                    radius = radius,
                    blurMix = blurMix,
                    vibrancy = vibrancy,
                    edgeStyle = style.glassEdgeStyle.id.toFloat(),
                    refractionPx = refractionPx,
                    depthPx = depthPx,
                    dispersionPx = dispersionPx,
                    edgeLight = edgeLight,
                    tintR = tintR,
                    tintG = tintG,
                    tintB = tintB,
                    tintA = tintA
                )
                blurredHalf.recycle()
                out
            } catch (_: Throwable) {
                renderSoftwareGlassFallback(cropped, w, h, radius, style)
            }
        } else {
            renderSoftwareGlassFallback(cropped, w, h, radius, style)
        }
    }

    private fun loadAndCropWallpaper(
        context: Context,
        targetW: Int,
        targetH: Int,
        zoneIndex: Int,
        cropRect: WidgetCropRect? = null
    ): Bitmap {
        val source = loadWallpaperPreview(context, 1080)
        val srcW = source.width.toFloat()
        val srcH = source.height.toFloat()
        val targetRatio = targetW.toFloat() / targetH.toFloat()

        var cropW = srcW * 0.90f
        var cropH = cropW / targetRatio
        if (cropH > srcH * 0.48f) {
            cropH = srcH * 0.48f
            cropW = cropH * targetRatio
        }
        if (cropW > srcW) {
            cropW = srcW
            cropH = cropW / targetRatio
        }

        val maxLeft = (srcW - cropW).coerceAtLeast(0f)
        val maxTop = (srcH - cropH).coerceAtLeast(0f)

        val left: Float
        val top: Float
        if (cropRect != null) {
            left = (cropRect.xFraction * srcW - cropW * 0.5f).coerceIn(0f, maxLeft)
            top = (cropRect.yFraction * srcH - cropH * 0.5f).coerceIn(0f, maxTop)
        } else {
            left = (maxLeft * 0.5f).coerceAtLeast(0f)
            val topFraction = when (zoneIndex.coerceIn(0, 4)) {
                0 -> 0.08f
                1 -> 0.28f
                2 -> 0.48f
                3 -> 0.68f
                else -> 0.85f
            }
            top = (maxTop * topFraction).coerceIn(0f, maxTop)
        }

        val croppedRect = Bitmap.createBitmap(
            source,
            left.roundToInt(),
            top.roundToInt(),
            cropW.roundToInt().coerceAtLeast(1),
            cropH.roundToInt().coerceAtLeast(1)
        )
        val scaled = Bitmap.createScaledBitmap(croppedRect, targetW, targetH, true)
        if (croppedRect !== source) croppedRect.recycle()
        if (source !== scaled) source.recycle()
        return scaled
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun renderBlurPassApi33(
        source: Bitmap,
        outW: Int,
        outH: Int,
        blurRadius: Float
    ): Bitmap {
        val w = outW.coerceAtLeast(32)
        val h = outH.coerceAtLeast(32)
        val imageReader = ImageReader.newInstance(
            w, h, PixelFormat.RGBA_8888, 1,
            HardwareBuffer.USAGE_GPU_SAMPLED_IMAGE or HardwareBuffer.USAGE_GPU_COLOR_OUTPUT
        )
        val renderNode = RenderNode("GlassBlur")
        val renderer = android.graphics.HardwareRenderer()
        try {
            renderer.setSurface(imageReader.surface)
            renderer.setContentRoot(renderNode)
            renderNode.setPosition(0, 0, w, h)
            renderNode.setRenderEffect(
                RenderEffect.createBlurEffect(blurRadius, blurRadius, Shader.TileMode.CLAMP)
            )
            val canvas = renderNode.beginRecording()
            canvas.drawBitmap(
                source,
                null,
                Rect(0, 0, w, h),
                Paint(Paint.FILTER_BITMAP_FLAG)
            )
            renderNode.endRecording()
            renderer.createRenderRequest().setWaitForPresent(true).syncAndDraw()

            val image = imageReader.acquireNextImage()
            val hwBuffer = image.hardwareBuffer ?: error("HardwareBuffer is null")
            val hwBmp = Bitmap.wrapHardwareBuffer(hwBuffer, null) ?: error("wrapHardwareBuffer failed")
            val soft = hwBmp.copy(Bitmap.Config.ARGB_8888, false)
            hwBmp.recycle()
            hwBuffer.close()
            image.close()
            return soft
        } finally {
            renderNode.discardDisplayList()
            renderer.destroy()
            imageReader.close()
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun renderShaderPassApi33(
        sharp: Bitmap,
        blurredHalf: Bitmap,
        w: Int,
        h: Int,
        radius: Float,
        blurMix: Float,
        vibrancy: Float,
        edgeStyle: Float,
        refractionPx: Float,
        depthPx: Float,
        dispersionPx: Float,
        edgeLight: Float,
        tintR: Float,
        tintG: Float,
        tintB: Float,
        tintA: Float
    ): Bitmap {
        val imageReader = ImageReader.newInstance(
            w, h, PixelFormat.RGBA_8888, 1,
            HardwareBuffer.USAGE_GPU_SAMPLED_IMAGE or HardwareBuffer.USAGE_GPU_COLOR_OUTPUT
        )
        val renderNode = RenderNode("LiquidGlass")
        val renderer = android.graphics.HardwareRenderer()
        try {
            val sharpShader = BitmapShader(sharp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                filterMode = BitmapShader.FILTER_MODE_LINEAR
            }
            val blurShader = BitmapShader(blurredHalf, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                filterMode = BitmapShader.FILTER_MODE_LINEAR
                val m = Matrix()
                m.setScale(w.toFloat() / blurredHalf.width.toFloat(), h.toFloat() / blurredHalf.height.toFloat())
                setLocalMatrix(m)
            }

            val runtimeShader = RuntimeShader(LIQUID_GLASS_AGSL).apply {
                setInputShader("uSharp", sharpShader)
                setInputShader("uBlurred", blurShader)
                setFloatUniform("uSize", w.toFloat(), h.toFloat())
                setFloatUniform("uRadius", radius)
                setFloatUniform("uBlurMix", blurMix)
                setFloatUniform("uVibrancy", vibrancy)
                setFloatUniform("uEdgeStyle", edgeStyle)
                setFloatUniform("uRefraction", refractionPx)
                setFloatUniform("uDepth", depthPx)
                setFloatUniform("uDispersion", dispersionPx)
                setFloatUniform("uEdgeLight", edgeLight)
                setFloatUniform("uTint", tintR, tintG, tintB, tintA)
            }

            renderer.setSurface(imageReader.surface)
            renderer.setContentRoot(renderNode)
            renderNode.setPosition(0, 0, w, h)

            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = runtimeShader
            }

            val canvas = renderNode.beginRecording()
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
            renderNode.endRecording()
            renderer.createRenderRequest().setWaitForPresent(true).syncAndDraw()

            val image = imageReader.acquireNextImage()
            val hwBuffer = image.hardwareBuffer ?: error("HardwareBuffer is null")
            val hwBmp = Bitmap.wrapHardwareBuffer(hwBuffer, null) ?: error("wrapHardwareBuffer failed")
            val soft = hwBmp.copy(Bitmap.Config.ARGB_8888, false)
            hwBmp.recycle()
            hwBuffer.close()
            image.close()
            return soft
        } finally {
            renderNode.discardDisplayList()
            renderer.destroy()
            imageReader.close()
        }
    }

    private fun renderSoftwareGlassFallback(
        sharp: Bitmap,
        w: Int,
        h: Int,
        radius: Float,
        glassStyle: GlassStyleConfig
    ): Bitmap {
        val output = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val rect = RectF(2f, 2f, w - 2f, h - 2f)
        val clipPath = Path().apply {
            addRoundRect(rect, radius, radius, Path.Direction.CW)
        }

        val downFactor = (1f + (glassStyle.blurRadiusPercent / 100f) * 14f).roundToInt().coerceIn(1, 16)
        val tiny = Bitmap.createScaledBitmap(
            sharp,
            (w / downFactor).coerceAtLeast(8),
            (h / downFactor).coerceAtLeast(8),
            true
        )
        val blurred = Bitmap.createScaledBitmap(tiny, w, h, true)
        tiny.recycle()

        val colorMatrix = ColorMatrix().apply {
            setSaturation((1f + glassStyle.vibrancyPercent / 100f).coerceIn(0f, 2.2f))
        }
        val bgPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(colorMatrix)
        }

        canvas.save()
        canvas.clipPath(clipPath)
        canvas.drawBitmap(blurred, 0f, 0f, bgPaint)
        blurred.recycle()

        if (Color.alpha(glassStyle.bgTintColor) > 0) {
            canvas.drawColor(glassStyle.bgTintColor)
        }
        canvas.restore()

        val edgeAlpha = ((glassStyle.edgeLightPercent / 200f) * 235f).roundToInt().coerceIn(0, 255)
        if (edgeAlpha > 4 && glassStyle.glassEdgeStyle != GlassEdgeStyle.FLAT) {
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = when (glassStyle.glassEdgeStyle) {
                    GlassEdgeStyle.PRISM -> 4f
                    GlassEdgeStyle.LENS -> 3f
                    else -> 2f
                }
                shader = LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    intArrayOf(
                        Color.argb(edgeAlpha, 255, 255, 255),
                        Color.argb((edgeAlpha * 0.35f).toInt(), 125, 211, 252),
                        Color.argb((edgeAlpha * 0.78f).toInt(), 224, 247, 250)
                    ),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(rect, radius, radius, strokePaint)
        }
        return output
    }

    private fun createFallbackGradientBitmap(w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(
                    Color.parseColor("#0A1628"),
                    Color.parseColor("#1D4ED8"),
                    Color.parseColor("#7C3AED"),
                    Color.parseColor("#BE185D")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        return bmp
    }

    private fun calculateInSampleSize(
        options: BitmapFactory.Options,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        val (height: Int, width: Int) = options.outHeight to options.outWidth
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}
