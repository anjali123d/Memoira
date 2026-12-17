package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.AppearanceSettings

val DiaryShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MyLittleDiaryTheme(
    appearance: AppearanceSettings = AppearanceSettings(),
    content: @Composable () -> Unit
) {
    val diaryColors = remember(appearance.activePalette) {
        DiaryColors.fromPalette(appearance.activePalette)
    }

    val fontPack = remember(appearance.displayFont, appearance.cursiveFont, appearance.bodyFont) {
        DiaryFontPack(
            display = appearance.displayFont.toFontFamily(),
            cursive = appearance.cursiveFont.toFontFamily(),
            body = appearance.bodyFont.toFontFamily()
        )
    }

    val typography = remember(fontPack) {
        buildDiaryTypography(fontPack.display, fontPack.body)
    }

    val colorScheme = remember(diaryColors) {
        lightColorScheme(
            primary = diaryColors.softBrown,
            onPrimary = diaryColors.cream,
            primaryContainer = diaryColors.softPink,
            onPrimaryContainer = diaryColors.darkText,
            secondary = diaryColors.lavender,
            onSecondary = diaryColors.darkText,
            secondaryContainer = diaryColors.lavender,
            onSecondaryContainer = diaryColors.darkText,
            tertiary = diaryColors.peach,
            onTertiary = diaryColors.darkText,
            tertiaryContainer = diaryColors.peach,
            onTertiaryContainer = diaryColors.darkText,
            background = diaryColors.cream,
            onBackground = diaryColors.darkText,
            surface = diaryColors.cream,
            onSurface = diaryColors.darkText,
            surfaceVariant = diaryColors.peach.copy(alpha = 0.65f),
            onSurfaceVariant = diaryColors.softBrown,
            outline = diaryColors.softBrown.copy(alpha = 0.35f),
            outlineVariant = diaryColors.softPink,
            error = Color(0xFFB33B53),
            onError = Color.White,
            errorContainer = Color(0xFFFADBE2),
            onErrorContainer = Color(0xFF5C1524)
        )
    }

    CompositionLocalProvider(
        LocalDiaryColors provides diaryColors,
        LocalDiaryFonts provides fontPack
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = DiaryShapes,
            content = content
        )
    }
}
