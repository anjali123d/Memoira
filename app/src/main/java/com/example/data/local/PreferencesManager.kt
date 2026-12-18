package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppearanceSettings
import com.example.data.model.BodyFontChoice
import com.example.data.model.CursiveFontChoice
import com.example.data.model.DiaryThemePalette
import com.example.data.model.DisplayFontChoice
import com.example.data.model.RecoveryMethod
import com.example.data.model.SecuritySettings
import com.example.data.model.WallpaperPreset
import com.example.data.security.CryptoSecurityHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.diaryPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "my_little_diary_prefs"
)

class PreferencesManager(private val context: Context) {

    private object Keys {
        val ACTIVE_THEME_ID = stringPreferencesKey("active_theme_id")
        val ACTIVE_THEME_NAME = stringPreferencesKey("active_theme_name")
        val SOFT_PINK_HEX = stringPreferencesKey("soft_pink_hex")
        val LAVENDER_HEX = stringPreferencesKey("lavender_hex")
        val CREAM_HEX = stringPreferencesKey("cream_hex")
        val PEACH_HEX = stringPreferencesKey("peach_hex")
        val SOFT_BROWN_HEX = stringPreferencesKey("soft_brown_hex")
        val DARK_TEXT_HEX = stringPreferencesKey("dark_text_hex")
        val ACTIVE_THEME_IS_CUSTOM = booleanPreferencesKey("active_theme_is_custom")

        val WALLPAPER_PRESET = stringPreferencesKey("wallpaper_preset")
        val CUSTOM_WALLPAPER_FILE = stringPreferencesKey("custom_wallpaper_file")
        val WALLPAPER_OPACITY = floatPreferencesKey("wallpaper_opacity")
        val DISPLAY_FONT = stringPreferencesKey("display_font")
        val CURSIVE_FONT = stringPreferencesKey("cursive_font")
        val BODY_FONT = stringPreferencesKey("body_font")

        val SECURITY_SETUP_COMPLETED = booleanPreferencesKey("security_setup_completed")
        val LOCK_ENABLED = booleanPreferencesKey("lock_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val PIN_LENGTH = intPreferencesKey("pin_length")
        val PASSWORD_HASH = stringPreferencesKey("password_hash")
        val PASSWORD_SALT = stringPreferencesKey("password_salt")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val RECOVERY_METHOD = stringPreferencesKey("recovery_method")
        val RECOVERY_QUESTION = stringPreferencesKey("recovery_question")
        val RECOVERY_SECRET_HASH = stringPreferencesKey("recovery_secret_hash")
        val RECOVERY_SECRET_SALT = stringPreferencesKey("recovery_secret_salt")
        val AUTO_LOCK_BACKGROUND = booleanPreferencesKey("auto_lock_background")
        val INACTIVITY_TIMEOUT_SEC = intPreferencesKey("inactivity_timeout_sec")
    }

    val appearanceFlow: Flow<AppearanceSettings> = context.diaryPreferencesDataStore.data.map { prefs ->
        val def = DiaryThemePalette.DefaultPastel
        val palette = DiaryThemePalette(
            id = prefs[Keys.ACTIVE_THEME_ID] ?: def.id,
            name = prefs[Keys.ACTIVE_THEME_NAME] ?: def.name,
            softPinkHex = prefs[Keys.SOFT_PINK_HEX] ?: def.softPinkHex,
            lavenderHex = prefs[Keys.LAVENDER_HEX] ?: def.lavenderHex,
            creamHex = prefs[Keys.CREAM_HEX] ?: def.creamHex,
            peachHex = prefs[Keys.PEACH_HEX] ?: def.peachHex,
            softBrownHex = prefs[Keys.SOFT_BROWN_HEX] ?: def.softBrownHex,
            darkTextHex = prefs[Keys.DARK_TEXT_HEX] ?: def.darkTextHex,
            isCustom = prefs[Keys.ACTIVE_THEME_IS_CUSTOM] ?: false
        )
        AppearanceSettings(
            activePalette = palette,
            wallpaperPreset = WallpaperPreset.fromString(prefs[Keys.WALLPAPER_PRESET]),
            customWallpaperFileName = prefs[Keys.CUSTOM_WALLPAPER_FILE]?.takeIf { it.isNotBlank() },
            wallpaperOpacity = (prefs[Keys.WALLPAPER_OPACITY] ?: 0.72f).coerceIn(0.15f, 1.0f),
            displayFont = DisplayFontChoice.fromString(prefs[Keys.DISPLAY_FONT]),
            cursiveFont = CursiveFontChoice.fromString(prefs[Keys.CURSIVE_FONT]),
            bodyFont = BodyFontChoice.fromString(prefs[Keys.BODY_FONT])
        )
    }

    val securityFlow: Flow<SecuritySettings> = context.diaryPreferencesDataStore.data.map { prefs ->
        SecuritySettings(
            setupCompleted = prefs[Keys.SECURITY_SETUP_COMPLETED] ?: false,
            lockEnabled = prefs[Keys.LOCK_ENABLED] ?: false,
            hasPin = !prefs[Keys.PIN_HASH].isNullOrBlank(),
            pinLength = prefs[Keys.PIN_LENGTH] ?: 4,
            hasPassword = !prefs[Keys.PASSWORD_HASH].isNullOrBlank(),
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            recoveryMethod = RecoveryMethod.fromString(prefs[Keys.RECOVERY_METHOD]),
            recoveryQuestion = prefs[Keys.RECOVERY_QUESTION] ?: "",
            autoLockOnBackground = prefs[Keys.AUTO_LOCK_BACKGROUND] ?: true,
            inactivityTimeoutSeconds = prefs[Keys.INACTIVITY_TIMEOUT_SEC] ?: 60
        )
    }

    suspend fun saveActivePalette(palette: DiaryThemePalette) {
        context.diaryPreferencesDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_THEME_ID] = palette.id
            prefs[Keys.ACTIVE_THEME_NAME] = palette.name
            prefs[Keys.SOFT_PINK_HEX] = palette.softPinkHex
            prefs[Keys.LAVENDER_HEX] = palette.lavenderHex
            prefs[Keys.CREAM_HEX] = palette.creamHex
            prefs[Keys.PEACH_HEX] = palette.peachHex
            prefs[Keys.SOFT_BROWN_HEX] = palette.softBrownHex
            prefs[Keys.DARK_TEXT_HEX] = palette.darkTextHex
            prefs[Keys.ACTIVE_THEME_IS_CUSTOM] = palette.isCustom
        }
    }

    suspend fun saveWallpaper(preset: WallpaperPreset, customFileName: String?, opacity: Float) {
        context.diaryPreferencesDataStore.edit { prefs ->
            prefs[Keys.WALLPAPER_PRESET] = preset.name
            if (customFileName != null) {
                prefs[Keys.CUSTOM_WALLPAPER_FILE] = customFileName
            } else if (preset != WallpaperPreset.CUSTOM_LOCAL) {
                // Keep previous custom file name stored or allow clearing explicitly
            }
            prefs[Keys.WALLPAPER_OPACITY] = opacity.coerceIn(0.15f, 1.0f)
        }
    }

    suspend fun saveFonts(
        displayFont: DisplayFontChoice,
        cursiveFont: CursiveFontChoice,
        bodyFont: BodyFontChoice
    ) {
        context.diaryPreferencesDataStore.edit { prefs ->
            prefs[Keys.DISPLAY_FONT] = displayFont.name
            prefs[Keys.CURSIVE_FONT] = cursiveFont.name
            prefs[Keys.BODY_FONT] = bodyFont.name
        }
    }

    suspend fun configureInitialSecurity(
        pin: String?,
        password: String?,
        biometricEnabled: Boolean,
        recoveryMethod: RecoveryMethod,
        recoveryQuestion: String,
        recoverySecret: String?
    ) {
        val pinHashed = pin?.takeIf { it.length == 4 || it.length == 6 }?.let { CryptoSecurityHelper.hashSecret(it) }
        val passHashed = password?.takeIf { it.isNotBlank() }?.let { CryptoSecurityHelper.hashSecret(it) }
        val recHashed = if (recoveryMethod != RecoveryMethod.NONE && !recoverySecret.isNullOrBlank()) {
            val normalized = if (recoveryMethod == RecoveryMethod.QUESTION) {
                CryptoSecurityHelper.normalizeRecoveryInput(recoverySecret)
            } else {
                recoverySecret.trim().uppercase()
            }
            CryptoSecurityHelper.hashSecret(normalized)
        } else null

        val shouldEnableLock = pinHashed != null || passHashed != null
        context.diaryPreferencesDataStore.edit { prefs ->
            prefs[Keys.SECURITY_SETUP_COMPLETED] = true
            prefs[Keys.LOCK_ENABLED] = shouldEnableLock
            if (pinHashed != null) {
                prefs[Keys.PIN_HASH] = pinHashed.hashBase64
                prefs[Keys.PIN_SALT] = pinHashed.saltBase64
                prefs[Keys.PIN_LENGTH] = pin.length
            } else {
                prefs.remove(Keys.PIN_HASH)
                prefs.remove(Keys.PIN_SALT)
            }
            if (passHashed != null) {
                prefs[Keys.PASSWORD_HASH] = passHashed.hashBase64
                prefs[Keys.PASSWORD_SALT] = passHashed.saltBase64
            } else {
                prefs.remove(Keys.PASSWORD_HASH)
                prefs.remove(Keys.PASSWORD_SALT)
            }
            prefs[Keys.BIOMETRIC_ENABLED] = shouldEnableLock && biometricEnabled
            prefs[Keys.RECOVERY_METHOD] = if (recHashed != null) recoveryMethod.name else RecoveryMethod.NONE.name
            prefs[Keys.RECOVERY_QUESTION] = if (recoveryMethod == RecoveryMethod.QUESTION && recHashed != null) recoveryQuestion.trim() else ""
            if (recHashed != null) {
                prefs[Keys.RECOVERY_SECRET_HASH] = recHashed.hashBase64
                prefs[Keys.RECOVERY_SECRET_SALT] = recHashed.saltBase64
            } else {
                prefs.remove(Keys.RECOVERY_SECRET_HASH)
                prefs.remove(Keys.RECOVERY_SECRET_SALT)
            }
        }
    }

    suspend fun skipInitialSecuritySetup() {
        context.diaryPreferencesDataStore.edit { prefs ->
            prefs[Keys.SECURITY_SETUP_COMPLETED] = true
            prefs[Keys.LOCK_ENABLED] = false
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        val prefs = context.diaryPreferencesDataStore.data.first()
        val hash = prefs[Keys.PIN_HASH] ?: return false
        val salt = prefs[Keys.PIN_SALT] ?: return false
        return CryptoSecurityHelper.verifySecret(pin, hash, salt)
    }

    suspend fun verifyPassword(password: String): Boolean {
        val prefs = context.diaryPreferencesDataStore.data.first()
        val hash = prefs[Keys.PASSWORD_HASH] ?: return false
        val salt = prefs[Keys.PASSWORD_SALT] ?: return false
        return CryptoSecurityHelper.verifySecret(password, hash, salt)
    }

    suspend fun verifyAnyCredential(secret: String): Boolean {
        return verifyPin(secret) || verifyPassword(secret)
    }

    suspend fun verifyRecoverySecret(secret: String): Boolean {
        val prefs = context.diaryPreferencesDataStore.data.first()
        val method = RecoveryMethod.fromString(prefs[Keys.RECOVERY_METHOD])
        val hash = prefs[Keys.RECOVERY_SECRET_HASH] ?: return false
        val salt = prefs[Keys.RECOVERY_SECRET_SALT] ?: return false
        val normalized = when (method) {
            RecoveryMethod.QUESTION -> CryptoSecurityHelper.normalizeRecoveryInput(secret)
            RecoveryMethod.KEY -> secret.trim().uppercase()
            RecoveryMethod.NONE -> return false
        }
        return CryptoSecurityHelper.verifySecret(normalized, hash, salt)
    }

    suspend fun updatePin(newPin: String) {
        val hashed = CryptoSecurityHelper.hashSecret(newPin)
        context.diaryPreferencesDataStore.edit { prefs ->
            prefs[Keys.PIN_HASH] = hashed.hashBase64
            prefs[Keys.PIN_SALT] = hashed.saltBase64
            prefs[Keys.PIN_LENGTH] = newPin.length
            prefs[Keys.LOCK_ENABLED] = true
            prefs[Keys.SECURITY_SETUP_COMPLETED] = true
        }
    }

    suspend fun updatePassword(newPassword: String) {
        val hashed = CryptoSecurityHelper.hashSecret(newPassword)
        context.diaryPreferencesDataStore.edit { prefs ->
            prefs[Keys.PASSWORD_HASH] = hashed.hashBase64
            prefs[Keys.PASSWORD_SALT] = hashed.saltBase64
            prefs[Keys.LOCK_ENABLED] = true
            prefs[Keys.SECURITY_SETUP_COMPLETED] = true
        }
    }

    suspend fun updateRecovery(method: RecoveryMethod, question: String, secret: String?) {
        val recHashed = if (method != RecoveryMethod.NONE && !secret.isNullOrBlank()) {
            val normalized = if (method == RecoveryMethod.QUESTION) {
                CryptoSecurityHelper.normalizeRecoveryInput(secret)
            } else {
                secret.trim().uppercase()
            }
            CryptoSecurityHelper.hashSecret(normalized)
        } else null

        context.diaryPreferencesDataStore.edit { prefs ->
            prefs[Keys.RECOVERY_METHOD] = if (recHashed != null) method.name else RecoveryMethod.NONE.name
            prefs[Keys.RECOVERY_QUESTION] = if (method == RecoveryMethod.QUESTION && recHashed != null) question.trim() else ""
            if (recHashed != null) {
                prefs[Keys.RECOVERY_SECRET_HASH] = recHashed.hashBase64
                prefs[Keys.RECOVERY_SECRET_SALT] = recHashed.saltBase64
            } else {
                prefs.remove(Keys.RECOVERY_SECRET_HASH)
                prefs.remove(Keys.RECOVERY_SECRET_SALT)
            }
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.diaryPreferencesDataStore.edit { prefs ->
            prefs[Keys.BIOMETRIC_ENABLED] = enabled
        }
    }

    suspend fun setLockTimers(autoLockOnBackground: Boolean, inactivityTimeoutSeconds: Int) {
        context.diaryPreferencesDataStore.edit { prefs ->
            prefs[Keys.AUTO_LOCK_BACKGROUND] = autoLockOnBackground
            prefs[Keys.INACTIVITY_TIMEOUT_SEC] = inactivityTimeoutSeconds
        }
    }

    suspend fun disableLock() {
        context.diaryPreferencesDataStore.edit { prefs ->
            prefs[Keys.LOCK_ENABLED] = false
            prefs[Keys.BIOMETRIC_ENABLED] = false
            prefs.remove(Keys.PIN_HASH)
            prefs.remove(Keys.PIN_SALT)
            prefs.remove(Keys.PASSWORD_HASH)
            prefs.remove(Keys.PASSWORD_SALT)
            prefs[Keys.RECOVERY_METHOD] = RecoveryMethod.NONE.name
            prefs[Keys.RECOVERY_QUESTION] = ""
            prefs.remove(Keys.RECOVERY_SECRET_HASH)
            prefs.remove(Keys.RECOVERY_SECRET_SALT)
        }
    }

    suspend fun clearAllPreferences() {
        context.diaryPreferencesDataStore.edit { prefs ->
            prefs.clear()
        }
    }
}
