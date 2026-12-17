package com.example.ui.theme

import android.graphics.Bitmap
import android.graphics.Color
import androidx.core.graphics.ColorUtils
import com.example.data.model.DiaryThemePalette
import java.util.UUID
import kotlin.math.roundToInt

object PastelThemeExtractor {

    fun parseHexColor(hex: String, fallback: Int): Int {
        return runCatching {
            val cleaned = if (hex.startsWith("#")) hex else "#$hex"
            Color.parseColor(cleaned)
        }.getOrDefault(fallback)
    }

    fun toHexString(colorInt: Int): String {
        return String.format("#%06X", 0xFFFFFF and colorInt)
    }

    fun minContrastRatio(palette: DiaryThemePalette): Double {
        val darkText = parseHexColor(palette.darkTextHex, 0xFF51434A.toInt())
        val surfaces = listOf(
            parseHexColor(palette.creamHex, 0xFFFFF8EF.toInt()),
            parseHexColor(palette.softPinkHex, 0xFFF6DCE5.toInt()),
            parseHexColor(palette.lavenderHex, 0xFFE8DFF5.toInt()),
            parseHexColor(palette.peachHex, 0xFFF8E4D5.toInt())
        )
        return surfaces.minOf { bg -> ColorUtils.calculateContrast(darkText, bg) }
    }

    fun isWcagAaCompliant(palette: DiaryThemePalette): Boolean = minContrastRatio(palette) >= 4.5

    fun enforceWcagAaText(textColor: Int, vararg surfaces: Int): Int {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(textColor, hsl)
        var candidate = ColorUtils.HSLToColor(hsl)
        var attempts = 0
        while (surfaces.any { ColorUtils.calculateContrast(candidate, it) < 4.6 } && attempts < 30) {
            hsl[2] = (hsl[2] - 0.03f).coerceAtLeast(0.06f)
            candidate = ColorUtils.HSLToColor(hsl)
            attempts++
        }
        return candidate
    }

    fun extractFromBitmap(bitmap: Bitmap, themeName: String): DiaryThemePalette {
        val scaled = Bitmap.createScaledBitmap(bitmap, 48, 48, true)
        val hueBuckets = IntArray(12)
        val bucketR = LongArray(12)
        val bucketG = LongArray(12)
        val bucketB = LongArray(12)
        var totalR = 0L
        var totalG = 0L
        var totalB = 0L
        var pixelCount = 0

        val hsl = FloatArray(3)
        for (y in 0 until scaled.height) {
            for (x in 0 until scaled.width) {
                val px = scaled.getPixel(x, y)
                if (Color.alpha(px) < 128) continue
                val r = Color.red(px)
                val g = Color.green(px)
                val b = Color.blue(px)
                totalR += r
                totalG += g
                totalB += b
                pixelCount++

                ColorUtils.RGBToHSL(r, g, b, hsl)
                if (hsl[1] >= 0.12f && hsl[2] in 0.12f..0.92f) {
                    val bucket = ((hsl[0] / 30f).toInt()).coerceIn(0, 11)
                    hueBuckets[bucket]++
                    bucketR[bucket] += r
                    bucketG[bucket] += g
                    bucketB[bucket] += b
                }
            }
        }
        if (scaled != bitmap) scaled.recycle()

        val sortedBuckets = (0 until 12)
            .filter { hueBuckets[it] > 0 }
            .sortedByDescending { hueBuckets[it] }

        val primaryColor = if (sortedBuckets.isNotEmpty()) {
            val idx = sortedBuckets[0]
            val c = hueBuckets[idx]
            Color.rgb((bucketR[idx] / c).toInt(), (bucketG[idx] / c).toInt(), (bucketB[idx] / c).toInt())
        } else if (pixelCount > 0) {
            Color.rgb((totalR / pixelCount).toInt(), (totalG / pixelCount).toInt(), (totalB / pixelCount).toInt())
        } else {
            0xFFF6DCE5.toInt()
        }

        val secondaryColor = if (sortedBuckets.size >= 2) {
            val idx = sortedBuckets[1]
            val c = hueBuckets[idx]
            Color.rgb((bucketR[idx] / c).toInt(), (bucketG[idx] / c).toInt(), (bucketB[idx] / c).toInt())
        } else {
            shiftHue(primaryColor, 38f)
        }

        val tertiaryColor = if (sortedBuckets.size >= 3) {
            val idx = sortedBuckets[2]
            val c = hueBuckets[idx]
            Color.rgb((bucketR[idx] / c).toInt(), (bucketG[idx] / c).toInt(), (bucketB[idx] / c).toInt())
        } else {
            shiftHue(primaryColor, -28f)
        }

        val softPink = pastelize(primaryColor, targetSat = 0.45f, targetLight = 0.90f)
        val lavender = pastelize(secondaryColor, targetSat = 0.40f, targetLight = 0.91f)
        val peach = pastelize(tertiaryColor, targetSat = 0.48f, targetLight = 0.90f)
        val cream = pastelize(primaryColor, targetSat = 0.30f, targetLight = 0.97f)

        val softBrownHsl = FloatArray(3)
        ColorUtils.colorToHSL(primaryColor, softBrownHsl)
        softBrownHsl[1] = (softBrownHsl[1] * 0.45f).coerceIn(0.14f, 0.28f)
        softBrownHsl[2] = 0.42f
        val softBrown = ColorUtils.HSLToColor(softBrownHsl)

        val rawDarkTextHsl = FloatArray(3)
        ColorUtils.colorToHSL(primaryColor, rawDarkTextHsl)
        rawDarkTextHsl[1] = (rawDarkTextHsl[1] * 0.35f).coerceIn(0.10f, 0.24f)
        rawDarkTextHsl[2] = 0.22f
        val darkText = enforceWcagAaText(
            ColorUtils.HSLToColor(rawDarkTextHsl),
            cream,
            softPink,
            lavender,
            peach
        )

        return DiaryThemePalette(
            id = "extracted_${UUID.randomUUID().toString().take(8)}",
            name = themeName.ifBlank { "Photo Palette" },
            softPinkHex = toHexString(softPink),
            lavenderHex = toHexString(lavender),
            creamHex = toHexString(cream),
            peachHex = toHexString(peach),
            softBrownHex = toHexString(softBrown),
            darkTextHex = toHexString(darkText),
            isCustom = true
        )
    }

    private fun pastelize(color: Int, targetSat: Float, targetLight: Float): Int {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(color, hsl)
        hsl[1] = ((hsl[1] + targetSat) / 2f).coerceIn(0.22f, 0.62f)
        hsl[2] = targetLight.coerceIn(0.86f, 0.975f)
        return ColorUtils.HSLToColor(hsl)
    }

    private fun shiftHue(color: Int, delta: Float): Int {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(color, hsl)
        hsl[0] = ((hsl[0] + delta) % 360f + 360f) % 360f
        return ColorUtils.HSLToColor(hsl)
    }

    fun formatContrastBadge(ratio: Double): String {
        val rounded = (ratio * 10.0).roundToInt() / 10.0
        return if (ratio >= 4.5) "WCAG AA Pass (${rounded}:1)" else "Low Contrast (${rounded}:1)"
    }
}
