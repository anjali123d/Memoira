package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.export.BackupInspectResult
import com.example.data.export.ExportedArtifact
import com.example.data.model.AppearanceSettings
import com.example.data.model.BodyFontChoice
import com.example.data.model.CursiveFontChoice
import com.example.data.model.DiaryEntry
import com.example.data.model.DiaryMediaItem
import com.example.data.model.DiaryThemePalette
import com.example.data.model.DisplayFontChoice
import com.example.data.model.MoodOption
import com.example.data.model.PaperStyle
import com.example.data.model.RecoveryMethod
import com.example.data.model.SecuritySettings
import com.example.data.model.StorageStats
import com.example.data.model.WallpaperPreset
import com.example.data.repository.DiaryRepository
import com.example.data.security.CryptoSecurityHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.Calendar

data class DiaryFilterState(
    val searchQuery: String = "",
    val favoritesOnly: Boolean = false,
    val selectedMood: MoodOption? = null,
    val selectedCategory: String? = null,
    val selectedTag: String? = null
)

class DiaryViewModel(application: Application) : AndroidViewModel(application) {

    val repository = DiaryRepository(application.applicationContext)

    val entries: StateFlow<List<DiaryEntry>> = repository.entriesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val customThemes: StateFlow<List<DiaryThemePalette>> = repository.customThemesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val appearance: StateFlow<AppearanceSettings> = repository.appearanceFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppearanceSettings())

    val security: StateFlow<SecuritySettings> = repository.securityFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, SecuritySettings())

    private val _filterState = MutableStateFlow(DiaryFilterState())
    val filterState: StateFlow<DiaryFilterState> = _filterState.asStateFlow()

    val filteredEntries: StateFlow<List<DiaryEntry>> = combine(entries, _filterState) { list, filter ->
        list.filter { entry ->
            val matchesQuery = filter.searchQuery.isBlank() ||
                entry.title.contains(filter.searchQuery, ignoreCase = true) ||
                entry.content.contains(filter.searchQuery, ignoreCase = true) ||
                entry.tags.any { it.contains(filter.searchQuery, ignoreCase = true) }
            val matchesFav = !filter.favoritesOnly || entry.isFavorite
            val matchesMood = filter.selectedMood == null || entry.mood == filter.selectedMood
            val matchesCat = filter.selectedCategory == null || entry.category.equals(filter.selectedCategory, ignoreCase = true)
            val matchesTag = filter.selectedTag == null || entry.tags.any { it.equals(filter.selectedTag, ignoreCase = true) }
            matchesQuery && matchesFav && matchesMood && matchesCat && matchesTag
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _isLocked = MutableStateFlow(true)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _securityInitialized = MutableStateFlow(false)
    val securityInitialized: StateFlow<Boolean> = _securityInitialized.asStateFlow()

    private val _inBackgroundCurtain = MutableStateFlow(false)
    val inBackgroundCurtain: StateFlow<Boolean> = _inBackgroundCurtain.asStateFlow()

    private val _storageStats = MutableStateFlow(StorageStats())
    val storageStats: StateFlow<StorageStats> = _storageStats.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _lastExportedArtifact = MutableStateFlow<ExportedArtifact?>(null)
    val lastExportedArtifact: StateFlow<ExportedArtifact?> = _lastExportedArtifact.asStateFlow()

    private val _lastActivityMillis = MutableStateFlow(System.currentTimeMillis())

    init {
        viewModelScope.launch {
            val initialSec = repository.securityFlow.first()
            _isLocked.value = initialSec.lockEnabled
            _securityInitialized.value = true
            refreshStorageStats()
        }
    }

    fun recordUserActivity() {
        _lastActivityMillis.value = System.currentTimeMillis()
    }

    fun checkInactivityLock() {
        val sec = security.value
        if (!sec.lockEnabled || _isLocked.value || sec.inactivityTimeoutSeconds <= 0) return
        val elapsedSec = (System.currentTimeMillis() - _lastActivityMillis.value) / 1000L
        if (elapsedSec >= sec.inactivityTimeoutSeconds) {
            _isLocked.value = true
        }
    }

    fun onAppPausedOrBackgrounded() {
        val sec = security.value
        if (sec.lockEnabled) {
            _inBackgroundCurtain.value = true
            if (sec.autoLockOnBackground) {
                _isLocked.value = true
            }
        }
    }

    fun onAppResumed() {
        _inBackgroundCurtain.value = false
        recordUserActivity()
    }

    fun lockNow() {
        if (security.value.lockEnabled) {
            _isLocked.value = true
        }
    }

    fun unlockWithBiometricSuccess() {
        _isLocked.value = false
        recordUserActivity()
    }

    suspend fun tryUnlockWithPin(pin: String): Boolean {
        val ok = repository.verifyPin(pin)
        if (ok) {
            _isLocked.value = false
            recordUserActivity()
        }
        return ok
    }

    suspend fun tryUnlockWithPassword(password: String): Boolean {
        val ok = repository.verifyPassword(password)
        if (ok) {
            _isLocked.value = false
            recordUserActivity()
        }
        return ok
    }

    suspend fun tryRecoverAccess(secret: String, newPin: String?): Boolean {
        val ok = repository.verifyRecoverySecret(secret)
        if (ok) {
            if (!newPin.isNullOrBlank() && (newPin.length == 4 || newPin.length == 6)) {
                repository.updatePin(newPin)
            }
            _isLocked.value = false
            recordUserActivity()
        }
        return ok
    }

    fun updateFilter(transform: (DiaryFilterState) -> DiaryFilterState) {
        _filterState.value = transform(_filterState.value)
    }

    fun clearFilters() {
        _filterState.value = DiaryFilterState()
    }

    fun saveEntry(entry: DiaryEntry, onSaved: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val savedId = repository.saveEntry(entry)
            refreshStorageStats()
            onSaved(savedId)
        }
    }

    fun toggleFavorite(entry: DiaryEntry) {
        viewModelScope.launch {
            repository.toggleFavorite(entry.id, entry.isFavorite)
        }
    }

    fun deleteEntry(entry: DiaryEntry, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteEntry(entry)
            refreshStorageStats()
            _statusMessage.value = "Diary page deleted."
            onDeleted()
        }
    }

    fun deleteSelectedEntries(selectedIds: Set<Long>) {
        viewModelScope.launch {
            val targets = entries.value.filter { it.id in selectedIds }
            repository.deleteSelectedEntries(targets)
            refreshStorageStats()
            _statusMessage.value = "Deleted ${targets.size} selected entries."
        }
    }

    suspend fun importGalleryImage(uri: Uri): DiaryMediaItem? = repository.mediaStorage.importGalleryImage(uri)
    suspend fun importGalleryVideo(uri: Uri): DiaryMediaItem? = repository.mediaStorage.importGalleryVideo(uri)
    suspend fun finalizeCameraImage(tempFile: File): DiaryMediaItem? = repository.mediaStorage.finalizeCameraImage(tempFile)
    suspend fun finalizeCameraVideo(tempFile: File): DiaryMediaItem? = repository.mediaStorage.finalizeCameraVideo(tempFile)

    fun exportEntryPng(entry: DiaryEntry) {
        viewModelScope.launch {
            val artifact = repository.exportEntryToPng(entry, appearance.value)
            if (artifact != null) {
                _lastExportedArtifact.value = artifact
                _statusMessage.value = "PNG saved (${artifact.displayLocation})"
            } else {
                _statusMessage.value = "Could not export PNG."
            }
        }
    }

    fun exportEntryPdf(entry: DiaryEntry) {
        viewModelScope.launch {
            val artifact = repository.exportEntryToPdf(entry, appearance.value)
            if (artifact != null) {
                _lastExportedArtifact.value = artifact
                _statusMessage.value = "PDF saved (${artifact.displayLocation})"
            } else {
                _statusMessage.value = "Could not export PDF."
            }
        }
    }

    fun clearLastExportedArtifact() {
        _lastExportedArtifact.value = null
    }

    // Customization & Themes
    fun applyPalette(palette: DiaryThemePalette) {
        viewModelScope.launch {
            repository.setActivePalette(palette)
        }
    }

    fun applyThemeWithWallpaper(palette: DiaryThemePalette, wallpaper: WallpaperPreset) {
        viewModelScope.launch {
            repository.setActivePalette(palette)
            val opacity = appearance.value.wallpaperOpacity.coerceAtLeast(0.70f)
            repository.setWallpaper(wallpaper, appearance.value.customWallpaperFileName, opacity)
            _statusMessage.value = "Applied \"${palette.name}\" theme & wallpaper."
        }
    }

    fun saveCustomPalette(palette: DiaryThemePalette) {
        viewModelScope.launch {
            repository.saveCustomTheme(palette, activateImmediately = true)
            _statusMessage.value = "Saved theme \"${palette.name}\"."
        }
    }

    fun deleteCustomPalette(themeId: String) {
        viewModelScope.launch {
            repository.deleteCustomTheme(themeId)
            if (appearance.value.activePalette.id == themeId) {
                repository.setActivePalette(DiaryThemePalette.DefaultPastel)
            }
        }
    }

    fun extractThemeFromImage(uri: Uri, name: String, onExtracted: (DiaryThemePalette) -> Unit) {
        viewModelScope.launch {
            val extracted = repository.extractThemeFromImageUri(uri, name)
            if (extracted != null) {
                onExtracted(extracted)
                _statusMessage.value = "Extracted pastel palette from image!"
            } else {
                _statusMessage.value = "Could not read image colors."
            }
        }
    }

    fun selectWallpaper(preset: WallpaperPreset, opacity: Float) {
        viewModelScope.launch {
            repository.setWallpaper(preset, appearance.value.customWallpaperFileName, opacity)
        }
    }

    fun importCustomWallpaper(uri: Uri) {
        viewModelScope.launch {
            val fileName = repository.mediaStorage.importLocalWallpaper(uri)
            if (fileName != null) {
                repository.setWallpaper(WallpaperPreset.CUSTOM_LOCAL, fileName, appearance.value.wallpaperOpacity)
                refreshStorageStats()
                _statusMessage.value = "Custom local wallpaper applied."
            } else {
                _statusMessage.value = "Failed to load wallpaper image."
            }
        }
    }

    fun selectFonts(display: DisplayFontChoice, cursive: CursiveFontChoice, body: BodyFontChoice) {
        viewModelScope.launch {
            repository.setFonts(display, cursive, body)
        }
    }

    // Security Setup & Management
    fun completeInitialSecuritySetup(
        pin: String?,
        password: String?,
        biometricEnabled: Boolean,
        recoveryMethod: RecoveryMethod,
        recoveryQuestion: String,
        recoverySecret: String?
    ) {
        viewModelScope.launch {
            repository.configureInitialSecurity(
                pin = pin,
                password = password,
                biometricEnabled = biometricEnabled,
                recoveryMethod = recoveryMethod,
                recoveryQuestion = recoveryQuestion,
                recoverySecret = recoverySecret
            )
            _isLocked.value = false
            recordUserActivity()
        }
    }

    fun skipInitialSecuritySetup() {
        viewModelScope.launch {
            repository.skipInitialSecurity()
            _isLocked.value = false
        }
    }

    fun generateRecoveryKey(): String = CryptoSecurityHelper.generateRecoveryKey()

    // Storage & Backup
    fun refreshStorageStats() {
        viewModelScope.launch {
            _storageStats.value = repository.computeStorageStats()
        }
    }

    fun clearTempCache() {
        viewModelScope.launch {
            val freed = repository.mediaStorage.clearTemporaryCache()
            refreshStorageStats()
            _statusMessage.value = "Cleared ${formatBytes(freed)} of temporary cache."
        }
    }

    fun exportEntriesJson(uri: Uri) {
        viewModelScope.launch {
            repository.exportEntriesJsonToUri(uri).onSuccess { count ->
                _statusMessage.value = "Exported $count diary entries to JSON."
            }.onFailure { err ->
                _statusMessage.value = "Export failed: ${err.message}"
            }
        }
    }

    fun importEntriesJson(uri: Uri) {
        viewModelScope.launch {
            repository.importEntriesJsonFromUri(uri).onSuccess { count ->
                refreshStorageStats()
                _statusMessage.value = "Validated & imported $count diary entries."
            }.onFailure { err ->
                _statusMessage.value = "Invalid JSON: ${err.message}"
            }
        }
    }

    fun createFullBackup(uri: Uri, password: String?) {
        viewModelScope.launch {
            repository.writeFullBackupToUri(uri, appearance.value, password).onSuccess {
                refreshStorageStats()
                val label = if (password.isNullOrBlank()) "Full backup" else "Encrypted backup"
                _statusMessage.value = "$label created with SHA-256 manifest."
            }.onFailure { err ->
                _statusMessage.value = "Backup failed: ${err.message}"
            }
        }
    }

    suspend fun inspectBackupUri(uri: Uri, password: String?): BackupInspectResult {
        return repository.readAndInspectBackupUri(uri, password)
    }

    suspend fun inspectBackupBytes(bytes: ByteArray, password: String?): BackupInspectResult {
        return repository.inspectBackupBytes(bytes, password)
    }

    fun applyRestore(valid: BackupInspectResult.Valid) {
        viewModelScope.launch {
            repository.applyValidatedRestore(valid)
            refreshStorageStats()
            _statusMessage.value = "Restored ${valid.entries.size} entries and ${valid.mediaFiles.size} media files."
        }
    }

    fun deleteAllData() {
        viewModelScope.launch {
            repository.deleteAllApplicationData()
            _isLocked.value = false
            refreshStorageStats()
            _statusMessage.value = "All local diary data has been permanently erased."
        }
    }

    fun consumeStatusMessage() {
        _statusMessage.value = null
    }

    companion object {
        fun startOfDayMillis(millis: Long): Long {
            val cal = Calendar.getInstance().apply {
                timeInMillis = millis
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return cal.timeInMillis
        }

        fun formatBytes(bytes: Long): String {
            if (bytes < 1024) return "$bytes B"
            val kb = bytes / 1024.0
            if (kb < 1024) return String.format("%.1f KB", kb)
            val mb = kb / 1024.0
            if (mb < 1024) return String.format("%.2f MB", mb)
            val gb = mb / 1024.0
            return String.format("%.2f GB", gb)
        }
    }
}
