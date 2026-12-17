package com.example.data.repository

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.data.export.BackupInspectResult
import com.example.data.export.DiaryExportHelper
import com.example.data.export.ExportedArtifact
import com.example.data.local.DiaryDatabase
import com.example.data.local.DiaryEntityMapper
import com.example.data.local.PreferencesManager
import com.example.data.media.MediaStorageManager
import com.example.data.model.AppearanceSettings
import com.example.data.model.BodyFontChoice
import com.example.data.model.CursiveFontChoice
import com.example.data.model.DiaryEntry
import com.example.data.model.DiaryThemePalette
import com.example.data.model.DisplayFontChoice
import com.example.data.model.RecoveryMethod
import com.example.data.model.SecuritySettings
import com.example.data.model.StorageStats
import com.example.data.model.WallpaperPreset
import com.example.ui.theme.PastelThemeExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class DiaryRepository(private val context: Context) {

    private val database = DiaryDatabase.getInstance(context)
    private val diaryDao = database.diaryDao()
    private val themeDao = database.themeDao()
    val preferences = PreferencesManager(context)
    val mediaStorage = MediaStorageManager(context)
    val exportHelper = DiaryExportHelper(context, mediaStorage)

    val entriesFlow: Flow<List<DiaryEntry>> = diaryDao.observeAllEntries().map { list ->
        list.map { DiaryEntityMapper.toDomain(it) }
    }

    val customThemesFlow: Flow<List<DiaryThemePalette>> = themeDao.observeCustomThemes().map { list ->
        list.map { DiaryEntityMapper.toDomain(it) }
    }

    val appearanceFlow: Flow<AppearanceSettings> = preferences.appearanceFlow
    val securityFlow: Flow<SecuritySettings> = preferences.securityFlow

    fun observeEntry(id: Long): Flow<DiaryEntry?> = diaryDao.observeEntryById(id).map { entity ->
        entity?.let { DiaryEntityMapper.toDomain(it) }
    }

    suspend fun getEntry(id: Long): DiaryEntry? = diaryDao.getEntryById(id)?.let {
        DiaryEntityMapper.toDomain(it)
    }

    suspend fun saveEntry(entry: DiaryEntry): Long {
        val now = System.currentTimeMillis()
        val finalEntry = if (entry.id == 0L) {
            entry.copy(createdAt = now, updatedAt = now)
        } else {
            entry.copy(updatedAt = now)
        }
        return diaryDao.insertOrUpdate(DiaryEntityMapper.toEntity(finalEntry))
    }

    suspend fun toggleFavorite(id: Long, currentFavorite: Boolean) {
        diaryDao.setFavorite(id, !currentFavorite, System.currentTimeMillis())
    }

    suspend fun deleteEntry(entry: DiaryEntry) {
        diaryDao.deleteById(entry.id)
        mediaStorage.deleteMediaFiles(entry.media)
    }

    suspend fun deleteSelectedEntries(entries: List<DiaryEntry>) {
        if (entries.isEmpty()) return
        diaryDao.deleteByIds(entries.map { it.id })
        mediaStorage.deleteMediaFiles(entries.flatMap { it.media })
    }

    suspend fun saveCustomTheme(palette: DiaryThemePalette, activateImmediately: Boolean = true) {
        val custom = palette.copy(
            id = palette.id.ifBlank { "custom_${UUID.randomUUID().toString().take(8)}" },
            isCustom = true
        )
        themeDao.insertOrUpdate(DiaryEntityMapper.toEntity(custom))
        if (activateImmediately) {
            preferences.saveActivePalette(custom)
        }
    }

    suspend fun deleteCustomTheme(themeId: String) {
        themeDao.deleteById(themeId)
    }

    suspend fun setActivePalette(palette: DiaryThemePalette) {
        preferences.saveActivePalette(palette)
    }

    suspend fun setWallpaper(preset: WallpaperPreset, customFileName: String?, opacity: Float) {
        preferences.saveWallpaper(preset, customFileName, opacity)
    }

    suspend fun setFonts(
        displayFont: DisplayFontChoice,
        cursiveFont: CursiveFontChoice,
        bodyFont: BodyFontChoice
    ) {
        preferences.saveFonts(displayFont, cursiveFont, bodyFont)
    }

    suspend fun extractThemeFromImageUri(uri: Uri, name: String): DiaryThemePalette? = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input)
            } ?: return@withContext null
            val palette = PastelThemeExtractor.extractFromBitmap(bitmap, name)
            bitmap.recycle()
            palette
        }.getOrNull()
    }

    suspend fun computeStorageStats(): StorageStats {
        val all = diaryDao.getAllEntriesOnce().map { DiaryEntityMapper.toDomain(it) }
        return mediaStorage.computeStorageStats(all)
    }

    suspend fun exportEntryToPng(entry: DiaryEntry, appearance: AppearanceSettings): ExportedArtifact? {
        return exportHelper.exportEntryToPng(entry, appearance)
    }

    suspend fun exportEntryToPdf(entry: DiaryEntry, appearance: AppearanceSettings): ExportedArtifact? {
        return exportHelper.exportEntryToPdf(entry, appearance)
    }

    suspend fun exportEntriesJsonToUri(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val all = diaryDao.getAllEntriesOnce().map { DiaryEntityMapper.toDomain(it) }
            val json = exportHelper.exportEntriesToJson(all)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
            } ?: error("Unable to open destination file.")
            all.size
        }
    }

    suspend fun importEntriesJsonFromUri(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val text = context.contentResolver.openInputStream(uri)?.use {
                it.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("Unable to read selected file.")
            val validated = exportHelper.parseAndValidateEntriesJson(text).getOrThrow()
            var importedCount = 0
            validated.forEach { entry ->
                val existing = diaryDao.getEntryByUuid(entry.uuid)
                val toSave = if (existing != null) {
                    entry.copy(id = 0L, uuid = UUID.randomUUID().toString())
                } else {
                    entry
                }
                diaryDao.insertOrUpdate(DiaryEntityMapper.toEntity(toSave))
                importedCount++
            }
            importedCount
        }
    }

    suspend fun writeFullBackupToUri(
        uri: Uri,
        appearance: AppearanceSettings,
        password: String?
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val entries = diaryDao.getAllEntriesOnce().map { DiaryEntityMapper.toDomain(it) }
            val themes = themeDao.getCustomThemesOnce().map { DiaryEntityMapper.toDomain(it) }
            val archiveFile = exportHelper.createFullBackupArchive(entries, themes, appearance, password)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                archiveFile.inputStream().use { it.copyTo(out) }
            } ?: error("Unable to write backup to selected destination.")
            archiveFile
        }
    }

    suspend fun readAndInspectBackupUri(uri: Uri, password: String?): BackupInspectResult = withContext(Dispatchers.IO) {
        val bytes = runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }.getOrNull() ?: return@withContext BackupInspectResult.Invalid("Unable to read selected backup file.")
        exportHelper.inspectBackupArchive(bytes, password)
    }

    suspend fun inspectBackupBytes(bytes: ByteArray, password: String?): BackupInspectResult {
        return exportHelper.inspectBackupArchive(bytes, password)
    }

    suspend fun applyValidatedRestore(valid: BackupInspectResult.Valid) = withContext(Dispatchers.IO) {
        // Restore media files & wallpapers first
        valid.mediaFiles.forEach { (fileName, bytes) ->
            val safeName = File(fileName).name
            FileOutputStream(mediaStorage.getMediaFile(safeName)).use { it.write(bytes) }
        }
        valid.wallpaperFiles.forEach { (fileName, bytes) ->
            val safeName = File(fileName).name
            FileOutputStream(mediaStorage.getWallpaperFile(safeName)).use { it.write(bytes) }
        }

        // Replace diary entries and custom themes atomically
        diaryDao.deleteAll()
        diaryDao.insertAll(valid.entries.map { DiaryEntityMapper.toEntity(it.copy(id = 0L)) })

        themeDao.deleteAll()
        themeDao.insertAll(valid.customThemes.map { DiaryEntityMapper.toEntity(it) })

        valid.appearance?.let { app ->
            preferences.saveActivePalette(app.activePalette)
            preferences.saveWallpaper(app.wallpaperPreset, app.customWallpaperFileName, app.wallpaperOpacity)
            preferences.saveFonts(app.displayFont, app.cursiveFont, app.bodyFont)
        }
    }

    suspend fun deleteAllApplicationData() = withContext(Dispatchers.IO) {
        diaryDao.deleteAll()
        themeDao.deleteAll()
        mediaStorage.wipeAllMediaAndFiles()
        preferences.clearAllPreferences()
    }

    // Security passthroughs
    suspend fun configureInitialSecurity(
        pin: String?,
        password: String?,
        biometricEnabled: Boolean,
        recoveryMethod: RecoveryMethod,
        recoveryQuestion: String,
        recoverySecret: String?
    ) = preferences.configureInitialSecurity(
        pin, password, biometricEnabled, recoveryMethod, recoveryQuestion, recoverySecret
    )

    suspend fun skipInitialSecurity() = preferences.skipInitialSecuritySetup()
    suspend fun verifyPin(pin: String) = preferences.verifyPin(pin)
    suspend fun verifyPassword(password: String) = preferences.verifyPassword(password)
    suspend fun verifyAnyCredential(secret: String) = preferences.verifyAnyCredential(secret)
    suspend fun verifyRecoverySecret(secret: String) = preferences.verifyRecoverySecret(secret)
    suspend fun updatePin(newPin: String) = preferences.updatePin(newPin)
    suspend fun updatePassword(newPassword: String) = preferences.updatePassword(newPassword)
    suspend fun updateRecovery(method: RecoveryMethod, question: String, secret: String?) =
        preferences.updateRecovery(method, question, secret)
    suspend fun setBiometricEnabled(enabled: Boolean) = preferences.setBiometricEnabled(enabled)
    suspend fun setLockTimers(autoLockOnBackground: Boolean, inactivityTimeoutSeconds: Int) =
        preferences.setLockTimers(autoLockOnBackground, inactivityTimeoutSeconds)
    suspend fun disableLock() = preferences.disableLock()
}
