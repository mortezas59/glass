package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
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

    private val bitmapCache = object : LruCache<String, Bitmap>(20) {}

    fun clearCache() {
        bitmapCache.evictAll()
    }

    private const val LIQUID_GLASS_AGSL = """
        uniform shader uSharp;
        uniform shader uBlurred;
        uniform float2 uSize;
        uniform float uRadius;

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

        half3 boostVibrancy(half3 col, float amount) {
            float luma = dot(float3(col), float3(0.299, 0.587, 0.114));
            float3 sat = mix(float3(luma), float3(col), 1.0 + amount);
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
            float rimWidth = min(min(uSize.x, uSize.y) * 0.18, 44.0);
            float rimFactor = 1.0 - smoothstep(0.0, rimWidth, innerDist);
            float lensCurve = pow(max(rimFactor, 0.0001), 2.1);

            float2 normal = calcNormal(p, halfSize - float2(2.0), uRadius);

            // شکست نور لنز در حاشیه‌های شیشه
            float refractStrength = min(uSize.x, uSize.y) * 0.11;
            float2 samplePos = clamp(
                fragCoord - normal * lensCurve * refractStrength,
                float2(1.0),
                uSize - float2(1.0)
            );

            // پراکندگی بسیار ملایم نور (Chromatic Dispersion)
            float disp = lensCurve * 2.2;
            half4 blurCenter = uBlurred.eval(samplePos);
            half rChan = uBlurred.eval(clamp(samplePos + normal * disp, float2(1.0), uSize - float2(1.0))).r;
            half bChan = uBlurred.eval(clamp(samplePos - normal * disp, float2(1.0), uSize - float2(1.0))).b;
            half3 blurredCol = half3(rChan, blurCenter.g, bChan);

            half3 sharpCol = uSharp.eval(samplePos).rgb;
            half3 glassBase = mix(blurredCol, sharpCol, half(lensCurve * 0.42));

            // افزایش شادابی رنگ پس‌زمینه (Vibrancy)
            glassBase = boostVibrancy(glassBase, 0.52);

            // لایه خوانایی ملایم برای متن سفید شیشه‌ای
            glassBase = mix(glassBase, half3(0.05, 0.09, 0.18), half(0.18));
            glassBase = mix(glassBase, half3(1.0), half(0.08));

            // درخشش لبه (Edge Light) از بالا-چپ و بازتاب پایین-راست
            float2 lightDir1 = normalize(float2(-0.7, -0.75));
            float2 lightDir2 = normalize(float2(0.7, 0.75));
            float spec1 = pow(max(dot(normal, lightDir1), 0.0001), 2.2);
            float spec2 = pow(max(dot(normal, lightDir2), 0.0001), 3.0) * 0.58;

            float strokeBand = smoothstep(5.2, 0.0, innerDist);
            float rimGlow = strokeBand * (0.28 + 0.72 * (spec1 + spec2));

            half3 rimColor = mix(half3(0.76, 0.93, 1.0), half3(1.0), half(spec1));
            glassBase = mix(glassBase, rimColor, half(clamp(rimGlow * 0.84, 0.0, 0.90)));

            // عمق سایه داخلی زیر لبه
            float innerShadow = smoothstep(rimWidth, 4.0, innerDist) * (1.0 - strokeBand) * 0.08;
            glassBase *= half(1.0 - innerShadow);

            return half4(glassBase * half(alpha), half(alpha));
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
        isPill: Boolean = false
    ): Bitmap {
        val prefs = PrefsManager(context)
        val density = context.resources.displayMetrics.density
        var w = (widthDp * density).roundToInt().coerceAtLeast(120)
        var h = (heightDp * density).roundToInt().coerceAtLeast(70)

        // محدود کردن سایز برای رعایت سقف Binder در RemoteViews
        val maxSide = 680f
        val scaleDown = min(1f, maxSide / max(w, h))
        w = (w * scaleDown).roundToInt().coerceAtLeast(96)
        h = (h * scaleDown).roundToInt().coerceAtLeast(64)

        val cacheKey = "${prefs.wallpaperVersion}_${w}x${h}_z${zoneIndex}_p$isPill"
        bitmapCache.get(cacheKey)?.let { if (!it.isRecycled) return it }

        val cropped = loadAndCropWallpaper(context, w, h, zoneIndex)
        val radius = if (isPill) (h * 0.48f) else (min(w, h) * 0.16f).coerceIn(22f, 52f)

        val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try {
                val blurredHalf = renderBlurPassApi33(cropped, w / 2, h / 2)
                val out = renderShaderPassApi33(cropped, blurredHalf, w, h, radius)
                blurredHalf.recycle()
                out
            } catch (_: Throwable) {
                renderSoftwareGlassFallback(cropped, w, h, radius)
            }
        } else {
            renderSoftwareGlassFallback(cropped, w, h, radius)
        }

        cropped.recycle()
        bitmapCache.put(cacheKey, result)
        return result
    }

    private fun loadAndCropWallpaper(
        context: Context,
        targetW: Int,
        targetH: Int,
        zoneIndex: Int
    ): Bitmap {
        val source = loadWallpaperPreview(context, 1080)
        val srcW = source.width.toFloat()
        val srcH = source.height.toFloat()
        val targetRatio = targetW.toFloat() / targetH.toFloat()

        var cropW = srcW * 0.90f
        var cropH = cropW / targetRatio
        if (cropH > srcH * 0.46f) {
            cropH = srcH * 0.46f
            cropW = cropH * targetRatio
        }
        if (cropW > srcW) {
            cropW = srcW
            cropH = cropW / targetRatio
        }

        val left = ((srcW - cropW) * 0.5f).coerceAtLeast(0f)
        val maxTop = (srcH - cropH).coerceAtLeast(0f)
        val topFraction = when (zoneIndex.coerceIn(0, 4)) {
            0 -> 0.08f
            1 -> 0.28f
            2 -> 0.48f
            3 -> 0.68f
            else -> 0.85f
        }
        val top = (maxTop * topFraction).coerceIn(0f, maxTop)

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
    private fun renderBlurPassApi33(source: Bitmap, outW: Int, outH: Int): Bitmap {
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
                RenderEffect.createBlurEffect(14f, 14f, Shader.TileMode.CLAMP)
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
        radius: Float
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
        radius: Float
    ): Bitmap {
        val output = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val rect = RectF(2f, 2f, w - 2f, h - 2f)
        val clipPath = Path().apply {
            addRoundRect(rect, radius, radius, Path.Direction.CW)
        }

        // شبیه‌سازی تارشدگی نرم با کوچک و بزرگ کردن چندمرحله‌ای
        val tiny = Bitmap.createScaledBitmap(sharp, (w / 10).coerceAtLeast(8), (h / 10).coerceAtLeast(8), true)
        val blurred = Bitmap.createScaledBitmap(tiny, w, h, true)
        tiny.recycle()

        canvas.save()
        canvas.clipPath(clipPath)
        canvas.drawBitmap(blurred, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
        blurred.recycle()

        // لایه خوانایی شیشه‌ای
        val tintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(
                    Color.argb(68, 224, 247, 255),
                    Color.argb(46, 15, 23, 42),
                    Color.argb(58, 125, 211, 252)
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, tintPaint)
        canvas.restore()

        // حاشیه نورانی لبه (Edge Light)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(
                    Color.argb(225, 255, 255, 255),
                    Color.argb(70, 125, 211, 252),
                    Color.argb(175, 224, 247, 255)
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, radius, radius, strokePaint)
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
