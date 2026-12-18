package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.export.DiaryExportHelper
import com.example.data.export.ExportedArtifact
import com.example.data.media.MediaStorageManager
import com.example.data.model.DiaryEntry
import com.example.data.model.DiaryMediaItem
import com.example.data.model.MediaType
import com.example.ui.components.BoutiqueCard
import com.example.ui.components.CuteWashiDivider
import com.example.ui.components.MoodBadge
import com.example.ui.components.NotebookPaperSurface
import com.example.ui.components.PolaroidMediaCard
import com.example.ui.components.StickerBadge
import com.example.ui.theme.LocalDiaryColors
import com.example.ui.theme.LocalDiaryFonts
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiaryDetailScreen(
    entry: DiaryEntry,
    mediaStorage: MediaStorageManager,
    exportHelper: DiaryExportHelper,
    lastExportedArtifact: ExportedArtifact?,
    onDismissExportPreview: () -> Unit,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleFavorite: () -> Unit,
    onExportPng: () -> Unit,
    onExportPdf: () -> Unit,
    onOpenExportedFile: (ExportedArtifact) -> Unit,
    onShareExportedFile: (ExportedArtifact) -> Unit
) {
    val diaryColors = LocalDiaryColors.current
    val fonts = LocalDiaryFonts.current
    val dateFmt = remember { SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault()) }

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var activeMediaViewer by remember { mutableStateOf<DiaryMediaItem?>(null) }

    BackHandler(onBack = onBack)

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
            // Frosted Top Toolbar
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = diaryColors.cream.copy(alpha = 0.88f),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, diaryColors.softPink.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = diaryColors.darkText)
                    }

                    Text(
                        text = "Memory Page",
                        fontFamily = fonts.cursive,
                        fontSize = 22.sp,
                        color = diaryColors.softBrown
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onToggleFavorite) {
                            Icon(
                                imageVector = if (entry.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Favorite",
                                tint = diaryColors.softBrown
                            )
                        }
                        IconButton(onClick = onEdit, modifier = Modifier.testTag("detail_edit_button")) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit entry", tint = diaryColors.darkText)
                        }
                        IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.testTag("detail_delete_button")) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete entry", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            // Scrapbook Page Content
            NotebookPaperSurface(
                paperStyle = entry.paperStyle,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = diaryColors.softPink.copy(alpha = 0.9f)
                        ) {
                            Text(
                                text = dateFmt.format(Date(entry.entryDateMillis)),
                                fontFamily = fonts.cursive,
                                fontSize = 18.sp,
                                color = diaryColors.darkText,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }

                        if (entry.stickers.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                entry.stickers.take(4).forEach { s ->
                                    StickerBadge(type = s.type, size = 34.dp)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MoodBadge(mood = entry.mood)
                        Surface(shape = RoundedCornerShape(50), color = diaryColors.peach) {
                            Text(
                                text = entry.category,
                                style = MaterialTheme.typography.labelMedium,
                                color = diaryColors.darkText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Surface(shape = RoundedCornerShape(50), color = diaryColors.lavender.copy(alpha = 0.75f)) {
                            Text(
                                text = "${entry.paperStyle.displayName} paper",
                                style = MaterialTheme.typography.labelSmall,
                                color = diaryColors.darkText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = entry.title.ifBlank { "Untitled Page" },
                        fontFamily = fonts.display,
                        style = MaterialTheme.typography.headlineMedium,
                        color = diaryColors.darkText
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    CuteWashiDivider()
                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = entry.content,
                        style = MaterialTheme.typography.bodyLarge,
                        color = diaryColors.darkText,
                        lineHeight = 26.sp
                    )

                    if (entry.tags.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            entry.tags.forEach { tag ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = diaryColors.lavender.copy(alpha = 0.8f)
                                ) {
                                    Text(
                                        text = "#$tag",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = diaryColors.darkText,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (entry.media.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = "Scrapbook Memories",
                            fontFamily = fonts.cursive,
                            fontSize = 22.sp,
                            color = diaryColors.softBrown
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        entry.media.chunked(2).forEachIndexed { rowIdx, pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                pair.forEachIndexed { colIdx, item ->
                                    val tilt = if ((rowIdx + colIdx) % 2 == 0) -1.8f else 1.8f
                                    PolaroidMediaCard(
                                        mediaItem = item,
                                        mediaStorage = mediaStorage,
                                        onClick = { activeMediaViewer = item },
                                        tiltDegrees = tilt,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                        }
                    }
                }
            }

            // Export as Image (PNG) & Export as PDF Card
            BoutiqueCard {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Export This Diary Page Offline",
                        style = MaterialTheme.typography.titleMedium,
                        color = diaryColors.darkText
                    )
                    Text(
                        text = "Renders your active theme, paper texture, handwriting fonts, stickers, and Polaroids into a crisp shareable file.",
                        style = MaterialTheme.typography.bodySmall,
                        color = diaryColors.softBrown
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onExportPng,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = diaryColors.softPink,
                                contentColor = diaryColors.darkText
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_png_button")
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export as Image (PNG)", style = MaterialTheme.typography.labelMedium)
                        }

                        Button(
                            onClick = onExportPdf,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = diaryColors.lavender,
                                contentColor = diaryColors.darkText
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_pdf_button")
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export as PDF", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Diary Page?") },
            text = { Text("This will permanently remove \"${entry.title.ifBlank { "this page" }}\" and its local photos/videos.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    lastExportedArtifact?.let { artifact ->
        ExportPreviewDialog(
            artifact = artifact,
            exportHelper = exportHelper,
            onOpenFile = { onOpenExportedFile(artifact) },
            onShareFile = { onShareExportedFile(artifact) },
            onDismiss = onDismissExportPreview
        )
    }

    activeMediaViewer?.let { item ->
        FullscreenMediaViewerDialog(
            mediaItem = item,
            mediaStorage = mediaStorage,
            onDismiss = { activeMediaViewer = null }
        )
    }
}

@Composable
private fun ExportPreviewDialog(
    artifact: ExportedArtifact,
    exportHelper: DiaryExportHelper,
    onOpenFile: () -> Unit,
    onShareFile: () -> Unit,
    onDismiss: () -> Unit
) {
    val diaryColors = LocalDiaryColors.current
    val context = LocalContext.current
    val isPdf = artifact.file.extension.equals("pdf", ignoreCase = true)
    var pdfBitmap by remember(artifact.file.absolutePath) { mutableStateOf<Bitmap?>(null) }
    var loadingPreview by remember(artifact.file.absolutePath) { mutableStateOf(isPdf) }

    LaunchedEffect(artifact.file.absolutePath) {
        if (isPdf) {
            loadingPreview = true
            pdfBitmap = exportHelper.renderPdfFirstPagePreview(artifact.file)
            loadingPreview = false
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = diaryColors.cream,
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, diaryColors.softPink, RoundedCornerShape(26.dp))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = diaryColors.softBrown)
                        Text(
                            text = if (isPdf) "PDF Export Ready" else "Image Export Ready",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = diaryColors.darkText
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close preview", tint = diaryColors.darkText)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(diaryColors.peach.copy(alpha = 0.35f))
                        .border(1.dp, diaryColors.softPink, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (isPdf) {
                        if (loadingPreview) {
                            CircularProgressIndicator(color = diaryColors.softBrown)
                        } else if (pdfBitmap != null) {
                            Image(
                                bitmap = pdfBitmap!!.asImageBitmap(),
                                contentDescription = "PDF page preview",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize().padding(6.dp)
                            )
                        } else {
                            Text("PDF generated (${artifact.pageCount} pages)", color = diaryColors.softBrown)
                        }
                    } else {
                        AsyncImage(
                            model = ImageRequest.Builder(context).data(artifact.file).crossfade(true).build(),
                            contentDescription = "PNG page preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().padding(6.dp)
                        )
                    }
                }

                Text(
                    text = buildString {
                        append("Saved: ${artifact.displayLocation}")
                        if (isPdf && artifact.pageCount > 1) append(" (${artifact.pageCount} pages)")
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = diaryColors.softBrown,
                    textAlign = TextAlign.Center
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenFile,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open")
                    }
                    Button(
                        onClick = onShareFile,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = diaryColors.softPink,
                            contentColor = diaryColors.darkText
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share")
                    }
                }
            }
        }
    }
}

@Composable
fun FullscreenMediaViewerDialog(
    mediaItem: DiaryMediaItem,
    mediaStorage: MediaStorageManager,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val mediaFile = remember(mediaItem.fileName) { mediaStorage.getMediaFile(mediaItem.fileName) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.94f))
                .padding(16.dp)
        ) {
            if (mediaItem.type == MediaType.IMAGE) {
                var scale by remember { mutableFloatStateOf(1f) }
                var offset by remember { mutableStateOf(Offset.Zero) }

                AsyncImage(
                    model = ImageRequest.Builder(context).data(mediaFile).crossfade(true).build(),
                    contentDescription = mediaItem.caption.ifBlank { "Fullscreen photo" },
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (scale * zoom).coerceIn(1f, 4f)
                                scale = nextScale
                                offset = if (nextScale > 1f) {
                                    Offset(offset.x + pan.x, offset.y + pan.y)
                                } else {
                                    Offset.Zero
                                }
                            }
                        }
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        }
                )
            } else {
                val exoPlayer = remember(mediaFile.absolutePath) {
                    ExoPlayer.Builder(context).build().apply {
                        setMediaItem(MediaItem.fromUri(Uri.fromFile(mediaFile)))
                        prepare()
                        playWhenReady = true
                    }
                }
                DisposableEffect(exoPlayer) {
                    onDispose {
                        exoPlayer.release()
                    }
                }
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = true
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 48.dp)
                )
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .background(Color.Black.copy(alpha = 0.55f), CircleShape)
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close viewer", tint = Color.White)
            }

            if (mediaItem.caption.isNotBlank()) {
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp)
                ) {
                    Text(
                        text = mediaItem.caption,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}
