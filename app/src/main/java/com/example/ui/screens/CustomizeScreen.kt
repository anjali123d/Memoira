package com.example.ui.screens

import android.graphics.Color as AndroidColor
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import com.example.data.model.AppearanceSettings
import com.example.data.model.BodyFontChoice
import com.example.data.model.CuratedImageTheme
import com.example.data.model.CursiveFontChoice
import com.example.data.model.DiaryThemePalette
import com.example.data.model.DisplayFontChoice
import com.example.data.model.RecoveryMethod
import com.example.data.model.SecuritySettings
import com.example.data.model.WallpaperPreset
import com.example.ui.components.BoutiqueCard
import com.example.ui.components.drawableResId
import com.example.ui.theme.LocalDiaryColors
import com.example.ui.theme.LocalDiaryFonts
import com.example.ui.theme.PastelThemeExtractor
import com.example.ui.theme.toFontFamily
import kotlinx.coroutines.launch
import java.util.UUID

private enum class ColorSlot(val label: String) {
    SOFT_PINK("Soft Pink"),
    LAVENDER("Lavender"),
    CREAM("Cream"),
    PEACH("Peach"),
    SOFT_BROWN("Soft Brown"),
    DARK_TEXT("Dark Text")
}

private enum class SecurityActionType {
    CHANGE_PIN,
    CHANGE_PASSWORD,
    CHANGE_RECOVERY,
    TOGGLE_BIOMETRIC,
    DISABLE_LOCK
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomizeScreen(
    appearance: AppearanceSettings,
    customThemes: List<DiaryThemePalette>,
    security: SecuritySettings,
    onApplyPalette: (DiaryThemePalette) -> Unit,
    onApplyThemeWithWallpaper: (DiaryThemePalette, WallpaperPreset) -> Unit,
    onSaveCustomPalette: (DiaryThemePalette) -> Unit,
    onDeleteCustomPalette: (String) -> Unit,
    onExtractThemeFromImage: (Uri, String, (DiaryThemePalette) -> Unit) -> Unit,
    onSelectWallpaper: (WallpaperPreset, Float) -> Unit,
    onImportCustomWallpaper: (Uri) -> Unit,
    onSelectFonts: (DisplayFontChoice, CursiveFontChoice, BodyFontChoice) -> Unit,
    onLockNow: () -> Unit,
    onVerifyCredential: suspend (String) -> Boolean,
    onUpdatePin: suspend (String) -> Unit,
    onUpdatePassword: suspend (String) -> Unit,
    onUpdateRecovery: suspend (RecoveryMethod, String, String?) -> Unit,
    onSetBiometricEnabled: suspend (Boolean) -> Unit,
    onSetLockTimers: suspend (Boolean, Int) -> Unit,
    onDisableLock: suspend () -> Unit,
    onGenerateRecoveryKey: () -> String
) {
    val diaryColors = LocalDiaryColors.current
    val fonts = LocalDiaryFonts.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bioAvailable = remember { canUseBiometrics(context) }

    var draftPalette by remember(appearance.activePalette) {
        mutableStateOf(appearance.activePalette)
    }
    var customThemeName by remember(appearance.activePalette) {
        mutableStateOf(
            if (appearance.activePalette.isCustom) appearance.activePalette.name else "My Custom Pastel"
        )
    }
    var editingSlot by remember { mutableStateOf<ColorSlot?>(null) }

    var pendingSecurityAction by remember { mutableStateOf<SecurityActionType?>(null) }
    var credentialVerifiedForAction by remember { mutableStateOf<SecurityActionType?>(null) }
    var pendingBioTarget by remember { mutableStateOf(false) }

    val imageThemePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onExtractThemeFromImage(uri, "Photo Pastel") { extracted ->
                draftPalette = extracted
                customThemeName = extracted.name
                onApplyPalette(extracted)
            }
        }
    }

    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onImportCustomWallpaper(uri)
        }
    }

    val contrastRatio = remember(draftPalette) { PastelThemeExtractor.minContrastRatio(draftPalette) }
    val contrastPass = contrastRatio >= 4.5

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                BoutiqueCard {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        diaryColors.softPink.copy(alpha = 0.45f),
                                        diaryColors.lavender.copy(alpha = 0.35f),
                                        diaryColors.peach.copy(alpha = 0.35f)
                                    )
                                )
                            )
                            .padding(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Aesthetic Studio",
                                fontFamily = fonts.cursive,
                                fontSize = 32.sp,
                                color = diaryColors.darkText
                            )
                            Text(
                                text = "Curated image themes, live wallpaper softness, custom pastel palettes, fonts & privacy lock.",
                                style = MaterialTheme.typography.bodySmall,
                                color = diaryColors.softBrown
                            )
                        }
                    }
                }
            }

            // 1. Themes & Image-to-Theme Extraction
            item {
                BoutiqueCard {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.ColorLens, contentDescription = null, tint = diaryColors.softBrown)
                            Text("Themes & Palette Customizer", style = MaterialTheme.typography.titleLarge, color = diaryColors.darkText)
                        }

                        // Curated Image Themes (Theme + Matching Wallpaper)
                        Text("Curated Image Themes (Theme + Wallpaper)", style = MaterialTheme.typography.labelLarge, color = diaryColors.softBrown)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            DiaryThemePalette.CuratedImageThemes.forEach { curated ->
                                CuratedImageThemeCard(
                                    theme = curated,
                                    selected = appearance.activePalette.id == curated.palette.id &&
                                        appearance.wallpaperPreset == curated.wallpaper,
                                    onClick = {
                                        draftPalette = curated.palette
                                        customThemeName = curated.palette.name
                                        onApplyThemeWithWallpaper(curated.palette, curated.wallpaper)
                                    }
                                )
                            }
                        }

                        // Built-in & Saved Themes
                        Text("Classic Pastel Presets", style = MaterialTheme.typography.labelLarge, color = diaryColors.softBrown)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DiaryThemePalette.BuiltInPresets.forEach { preset ->
                                ThemePresetChip(
                                    palette = preset,
                                    selected = appearance.activePalette.id == preset.id,
                                    onSelect = {
                                        draftPalette = preset
                                        onApplyPalette(preset)
                                    },
                                    onDelete = null
                                )
                            }
                        }

                        if (customThemes.isNotEmpty()) {
                            Text("Saved Custom Themes", style = MaterialTheme.typography.labelLarge, color = diaryColors.softBrown)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                customThemes.forEach { saved ->
                                    ThemePresetChip(
                                        palette = saved,
                                        selected = appearance.activePalette.id == saved.id,
                                        onSelect = {
                                            draftPalette = saved
                                            customThemeName = saved.name
                                            onApplyPalette(saved)
                                        },
                                        onDelete = { onDeleteCustomPalette(saved.id) }
                                    )
                                }
                            }
                        }

                        // Image-to-Theme Extraction
                        OutlinedButton(
                            onClick = {
                                imageThemePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("extract_theme_button")
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Extract Pastel Theme from Image")
                        }

                        // Individual Color Slots
                        Text("Customize Every Colour (Tap to Edit)", style = MaterialTheme.typography.labelLarge, color = diaryColors.softBrown)
                        val slots = listOf(
                            ColorSlot.SOFT_PINK to draftPalette.softPinkHex,
                            ColorSlot.LAVENDER to draftPalette.lavenderHex,
                            ColorSlot.CREAM to draftPalette.creamHex,
                            ColorSlot.PEACH to draftPalette.peachHex,
                            ColorSlot.SOFT_BROWN to draftPalette.softBrownHex,
                            ColorSlot.DARK_TEXT to draftPalette.darkTextHex
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            slots.forEach { (slot, hex) ->
                                val color = Color(PastelThemeExtractor.parseHexColor(hex, 0xFFF6DCE5.toInt()))
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = diaryColors.cream,
                                    shadowElevation = 1.dp,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(16.dp))
                                        .border(1.dp, diaryColors.softBrown.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                                        .clickable { editingSlot = slot }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(color)
                                                .border(1.dp, diaryColors.softBrown.copy(alpha = 0.4f), CircleShape)
                                        )
                                        Column {
                                            Text(slot.label, style = MaterialTheme.typography.labelMedium, color = diaryColors.darkText)
                                            Text(hex, style = MaterialTheme.typography.labelSmall, color = diaryColors.softBrown)
                                        }
                                    }
                                }
                            }
                        }

                        // WCAG AA Readability Status
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (contrastPass) diaryColors.lavender.copy(alpha = 0.55f) else MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = PastelThemeExtractor.formatContrastBadge(contrastRatio),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (contrastPass) diaryColors.darkText else MaterialTheme.colorScheme.onErrorContainer
                                )
                                if (!contrastPass) {
                                    TextButton(onClick = {
                                        val cream = PastelThemeExtractor.parseHexColor(draftPalette.creamHex, 0xFFFFF8EF.toInt())
                                        val pink = PastelThemeExtractor.parseHexColor(draftPalette.softPinkHex, 0xFFF6DCE5.toInt())
                                        val lav = PastelThemeExtractor.parseHexColor(draftPalette.lavenderHex, 0xFFE8DFF5.toInt())
                                        val peach = PastelThemeExtractor.parseHexColor(draftPalette.peachHex, 0xFFF8E4D5.toInt())
                                        val dark = PastelThemeExtractor.parseHexColor(draftPalette.darkTextHex, 0xFF51434A.toInt())
                                        val fixed = PastelThemeExtractor.enforceWcagAaText(dark, cream, pink, lav, peach)
                                        val updated = draftPalette.copy(darkTextHex = PastelThemeExtractor.toHexString(fixed))
                                        draftPalette = updated
                                        onApplyPalette(updated)
                                    }) {
                                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Auto-Fix")
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = customThemeName,
                                onValueChange = { customThemeName = it },
                                label = { Text("Theme Name") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val toSave = draftPalette.copy(
                                        id = "custom_${UUID.randomUUID().toString().take(8)}",
                                        name = customThemeName.trim().ifBlank { "Custom Pastel" },
                                        isCustom = true
                                    )
                                    draftPalette = toSave
                                    onSaveCustomPalette(toSave)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = diaryColors.softPink,
                                    contentColor = diaryColors.darkText
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.height(52.dp).testTag("save_custom_theme_button")
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save")
                            }
                        }
                    }
                }
            }

            // 2. Wallpapers
            item {
                BoutiqueCard {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Wallpaper, contentDescription = null, tint = diaryColors.softBrown)
                            Text("Diary Wallpapers", style = MaterialTheme.typography.titleLarge, color = diaryColors.darkText)
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            WallpaperPreset.entries.forEach { preset ->
                                if (preset == WallpaperPreset.CUSTOM_LOCAL && appearance.customWallpaperFileName == null) {
                                    return@forEach
                                }
                                FilterChip(
                                    selected = appearance.wallpaperPreset == preset,
                                    onClick = { onSelectWallpaper(preset, appearance.wallpaperOpacity) },
                                    label = { Text(preset.displayName) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = diaryColors.lavender)
                                )
                            }
                        }

                        Text(
                            text = "Wallpaper Visibility (${(appearance.wallpaperOpacity * 100).toInt()}%)",
                            style = MaterialTheme.typography.labelLarge,
                            color = diaryColors.softBrown
                        )
                        Slider(
                            value = appearance.wallpaperOpacity.coerceIn(0.15f, 1.0f),
                            onValueChange = { op -> onSelectWallpaper(appearance.wallpaperPreset, op) },
                            valueRange = 0.15f..1.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = diaryColors.softBrown,
                                activeTrackColor = diaryColors.softPink
                            )
                        )

                        OutlinedButton(
                            onClick = {
                                wallpaperPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("upload_wallpaper_button")
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Upload Local Wallpaper Image")
                        }
                    }
                }
            }

            // 3. Offline Font Pairings
            item {
                BoutiqueCard {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.FontDownload, contentDescription = null, tint = diaryColors.softBrown)
                            Text("Offline Typography", style = MaterialTheme.typography.titleLarge, color = diaryColors.darkText)
                        }

                        // Preview
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = diaryColors.softPink.copy(alpha = 0.35f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "Wednesday Reflections",
                                    fontFamily = appearance.displayFont.toFontFamily(),
                                    fontSize = 22.sp,
                                    color = diaryColors.darkText
                                )
                                Text(
                                    text = "sweet little moments...",
                                    fontFamily = appearance.cursiveFont.toFontFamily(),
                                    fontSize = 20.sp,
                                    color = diaryColors.softBrown
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "A calm, readable body font makes writing and rereading your memories effortless.",
                                    fontFamily = appearance.bodyFont.toFontFamily(),
                                    fontSize = 14.sp,
                                    color = diaryColors.darkText
                                )
                            }
                        }

                        Text("Display Serif Font", style = MaterialTheme.typography.labelLarge, color = diaryColors.softBrown)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DisplayFontChoice.entries.forEach { d ->
                                FilterChip(
                                    selected = appearance.displayFont == d,
                                    onClick = { onSelectFonts(d, appearance.cursiveFont, appearance.bodyFont) },
                                    label = { Text(d.displayName, fontFamily = d.toFontFamily()) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = diaryColors.softPink)
                                )
                            }
                        }

                        Text("Cursive / Handwriting Font", style = MaterialTheme.typography.labelLarge, color = diaryColors.softBrown)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CursiveFontChoice.entries.forEach { c ->
                                FilterChip(
                                    selected = appearance.cursiveFont == c,
                                    onClick = { onSelectFonts(appearance.displayFont, c, appearance.bodyFont) },
                                    label = { Text(c.displayName, fontFamily = c.toFontFamily()) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = diaryColors.lavender)
                                )
                            }
                        }

                        Text("Body Font", style = MaterialTheme.typography.labelLarge, color = diaryColors.softBrown)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BodyFontChoice.entries.forEach { b ->
                                FilterChip(
                                    selected = appearance.bodyFont == b,
                                    onClick = { onSelectFonts(appearance.displayFont, appearance.cursiveFont, b) },
                                    label = { Text(b.displayName, fontFamily = b.toFontFamily()) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = diaryColors.peach)
                                )
                            }
                        }
                    }
                }
            }

            // 4. Privacy & App Lock Controls
            item {
                BoutiqueCard {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = diaryColors.softBrown)
                            Text("Privacy & App Lock", style = MaterialTheme.typography.titleLarge, color = diaryColors.darkText)
                        }

                        if (security.lockEnabled) {
                            Button(
                                onClick = onLockNow,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = diaryColors.softPink,
                                    contentColor = diaryColors.darkText
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Lock Diary Now")
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Auto-lock on background", style = MaterialTheme.typography.bodyMedium, color = diaryColors.darkText)
                                Switch(
                                    checked = security.autoLockOnBackground,
                                    onCheckedChange = { checked ->
                                        scope.launch { onSetLockTimers(checked, security.inactivityTimeoutSeconds) }
                                    }
                                )
                            }

                            Text("Inactivity Auto-Lock Timer", style = MaterialTheme.typography.labelLarge, color = diaryColors.softBrown)
                            val timeoutOptions = listOf(0 to "Off", 30 to "30s", 60 to "1 min", 300 to "5 min", 600 to "10 min")
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                timeoutOptions.forEach { (sec, label) ->
                                    FilterChip(
                                        selected = security.inactivityTimeoutSeconds == sec,
                                        onClick = {
                                            scope.launch { onSetLockTimers(security.autoLockOnBackground, sec) }
                                        },
                                        label = { Text(label) },
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = diaryColors.lavender)
                                    )
                                }
                            }

                            if (bioAvailable) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = diaryColors.softBrown)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Biometric Unlock", style = MaterialTheme.typography.bodyMedium, color = diaryColors.darkText)
                                    }
                                    Switch(
                                        checked = security.biometricEnabled,
                                        onCheckedChange = { target ->
                                            pendingBioTarget = target
                                            pendingSecurityAction = SecurityActionType.TOGGLE_BIOMETRIC
                                        }
                                    )
                                }
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { pendingSecurityAction = SecurityActionType.CHANGE_PIN },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text(if (security.hasPin) "Change PIN" else "Set PIN")
                                }
                                OutlinedButton(
                                    onClick = { pendingSecurityAction = SecurityActionType.CHANGE_PASSWORD },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text(if (security.hasPassword) "Change Password" else "Set Password")
                                }
                            }

                            OutlinedButton(
                                onClick = { pendingSecurityAction = SecurityActionType.CHANGE_RECOVERY },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Update Recovery Method (${security.recoveryMethod.label})")
                            }

                            TextButton(
                                onClick = { pendingSecurityAction = SecurityActionType.DISABLE_LOCK },
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Disable App Lock", color = MaterialTheme.colorScheme.error)
                            }
                        } else {
                            Text(
                                text = "App lock is currently off. Add a PIN or master password to protect your diary.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = diaryColors.softBrown
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { credentialVerifiedForAction = SecurityActionType.CHANGE_PIN },
                                    colors = ButtonDefaults.buttonColors(containerColor = diaryColors.softPink, contentColor = diaryColors.darkText),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) { Text("Set Up PIN") }
                                OutlinedButton(
                                    onClick = { credentialVerifiedForAction = SecurityActionType.CHANGE_PASSWORD },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) { Text("Set Password") }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    // Color Picker Dialog
    editingSlot?.let { slot ->
        val currentHex = when (slot) {
            ColorSlot.SOFT_PINK -> draftPalette.softPinkHex
            ColorSlot.LAVENDER -> draftPalette.lavenderHex
            ColorSlot.CREAM -> draftPalette.creamHex
            ColorSlot.PEACH -> draftPalette.peachHex
            ColorSlot.SOFT_BROWN -> draftPalette.softBrownHex
            ColorSlot.DARK_TEXT -> draftPalette.darkTextHex
        }
        HslColorPickerDialog(
            title = "Customize ${slot.label}",
            initialHex = currentHex,
            onDismiss = { editingSlot = null },
            onConfirm = { newHex ->
                val updated = when (slot) {
                    ColorSlot.SOFT_PINK -> draftPalette.copy(softPinkHex = newHex)
                    ColorSlot.LAVENDER -> draftPalette.copy(lavenderHex = newHex)
                    ColorSlot.CREAM -> draftPalette.copy(creamHex = newHex)
                    ColorSlot.PEACH -> draftPalette.copy(peachHex = newHex)
                    ColorSlot.SOFT_BROWN -> draftPalette.copy(softBrownHex = newHex)
                    ColorSlot.DARK_TEXT -> draftPalette.copy(darkTextHex = newHex)
                }
                draftPalette = updated
                onApplyPalette(updated)
                editingSlot = null
            }
        )
    }

    // Credential Verification Gate for Security Settings Changes
    pendingSecurityAction?.let { action ->
        var currentSecret by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { pendingSecurityAction = null },
            title = { Text("Verify Current Lock") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter your current PIN or Master Password to continue.")
                    OutlinedTextField(
                        value = currentSecret,
                        onValueChange = { currentSecret = it; error = null },
                        label = { Text("Current PIN or Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (error != null) {
                        Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        val ok = onVerifyCredential(currentSecret)
                        if (!ok) {
                            error = "Incorrect PIN or password."
                        } else {
                            pendingSecurityAction = null
                            when (action) {
                                SecurityActionType.TOGGLE_BIOMETRIC -> {
                                    onSetBiometricEnabled(pendingBioTarget)
                                    Toast.makeText(context, "Biometric setting updated", Toast.LENGTH_SHORT).show()
                                }
                                SecurityActionType.DISABLE_LOCK -> {
                                    onDisableLock()
                                    Toast.makeText(context, "App lock disabled", Toast.LENGTH_SHORT).show()
                                }
                                else -> credentialVerifiedForAction = action
                            }
                        }
                    }
                }) { Text("Verify") }
            },
            dismissButton = {
                TextButton(onClick = { pendingSecurityAction = null }) { Text("Cancel") }
            }
        )
    }

    // Verified Security Update Dialogs
    credentialVerifiedForAction?.let { action ->
        when (action) {
            SecurityActionType.CHANGE_PIN -> {
                var newPin by remember { mutableStateOf("") }
                var pinLen by remember { mutableStateOf(4) }
                var err by remember { mutableStateOf<String?>(null) }
                AlertDialog(
                    onDismissRequest = { credentialVerifiedForAction = null },
                    title = { Text("Set New PIN") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(4, 6).forEach { len ->
                                    FilterChip(
                                        selected = pinLen == len,
                                        onClick = { pinLen = len; newPin = newPin.take(len) },
                                        label = { Text("$len digits") }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = newPin,
                                onValueChange = { v -> if (v.all { it.isDigit() } && v.length <= pinLen) newPin = v },
                                label = { Text("New $pinLen-Digit PIN") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (err != null) Text(err.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                    },
                    confirmButton = {
                        Button(onClick = {
                            if (newPin.length != pinLen) {
                                err = "Please enter $pinLen digits."
                            } else {
                                scope.launch {
                                    onUpdatePin(newPin)
                                    credentialVerifiedForAction = null
                                    Toast.makeText(context, "PIN updated", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }) { Text("Save PIN") }
                    },
                    dismissButton = { TextButton(onClick = { credentialVerifiedForAction = null }) { Text("Cancel") } }
                )
            }
            SecurityActionType.CHANGE_PASSWORD -> {
                var newPass by remember { mutableStateOf("") }
                var err by remember { mutableStateOf<String?>(null) }
                AlertDialog(
                    onDismissRequest = { credentialVerifiedForAction = null },
                    title = { Text("Set Master Password") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = newPass,
                                onValueChange = { newPass = it; err = null },
                                label = { Text("New Master Password (min 4 chars)") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (err != null) Text(err.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                    },
                    confirmButton = {
                        Button(onClick = {
                            if (newPass.length < 4) {
                                err = "Password must be at least 4 characters."
                            } else {
                                scope.launch {
                                    onUpdatePassword(newPass)
                                    credentialVerifiedForAction = null
                                    Toast.makeText(context, "Master password updated", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }) { Text("Save") }
                    },
                    dismissButton = { TextButton(onClick = { credentialVerifiedForAction = null }) { Text("Cancel") } }
                )
            }
            SecurityActionType.CHANGE_RECOVERY -> {
                var method by remember { mutableStateOf(RecoveryMethod.KEY) }
                var question by remember { mutableStateOf(security.recoveryQuestion.ifBlank { "What is my comfort place?" }) }
                var answer by remember { mutableStateOf("") }
                var genKey by remember { mutableStateOf(onGenerateRecoveryKey()) }
                AlertDialog(
                    onDismissRequest = { credentialVerifiedForAction = null },
                    title = { Text("Update Recovery Method") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                RecoveryMethod.entries.forEach { m ->
                                    FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m.label) })
                                }
                            }
                            if (method == RecoveryMethod.QUESTION) {
                                OutlinedTextField(value = question, onValueChange = { question = it }, label = { Text("Question") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = answer, onValueChange = { answer = it }, label = { Text("Answer") }, modifier = Modifier.fillMaxWidth())
                            } else if (method == RecoveryMethod.KEY) {
                                Text("Save this new recovery key:\n$genKey", style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    },
                    confirmButton = {
                        Button(onClick = {
                            scope.launch {
                                val secret = when (method) {
                                    RecoveryMethod.KEY -> genKey
                                    RecoveryMethod.QUESTION -> answer
                                    RecoveryMethod.NONE -> null
                                }
                                onUpdateRecovery(method, question, secret)
                                credentialVerifiedForAction = null
                                Toast.makeText(context, "Recovery method updated", Toast.LENGTH_SHORT).show()
                            }
                        }) { Text("Save") }
                    },
                    dismissButton = { TextButton(onClick = { credentialVerifiedForAction = null }) { Text("Cancel") } }
                )
            }
            else -> credentialVerifiedForAction = null
        }
    }
}

@Composable
private fun CuratedImageThemeCard(
    theme: CuratedImageTheme,
    selected: Boolean,
    onClick: () -> Unit
) {
    val diaryColors = LocalDiaryColors.current
    val drawableRes = theme.wallpaper.drawableResId()
    val pink = Color(PastelThemeExtractor.parseHexColor(theme.palette.softPinkHex, 0xFFF6DCE5.toInt()))
    val lav = Color(PastelThemeExtractor.parseHexColor(theme.palette.lavenderHex, 0xFFE8DFF5.toInt()))
    val peach = Color(PastelThemeExtractor.parseHexColor(theme.palette.peachHex, 0xFFF8E4D5.toInt()))
    val darkText = Color(PastelThemeExtractor.parseHexColor(theme.palette.darkTextHex, 0xFF51434A.toInt()))

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (selected) pink.copy(alpha = 0.6f) else diaryColors.cream,
        shadowElevation = if (selected) 5.dp else 2.dp,
        modifier = Modifier
            .width(134.dp)
            .clip(RoundedCornerShape(20.dp))
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) diaryColors.softBrown else diaryColors.softPink.copy(alpha = 0.8f),
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
            .testTag("curated_theme_${theme.palette.id}")
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(pink.copy(alpha = 0.4f))
            ) {
                if (drawableRes != null) {
                    Image(
                        painter = painterResource(id = drawableRes),
                        contentDescription = theme.palette.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(diaryColors.cream.copy(alpha = 0.92f))
                            .border(1.dp, diaryColors.softBrown, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = "Active theme",
                            tint = diaryColors.softBrown,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(diaryColors.cream.copy(alpha = 0.9f))
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(pink, lav, peach, darkText).forEach { swatch ->
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(swatch)
                        )
                    }
                }
            }
            Text(
                text = theme.palette.name,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = diaryColors.darkText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = theme.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = diaryColors.softBrown,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ThemePresetChip(
    palette: DiaryThemePalette,
    selected: Boolean,
    onSelect: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val diaryColors = LocalDiaryColors.current
    val pink = Color(PastelThemeExtractor.parseHexColor(palette.softPinkHex, 0xFFF6DCE5.toInt()))
    val lav = Color(PastelThemeExtractor.parseHexColor(palette.lavenderHex, 0xFFE8DFF5.toInt()))
    val peach = Color(PastelThemeExtractor.parseHexColor(palette.peachHex, 0xFFF8E4D5.toInt()))

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) diaryColors.softPink.copy(alpha = 0.7f) else diaryColors.cream,
        shadowElevation = 2.dp,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) diaryColors.softBrown else diaryColors.softPink,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onSelect)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                listOf(pink, lav, peach).forEach { c ->
                    Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(c))
                }
            }
            Text(palette.name, style = MaterialTheme.typography.labelLarge, color = diaryColors.darkText)
            if (selected) {
                Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = diaryColors.softBrown, modifier = Modifier.size(16.dp))
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete theme", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun HslColorPickerDialog(
    title: String,
    initialHex: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val initialColor = remember(initialHex) {
        PastelThemeExtractor.parseHexColor(initialHex, 0xFFF6DCE5.toInt())
    }
    val initialHsl = remember(initialColor) {
        FloatArray(3).also { ColorUtils.colorToHSL(initialColor, it) }
    }

    var hue by remember { mutableFloatStateOf(initialHsl[0]) }
    var sat by remember { mutableFloatStateOf(initialHsl[1]) }
    var light by remember { mutableFloatStateOf(initialHsl[2]) }
    var hexInput by remember { mutableStateOf(initialHex) }

    val previewInt = ColorUtils.HSLToColor(floatArrayOf(hue, sat, light))
    val previewHex = PastelThemeExtractor.toHexString(previewInt)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(previewInt))
                        .border(1.dp, Color.Gray.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = previewHex,
                        fontWeight = FontWeight.Bold,
                        color = if (light > 0.55f) Color(0xFF3A2F35) else Color.White
                    )
                }

                Text("Hue (${hue.toInt()}°)", style = MaterialTheme.typography.labelMedium)
                Slider(value = hue, onValueChange = { hue = it; hexInput = PastelThemeExtractor.toHexString(ColorUtils.HSLToColor(floatArrayOf(hue, sat, light))) }, valueRange = 0f..360f)

                Text("Saturation (${(sat * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium)
                Slider(value = sat, onValueChange = { sat = it; hexInput = PastelThemeExtractor.toHexString(ColorUtils.HSLToColor(floatArrayOf(hue, sat, light))) }, valueRange = 0f..1f)

                Text("Lightness (${(light * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium)
                Slider(value = light, onValueChange = { light = it; hexInput = PastelThemeExtractor.toHexString(ColorUtils.HSLToColor(floatArrayOf(hue, sat, light))) }, valueRange = 0.08f..0.99f)

                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { input ->
                        hexInput = input
                        if (input.matches(Regex("^#[0-9A-Fa-f]{6}$"))) {
                            val parsed = AndroidColor.parseColor(input)
                            val hsl = FloatArray(3)
                            ColorUtils.colorToHSL(parsed, hsl)
                            hue = hsl[0]; sat = hsl[1]; light = hsl[2]
                        }
                    },
                    label = { Text("Hex Code (#RRGGBB)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(previewHex) }) { Text("Apply") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
