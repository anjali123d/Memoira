package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.media.MediaStorageManager
import com.example.data.model.DiaryCategories
import com.example.data.model.DiaryEntry
import com.example.data.model.DiaryMediaItem
import com.example.data.model.MediaType
import com.example.data.model.MoodOption
import com.example.data.model.PaperStyle
import com.example.data.model.StickerPlacement
import com.example.data.model.StickerType
import com.example.ui.components.BoutiqueCard
import com.example.ui.components.NotebookPaperSurface
import com.example.ui.components.StickerBadge
import com.example.ui.theme.LocalDiaryColors
import com.example.ui.theme.LocalDiaryFonts
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DiaryEditorScreen(
    existingEntry: DiaryEntry?,
    initialDateMillis: Long,
    mediaStorage: MediaStorageManager,
    onImportGalleryImage: suspend (Uri) -> DiaryMediaItem?,
    onImportGalleryVideo: suspend (Uri) -> DiaryMediaItem?,
    onFinalizeCameraImage: suspend (File) -> DiaryMediaItem?,
    onFinalizeCameraVideo: suspend (File) -> DiaryMediaItem?,
    onSave: (DiaryEntry) -> Unit,
    onCancel: () -> Unit
) {
    val diaryColors = LocalDiaryColors.current
    val fonts = LocalDiaryFonts.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dateFmt = remember { SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault()) }

    var title by remember(existingEntry) { mutableStateOf(existingEntry?.title ?: "") }
    var content by remember(existingEntry) { mutableStateOf(existingEntry?.content ?: "") }
    var entryDateMillis by remember(existingEntry, initialDateMillis) {
        mutableLongStateOf(existingEntry?.entryDateMillis ?: initialDateMillis)
    }
    var mood by remember(existingEntry) { mutableStateOf(existingEntry?.mood ?: MoodOption.HAPPY) }
    var category by remember(existingEntry) { mutableStateOf(existingEntry?.category ?: "Personal") }
    var isFavorite by remember(existingEntry) { mutableStateOf(existingEntry?.isFavorite ?: false) }
    var paperStyle by remember(existingEntry) { mutableStateOf(existingEntry?.paperStyle ?: PaperStyle.LINED) }

    val tags = remember(existingEntry) {
        mutableStateListOf<String>().apply { addAll(existingEntry?.tags.orEmpty()) }
    }
    var newTagInput by remember { mutableStateOf("") }

    val mediaItems = remember(existingEntry) {
        mutableStateListOf<DiaryMediaItem>().apply { addAll(existingEntry?.media.orEmpty()) }
    }
    val stickers = remember(existingEntry) {
        mutableStateListOf<StickerPlacement>().apply { addAll(existingEntry?.stickers.orEmpty()) }
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var pendingCameraImageFile by remember { mutableStateOf<File?>(null) }
    var pendingCameraVideoFile by remember { mutableStateOf<File?>(null) }
    var activeMediaPreview by remember { mutableStateOf<DiaryMediaItem?>(null) }

    val galleryPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val imported = onImportGalleryImage(uri)
                if (imported != null) mediaItems.add(imported)
                else Toast.makeText(context, "Could not attach photo", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val galleryVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val imported = onImportGalleryVideo(uri)
                if (imported != null) mediaItems.add(imported)
                else Toast.makeText(context, "Could not attach video", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val file = pendingCameraImageFile
        pendingCameraImageFile = null
        if (success && file != null) {
            scope.launch {
                val item = onFinalizeCameraImage(file)
                if (item != null) mediaItems.add(item)
            }
        }
    }

    val captureVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo()
    ) { success ->
        val file = pendingCameraVideoFile
        pendingCameraVideoFile = null
        if (success && file != null) {
            scope.launch {
                val item = onFinalizeCameraVideo(file)
                if (item != null) mediaItems.add(item)
            }
        }
    }

    BackHandler(onBack = onCancel)

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Frosted Top Bar
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = diaryColors.cream.copy(alpha = 0.90f),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, diaryColors.softPink.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onCancel) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Cancel", tint = diaryColors.darkText)
                        }
                        Text(
                            text = if (existingEntry == null) "New Diary Page" else "Edit Page",
                            fontFamily = fonts.display,
                            style = MaterialTheme.typography.titleLarge,
                            color = diaryColors.darkText
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { isFavorite = !isFavorite }) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Favorite",
                                tint = diaryColors.softBrown
                            )
                        }
                        Button(
                            onClick = {
                                if (title.isBlank() && content.isBlank() && mediaItems.isEmpty()) {
                                    Toast.makeText(context, "Write something or add a memory first!", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                val now = System.currentTimeMillis()
                                val saved = DiaryEntry(
                                    id = existingEntry?.id ?: 0L,
                                    uuid = existingEntry?.uuid ?: UUID.randomUUID().toString(),
                                    title = title.trim(),
                                    content = content.trim(),
                                    entryDateMillis = entryDateMillis,
                                    createdAt = existingEntry?.createdAt ?: now,
                                    updatedAt = now,
                                    mood = mood,
                                    category = category.ifBlank { "Personal" },
                                    tags = tags.toList(),
                                    isFavorite = isFavorite,
                                    paperStyle = paperStyle,
                                    media = mediaItems.toList(),
                                    stickers = stickers.toList()
                                )
                                onSave(saved)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = diaryColors.softPink,
                                contentColor = diaryColors.darkText
                            ),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.height(48.dp).testTag("editor_save_button")
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save")
                        }
                    }
                }
            }

            // Date & Paper Style Card
            BoutiqueCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Date & Paper Style", style = MaterialTheme.typography.titleSmall, color = diaryColors.darkText)
                        OutlinedButton(
                            onClick = { showDatePicker = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(dateFmt.format(Date(entryDateMillis)))
                        }
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PaperStyle.entries.forEach { style ->
                            FilterChip(
                                selected = paperStyle == style,
                                onClick = { paperStyle = style },
                                label = { Text(style.displayName) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = diaryColors.softPink)
                            )
                        }
                    }
                }
            }

            // Writing Paper Card
            NotebookPaperSurface(
                paperStyle = paperStyle,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Title") },
                        placeholder = { Text("A gentle title for today...") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = diaryColors.softBrown,
                            unfocusedBorderColor = diaryColors.softPink
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("editor_title_input")
                    )

                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it },
                        label = { Text("Dear Diary...") },
                        placeholder = { Text("Pour your thoughts onto the page...") },
                        minLines = 6,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = diaryColors.softBrown,
                            unfocusedBorderColor = diaryColors.softPink
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("editor_content_input")
                    )
                }
            }

            // Mood, Category & Tags Card
            BoutiqueCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Mood", style = MaterialTheme.typography.titleSmall, color = diaryColors.darkText)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MoodOption.entries.forEach { m ->
                            FilterChip(
                                selected = mood == m,
                                onClick = { mood = m },
                                label = { Text(m.label) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = diaryColors.lavender)
                            )
                        }
                    }

                    Text("Category", style = MaterialTheme.typography.titleSmall, color = diaryColors.darkText)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DiaryCategories.defaults.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = diaryColors.peach)
                            )
                        }
                    }

                    Text("Tags", style = MaterialTheme.typography.titleSmall, color = diaryColors.darkText)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newTagInput,
                            onValueChange = { newTagInput = it },
                            placeholder = { Text("Add a tag (e.g. cozy)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val cleaned = newTagInput.trim().removePrefix("#")
                                if (cleaned.isNotEmpty() && cleaned !in tags) {
                                    tags.add(cleaned)
                                    newTagInput = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = diaryColors.lavender, contentColor = diaryColors.darkText),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add tag")
                        }
                    }
                    if (tags.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            tags.forEach { tag ->
                                InputChip(
                                    selected = true,
                                    onClick = { tags.remove(tag) },
                                    label = { Text("#$tag") },
                                    trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = "Remove tag", modifier = Modifier.size(16.dp)) }
                                )
                            }
                        }
                    }
                }
            }

            // Stickers Card
            BoutiqueCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Page Stickers", style = MaterialTheme.typography.titleSmall, color = diaryColors.darkText)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StickerType.entries.forEachIndexed { idx, type ->
                            val selected = stickers.any { it.type == type }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) diaryColors.softPink else diaryColors.cream,
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        val existing = stickers.firstOrNull { it.type == type }
                                        if (existing != null) {
                                            stickers.remove(existing)
                                        } else {
                                            stickers.add(
                                                StickerPlacement(
                                                    type = type,
                                                    xFraction = 0.82f - (idx % 3) * 0.1f,
                                                    yFraction = 0.12f
                                                )
                                            )
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    StickerBadge(type = type, size = 28.dp)
                                    Text(type.displayName, style = MaterialTheme.typography.labelSmall, color = diaryColors.darkText)
                                }
                            }
                        }
                    }
                }
            }

            // Mobile Media Capture & Gallery Pickers Card
            BoutiqueCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Photos & Videos", style = MaterialTheme.typography.titleSmall, color = diaryColors.darkText)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    val (uri, file) = mediaStorage.createCameraImageTarget()
                                    pendingCameraImageFile = file
                                    takePictureLauncher.launch(uri)
                                }.onFailure {
                                    Toast.makeText(context, "Camera unavailable on this device", Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("take_photo_button")
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Take Photo", style = MaterialTheme.typography.labelMedium)
                        }

                        OutlinedButton(
                            onClick = {
                                galleryPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("gallery_photos_button")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Gallery Photos", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    val (uri, file) = mediaStorage.createCameraVideoTarget()
                                    pendingCameraVideoFile = file
                                    captureVideoLauncher.launch(uri)
                                }.onFailure {
                                    Toast.makeText(context, "Video camera unavailable", Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("record_video_button")
                        ) {
                            Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Record Video", style = MaterialTheme.typography.labelMedium)
                        }

                        OutlinedButton(
                            onClick = {
                                galleryVideoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                            },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("gallery_video_button")
                        ) {
                            Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Gallery Video", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    if (mediaItems.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            mediaItems.forEachIndexed { idx, item ->
                                val previewFile = if (item.type == MediaType.VIDEO && item.thumbnailFileName != null) {
                                    mediaStorage.getMediaFile(item.thumbnailFileName)
                                } else {
                                    mediaStorage.getMediaFile(item.fileName)
                                }
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = diaryColors.cream,
                                    shadowElevation = 2.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(72.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(diaryColors.lavender.copy(alpha = 0.5f))
                                                .clickable { activeMediaPreview = item },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (previewFile.exists()) {
                                                AsyncImage(
                                                    model = ImageRequest.Builder(context).data(previewFile).crossfade(true).build(),
                                                    contentDescription = item.caption,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                            if (item.type == MediaType.VIDEO) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(30.dp)
                                                        .clip(CircleShape)
                                                        .background(Color.Black.copy(alpha = 0.6f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Preview video", tint = Color.White, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }

                                        OutlinedTextField(
                                            value = item.caption,
                                            onValueChange = { cap ->
                                                mediaItems[idx] = item.copy(caption = cap)
                                            },
                                            label = { Text("Caption") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )

                                        IconButton(onClick = { mediaItems.removeAt(idx) }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Remove media", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = entryDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { entryDateMillis = it }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    activeMediaPreview?.let { item ->
        FullscreenMediaViewerDialog(
            mediaItem = item,
            mediaStorage = mediaStorage,
            onDismiss = { activeMediaPreview = null }
        )
    }
}
