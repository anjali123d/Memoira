package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.BodyFontChoice
import com.example.data.model.CursiveFontChoice
import com.example.data.model.DisplayFontChoice

val PlayfairDisplayFamily = FontFamily(Font(R.font.playfair_display, FontWeight.Normal))
val CormorantGaramondFamily = FontFamily(Font(R.font.cormorant_garamond, FontWeight.Normal))
val LoraFamily = FontFamily(Font(R.font.lora, FontWeight.Normal))

val PacificoFamily = FontFamily(Font(R.font.pacifico, FontWeight.Normal))
val DancingScriptFamily = FontFamily(Font(R.font.dancing_script, FontWeight.Normal))
val CaveatFamily = FontFamily(Font(R.font.caveat, FontWeight.Normal))

val QuicksandFamily = FontFamily(Font(R.font.quicksand, FontWeight.Normal))
val NunitoFamily = FontFamily(Font(R.font.nunito, FontWeight.Normal))
val PlusJakartaSansFamily = FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal))

fun DisplayFontChoice.toFontFamily(): FontFamily = when (this) {
    DisplayFontChoice.PLAYFAIR_DISPLAY -> PlayfairDisplayFamily
    DisplayFontChoice.CORMORANT_GARAMOND -> CormorantGaramondFamily
    DisplayFontChoice.LORA -> LoraFamily
}

fun CursiveFontChoice.toFontFamily(): FontFamily = when (this) {
    CursiveFontChoice.PACIFICO -> PacificoFamily
    CursiveFontChoice.DANCING_SCRIPT -> DancingScriptFamily
    CursiveFontChoice.CAVEAT -> CaveatFamily
}

fun BodyFontChoice.toFontFamily(): FontFamily = when (this) {
    BodyFontChoice.QUICKSAND -> QuicksandFamily
    BodyFontChoice.NUNITO -> NunitoFamily
    BodyFontChoice.PLUS_JAKARTA_SANS -> PlusJakartaSansFamily
}

@Immutable
data class DiaryFontPack(
    val display: FontFamily = PlayfairDisplayFamily,
    val cursive: FontFamily = DancingScriptFamily,
    val body: FontFamily = QuicksandFamily
)

val LocalDiaryFonts = staticCompositionLocalOf { DiaryFontPack() }

fun buildDiaryTypography(
    displayFamily: FontFamily,
    bodyFamily: FontFamily
): Typography {
    return Typography(
        displaySmall = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 30.sp,
            lineHeight = 38.sp
        ),
        headlineMedium = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 24.sp,
            lineHeight = 32.sp
        ),
        headlineSmall = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 20.sp,
            lineHeight = 28.sp
        ),
        titleLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp,
            lineHeight = 26.sp
        ),
        titleMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = 22.sp
        ),
        titleSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 20.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            lineHeight = 24.sp,
            letterSpacing = 0.2.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = 20.sp
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 16.sp
        ),
        labelLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 20.sp
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 14.sp
        )
    )
}
