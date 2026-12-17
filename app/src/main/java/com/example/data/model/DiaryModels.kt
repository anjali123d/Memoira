package com.example.data.model

import java.util.UUID

enum class PaperStyle(val displayName: String) {
    LINED("Lined"),
    DOTTED("Dotted"),
    GRID("Grid"),
    BLANK("Blank");

    companion object {
        fun fromString(value: String?): PaperStyle =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: LINED
    }
}

enum class MediaType {
    IMAGE,
    VIDEO;

    companion object {
        fun fromString(value: String?): MediaType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: IMAGE
    }
}

data class DiaryMediaItem(
    val id: String = UUID.randomUUID().toString(),
    val fileName: String,
    val type: MediaType,
    val caption: String = "",
    val thumbnailFileName: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

enum class StickerType(val displayName: String, val emojiFallback: String) {
    HEART("Pastel Heart", "♡"),
    DAISY("Cream Daisy", "✿"),
    BOW("Silk Ribbon", "୨୧"),
    STAR("Twinkle Star", "✦"),
    LAVENDER("Lavender", "❀"),
    BUTTERFLY("Butterfly", "ʚїɞ"),
    SPARKLE("Sparkles", "✧"),
    STRAWBERRY("Berry", "🍓"),
    CRESCENT("Moonbeam", "☾"),
    CLOVER("Lucky Leaf", "☘");

    companion object {
        fun fromString(value: String?): StickerType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: HEART
    }
}

data class StickerPlacement(
    val id: String = UUID.randomUUID().toString(),
    val type: StickerType,
    val xFraction: Float = 0.85f,
    val yFraction: Float = 0.12f
)

enum class MoodOption(val label: String, val badgeText: String) {
    HAPPY("Happy", "Sunny"),
    GRATEFUL("Grateful", "Thankful"),
    CALM("Calm", "Serene"),
    DREAMY("Dreamy", "Starry"),
    COZY("Cozy", "Warm"),
    EXCITED("Excited", "Sparkly"),
    REFLECTIVE("Reflective", "Quiet"),
    BLUE("Blue", "Gentle");

    companion object {
        fun fromString(value: String?): MoodOption =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) || it.label.equals(value, ignoreCase = true) } ?: HAPPY
    }
}

object DiaryCategories {
    val defaults = listOf(
        "Personal",
        "Gratitude",
        "Memories",
        "Dreams",
        "Self-Care",
        "Travel",
        "Creative"
    )
}

data class DiaryEntry(
    val id: Long = 0L,
    val uuid: String = UUID.randomUUID().toString(),
    val title: String,
    val content: String,
    val entryDateMillis: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val mood: MoodOption,
    val category: String,
    val tags: List<String>,
    val isFavorite: Boolean,
    val paperStyle: PaperStyle,
    val media: List<DiaryMediaItem>,
    val stickers: List<StickerPlacement>
)

data class DiaryThemePalette(
    val id: String,
    val name: String,
    val softPinkHex: String,
    val lavenderHex: String,
    val creamHex: String,
    val peachHex: String,
    val softBrownHex: String,
    val darkTextHex: String,
    val isCustom: Boolean = false
) {
    companion object {
        val DefaultPastel = DiaryThemePalette(
            id = "default_pastel",
            name = "Rosewater & Cream",
            softPinkHex = "#F6DCE5",
            lavenderHex = "#E8DFF5",
            creamHex = "#FFF8EF",
            peachHex = "#F8E4D5",
            softBrownHex = "#8B7168",
            darkTextHex = "#51434A",
            isCustom = false
        )

        val BuiltInPresets = listOf(
            DefaultPastel,
            DiaryThemePalette(
                id = "preset_lavender_mist",
                name = "Lavender Mist",
                softPinkHex = "#EBDDF4",
                lavenderHex = "#D9D2F2",
                creamHex = "#FAF7FE",
                peachHex = "#F4E2EE",
                softBrownHex = "#7A6A8A",
                darkTextHex = "#42374E",
                isCustom = false
            ),
            DiaryThemePalette(
                id = "preset_peach_blossom",
                name = "Peach Blossom",
                softPinkHex = "#FADCD3",
                lavenderHex = "#F5E6DC",
                creamHex = "#FFF9F2",
                peachHex = "#F7D9C4",
                softBrownHex = "#8C6B5D",
                darkTextHex = "#4F3B34",
                isCustom = false
            ),
            DiaryThemePalette(
                id = "preset_matcha_milk",
                name = "Matcha Cream",
                softPinkHex = "#E2EEDB",
                lavenderHex = "#E7ECE8",
                creamHex = "#FAFBF5",
                peachHex = "#F3E5D8",
                softBrownHex = "#6B7B65",
                darkTextHex = "#394537",
                isCustom = false
            )
        )
    }
}

enum class WallpaperPreset(val displayName: String) {
    PLAIN_CREAM("Warm Cream Paper"),
    FLORAL_LAVENDER("Pressed Lavender & Blossoms"),
    DREAMY_CLOUDS("Pastel Gingham & Clouds"),
    POLKA_DOTS("Pastel Polka Dots"),
    PASTEL_GINGHAM("Soft Gingham"),
    STARLIGHT("Dainty Starlight"),
    CUSTOM_LOCAL("Custom Local Wallpaper");

    companion object {
        fun fromString(value: String?): WallpaperPreset =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: PLAIN_CREAM
    }
}

enum class DisplayFontChoice(val displayName: String) {
    PLAYFAIR_DISPLAY("Playfair Display"),
    CORMORANT_GARAMOND("Cormorant Garamond"),
    LORA("Lora");

    companion object {
        fun fromString(value: String?): DisplayFontChoice =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: PLAYFAIR_DISPLAY
    }
}

enum class CursiveFontChoice(val displayName: String) {
    PACIFICO("Pacifico"),
    DANCING_SCRIPT("Dancing Script"),
    CAVEAT("Caveat");

    companion object {
        fun fromString(value: String?): CursiveFontChoice =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: DANCING_SCRIPT
    }
}

enum class BodyFontChoice(val displayName: String) {
    QUICKSAND("Quicksand"),
    NUNITO("Nunito"),
    PLUS_JAKARTA_SANS("Plus Jakarta Sans");

    companion object {
        fun fromString(value: String?): BodyFontChoice =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: QUICKSAND
    }
}

enum class RecoveryMethod(val label: String) {
    NONE("None"),
    QUESTION("Security Question"),
    KEY("Recovery Key");

    companion object {
        fun fromString(value: String?): RecoveryMethod =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: NONE
    }
}

data class SecuritySettings(
    val setupCompleted: Boolean = false,
    val lockEnabled: Boolean = false,
    val hasPin: Boolean = false,
    val pinLength: Int = 4,
    val hasPassword: Boolean = false,
    val biometricEnabled: Boolean = false,
    val recoveryMethod: RecoveryMethod = RecoveryMethod.NONE,
    val recoveryQuestion: String = "",
    val autoLockOnBackground: Boolean = true,
    val inactivityTimeoutSeconds: Int = 60
)

data class AppearanceSettings(
    val activePalette: DiaryThemePalette = DiaryThemePalette.DefaultPastel,
    val wallpaperPreset: WallpaperPreset = WallpaperPreset.PLAIN_CREAM,
    val customWallpaperFileName: String? = null,
    val wallpaperOpacity: Float = 0.35f,
    val displayFont: DisplayFontChoice = DisplayFontChoice.PLAYFAIR_DISPLAY,
    val cursiveFont: CursiveFontChoice = CursiveFontChoice.DANCING_SCRIPT,
    val bodyFont: BodyFontChoice = BodyFontChoice.QUICKSAND
)

data class StorageStats(
    val totalStorageBytes: Long = 0L,
    val entryCount: Int = 0,
    val imageCount: Int = 0,
    val videoCount: Int = 0,
    val imageBytes: Long = 0L,
    val videoBytes: Long = 0L,
    val otherDataBytes: Long = 0L,
    val tempCacheBytes: Long = 0L
)
