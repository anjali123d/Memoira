package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.media.MediaStorageManager
import com.example.data.model.DiaryCategories
import com.example.data.model.DiaryEntry
import com.example.data.model.MediaType
import com.example.data.model.MoodOption
import com.example.ui.DiaryFilterState
import com.example.ui.components.BoutiqueCard
import com.example.ui.components.CuteWashiDivider
import com.example.ui.components.MoodBadge
import com.example.ui.components.NotebookPaperSurface
import com.example.ui.components.StickerBadge
import com.example.ui.theme.LocalDiaryColors
import com.example.ui.theme.LocalDiaryFonts
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DiaryHomeScreen(
    entries: List<DiaryEntry>,
    allEntries: List<DiaryEntry>,
    filterState: DiaryFilterState,
    lockEnabled: Boolean,
    mediaStorage: MediaStorageManager,
    onUpdateFilter: ((DiaryFilterState) -> DiaryFilterState) -> Unit,
    onClearFilters: () -> Unit,
    onOpenEntry: (Long) -> Unit,
    onCreateEntry: () -> Unit,
    onToggleFavorite: (DiaryEntry) -> Unit,
    onLockNow: () -> Unit
) {
    val diaryColors = LocalDiaryColors.current
    val fonts = LocalDiaryFonts.current
    val availableTags = remember(allEntries) {
        allEntries.flatMap { it.tags }.distinct().sorted()
    }
    val favoriteCount = remember(allEntries) { allEntries.count { it.isFavorite } }
    val mediaCount = remember(allEntries) { allEntries.sumOf { it.media.size } }

    var showMoodMenu by remember { mutableStateOf(false) }
    var showCatMenu by remember { mutableStateOf(false) }
    var showTagMenu by remember { mutableStateOf(false) }

    val hasActiveFilter = filterState.searchQuery.isNotBlank() ||
        filterState.favoritesOnly ||
        filterState.selectedMood != null ||
        filterState.selectedCategory != null ||
        filterState.selectedTag != null

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Boutique Editorial Header Card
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
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "My Little Diary",
                                        fontFamily = fonts.cursive,
                                        fontSize = 34.sp,
                                        color = diaryColors.darkText
                                    )
                                    Text(
                                        text = "Your private pastel scrapbook",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = diaryColors.softBrown
                                    )
                                }
                                if (lockEnabled) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = diaryColors.cream,
                                        shadowElevation = 2.dp,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .border(1.dp, diaryColors.softPink, RoundedCornerShape(50))
                                            .clickable(onClick = onLockNow)
                                            .testTag("lock_now_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Rounded.Lock, contentDescription = "Lock diary now", tint = diaryColors.darkText, modifier = Modifier.size(16.dp))
                                            Text("Lock", style = MaterialTheme.typography.labelLarge, color = diaryColors.darkText)
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HeaderStatPill("${allEntries.size} Pages", diaryColors.cream.copy(alpha = 0.9f))
                                HeaderStatPill("$favoriteCount Favorites", diaryColors.softPink.copy(alpha = 0.75f))
                                HeaderStatPill("$mediaCount Memories", diaryColors.lavender.copy(alpha = 0.75f))
                            }
                        }
                    }
                }
            }

            // Search Bar
            item {
                OutlinedTextField(
                    value = filterState.searchQuery,
                    onValueChange = { q -> onUpdateFilter { it.copy(searchQuery = q) } },
                    placeholder = { Text("Search memories, notes, or tags...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search") },
                    trailingIcon = {
                        if (filterState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onUpdateFilter { it.copy(searchQuery = "") } }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = diaryColors.cream.copy(alpha = 0.92f),
                        unfocusedContainerColor = diaryColors.cream.copy(alpha = 0.88f),
                        focusedBorderColor = diaryColors.softBrown,
                        unfocusedBorderColor = diaryColors.softPink
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("diary_search_input")
                )
            }

            // Filter Chips Row
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = filterState.favoritesOnly,
                        onClick = { onUpdateFilter { it.copy(favoritesOnly = !it.favoritesOnly) } },
                        label = { Text("Favorites") },
                        leadingIcon = {
                            Icon(
                                imageVector = if (filterState.favoritesOnly) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = diaryColors.cream.copy(alpha = 0.9f),
                            selectedContainerColor = diaryColors.softPink,
                            selectedLabelColor = diaryColors.darkText
                        )
                    )

                    Box {
                        FilterChip(
                            selected = filterState.selectedMood != null,
                            onClick = { showMoodMenu = true },
                            label = { Text(filterState.selectedMood?.label ?: "Mood") },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = diaryColors.cream.copy(alpha = 0.9f),
                                selectedContainerColor = diaryColors.lavender,
                                selectedLabelColor = diaryColors.darkText
                            )
                        )
                        DropdownMenu(expanded = showMoodMenu, onDismissRequest = { showMoodMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("All Moods") },
                                onClick = {
                                    onUpdateFilter { it.copy(selectedMood = null) }
                                    showMoodMenu = false
                                }
                            )
                            MoodOption.entries.forEach { m ->
                                DropdownMenuItem(
                                    text = { Text("${m.label} (${m.badgeText})") },
                                    onClick = {
                                        onUpdateFilter { it.copy(selectedMood = m) }
                                        showMoodMenu = false
                                    }
                                )
                            }
                        }
                    }

                    Box {
                        FilterChip(
                            selected = filterState.selectedCategory != null,
                            onClick = { showCatMenu = true },
                            label = { Text(filterState.selectedCategory ?: "Category") },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = diaryColors.cream.copy(alpha = 0.9f),
                                selectedContainerColor = diaryColors.peach,
                                selectedLabelColor = diaryColors.darkText
                            )
                        )
                        DropdownMenu(expanded = showCatMenu, onDismissRequest = { showCatMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("All Categories") },
                                onClick = {
                                    onUpdateFilter { it.copy(selectedCategory = null) }
                                    showCatMenu = false
                                }
                            )
                            DiaryCategories.defaults.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat) },
                                    onClick = {
                                        onUpdateFilter { it.copy(selectedCategory = cat) }
                                        showCatMenu = false
                                    }
                                )
                            }
                        }
                    }

                    if (availableTags.isNotEmpty()) {
                        Box {
                            FilterChip(
                                selected = filterState.selectedTag != null,
                                onClick = { showTagMenu = true },
                                label = { Text(filterState.selectedTag?.let { "#$it" } ?: "Tags") },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = diaryColors.cream.copy(alpha = 0.9f),
                                    selectedContainerColor = diaryColors.softPink,
                                    selectedLabelColor = diaryColors.darkText
                                )
                            )
                            DropdownMenu(expanded = showTagMenu, onDismissRequest = { showTagMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text("All Tags") },
                                    onClick = {
                                        onUpdateFilter { it.copy(selectedTag = null) }
                                        showTagMenu = false
                                    }
                                )
                                availableTags.forEach { tag ->
                                    DropdownMenuItem(
                                        text = { Text("#$tag") },
                                        onClick = {
                                            onUpdateFilter { it.copy(selectedTag = tag) }
                                            showTagMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (hasActiveFilter) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = diaryColors.cream.copy(alpha = 0.9f)
                        ) {
                            TextButton(onClick = onClearFilters) {
                                Text("Reset", color = diaryColors.softBrown)
                            }
                        }
                    }
                }
            }

            if (entries.isEmpty()) {
                item {
                    EmptyDiaryState(
                        isFiltered = hasActiveFilter,
                        onCreateEntry = onCreateEntry,
                        onClearFilters = onClearFilters
                    )
                }
            } else {
                items(entries, key = { it.id }) { entry ->
                    DiaryScrapbookCard(
                        entry = entry,
                        mediaStorage = mediaStorage,
                        onClick = { onOpenEntry(entry.id) },
                        onToggleFavorite = { onToggleFavorite(entry) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(64.dp)) }
        }
    }
}

@Composable
private fun HeaderStatPill(text: String, bgColor: Color) {
    val diaryColors = LocalDiaryColors.current
    Surface(
        shape = RoundedCornerShape(50),
        color = bgColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = diaryColors.darkText,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun DiaryScrapbookCard(
    entry: DiaryEntry,
    mediaStorage: MediaStorageManager,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val diaryColors = LocalDiaryColors.current
    val fonts = LocalDiaryFonts.current
    val context = LocalContext.current
    val dateFmt = remember { SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault()) }

    NotebookPaperSurface(
        paperStyle = entry.paperStyle,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("diary_entry_card_${entry.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = diaryColors.softPink.copy(alpha = 0.88f)
                    ) {
                        Text(
                            text = dateFmt.format(Date(entry.entryDateMillis)),
                            fontFamily = fonts.cursive,
                            fontSize = 15.sp,
                            color = diaryColors.darkText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    MoodBadge(mood = entry.mood)
                }

                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (entry.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (entry.isFavorite) "Remove favorite" else "Favorite entry",
                        tint = if (entry.isFavorite) diaryColors.softBrown else diaryColors.softBrown.copy(alpha = 0.6f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = entry.title.ifBlank { "Untitled Memory" },
                    style = MaterialTheme.typography.titleLarge,
                    color = diaryColors.darkText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (entry.stickers.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(start = 8.dp)) {
                        entry.stickers.take(2).forEach { sticker ->
                            StickerBadge(type = sticker.type, size = 30.dp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = entry.content,
                style = MaterialTheme.typography.bodyMedium,
                color = diaryColors.darkText.copy(alpha = 0.88f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            if (entry.media.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    entry.media.take(3).forEach { media ->
                        val fileName = if (media.type == MediaType.VIDEO) media.thumbnailFileName else media.fileName
                        val file = fileName?.let { mediaStorage.getMediaFile(it) }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White,
                            shadowElevation = 2.dp
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(4.dp)
                                    .size(62.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(diaryColors.lavender.copy(alpha = 0.5f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (file != null && file.exists()) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context).data(file).crossfade(true).build(),
                                        contentDescription = media.caption,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (media.type == MediaType.VIDEO) Icons.Rounded.Videocam else Icons.Rounded.PhotoLibrary,
                                        contentDescription = null,
                                        tint = diaryColors.softBrown
                                    )
                                }
                            }
                        }
                    }
                    if (entry.media.size > 3) {
                        Surface(
                            shape = CircleShape,
                            color = diaryColors.peach
                        ) {
                            Text(
                                text = "+${entry.media.size - 3}",
                                style = MaterialTheme.typography.labelMedium,
                                color = diaryColors.darkText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            CuteWashiDivider()
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = diaryColors.peach.copy(alpha = 0.9f)
                ) {
                    Text(
                        text = entry.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = diaryColors.darkText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                if (entry.tags.isNotEmpty()) {
                    Text(
                        text = entry.tags.take(3).joinToString("  ") { "#$it" },
                        style = MaterialTheme.typography.labelSmall,
                        color = diaryColors.softBrown,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyDiaryState(
    isFiltered: Boolean,
    onCreateEntry: () -> Unit,
    onClearFilters: () -> Unit
) {
    val diaryColors = LocalDiaryColors.current
    val fonts = LocalDiaryFonts.current

    BoutiqueCard {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_diary),
                contentDescription = "Open illustrated pastel diary",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .height(185.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(2.dp, diaryColors.softPink, RoundedCornerShape(20.dp))
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = diaryColors.softBrown, modifier = Modifier.size(20.dp))
                Text(
                    text = if (isFiltered) "No matching pages found" else "Your Little Diary Awaits",
                    fontFamily = fonts.display,
                    style = MaterialTheme.typography.headlineSmall,
                    color = diaryColors.darkText,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (isFiltered) {
                    "Try adjusting your search or clearing the mood, category, and tag filters."
                } else {
                    "Capture your thoughts, Polaroid photos, and video clips in a private journal crafted just for you."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = diaryColors.softBrown,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = if (isFiltered) onClearFilters else onCreateEntry,
                colors = ButtonDefaults.buttonColors(
                    containerColor = diaryColors.softPink,
                    contentColor = diaryColors.darkText
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.height(48.dp)
            ) {
                if (!isFiltered) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = if (isFiltered) "Clear Filters" else "Write First Entry",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
