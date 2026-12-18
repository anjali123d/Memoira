package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.media.MediaStorageManager
import com.example.data.model.DiaryEntry
import com.example.ui.DiaryViewModel
import com.example.ui.components.BoutiqueCard
import com.example.ui.theme.LocalDiaryColors
import com.example.ui.theme.LocalDiaryFonts
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun CalendarScreen(
    entries: List<DiaryEntry>,
    mediaStorage: MediaStorageManager,
    onOpenEntry: (Long) -> Unit,
    onCreateEntryForDate: (Long) -> Unit,
    onToggleFavorite: (DiaryEntry) -> Unit
) {
    val diaryColors = LocalDiaryColors.current
    val fonts = LocalDiaryFonts.current

    val todayStart = remember { DiaryViewModel.startOfDayMillis(System.currentTimeMillis()) }
    var selectedDateMillis by remember { mutableLongStateOf(todayStart) }

    val initialCal = remember { Calendar.getInstance() }
    var displayYear by remember { mutableIntStateOf(initialCal.get(Calendar.YEAR)) }
    var displayMonth by remember { mutableIntStateOf(initialCal.get(Calendar.MONTH)) }

    val entriesByDay = remember(entries) {
        entries.groupBy { DiaryViewModel.startOfDayMillis(it.entryDateMillis) }
    }

    val monthTitle = remember(displayYear, displayMonth) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, displayYear)
            set(Calendar.MONTH, displayMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
    }

    val calendarCells = remember(displayYear, displayMonth) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, displayYear)
            set(Calendar.MONTH, displayMonth)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val firstDayOffset = cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        buildList<Pair<Int?, Long?>> {
            repeat(firstDayOffset) { add(null to null) }
            for (day in 1..daysInMonth) {
                cal.set(Calendar.DAY_OF_MONTH, day)
                add(day to cal.timeInMillis)
            }
            while (size % 7 != 0) add(null to null)
        }
    }

    val selectedEntries = entriesByDay[selectedDateMillis].orEmpty()
    val selectedDateLabel = remember(selectedDateMillis) {
        SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(Date(selectedDateMillis))
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                BoutiqueCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(diaryColors.softPink.copy(alpha = 0.4f), diaryColors.lavender.copy(alpha = 0.35f))
                                )
                            )
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = diaryColors.softBrown)
                        Column {
                            Text(
                                text = "Memory Calendar",
                                fontFamily = fonts.cursive,
                                fontSize = 30.sp,
                                color = diaryColors.darkText
                            )
                            Text(
                                text = "Browse your journal pages by date",
                                style = MaterialTheme.typography.bodySmall,
                                color = diaryColors.softBrown
                            )
                        }
                    }
                }
            }

            item {
                BoutiqueCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = diaryColors.softPink.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = {
                                    if (displayMonth == 0) {
                                        displayMonth = 11
                                        displayYear -= 1
                                    } else {
                                        displayMonth -= 1
                                    }
                                }) {
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month", tint = diaryColors.darkText)
                                }
                                Text(
                                    text = monthTitle,
                                    fontFamily = fonts.display,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = diaryColors.darkText
                                )
                                IconButton(onClick = {
                                    if (displayMonth == 11) {
                                        displayMonth = 0
                                        displayYear += 1
                                    } else {
                                        displayMonth += 1
                                    }
                                }) {
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month", tint = diaryColors.darkText)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(modifier = Modifier.fillMaxWidth()) {
                            listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { d ->
                                Text(
                                    text = d,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = diaryColors.softBrown,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        calendarCells.chunked(7).forEach { week ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                week.forEach { (dayNum, dayMillis) ->
                                    if (dayNum == null || dayMillis == null) {
                                        Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                    } else {
                                        val dayEntries = entriesByDay[dayMillis].orEmpty()
                                        val isSelected = dayMillis == selectedDateMillis
                                        val isToday = dayMillis == todayStart
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(
                                                    when {
                                                        isSelected -> diaryColors.softPink
                                                        dayEntries.isNotEmpty() -> diaryColors.lavender.copy(alpha = 0.65f)
                                                        else -> diaryColors.cream.copy(alpha = 0.65f)
                                                    }
                                                )
                                                .then(
                                                    if (isToday) {
                                                        Modifier.border(1.5.dp, diaryColors.softBrown, RoundedCornerShape(14.dp))
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                                .clickable { selectedDateMillis = dayMillis },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = dayNum.toString(),
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = if (isSelected || dayEntries.isNotEmpty()) FontWeight.Bold else FontWeight.Normal
                                                    ),
                                                    color = diaryColors.darkText
                                                )
                                                if (dayEntries.isNotEmpty()) {
                                                    Spacer(modifier = Modifier.height(2.dp))
                                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        dayEntries.take(3).forEach { _ ->
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(5.dp)
                                                                    .clip(CircleShape)
                                                                    .background(diaryColors.softBrown)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }
                }
            }

            item {
                BoutiqueCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = selectedDateLabel,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = diaryColors.darkText
                            )
                            Text(
                                text = "${selectedEntries.size} ${if (selectedEntries.size == 1) "entry" else "entries"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = diaryColors.softBrown
                            )
                        }
                        Button(
                            onClick = { onCreateEntryForDate(selectedDateMillis) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = diaryColors.softPink,
                                contentColor = diaryColors.darkText
                            ),
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Write")
                        }
                    }
                }
            }

            if (selectedEntries.isEmpty()) {
                item {
                    BoutiqueCard {
                        Text(
                            text = "No memories written on $selectedDateLabel yet. Tap Write to add a page for this day!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = diaryColors.softBrown,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(selectedEntries, key = { it.id }) { entry ->
                    DiaryScrapbookCard(
                        entry = entry,
                        mediaStorage = mediaStorage,
                        onClick = { onOpenEntry(entry.id) },
                        onToggleFavorite = { onToggleFavorite(entry) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(48.dp)) }
        }
    }
}
