package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.media.MediaStorageManager
import com.example.data.model.AppearanceSettings
import com.example.data.model.DiaryMediaItem
import com.example.data.model.MediaType
import com.example.data.model.MoodOption
import com.example.data.model.PaperStyle
import com.example.data.model.StickerType
import com.example.data.model.WallpaperPreset
import com.example.ui.theme.LocalDiaryColors
import com.example.ui.theme.LocalDiaryFonts
import java.io.File

@DrawableRes
fun WallpaperPreset.drawableResId(): Int? = when (this) {
    WallpaperPreset.FLORAL_LAVENDER -> R.drawable.img_wallpaper_floral
    WallpaperPreset.DREAMY_CLOUDS -> R.drawable.img_wallpaper_dreamy
    WallpaperPreset.STRAWBERRY_RIBBON -> R.drawable.wp_strawberry_ribbon
    WallpaperPreset.AVOCADO_GARDEN -> R.drawable.wp_avocado_garden
    WallpaperPreset.CRIMSON_BLOSSOM -> R.drawable.wp_crimson_blossom
    WallpaperPreset.BLUSH_HEARTS -> R.drawable.wp_blush_hearts
    WallpaperPreset.COASTAL_SHELL -> R.drawable.wp_coastal_shell
    WallpaperPreset.CHERRY_VELVET -> R.drawable.wp_cherry_velvet
    WallpaperPreset.LAVENDER_HILLS -> R.drawable.wp_lavender_hills
    else -> null
}

@Composable
fun DiaryWallpaperBackdrop(
    appearance: AppearanceSettings,
    mediaStorage: MediaStorageManager,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val diaryColors = LocalDiaryColors.current
    val alpha = appearance.wallpaperOpacity.coerceIn(0.15f, 1.0f)
    val drawableRes = appearance.wallpaperPreset.drawableResId()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        diaryColors.cream,
                        diaryColors.softPink.copy(alpha = 0.28f),
                        diaryColors.lavender.copy(alpha = 0.24f),
                        diaryColors.cream
                    )
                )
            )
    ) {
        when {
            drawableRes != null -> {
                Image(
                    painter = painterResource(id = drawableRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(alpha)
                )
            }
            appearance.wallpaperPreset == WallpaperPreset.POLKA_DOTS -> {
                Canvas(modifier = Modifier.fillMaxSize().alpha(alpha)) {
                    val step = 36.dp.toPx()
                    var row = 0
                    var y = 18.dp.toPx()
                    while (y < size.height) {
                        var x = if (row % 2 == 0) 18.dp.toPx() else 36.dp.toPx()
                        var col = 0
                        while (x < size.width) {
                            val dotColor = when ((row + col) % 3) {
                                0 -> diaryColors.softPink
                                1 -> diaryColors.lavender
                                else -> diaryColors.peach
                            }
                            drawCircle(color = dotColor, radius = 6.dp.toPx(), center = Offset(x, y))
                            x += step
                            col++
                        }
                        y += step
                        row++
                    }
                }
            }
            appearance.wallpaperPreset == WallpaperPreset.PASTEL_GINGHAM -> {
                Canvas(modifier = Modifier.fillMaxSize().alpha(alpha * 0.78f)) {
                    val band = 32.dp.toPx()
                    var x = 0f
                    var i = 0
                    while (x < size.width) {
                        if (i % 2 == 0) {
                            drawRect(
                                color = diaryColors.softPink.copy(alpha = 0.55f),
                                topLeft = Offset(x, 0f),
                                size = androidx.compose.ui.geometry.Size(band, size.height)
                            )
                        }
                        x += band
                        i++
                    }
                    var y = 0f
                    var j = 0
                    while (y < size.height) {
                        if (j % 2 == 0) {
                            drawRect(
                                color = diaryColors.lavender.copy(alpha = 0.45f),
                                topLeft = Offset(0f, y),
                                size = androidx.compose.ui.geometry.Size(size.width, band)
                            )
                        }
                        y += band
                        j++
                    }
                }
            }
            appearance.wallpaperPreset == WallpaperPreset.STARLIGHT -> {
                Canvas(modifier = Modifier.fillMaxSize().alpha(alpha)) {
                    val step = 54.dp.toPx()
                    var row = 0
                    var y = 26.dp.toPx()
                    while (y < size.height) {
                        var x = if (row % 2 == 0) 24.dp.toPx() else 50.dp.toPx()
                        var col = 0
                        while (x < size.width) {
                            val starColor = if ((row + col) % 2 == 0) diaryColors.lavender else diaryColors.softBrown.copy(alpha = 0.6f)
                            val r = 5.dp.toPx()
                            drawLine(starColor, Offset(x - r, y), Offset(x + r, y), strokeWidth = 1.8.dp.toPx())
                            drawLine(starColor, Offset(x, y - r), Offset(x, y + r), strokeWidth = 1.8.dp.toPx())
                            x += step
                            col++
                        }
                        y += step
                        row++
                    }
                }
            }
            appearance.wallpaperPreset == WallpaperPreset.CUSTOM_LOCAL -> {
                val wpFile = appearance.customWallpaperFileName?.let { mediaStorage.getWallpaperFile(it) }
                if (wpFile != null && wpFile.exists()) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(wpFile)
                            .crossfade(true)
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(alpha)
                    )
                }
            }
        }
        content()
    }
}

@Composable
fun BoutiqueCard(
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val diaryColors = LocalDiaryColors.current
    val fill = containerColor ?: diaryColors.cream.copy(alpha = 0.90f)
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = fill),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, diaryColors.softPink.copy(alpha = 0.75f), RoundedCornerShape(24.dp)),
        content = content
    )
}

@Composable
fun NotebookPaperSurface(
    paperStyle: PaperStyle,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val diaryColors = LocalDiaryColors.current
    val lineColor = diaryColors.softBrown.copy(alpha = 0.16f)
    val marginPink = diaryColors.softPink.copy(alpha = 0.9f)

    Box(
        modifier = modifier
            .shadow(elevation = 4.dp, shape = RoundedCornerShape(cornerRadius), spotColor = diaryColors.softBrown.copy(alpha = 0.22f))
            .clip(RoundedCornerShape(cornerRadius))
            .background(diaryColors.cream.copy(alpha = 0.92f))
            .border(1.dp, diaryColors.softPink.copy(alpha = 0.85f), RoundedCornerShape(cornerRadius))
            .drawBehind {
                when (paperStyle) {
                    PaperStyle.LINED -> {
                        val step = 28.dp.toPx()
                        var y = 32.dp.toPx()
                        while (y < size.height - 16.dp.toPx()) {
                            drawLine(lineColor, Offset(18.dp.toPx(), y), Offset(size.width - 18.dp.toPx(), y), strokeWidth = 1.dp.toPx())
                            y += step
                        }
                        drawLine(marginPink, Offset(32.dp.toPx(), 12.dp.toPx()), Offset(32.dp.toPx(), size.height - 12.dp.toPx()), strokeWidth = 1.5.dp.toPx())
                    }
                    PaperStyle.DOTTED -> {
                        val step = 20.dp.toPx()
                        var y = 18.dp.toPx()
                        while (y < size.height - 14.dp.toPx()) {
                            var x = 18.dp.toPx()
                            while (x < size.width - 14.dp.toPx()) {
                                drawCircle(lineColor.copy(alpha = 0.34f), radius = 1.4.dp.toPx(), center = Offset(x, y))
                                x += step
                            }
                            y += step
                        }
                    }
                    PaperStyle.GRID -> {
                        val step = 22.dp.toPx()
                        var y = 16.dp.toPx()
                        while (y < size.height - 14.dp.toPx()) {
                            drawLine(lineColor, Offset(14.dp.toPx(), y), Offset(size.width - 14.dp.toPx(), y), strokeWidth = 0.8.dp.toPx())
                            y += step
                        }
                        var x = 16.dp.toPx()
                        while (x < size.width - 14.dp.toPx()) {
                            drawLine(lineColor, Offset(x, 14.dp.toPx()), Offset(x, size.height - 14.dp.toPx()), strokeWidth = 0.8.dp.toPx())
                            x += step
                        }
                    }
                    PaperStyle.BLANK -> Unit
                }
            }
    ) {
        content()
    }
}

@Composable
fun PolaroidMediaCard(
    mediaItem: DiaryMediaItem,
    mediaStorage: MediaStorageManager,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tiltDegrees: Float = -1.5f
) {
    val diaryColors = LocalDiaryColors.current
    val fonts = LocalDiaryFonts.current
    val context = LocalContext.current

    val displayFile: File = if (mediaItem.type == MediaType.VIDEO && mediaItem.thumbnailFileName != null) {
        mediaStorage.getMediaFile(mediaItem.thumbnailFileName)
    } else {
        mediaStorage.getMediaFile(mediaItem.fileName)
    }

    Box(
        modifier = modifier
            .padding(top = 10.dp)
            .rotate(tiltDegrees)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color.White,
            shadowElevation = 5.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
        ) {
            Column(
                modifier = Modifier.padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(diaryColors.lavender.copy(alpha = 0.4f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (displayFile.exists()) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(displayFile)
                                .crossfade(true)
                                .build(),
                            contentDescription = mediaItem.caption.ifBlank { "Diary media" },
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = if (mediaItem.type == MediaType.VIDEO) Icons.Rounded.Videocam else Icons.Rounded.LocalFlorist,
                            contentDescription = null,
                            tint = diaryColors.softBrown,
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    if (mediaItem.type == MediaType.VIDEO) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(diaryColors.darkText.copy(alpha = 0.72f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Play video",
                                tint = diaryColors.cream,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = mediaItem.caption.ifBlank {
                        if (mediaItem.type == MediaType.VIDEO) "Video clip" else "Sweet memory"
                    },
                    fontFamily = fonts.cursive,
                    fontSize = 15.sp,
                    color = diaryColors.darkText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Cute pastel washi tape strip at top
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-8).dp)
                .rotate(-4f)
                .width(56.dp)
                .height(16.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(diaryColors.softPink.copy(alpha = 0.9f))
                .border(0.6.dp, diaryColors.softBrown.copy(alpha = 0.25f), RoundedCornerShape(3.dp))
        )
    }
}

@Composable
fun StickerBadge(
    type: StickerType,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    val diaryColors = LocalDiaryColors.current
    val bgColor = when (type) {
        StickerType.HEART, StickerType.BOW, StickerType.STRAWBERRY -> diaryColors.softPink
        StickerType.LAVENDER, StickerType.BUTTERFLY, StickerType.CRESCENT -> diaryColors.lavender
        StickerType.DAISY, StickerType.STAR, StickerType.SPARKLE, StickerType.CLOVER -> diaryColors.peach
    }

    Box(
        modifier = modifier
            .size(size)
            .shadow(2.dp, CircleShape)
            .clip(CircleShape)
            .background(bgColor)
            .border(1.5.dp, Color.White, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        when (type) {
            StickerType.HEART -> Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = type.displayName,
                tint = diaryColors.softBrown,
                modifier = Modifier.size(size * 0.56f)
            )
            StickerType.DAISY, StickerType.LAVENDER -> Icon(
                imageVector = Icons.Rounded.LocalFlorist,
                contentDescription = type.displayName,
                tint = diaryColors.softBrown,
                modifier = Modifier.size(size * 0.56f)
            )
            StickerType.STAR -> Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = type.displayName,
                tint = diaryColors.softBrown,
                modifier = Modifier.size(size * 0.56f)
            )
            StickerType.SPARKLE -> Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = type.displayName,
                tint = diaryColors.softBrown,
                modifier = Modifier.size(size * 0.56f)
            )
            StickerType.CRESCENT -> Icon(
                imageVector = Icons.Rounded.NightsStay,
                contentDescription = type.displayName,
                tint = diaryColors.softBrown,
                modifier = Modifier.size(size * 0.54f)
            )
            StickerType.CLOVER, StickerType.BUTTERFLY -> Icon(
                imageVector = Icons.Rounded.Spa,
                contentDescription = type.displayName,
                tint = diaryColors.softBrown,
                modifier = Modifier.size(size * 0.54f)
            )
            else -> Text(
                text = type.emojiFallback,
                color = diaryColors.darkText,
                fontSize = (size.value * 0.44f).sp
            )
        }
    }
}

@Composable
fun MoodBadge(
    mood: MoodOption,
    modifier: Modifier = Modifier
) {
    val diaryColors = LocalDiaryColors.current
    val bg = when (mood) {
        MoodOption.HAPPY, MoodOption.EXCITED -> diaryColors.softPink
        MoodOption.DREAMY, MoodOption.REFLECTIVE -> diaryColors.lavender
        MoodOption.COZY, MoodOption.GRATEFUL -> diaryColors.peach
        MoodOption.CALM, MoodOption.BLUE -> diaryColors.lavender.copy(alpha = 0.8f)
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = mood.label,
                style = MaterialTheme.typography.labelMedium,
                color = diaryColors.darkText
            )
        }
    }
}

@Composable
fun FooterCredit(modifier: Modifier = Modifier) {
    val diaryColors = LocalDiaryColors.current
    val fonts = LocalDiaryFonts.current
    Text(
        text = stringResource(id = R.string.footer_credit),
        fontFamily = fonts.cursive,
        fontStyle = FontStyle.Normal,
        fontSize = 15.sp,
        color = diaryColors.softBrown,
        textAlign = TextAlign.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    )
}

@Composable
fun CuteWashiDivider(modifier: Modifier = Modifier) {
    val diaryColors = LocalDiaryColors.current
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
    ) {
        val path = Path().apply {
            moveTo(0f, size.height / 2f)
            var x = 0f
            val wave = 16.dp.toPx()
            var up = true
            while (x < size.width) {
                val nextX = (x + wave).coerceAtMost(size.width)
                val ctrlY = if (up) 0f else size.height
                quadraticTo((x + nextX) / 2f, ctrlY, nextX, size.height / 2f)
                x = nextX
                up = !up
            }
        }
        drawPath(path, color = diaryColors.softPink, style = Stroke(width = 2.dp.toPx()))
    }
}
