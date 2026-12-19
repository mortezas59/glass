package com.example.core

import android.graphics.Color
import org.json.JSONObject

enum class GlassEdgeStyle(val id: Int, val labelFa: String) {
    LENS(0, "لنز"),
    PRISM(1, "منشور"),
    SOFT(2, "نرم"),
    FLAT(3, "ساده");

    companion object {
        fun fromId(id: Int): GlassEdgeStyle = entries.firstOrNull { it.id == id } ?: LENS
    }
}

data class GlassStyleConfig(
    // بخش پس‌زمینه (Background)
    val bgTintColor: Int = Color.argb(0, 255, 255, 255),
    val textIconColor: Int = Color.WHITE,
    val blurRadiusPercent: Float = 0.5f,
    val vibrancyPercent: Float = 64f,
    val glassEdgeStyle: GlassEdgeStyle = GlassEdgeStyle.LENS,
    val refractionDp: Float = 10f,
    val depthDp: Float = 114f,
    val dispersionPercent: Float = 0f,
    val edgeLightPercent: Float = 139f,
    val cornerRadiusDp: Float = 28f,

    // بخش کارت‌ها و دکمه‌ها (Cards and buttons)
    val cardTintColor: Int = Color.argb(56, 255, 255, 255),
    val cardStrokeColor: Int = Color.argb(115, 255, 255, 255),
    val cardTextIconColor: Int = Color.WHITE,
    val accentColor: Int = Color.parseColor("#7DD3FC"),

    // تایپوگرافی و چیدمان
    val showTextShadow: Boolean = true,
    val textScale: Float = 1.0f,
    val layoutVariant: Int = 0 // 0 = پرجزئیات، 1 = مینیمال
) {
    fun cacheSignature(): String =
        "${bgTintColor}_${blurRadiusPercent.toInt()}_${vibrancyPercent.toInt()}_" +
            "${glassEdgeStyle.id}_${refractionDp.toInt()}_${depthDp.toInt()}_" +
            "${dispersionPercent.toInt()}_${edgeLightPercent.toInt()}_${cornerRadiusDp.toInt()}"

    fun toJson(): JSONObject = JSONObject().apply {
        put("bgTintColor", bgTintColor)
        put("textIconColor", textIconColor)
        put("blurRadiusPercent", blurRadiusPercent.toDouble())
        put("vibrancyPercent", vibrancyPercent.toDouble())
        put("glassEdgeStyle", glassEdgeStyle.id)
        put("refractionDp", refractionDp.toDouble())
        put("depthDp", depthDp.toDouble())
        put("dispersionPercent", dispersionPercent.toDouble())
        put("edgeLightPercent", edgeLightPercent.toDouble())
        put("cornerRadiusDp", cornerRadiusDp.toDouble())
        put("cardTintColor", cardTintColor)
        put("cardStrokeColor", cardStrokeColor)
        put("cardTextIconColor", cardTextIconColor)
        put("accentColor", accentColor)
        put("showTextShadow", showTextShadow)
        put("textScale", textScale.toDouble())
        put("layoutVariant", layoutVariant)
    }

    companion object {
        fun fromJson(obj: JSONObject): GlassStyleConfig {
            val d = DEFAULT
            return GlassStyleConfig(
                bgTintColor = obj.optInt("bgTintColor", d.bgTintColor),
                textIconColor = obj.optInt("textIconColor", d.textIconColor),
                blurRadiusPercent = obj.optDouble("blurRadiusPercent", d.blurRadiusPercent.toDouble()).toFloat(),
                vibrancyPercent = obj.optDouble("vibrancyPercent", d.vibrancyPercent.toDouble()).toFloat(),
                glassEdgeStyle = GlassEdgeStyle.fromId(obj.optInt("glassEdgeStyle", d.glassEdgeStyle.id)),
                refractionDp = obj.optDouble("refractionDp", d.refractionDp.toDouble()).toFloat(),
                depthDp = obj.optDouble("depthDp", d.depthDp.toDouble()).toFloat(),
                dispersionPercent = obj.optDouble("dispersionPercent", d.dispersionPercent.toDouble()).toFloat(),
                edgeLightPercent = obj.optDouble("edgeLightPercent", d.edgeLightPercent.toDouble()).toFloat(),
                cornerRadiusDp = obj.optDouble("cornerRadiusDp", d.cornerRadiusDp.toDouble()).toFloat(),
                cardTintColor = obj.optInt("cardTintColor", d.cardTintColor),
                cardStrokeColor = obj.optInt("cardStrokeColor", d.cardStrokeColor),
                cardTextIconColor = obj.optInt("cardTextIconColor", d.cardTextIconColor),
                accentColor = obj.optInt("accentColor", d.accentColor),
                showTextShadow = obj.optBoolean("showTextShadow", d.showTextShadow),
                textScale = obj.optDouble("textScale", d.textScale.toDouble()).toFloat().coerceIn(0.8f, 1.3f),
                layoutVariant = obj.optInt("layoutVariant", d.layoutVariant).coerceIn(0, 1)
            )
        }

        val DEFAULT = GlassStyleConfig()

        val PRESET_CRYSTAL = GlassStyleConfig(
            bgTintColor = Color.argb(0, 255, 255, 255),
            textIconColor = Color.WHITE,
            blurRadiusPercent = 0.5f,
            vibrancyPercent = 64f,
            glassEdgeStyle = GlassEdgeStyle.LENS,
            refractionDp = 10f,
            depthDp = 114f,
            dispersionPercent = 0f,
            edgeLightPercent = 139f,
            cornerRadiusDp = 28f,
            cardTintColor = Color.argb(52, 255, 255, 255),
            cardStrokeColor = Color.argb(115, 224, 247, 250),
            cardTextIconColor = Color.WHITE,
            accentColor = Color.parseColor("#7DD3FC")
        )

        val PRESET_FROSTED = GlassStyleConfig(
            bgTintColor = Color.argb(38, 226, 242, 255),
            textIconColor = Color.WHITE,
            blurRadiusPercent = 42f,
            vibrancyPercent = 38f,
            glassEdgeStyle = GlassEdgeStyle.SOFT,
            refractionDp = 14f,
            depthDp = 82f,
            dispersionPercent = 8f,
            edgeLightPercent = 115f,
            cornerRadiusDp = 26f,
            cardTintColor = Color.argb(66, 255, 255, 255),
            cardStrokeColor = Color.argb(128, 255, 255, 255),
            cardTextIconColor = Color.WHITE,
            accentColor = Color.parseColor("#38BDF8")
        )

        val PRESET_PRISM = GlassStyleConfig(
            bgTintColor = Color.argb(18, 125, 211, 252),
            textIconColor = Color.WHITE,
            blurRadiusPercent = 8f,
            vibrancyPercent = 78f,
            glassEdgeStyle = GlassEdgeStyle.PRISM,
            refractionDp = 24f,
            depthDp = 150f,
            dispersionPercent = 65f,
            edgeLightPercent = 170f,
            cornerRadiusDp = 30f,
            cardTintColor = Color.argb(56, 255, 255, 255),
            cardStrokeColor = Color.argb(148, 186, 230, 253),
            cardTextIconColor = Color.WHITE,
            accentColor = Color.parseColor("#C4B5FD")
        )

        val PRESET_MIDNIGHT = GlassStyleConfig(
            bgTintColor = Color.argb(110, 10, 22, 40),
            textIconColor = Color.parseColor("#F8FAFC"),
            blurRadiusPercent = 30f,
            vibrancyPercent = 28f,
            glassEdgeStyle = GlassEdgeStyle.LENS,
            refractionDp = 12f,
            depthDp = 128f,
            dispersionPercent = 10f,
            edgeLightPercent = 95f,
            cornerRadiusDp = 26f,
            cardTintColor = Color.argb(72, 15, 23, 42),
            cardStrokeColor = Color.argb(100, 125, 211, 252),
            cardTextIconColor = Color.parseColor("#F8FAFC"),
            accentColor = Color.parseColor("#7DD3FC")
        )
    }
}

enum class GlassPreset(val labelFa: String, val config: GlassStyleConfig) {
    CRYSTAL("کریستال مایع", GlassStyleConfig.PRESET_CRYSTAL),
    FROSTED("یخ‌زده‌ی مات", GlassStyleConfig.PRESET_FROSTED),
    PRISM("منشور رنگین", GlassStyleConfig.PRESET_PRISM),
    MIDNIGHT("شب تاریک", GlassStyleConfig.PRESET_MIDNIGHT)
}

data class SavedGlassPreset(
    val id: String,
    val name: String,
    val config: GlassStyleConfig
)

data class WidgetCropRect(
    val xFraction: Float, // 0f..1f مرکز افقی روی والپیپر
    val yFraction: Float  // 0f..1f مرکز عمودی روی والپیپر
)
