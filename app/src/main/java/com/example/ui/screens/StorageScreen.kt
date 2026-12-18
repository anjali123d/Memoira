package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.export.BackupInspectResult
import com.example.data.model.DiaryEntry
import com.example.data.model.StorageStats
import com.example.ui.DiaryViewModel
import com.example.ui.components.BoutiqueCard
import com.example.ui.theme.LocalDiaryColors
import com.example.ui.theme.LocalDiaryFonts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StorageScreen(
    stats: StorageStats,
    entries: List<DiaryEntry>,
    onRefreshStats: () -> Unit,
    onClearTempCache: () -> Unit,
    onExportJson: (Uri) -> Unit,
    onImportJson: (Uri) -> Unit,
    onCreateBackup: (Uri, String?) -> Unit,
    onInspectBackupUri: suspend (Uri, String?) -> BackupInspectResult,
    onInspectBackupBytes: suspend (ByteArray, String?) -> BackupInspectResult,
    onApplyRestore: (BackupInspectResult.Valid) -> Unit,
    onDeleteSelectedEntries: (Set<Long>) -> Unit,
    onDeleteAllData: () -> Unit
) {
    val diaryColors = LocalDiaryColors.current
    val fonts = LocalDiaryFonts.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        onRefreshStats()
    }

    var pendingBackupPassword by remember { mutableStateOf<String?>(null) }
    var showBackupOptionsDialog by remember { mutableStateOf(false) }

    var encryptedRestoreBytes by remember { mutableStateOf<ByteArray?>(null) }
    var validatedRestorePreview by remember { mutableStateOf<BackupInspectResult.Valid?>(null) }
    var restoreErrorMessage by remember { mutableStateOf<String?>(null) }

    var showSelectDeleteDialog by remember { mutableStateOf(false) }
    var confirmSelectedDeleteIds by remember { mutableStateOf<Set<Long>?>(null) }

    var showDeleteAllStep1 by remember { mutableStateOf(false) }
    var showDeleteAllStep2 by remember { mutableStateOf(false) }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let(onExportJson) }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(onImportJson) }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            onCreateBackup(uri, pendingBackupPassword)
        }
        pendingBackupPassword = null
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                when (val result = onInspectBackupUri(uri, null)) {
                    is BackupInspectResult.RequiresPassword -> encryptedRestoreBytes = result.rawBytes
                    is BackupInspectResult.Valid -> validatedRestorePreview = result
                    is BackupInspectResult.Invalid -> restoreErrorMessage = result.reason
                }
            }
        }
    }

    val exportApkLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.android.package-archive")
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val ok = runCatching {
                    val apkFile = File(context.applicationInfo.sourceDir)
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        apkFile.inputStream().use { it.copyTo(out) }
                    }
                }.isSuccess
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        context,
                        if (ok) "APK saved locally for offline installation!" else "Could not export APK package.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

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
                                text = "Storage & Backups",
                                fontFamily = fonts.cursive,
                                fontSize = 32.sp,
                                color = diaryColors.darkText
                            )
                            Text(
                                text = "100% offline local storage metrics, validated JSON export/import, checksummed encrypted backups & app APK.",
                                style = MaterialTheme.typography.bodySmall,
                                color = diaryColors.softBrown
                            )
                        }
                    }
                }
            }

            // 1-7. Storage Metrics Card + 8. Clear Temporary Cache
            item {
                BoutiqueCard {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Storage, contentDescription = null, tint = diaryColors.softBrown)
                            Text("Local Device Storage", style = MaterialTheme.typography.titleLarge, color = diaryColors.darkText)
                        }

                        // Segmented pastel storage bar
                        StorageBreakdownBar(stats = stats)

                        StorageMetricRow("1. Total storage used", DiaryViewModel.formatBytes(stats.totalStorageBytes), bold = true)
                        HorizontalDivider(color = diaryColors.softPink.copy(alpha = 0.6f))
                        StorageMetricRow("2. Number of diary entries", "${stats.entryCount}")
                        StorageMetricRow("3. Total images stored", "${stats.imageCount}")
                        StorageMetricRow("4. Total videos stored", "${stats.videoCount}")
                        StorageMetricRow("5. Storage used by images", DiaryViewModel.formatBytes(stats.imageBytes))
                        StorageMetricRow("6. Storage used by videos", DiaryViewModel.formatBytes(stats.videoBytes))
                        StorageMetricRow("7. Other application data", DiaryViewModel.formatBytes(stats.otherDataBytes))

                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = onClearTempCache,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("clear_cache_button")
                        ) {
                            Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Clear Temporary Cache (${DiaryViewModel.formatBytes(stats.tempCacheBytes)})")
                        }
                    }
                }
            }

            // 9-10. JSON Export & Import
            item {
                BoutiqueCard {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Diary Entries (JSON)", style = MaterialTheme.typography.titleLarge, color = diaryColors.darkText)
                        Text(
                            text = "Export structured entries to JSON or import a previously exported JSON file with strict schema validation.",
                            style = MaterialTheme.typography.bodySmall,
                            color = diaryColors.softBrown
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    exportJsonLauncher.launch("MyLittleDiary_Entries_${System.currentTimeMillis()}.json")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = diaryColors.softPink, contentColor = diaryColors.darkText),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("export_json_button")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Export JSON")
                            }
                            OutlinedButton(
                                onClick = {
                                    importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("import_json_button")
                            ) {
                                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Import JSON")
                            }
                        }
                    }
                }
            }

            // 11. Full Backup & Restore Archive
            item {
                BoutiqueCard {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Backup, contentDescription = null, tint = diaryColors.softBrown)
                            Text("Full Backup & Restore", style = MaterialTheme.typography.titleLarge, color = diaryColors.darkText)
                        }
                        Text(
                            text = "Includes all entries, photos, videos, custom themes, and wallpapers with a SHA-256 manifest and optional password encryption. PINs and authentication secrets are never included.",
                            style = MaterialTheme.typography.bodySmall,
                            color = diaryColors.softBrown
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { showBackupOptionsDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = diaryColors.lavender, contentColor = diaryColors.darkText),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("create_backup_button")
                            ) {
                                Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Full Backup")
                            }
                            OutlinedButton(
                                onClick = { openBackupLauncher.launch(arrayOf("*/*")) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("restore_backup_button")
                            ) {
                                Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Restore")
                            }
                        }
                    }
                }
            }

            // 12-13. Delete Selected / Delete All
            item {
                BoutiqueCard {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Cleanup & Reset", style = MaterialTheme.typography.titleLarge, color = diaryColors.darkText)
                        OutlinedButton(
                            onClick = { showSelectDeleteDialog = true },
                            enabled = entries.isNotEmpty(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("delete_selected_button")
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Delete Selected Diary Entries")
                        }
                        Button(
                            onClick = { showDeleteAllStep1 = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("delete_all_button")
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Delete All Application Data")
                        }
                    }
                }
            }

            // Mobile App Installation / APK Card (ONLY on this last Storage page)
            item {
                val apkSize = remember {
                    runCatching { File(context.applicationInfo.sourceDir).length() }.getOrDefault(0L)
                }
                BoutiqueCard(
                    containerColor = diaryColors.peach.copy(alpha = 0.85f),
                    modifier = Modifier.testTag("apk_install_card")
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Android, contentDescription = null, tint = diaryColors.softBrown)
                            Text("Mobile App Installation / APK", style = MaterialTheme.typography.titleMedium, color = diaryColors.darkText)
                        }
                        Text(
                            text = "My Little Diary is installed natively as an offline Android application (APK size: ${DiaryViewModel.formatBytes(apkSize)}). Save a copy of the APK package or view system app details below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = diaryColors.darkText
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    exportApkLauncher.launch("MyLittleDiary-v1.0.apk")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = diaryColors.softPink, contentColor = diaryColors.darkText),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save APK")
                            }
                            OutlinedButton(
                                onClick = {
                                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.fromParts("package", context.packageName, null)
                                    }
                                    context.startActivity(intent)
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("App Info")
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

    // Backup Password Prompt Dialog
    if (showBackupOptionsDialog) {
        var useEncryption by remember { mutableStateOf(false) }
        var backupPass by remember { mutableStateOf("") }
        var passErr by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showBackupOptionsDialog = false },
            title = { Text("Create Full Backup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("A SHA-256 manifest will be generated. PINs and lock credentials are excluded for security.")
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { useEncryption = !useEncryption }
                    ) {
                        Checkbox(checked = useEncryption, onCheckedChange = { useEncryption = it })
                        Text("Protect backup with AES-256 password")
                    }
                    if (useEncryption) {
                        OutlinedTextField(
                            value = backupPass,
                            onValueChange = { backupPass = it; passErr = null },
                            label = { Text("Backup Encryption Password") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (passErr != null) Text(passErr.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (useEncryption && backupPass.length < 4) {
                        passErr = "Please enter at least 4 characters."
                        return@Button
                    }
                    pendingBackupPassword = if (useEncryption) backupPass else null
                    showBackupOptionsDialog = false
                    val ext = if (useEncryption) "mldenc" else "mldbackup"
                    createBackupLauncher.launch("MyLittleDiary_Backup_${System.currentTimeMillis()}.$ext")
                }) { Text("Choose Destination") }
            },
            dismissButton = {
                TextButton(onClick = { showBackupOptionsDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Encrypted Restore Password Input
    encryptedRestoreBytes?.let { rawBytes ->
        var pass by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { encryptedRestoreBytes = null },
            title = { Text("Encrypted Backup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter the password used to encrypt this backup archive.")
                    OutlinedTextField(
                        value = pass,
                        onValueChange = { pass = it; err = null },
                        label = { Text("Backup Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (err != null) Text(err.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        when (val res = onInspectBackupBytes(rawBytes, pass)) {
                            is BackupInspectResult.Valid -> {
                                encryptedRestoreBytes = null
                                validatedRestorePreview = res
                            }
                            is BackupInspectResult.Invalid -> err = res.reason
                            is BackupInspectResult.RequiresPassword -> err = "Password required."
                        }
                    }
                }) { Text("Decrypt & Verify") }
            },
            dismissButton = { TextButton(onClick = { encryptedRestoreBytes = null }) { Text("Cancel") } }
        )
    }

    // Restore Confirmation Dialog (after manifest & SHA-256 checksum validation)
    validatedRestorePreview?.let { preview ->
        val dateStr = remember(preview.exportedAt) {
            SimpleDateFormat("MMM d, yyyy h:mm a", Locale.getDefault()).format(Date(preview.exportedAt))
        }
        AlertDialog(
            onDismissRequest = { validatedRestorePreview = null },
            title = { Text("Confirm Backup Restore") },
            text = {
                Text(
                    "Backup verified (all SHA-256 checksums match).\n\n" +
                        "• Created: $dateStr\n" +
                        "• Diary entries: ${preview.entries.size}\n" +
                        "• Media files: ${preview.mediaFiles.size}\n" +
                        "• Custom themes: ${preview.customThemes.size}\n\n" +
                        "Restoring will replace your current diary entries and themes with this archive."
                )
            },
            confirmButton = {
                Button(onClick = {
                    onApplyRestore(preview)
                    validatedRestorePreview = null
                }) { Text("Restore Backup") }
            },
            dismissButton = { TextButton(onClick = { validatedRestorePreview = null }) { Text("Cancel") } }
        )
    }

    restoreErrorMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { restoreErrorMessage = null },
            title = { Text("Invalid Backup Archive") },
            text = { Text(msg) },
            confirmButton = {
                Button(onClick = { restoreErrorMessage = null }) { Text("OK") }
            }
        )
    }

    // Multi-Select Delete Entries Dialog
    if (showSelectDeleteDialog) {
        val selectedIds = remember { mutableStateListOf<Long>() }
        val fmt = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }
        AlertDialog(
            onDismissRequest = { showSelectDeleteDialog = false },
            title = { Text("Select Entries to Delete") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    entries.forEach { entry ->
                        val checked = entry.id in selectedIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (checked) selectedIds.remove(entry.id) else selectedIds.add(entry.id)
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    if (it) selectedIds.add(entry.id) else selectedIds.remove(entry.id)
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.title.ifBlank { "Untitled Page" }, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(fmt.format(Date(entry.entryDateMillis)), style = MaterialTheme.typography.labelSmall, color = diaryColors.softBrown)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = selectedIds.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        confirmSelectedDeleteIds = selectedIds.toSet()
                        showSelectDeleteDialog = false
                    }
                ) { Text("Delete (${selectedIds.size})") }
            },
            dismissButton = {
                TextButton(onClick = { showSelectDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }

    confirmSelectedDeleteIds?.let { ids ->
        AlertDialog(
            onDismissRequest = { confirmSelectedDeleteIds = null },
            title = { Text("Confirm Deletion") },
            text = { Text("Permanently delete ${ids.size} selected diary ${if (ids.size == 1) "entry" else "entries"} and their local media?") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onDeleteSelectedEntries(ids)
                        confirmSelectedDeleteIds = null
                    }
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmSelectedDeleteIds = null }) { Text("Cancel") } }
        )
    }

    // Double Confirmation for Delete All Application Data
    if (showDeleteAllStep1) {
        AlertDialog(
            onDismissRequest = { showDeleteAllStep1 = false },
            title = { Text("Delete All Application Data?") },
            text = { Text("This will erase ALL diary entries, photos, videos, custom themes, wallpapers, and lock settings from this device.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        showDeleteAllStep1 = false
                        showDeleteAllStep2 = true
                    }
                ) { Text("Continue") }
            },
            dismissButton = { TextButton(onClick = { showDeleteAllStep1 = false }) { Text("Cancel") } }
        )
    }

    if (showDeleteAllStep2) {
        var confirmWord by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showDeleteAllStep2 = false },
            title = { Text("Final Confirmation") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("This action cannot be undone. Type DELETE below to confirm wiping all local data.")
                    OutlinedTextField(
                        value = confirmWord,
                        onValueChange = { confirmWord = it },
                        label = { Text("Type DELETE") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = confirmWord.trim().equals("DELETE", ignoreCase = true),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        showDeleteAllStep2 = false
                        onDeleteAllData()
                    }
                ) { Text("Erase Everything") }
            },
            dismissButton = { TextButton(onClick = { showDeleteAllStep2 = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun StorageBreakdownBar(stats: StorageStats) {
    val diaryColors = LocalDiaryColors.current
    val total = (stats.imageBytes + stats.videoBytes + stats.otherDataBytes).coerceAtLeast(1L).toFloat()
    val imgFrac = (stats.imageBytes / total).coerceIn(0f, 1f)
    val vidFrac = (stats.videoBytes / total).coerceIn(0f, 1f)
    val otherFrac = (stats.otherDataBytes / total).coerceIn(0f, 1f)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(50))
                .background(diaryColors.peach.copy(alpha = 0.45f))
        ) {
            if (imgFrac > 0.01f) {
                Box(
                    modifier = Modifier
                        .weight(imgFrac)
                        .fillMaxHeight()
                        .background(diaryColors.softPink)
                )
            }
            if (vidFrac > 0.01f) {
                Box(
                    modifier = Modifier
                        .weight(vidFrac)
                        .fillMaxHeight()
                        .background(diaryColors.lavender)
                )
            }
            if (otherFrac > 0.01f) {
                Box(
                    modifier = Modifier
                        .weight(otherFrac)
                        .fillMaxHeight()
                        .background(diaryColors.softBrown.copy(alpha = 0.55f))
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LegendDot(color = diaryColors.softPink, label = "Images")
            LegendDot(color = diaryColors.lavender, label = "Videos")
            LegendDot(color = diaryColors.softBrown.copy(alpha = 0.55f), label = "App Data")
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    val diaryColors = LocalDiaryColors.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = diaryColors.softBrown)
    }
}

@Composable
private fun StorageMetricRow(label: String, value: String, bold: Boolean = false) {
    val diaryColors = LocalDiaryColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            color = diaryColors.darkText
        )
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (bold) diaryColors.softPink else diaryColors.peach.copy(alpha = 0.55f)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = diaryColors.darkText,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}
