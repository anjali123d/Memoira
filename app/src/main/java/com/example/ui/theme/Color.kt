package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.data.model.DiaryThemePalette

val DefaultSoftPink = Color(0xFFF6DCE5)
val DefaultLavender = Color(0xFFE8DFF5)
val DefaultCream = Color(0xFFFFF8EF)
val DefaultPeach = Color(0xFFF8E4D5)
val DefaultSoftBrown = Color(0xFF8B7168)
val DefaultDarkText = Color(0xFF51434A)

@Immutable
data class DiaryColors(
    val softPink: Color = DefaultSoftPink,
    val lavender: Color = DefaultLavender,
    val cream: Color = DefaultCream,
    val peach: Color = DefaultPeach,
    val softBrown: Color = DefaultSoftBrown,
    val darkText: Color = DefaultDarkText
) {
    companion object {
        fun fromPalette(palette: DiaryThemePalette): DiaryColors {
            return DiaryColors(
                softPink = Color(PastelThemeExtractor.parseHexColor(palette.softPinkHex, 0xFFF6DCE5.toInt())),
                lavender = Color(PastelThemeExtractor.parseHexColor(palette.lavenderHex, 0xFFE8DFF5.toInt())),
                cream = Color(PastelThemeExtractor.parseHexColor(palette.creamHex, 0xFFFFF8EF.toInt())),
                peach = Color(PastelThemeExtractor.parseHexColor(palette.peachHex, 0xFFF8E4D5.toInt())),
                softBrown = Color(PastelThemeExtractor.parseHexColor(palette.softBrownHex, 0xFF8B7168.toInt())),
                darkText = Color(PastelThemeExtractor.parseHexColor(palette.darkTextHex, 0xFF51434A.toInt()))
            )
        }
    }
}

val LocalDiaryColors = staticCompositionLocalOf { DiaryColors() }
