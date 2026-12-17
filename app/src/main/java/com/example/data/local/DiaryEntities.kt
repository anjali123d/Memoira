package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.DiaryEntry
import com.example.data.model.DiaryMediaItem
import com.example.data.model.DiaryThemePalette
import com.example.data.model.MediaType
import com.example.data.model.MoodOption
import com.example.data.model.PaperStyle
import com.example.data.model.StickerPlacement
import com.example.data.model.StickerType
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "diary_entries")
data class DiaryEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val uuid: String,
    val title: String,
    val content: String,
    val entryDateMillis: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val mood: String,
    val category: String,
    val tagsJson: String,
    val isFavorite: Boolean,
    val paperStyle: String,
    val mediaJson: String,
    val stickersJson: String
)

@Entity(tableName = "custom_themes")
data class CustomThemeEntity(
    @PrimaryKey val id: String,
    val name: String,
    val softPinkHex: String,
    val lavenderHex: String,
    val creamHex: String,
    val peachHex: String,
    val softBrownHex: String,
    val darkTextHex: String,
    val createdAt: Long
)

object DiaryEntityMapper {
    fun toDomain(entity: DiaryEntryEntity): DiaryEntry {
        return DiaryEntry(
            id = entity.id,
            uuid = entity.uuid,
            title = entity.title,
            content = entity.content,
            entryDateMillis = entity.entryDateMillis,
            createdAt = entity.createdAt,
            updatedAt = entity.updatedAt,
            mood = MoodOption.fromString(entity.mood),
            category = entity.category,
            tags = parseTags(entity.tagsJson),
            isFavorite = entity.isFavorite,
            paperStyle = PaperStyle.fromString(entity.paperStyle),
            media = parseMedia(entity.mediaJson),
            stickers = parseStickers(entity.stickersJson)
        )
    }

    fun toEntity(entry: DiaryEntry): DiaryEntryEntity {
        return DiaryEntryEntity(
            id = entry.id,
            uuid = entry.uuid,
            title = entry.title,
            content = entry.content,
            entryDateMillis = entry.entryDateMillis,
            createdAt = entry.createdAt,
            updatedAt = entry.updatedAt,
            mood = entry.mood.name,
            category = entry.category,
            tagsJson = serializeTags(entry.tags),
            isFavorite = entry.isFavorite,
            paperStyle = entry.paperStyle.name,
            mediaJson = serializeMedia(entry.media),
            stickersJson = serializeStickers(entry.stickers)
        )
    }

    fun toDomain(entity: CustomThemeEntity): DiaryThemePalette {
        return DiaryThemePalette(
            id = entity.id,
            name = entity.name,
            softPinkHex = entity.softPinkHex,
            lavenderHex = entity.lavenderHex,
            creamHex = entity.creamHex,
            peachHex = entity.peachHex,
            softBrownHex = entity.softBrownHex,
            darkTextHex = entity.darkTextHex,
            isCustom = true
        )
    }

    fun toEntity(theme: DiaryThemePalette): CustomThemeEntity {
        return CustomThemeEntity(
            id = theme.id,
            name = theme.name,
            softPinkHex = theme.softPinkHex,
            lavenderHex = theme.lavenderHex,
            creamHex = theme.creamHex,
            peachHex = theme.peachHex,
            softBrownHex = theme.softBrownHex,
            darkTextHex = theme.darkTextHex,
            createdAt = System.currentTimeMillis()
        )
    }

    fun serializeTags(tags: List<String>): String {
        val array = JSONArray()
        tags.forEach { array.put(it) }
        return array.toString()
    }

    fun parseTags(json: String): List<String> {
        return runCatching {
            val array = JSONArray(json)
            buildList {
                for (i in 0 until array.length()) {
                    val value = array.optString(i).trim()
                    if (value.isNotEmpty()) add(value)
                }
            }
        }.getOrDefault(emptyList())
    }

    fun serializeMedia(media: List<DiaryMediaItem>): String {
        val array = JSONArray()
        media.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("fileName", item.fileName)
                put("type", item.type.name)
                put("caption", item.caption)
                put("thumbnailFileName", item.thumbnailFileName ?: JSONObject.NULL)
                put("createdAt", item.createdAt)
            }
            array.put(obj)
        }
        return array.toString()
    }

    fun parseMedia(json: String): List<DiaryMediaItem> {
        return runCatching {
            val array = JSONArray(json)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val fileName = obj.optString("fileName")
                    if (fileName.isNotBlank()) {
                        val thumb = if (obj.isNull("thumbnailFileName")) null else obj.optString("thumbnailFileName").takeIf { it.isNotBlank() }
                        add(
                            DiaryMediaItem(
                                id = obj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                                fileName = fileName,
                                type = MediaType.fromString(obj.optString("type")),
                                caption = obj.optString("caption", ""),
                                thumbnailFileName = thumb,
                                createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun serializeStickers(stickers: List<StickerPlacement>): String {
        val array = JSONArray()
        stickers.forEach { s ->
            val obj = JSONObject().apply {
                put("id", s.id)
                put("type", s.type.name)
                put("xFraction", s.xFraction.toDouble())
                put("yFraction", s.yFraction.toDouble())
            }
            array.put(obj)
        }
        return array.toString()
    }

    fun parseStickers(json: String): List<StickerPlacement> {
        return runCatching {
            val array = JSONArray(json)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        StickerPlacement(
                            id = obj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                            type = StickerType.fromString(obj.optString("type")),
                            xFraction = obj.optDouble("xFraction", 0.85).toFloat().coerceIn(0.05f, 0.95f),
                            yFraction = obj.optDouble("yFraction", 0.12).toFloat().coerceIn(0.05f, 0.95f)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
