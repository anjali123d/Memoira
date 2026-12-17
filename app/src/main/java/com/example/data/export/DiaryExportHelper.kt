package com.example.data.export

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.local.DiaryEntityMapper
import com.example.data.media.MediaStorageManager
import com.example.data.model.AppearanceSettings
import com.example.data.model.BodyFontChoice
import com.example.data.model.CursiveFontChoice
import com.example.data.model.DiaryEntry
import com.example.data.model.DiaryMediaItem
import com.example.data.model.DiaryThemePalette
import com.example.data.model.DisplayFontChoice
import com.example.data.model.MediaType
import com.example.data.model.MoodOption
import com.example.data.model.PaperStyle
import com.example.data.model.StickerPlacement
import com.example.data.model.StickerType
import com.example.data.model.WallpaperPreset
import com.example.data.security.CryptoSecurityHelper
import com.example.ui.theme.PastelThemeExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class ExportedArtifact(
    val file: File,
    val savedToPublicGalleryOrDownloads: Boolean,
    val displayLocation: String
)

sealed class BackupInspectResult {
    data class RequiresPassword(val rawBytes: ByteArray) : BackupInspectResult()
    data class Invalid(val reason: String) : BackupInspectResult()
    data class Valid(
        val exportedAt: Long,
        val entries: List<DiaryEntry>,
        val customThemes: List<DiaryThemePalette>,
        val appearance: AppearanceSettings?,
        val mediaFiles: Map<String, ByteArray>,
        val wallpaperFiles: Map<String, ByteArray>
    ) : BackupInspectResult()
}

class DiaryExportHelper(
    private val context: Context,
    private val mediaStorage: MediaStorageManager
) {

    private val dateFormatter = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault())

    suspend fun exportEntryToPng(
        entry: DiaryEntry,
        appearance: AppearanceSettings
    ): ExportedArtifact? = withContext(Dispatchers.IO) {
        runCatching {
            val palette = appearance.activePalette
            val cream = PastelThemeExtractor.parseHexColor(palette.creamHex, 0xFFFFF8EF.toInt())
            val softPink = PastelThemeExtractor.parseHexColor(palette.softPinkHex, 0xFFF6DCE5.toInt())
            val lavender = PastelThemeExtractor.parseHexColor(palette.lavenderHex, 0xFFE8DFF5.toInt())
            val peach = PastelThemeExtractor.parseHexColor(palette.peachHex, 0xFFF8E4D5.toInt())
            val softBrown = PastelThemeExtractor.parseHexColor(palette.softBrownHex, 0xFF8B7168.toInt())
            val darkText = PastelThemeExtractor.parseHexColor(palette.darkTextHex, 0xFF51434A.toInt())

            val displayTf = loadDisplayTypeface(appearance.displayFont)
            val cursiveTf = loadCursiveTypeface(appearance.cursiveFont)
            val bodyTf = loadBodyTypeface(appearance.bodyFont)

            val width = 1080
            val margin = 72f
            val contentWidth = (width - margin * 2).toInt()

            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkText
                textSize = 56f
                typeface = displayTf
            }
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkText
                textSize = 34f
                typeface = bodyTf
            }
            val titleText = entry.title.ifBlank { "Untitled Page" }
            val titleLayout = StaticLayout.Builder.obtain(titleText, 0, titleText.length, titlePaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(6f, 1.1f)
                .build()

            val bodyText = entry.content.ifBlank { "(No text written on this page)" }
            val bodyLayout = StaticLayout.Builder.obtain(bodyText, 0, bodyText.length, bodyPaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(10f, 1.25f)
                .build()

            // Calculate total height dynamically
            val headerHeight = 260f
            val tagsHeight = if (entry.tags.isNotEmpty()) 76f else 20f
            val mediaCount = entry.media.size
            val mediaRows = (mediaCount + 1) / 2
            val mediaBlockHeight = if (mediaRows > 0) mediaRows * 460f + 40f else 0f
            val footerHeight = 140f
            val totalHeight = (headerHeight + titleLayout.height + 36f + bodyLayout.height + tagsHeight + mediaBlockHeight + footerHeight)
                .coerceAtLeast(1350f)
                .toInt()

            val bitmap = Bitmap.createBitmap(width, totalHeight, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            // Paper Background
            canvas.drawColor(cream)
            drawPaperPattern(canvas, width.toFloat(), totalHeight.toFloat(), entry.paperStyle, softBrown, softPink)

            // Soft Header Card
            val headerRect = RectF(44f, 44f, width - 44f, 224f)
            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = softPink }
            canvas.drawRoundRect(headerRect, 36f, 36f, headerPaint)

            val datePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkText
                textSize = 32f
                typeface = cursiveTf
            }
            canvas.drawText(dateFormatter.format(Date(entry.entryDateMillis)), 80f, 110f, datePaint)

            val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = softBrown
                textSize = 26f
                typeface = bodyTf
            }
            val favLabel = if (entry.isFavorite) "  •  ★ Favorite" else ""
            canvas.drawText("Mood: ${entry.mood.label}  •  ${entry.category}$favLabel", 80f, 165f, metaPaint)

            // Stickers in top-right area
            drawStickers(canvas, entry.stickers, width.toFloat(), totalHeight.toFloat(), softPink, lavender, peach, softBrown)

            // Title & Body
            var cursorY = headerHeight
            canvas.save()
            canvas.translate(margin, cursorY)
            titleLayout.draw(canvas)
            canvas.restore()
            cursorY += titleLayout.height + 32f

            // Divider ribbon
            val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = lavender
                strokeWidth = 5f
            }
            canvas.drawLine(margin, cursorY - 14f, margin + 200f, cursorY - 14f, divPaint)

            canvas.save()
            canvas.translate(margin, cursorY)
            bodyLayout.draw(canvas)
            canvas.restore()
            cursorY += bodyLayout.height + 28f

            // Tags
            if (entry.tags.isNotEmpty()) {
                val tagPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = softBrown
                    textSize = 26f
                    typeface = bodyTf
                }
                val tagsStr = entry.tags.joinToString("   ") { "#$it" }
                canvas.drawText(tagsStr, margin, cursorY + 24f, tagPaint)
                cursorY += 72f
            }

            // Polaroid Media Grid (2 columns)
            if (entry.media.isNotEmpty()) {
                val cardW = (contentWidth - 36f) / 2f
                val cardH = 420f
                entry.media.forEachIndexed { idx, mediaItem ->
                    val col = idx % 2
                    val row = idx / 2
                    val left = margin + col * (cardW + 36f)
                    val top = cursorY + row * (cardH + 36f)
                    drawPolaroidOnCanvas(
                        canvas = canvas,
                        mediaItem = mediaItem,
                        left = left,
                        top = top,
                        width = cardW,
                        height = cardH,
                        softPink = softPink,
                        lavender = lavender,
                        darkText = darkText,
                        bodyTf = bodyTf
                    )
                }
            }

            // Footer
            val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = softBrown
                textSize = 24f
                typeface = cursiveTf
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("My Little Diary  •  developed by Anjali Dhapa", width / 2f, totalHeight - 52f, footerPaint)

            val fileName = "MyLittleDiary_${sanitizeFilename(titleText)}_${System.currentTimeMillis()}.png"
            val outFile = File(mediaStorage.exportsDir, fileName)
            FileOutputStream(outFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            bitmap.recycle()

            val savedToGallery = savePngToPublicPictures(outFile, fileName)
            ExportedArtifact(
                file = outFile,
                savedToPublicGalleryOrDownloads = savedToGallery,
                displayLocation = if (savedToGallery) "Pictures/MyLittleDiary/$fileName" else outFile.name
            )
        }.getOrNull()
    }

    suspend fun exportEntryToPdf(
        entry: DiaryEntry,
        appearance: AppearanceSettings
    ): ExportedArtifact? = withContext(Dispatchers.IO) {
        runCatching {
            val palette = appearance.activePalette
            val cream = PastelThemeExtractor.parseHexColor(palette.creamHex, 0xFFFFF8EF.toInt())
            val softPink = PastelThemeExtractor.parseHexColor(palette.softPinkHex, 0xFFF6DCE5.toInt())
            val lavender = PastelThemeExtractor.parseHexColor(palette.lavenderHex, 0xFFE8DFF5.toInt())
            val peach = PastelThemeExtractor.parseHexColor(palette.peachHex, 0xFFF8E4D5.toInt())
            val softBrown = PastelThemeExtractor.parseHexColor(palette.softBrownHex, 0xFF8B7168.toInt())
            val darkText = PastelThemeExtractor.parseHexColor(palette.darkTextHex, 0xFF51434A.toInt())

            val displayTf = loadDisplayTypeface(appearance.displayFont)
            val cursiveTf = loadCursiveTypeface(appearance.cursiveFont)
            val bodyTf = loadBodyTypeface(appearance.bodyFont)

            val pageW = 595
            val pageH = 842
            val margin = 42f
            val contentW = (pageW - margin * 2).toInt()

            val pdf = PdfDocument()
            var pageNumber = 1
            var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNumber).create())
            var canvas = page.canvas

            fun decoratePage(c: Canvas, isFirstPage: Boolean) {
                c.drawColor(cream)
                drawPaperPattern(c, pageW.toFloat(), pageH.toFloat(), entry.paperStyle, softBrown, softPink, scale = 0.6f)
                if (isFirstPage) {
                    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = softPink }
                    c.drawRoundRect(RectF(28f, 28f, pageW - 28f, 128f), 20f, 20f, headerPaint)
                    val datePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = darkText
                        textSize = 18f
                        typeface = cursiveTf
                    }
                    c.drawText(dateFormatter.format(Date(entry.entryDateMillis)), 46f, 68f, datePaint)
                    val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = softBrown
                        textSize = 13f
                        typeface = bodyTf
                    }
                    c.drawText("Mood: ${entry.mood.label}  •  ${entry.category}", 46f, 100f, metaPaint)
                    drawStickers(c, entry.stickers, pageW.toFloat(), pageH.toFloat(), softPink, lavender, peach, softBrown, scale = 0.65f)
                }
                val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = softBrown
                    textSize = 11f
                    typeface = cursiveTf
                    textAlign = Paint.Align.CENTER
                }
                c.drawText("My Little Diary  •  Page $pageNumber  •  developed by Anjali Dhapa", pageW / 2f, pageH - 24f, footerPaint)
            }

            decoratePage(canvas, true)
            var y = 152f

            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkText
                textSize = 26f
                typeface = displayTf
            }
            val titleText = entry.title.ifBlank { "Untitled Page" }
            val titleLayout = StaticLayout.Builder.obtain(titleText, 0, titleText.length, titlePaint, contentW)
                .setLineSpacing(2f, 1.1f)
                .build()
            canvas.save()
            canvas.translate(margin, y)
            titleLayout.draw(canvas)
            canvas.restore()
            y += titleLayout.height + 16f

            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkText
                textSize = 14f
                typeface = bodyTf
            }
            val bodyText = entry.content.ifBlank { "(No text written on this page)" }
            val bodyLayout = StaticLayout.Builder.obtain(bodyText, 0, bodyText.length, bodyPaint, contentW)
                .setLineSpacing(4f, 1.25f)
                .build()

            for (line in 0 until bodyLayout.lineCount) {
                val lineTop = bodyLayout.getLineTop(line)
                val lineBottom = bodyLayout.getLineBottom(line)
                val lineHeight = (lineBottom - lineTop).toFloat()
                if (y + lineHeight > pageH - 60f) {
                    pdf.finishPage(page)
                    pageNumber++
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNumber).create())
                    canvas = page.canvas
                    decoratePage(canvas, false)
                    y = 48f
                }
                val start = bodyLayout.getLineStart(line)
                val end = bodyLayout.getLineEnd(line)
                val lineStr = bodyText.substring(start, end).trimEnd('\n')
                canvas.drawText(lineStr, margin, y - bodyLayout.getLineAscent(line), bodyPaint)
                y += lineHeight
            }
            y += 16f

            if (entry.tags.isNotEmpty()) {
                if (y + 28f > pageH - 60f) {
                    pdf.finishPage(page)
                    pageNumber++
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNumber).create())
                    canvas = page.canvas
                    decoratePage(canvas, false)
                    y = 48f
                }
                val tagPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = softBrown
                    textSize = 12f
                    typeface = bodyTf
                }
                canvas.drawText(entry.tags.joinToString("  ") { "#$it" }, margin, y + 12f, tagPaint)
                y += 32f
            }

            if (entry.media.isNotEmpty()) {
                val cardW = (contentW - 18f) / 2f
                val cardH = 210f
                var idx = 0
                while (idx < entry.media.size) {
                    if (y + cardH > pageH - 54f) {
                        pdf.finishPage(page)
                        pageNumber++
                        page = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNumber).create())
                        canvas = page.canvas
                        decoratePage(canvas, false)
                        y = 48f
                    }
                    drawPolaroidOnCanvas(
                        canvas = canvas,
                        mediaItem = entry.media[idx],
                        left = margin,
                        top = y,
                        width = cardW,
                        height = cardH,
                        softPink = softPink,
                        lavender = lavender,
                        darkText = darkText,
                        bodyTf = bodyTf,
                        compact = true
                    )
                    if (idx + 1 < entry.media.size) {
                        drawPolaroidOnCanvas(
                            canvas = canvas,
                            mediaItem = entry.media[idx + 1],
                            left = margin + cardW + 18f,
                            top = y,
                            width = cardW,
                            height = cardH,
                            softPink = softPink,
                            lavender = lavender,
                            darkText = darkText,
                            bodyTf = bodyTf,
                            compact = true
                        )
                    }
                    y += cardH + 18f
                    idx += 2
                }
            }

            pdf.finishPage(page)

            val fileName = "MyLittleDiary_${sanitizeFilename(titleText)}_${System.currentTimeMillis()}.pdf"
            val outFile = File(mediaStorage.exportsDir, fileName)
            FileOutputStream(outFile).use { out -> pdf.writeTo(out) }
            pdf.close()

            val savedDownloads = savePdfToPublicDownloads(outFile, fileName)
            ExportedArtifact(
                file = outFile,
                savedToPublicGalleryOrDownloads = savedDownloads,
                displayLocation = if (savedDownloads) "Download/MyLittleDiary/$fileName" else outFile.name
            )
        }.getOrNull()
    }

    fun exportEntriesToJson(entries: List<DiaryEntry>): String {
        val root = JSONObject().apply {
            put("app", "My Little Diary")
            put("formatVersion", 1)
            put("exportedAt", System.currentTimeMillis())
            put("entries", entriesToJsonArray(entries))
        }
        return root.toString(2)
    }

    fun parseAndValidateEntriesJson(jsonText: String): Result<List<DiaryEntry>> {
        return runCatching {
            val trimmed = jsonText.trim()
            require(trimmed.isNotEmpty()) { "Selected JSON file is empty." }
            val entriesArray = if (trimmed.startsWith("{")) {
                val obj = JSONObject(trimmed)
                val version = obj.optInt("formatVersion", 1)
                require(version in 1..5) { "Unsupported JSON format version: $version" }
                obj.optJSONArray("entries") ?: error("Missing 'entries' array in JSON.")
            } else {
                JSONArray(trimmed)
            }

            buildList {
                for (i in 0 until entriesArray.length()) {
                    val obj = entriesArray.optJSONObject(i)
                        ?: error("Entry at index $i is not a valid JSON object.")
                    val title = obj.optString("title", "").take(200)
                    val content = obj.optString("content", "")
                    require(title.isNotBlank() || content.isNotBlank()) {
                        "Entry at index $i has neither title nor content."
                    }
                    val dateMillis = obj.optLong("entryDateMillis", 0L)
                    require(dateMillis > 0L) { "Entry '$title' has invalid entryDateMillis." }

                    val tags = buildList {
                        val arr = obj.optJSONArray("tags")
                        if (arr != null) {
                            for (t in 0 until arr.length()) {
                                val s = arr.optString(t).trim()
                                if (s.isNotEmpty()) add(s.take(40))
                            }
                        }
                    }

                    val mediaJson = obj.optJSONArray("media")?.toString() ?: "[]"
                    val stickersJson = obj.optJSONArray("stickers")?.toString() ?: "[]"
                    val now = System.currentTimeMillis()
                    add(
                        DiaryEntry(
                            id = 0L,
                            uuid = obj.optString("uuid").ifBlank { UUID.randomUUID().toString() },
                            title = title,
                            content = content,
                            entryDateMillis = dateMillis,
                            createdAt = obj.optLong("createdAt", now).coerceAtLeast(1L),
                            updatedAt = obj.optLong("updatedAt", now).coerceAtLeast(1L),
                            mood = MoodOption.fromString(obj.optString("mood")),
                            category = obj.optString("category", "Personal").ifBlank { "Personal" },
                            tags = tags,
                            isFavorite = obj.optBoolean("isFavorite", false),
                            paperStyle = PaperStyle.fromString(obj.optString("paperStyle")),
                            media = DiaryEntityMapper.parseMedia(mediaJson),
                            stickers = DiaryEntityMapper.parseStickers(stickersJson)
                        )
                    )
                }
            }
        }
    }

    suspend fun createFullBackupArchive(
        entries: List<DiaryEntry>,
        customThemes: List<DiaryThemePalette>,
        appearance: AppearanceSettings,
        password: String?
    ): File = withContext(Dispatchers.IO) {
        val checksums = linkedMapOf<String, String>()
        val zipOutStream = ByteArrayOutputStream()

        fun writeEntry(zos: ZipOutputStream, path: String, bytes: ByteArray) {
            checksums[path] = CryptoSecurityHelper.sha256Hex(bytes)
            zos.putNextEntry(ZipEntry(path))
            zos.write(bytes)
            zos.closeEntry()
        }

        val entriesBytes = exportEntriesToJson(entries).toByteArray(Charsets.UTF_8)
        val themesArray = JSONArray().apply {
            customThemes.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("name", t.name)
                    put("softPinkHex", t.softPinkHex)
                    put("lavenderHex", t.lavenderHex)
                    put("creamHex", t.creamHex)
                    put("peachHex", t.peachHex)
                    put("softBrownHex", t.softBrownHex)
                    put("darkTextHex", t.darkTextHex)
                })
            }
        }
        val themesBytes = themesArray.toString(2).toByteArray(Charsets.UTF_8)

        // Note: Intentionally excludes ALL security/auth credentials (PIN, password, salts, recovery secrets)
        val appearanceObj = JSONObject().apply {
            put("activeThemeId", appearance.activePalette.id)
            put("activeThemeName", appearance.activePalette.name)
            put("softPinkHex", appearance.activePalette.softPinkHex)
            put("lavenderHex", appearance.activePalette.lavenderHex)
            put("creamHex", appearance.activePalette.creamHex)
            put("peachHex", appearance.activePalette.peachHex)
            put("softBrownHex", appearance.activePalette.softBrownHex)
            put("darkTextHex", appearance.activePalette.darkTextHex)
            put("activeThemeIsCustom", appearance.activePalette.isCustom)
            put("wallpaperPreset", appearance.wallpaperPreset.name)
            put("customWallpaperFileName", appearance.customWallpaperFileName ?: JSONObject.NULL)
            put("wallpaperOpacity", appearance.wallpaperOpacity.toDouble())
            put("displayFont", appearance.displayFont.name)
            put("cursiveFont", appearance.cursiveFont.name)
            put("bodyFont", appearance.bodyFont.name)
        }
        val appearanceBytes = appearanceObj.toString(2).toByteArray(Charsets.UTF_8)

        // First collect media & wallpaper bytes
        val mediaPayloads = linkedMapOf<String, ByteArray>()
        entries.flatMap { it.media }.forEach { item ->
            val file = mediaStorage.getMediaFile(item.fileName)
            if (file.exists() && file.isFile) {
                mediaPayloads["media/${item.fileName}"] = file.readBytes()
            }
            item.thumbnailFileName?.let { thumb ->
                val thumbFile = mediaStorage.getMediaFile(thumb)
                if (thumbFile.exists() && thumbFile.isFile) {
                    mediaPayloads["media/$thumb"] = thumbFile.readBytes()
                }
            }
        }

        val wallpaperPayloads = linkedMapOf<String, ByteArray>()
        appearance.customWallpaperFileName?.let { wp ->
            val wpFile = mediaStorage.getWallpaperFile(wp)
            if (wpFile.exists() && wpFile.isFile) {
                wallpaperPayloads["wallpapers/$wp"] = wpFile.readBytes()
            }
        }

        ZipOutputStream(zipOutStream).use { zos ->
            writeEntry(zos, "entries.json", entriesBytes)
            writeEntry(zos, "themes.json", themesBytes)
            writeEntry(zos, "appearance.json", appearanceBytes)
            mediaPayloads.forEach { (path, bytes) -> writeEntry(zos, path, bytes) }
            wallpaperPayloads.forEach { (path, bytes) -> writeEntry(zos, path, bytes) }

            val manifest = JSONObject().apply {
                put("app", "My Little Diary")
                put("backupVersion", 1)
                put("exportedAt", System.currentTimeMillis())
                put("includesAuthSecrets", false)
                put("entryCount", entries.size)
                put("themeCount", customThemes.size)
                put("mediaCount", mediaPayloads.size)
                put("checksums", JSONObject().apply {
                    checksums.forEach { (k, v) -> put(k, v) }
                })
            }
            zos.putNextEntry(ZipEntry("manifest.json"))
            zos.write(manifest.toString(2).toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }

        val rawZip = zipOutStream.toByteArray()
        val finalBytes = if (!password.isNullOrBlank()) {
            val enc = CryptoSecurityHelper.encryptAesGcm(rawZip, password)
            JSONObject().apply {
                put("format", "MLD_ENCRYPTED_BACKUP_V1")
                put("salt", enc.saltBase64)
                put("iv", enc.ivBase64)
                put("ciphertext", enc.ciphertextBase64)
            }.toString().toByteArray(Charsets.UTF_8)
        } else {
            rawZip
        }

        val ext = if (!password.isNullOrBlank()) "mldenc" else "mldbackup"
        val outFile = File(mediaStorage.exportsDir, "MyLittleDiary_Backup_${System.currentTimeMillis()}.$ext")
        FileOutputStream(outFile).use { it.write(finalBytes) }
        outFile
    }

    suspend fun inspectBackupArchive(bytes: ByteArray, password: String?): BackupInspectResult = withContext(Dispatchers.IO) {
        if (bytes.isEmpty()) return@withContext BackupInspectResult.Invalid("Backup file is empty.")

        // Check if encrypted JSON envelope
        val isZipHeader = bytes.size >= 2 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()
        val zipBytes: ByteArray = if (!isZipHeader) {
            val jsonAttempt = runCatching { JSONObject(String(bytes, Charsets.UTF_8)) }.getOrNull()
            if (jsonAttempt?.optString("format") == "MLD_ENCRYPTED_BACKUP_V1") {
                if (password.isNullOrBlank()) {
                    return@withContext BackupInspectResult.RequiresPassword(bytes)
                }
                val decrypted = runCatching {
                    CryptoSecurityHelper.decryptAesGcm(
                        saltBase64 = jsonAttempt.getString("salt"),
                        ivBase64 = jsonAttempt.getString("iv"),
                        ciphertextBase64 = jsonAttempt.getString("ciphertext"),
                        password = password
                    )
                }.getOrElse {
                    return@withContext BackupInspectResult.Invalid("Incorrect backup password or corrupted encrypted file.")
                }
                decrypted
            } else {
                return@withContext BackupInspectResult.Invalid("Unrecognized backup file format.")
            }
        } else {
            bytes
        }

        val files = linkedMapOf<String, ByteArray>()
        val readOk = runCatching {
            ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val name = entry.name
                        // Prevent zip path traversal
                        require(!name.contains("..") && !name.startsWith("/")) {
                            "Invalid archive entry path: $name"
                        }
                        files[name] = zis.readBytes()
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }
        if (readOk.isFailure) {
            return@withContext BackupInspectResult.Invalid("Archive could not be unpacked: ${readOk.exceptionOrNull()?.message}")
        }

        val manifestBytes = files["manifest.json"]
            ?: return@withContext BackupInspectResult.Invalid("Missing manifest.json in backup archive.")

        val manifest = runCatching { JSONObject(String(manifestBytes, Charsets.UTF_8)) }.getOrElse {
            return@withContext BackupInspectResult.Invalid("Corrupted manifest.json.")
        }

        val checksumsObj = manifest.optJSONObject("checksums")
            ?: return@withContext BackupInspectResult.Invalid("Manifest missing file checksums.")

        val keys = checksumsObj.keys()
        while (keys.hasNext()) {
            val filePath = keys.next()
            val expectedHash = checksumsObj.optString(filePath)
            val fileBytes = files[filePath]
                ?: return@withContext BackupInspectResult.Invalid("Missing file '$filePath' listed in manifest.")
            val actualHash = CryptoSecurityHelper.sha256Hex(fileBytes)
            if (!actualHash.equals(expectedHash, ignoreCase = true)) {
                return@withContext BackupInspectResult.Invalid("Checksum mismatch for '$filePath'. Backup may be tampered or corrupted.")
            }
        }

        val entriesBytes = files["entries.json"]
            ?: return@withContext BackupInspectResult.Invalid("Backup missing entries.json.")
        val parsedEntries = parseAndValidateEntriesJson(String(entriesBytes, Charsets.UTF_8)).getOrElse {
            return@withContext BackupInspectResult.Invalid("Invalid entries.json: ${it.message}")
        }

        val themes = buildList {
            files["themes.json"]?.let { tb ->
                runCatching {
                    val arr = JSONArray(String(tb, Charsets.UTF_8))
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        add(
                            DiaryThemePalette(
                                id = o.getString("id"),
                                name = o.getString("name"),
                                softPinkHex = o.getString("softPinkHex"),
                                lavenderHex = o.getString("lavenderHex"),
                                creamHex = o.getString("creamHex"),
                                peachHex = o.getString("peachHex"),
                                softBrownHex = o.getString("softBrownHex"),
                                darkTextHex = o.getString("darkTextHex"),
                                isCustom = true
                            )
                        )
                    }
                }
            }
        }

        val appearance = files["appearance.json"]?.let { ab ->
            runCatching {
                val o = JSONObject(String(ab, Charsets.UTF_8))
                val palette = DiaryThemePalette(
                    id = o.optString("activeThemeId", DiaryThemePalette.DefaultPastel.id),
                    name = o.optString("activeThemeName", DiaryThemePalette.DefaultPastel.name),
                    softPinkHex = o.optString("softPinkHex", DiaryThemePalette.DefaultPastel.softPinkHex),
                    lavenderHex = o.optString("lavenderHex", DiaryThemePalette.DefaultPastel.lavenderHex),
                    creamHex = o.optString("creamHex", DiaryThemePalette.DefaultPastel.creamHex),
                    peachHex = o.optString("peachHex", DiaryThemePalette.DefaultPastel.peachHex),
                    softBrownHex = o.optString("softBrownHex", DiaryThemePalette.DefaultPastel.softBrownHex),
                    darkTextHex = o.optString("darkTextHex", DiaryThemePalette.DefaultPastel.darkTextHex),
                    isCustom = o.optBoolean("activeThemeIsCustom", false)
                )
                AppearanceSettings(
                    activePalette = palette,
                    wallpaperPreset = WallpaperPreset.fromString(o.optString("wallpaperPreset")),
                    customWallpaperFileName = if (o.isNull("customWallpaperFileName")) null else o.optString("customWallpaperFileName"),
                    wallpaperOpacity = o.optDouble("wallpaperOpacity", 0.35).toFloat(),
                    displayFont = DisplayFontChoice.fromString(o.optString("displayFont")),
                    cursiveFont = CursiveFontChoice.fromString(o.optString("cursiveFont")),
                    bodyFont = BodyFontChoice.fromString(o.optString("bodyFont"))
                )
            }.getOrNull()
        }

        val mediaFiles = files.filterKeys { it.startsWith("media/") }
            .mapKeys { it.key.removePrefix("media/") }
        val wallpaperFiles = files.filterKeys { it.startsWith("wallpapers/") }
            .mapKeys { it.key.removePrefix("wallpapers/") }

        BackupInspectResult.Valid(
            exportedAt = manifest.optLong("exportedAt", System.currentTimeMillis()),
            entries = parsedEntries,
            customThemes = themes,
            appearance = appearance,
            mediaFiles = mediaFiles,
            wallpaperFiles = wallpaperFiles
        )
    }

    private fun entriesToJsonArray(entries: List<DiaryEntry>): JSONArray {
        return JSONArray().apply {
            entries.forEach { entry ->
                put(JSONObject().apply {
                    put("uuid", entry.uuid)
                    put("title", entry.title)
                    put("content", entry.content)
                    put("entryDateMillis", entry.entryDateMillis)
                    put("createdAt", entry.createdAt)
                    put("updatedAt", entry.updatedAt)
                    put("mood", entry.mood.name)
                    put("category", entry.category)
                    put("tags", JSONArray(entry.tags))
                    put("isFavorite", entry.isFavorite)
                    put("paperStyle", entry.paperStyle.name)
                    put("media", JSONArray(DiaryEntityMapper.serializeMedia(entry.media)))
                    put("stickers", JSONArray(DiaryEntityMapper.serializeStickers(entry.stickers)))
                })
            }
        }
    }

    private fun drawPaperPattern(
        canvas: Canvas,
        width: Float,
        height: Float,
        style: PaperStyle,
        softBrown: Int,
        softPink: Int,
        scale: Float = 1f
    ) {
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(42, Color.red(softBrown), Color.green(softBrown), Color.blue(softBrown))
            strokeWidth = 1.6f * scale
        }
        val marginPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(120, Color.red(softPink), Color.green(softPink), Color.blue(softPink))
            strokeWidth = 2.5f * scale
        }
        when (style) {
            PaperStyle.LINED -> {
                val step = 52f * scale
                var y = 240f * scale
                while (y < height - 60f * scale) {
                    canvas.drawLine(40f * scale, y, width - 40f * scale, y, linePaint)
                    y += step
                }
                canvas.drawLine(64f * scale, 40f * scale, 64f * scale, height - 40f * scale, marginPaint)
            }
            PaperStyle.DOTTED -> {
                val step = 40f * scale
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(65, Color.red(softBrown), Color.green(softBrown), Color.blue(softBrown))
                }
                var y = 40f * scale
                while (y < height - 40f * scale) {
                    var x = 40f * scale
                    while (x < width - 40f * scale) {
                        canvas.drawCircle(x, y, 2.2f * scale, dotPaint)
                        x += step
                    }
                    y += step
                }
            }
            PaperStyle.GRID -> {
                val step = 42f * scale
                var y = 36f * scale
                while (y < height - 36f * scale) {
                    canvas.drawLine(36f * scale, y, width - 36f * scale, y, linePaint)
                    y += step
                }
                var x = 36f * scale
                while (x < width - 36f * scale) {
                    canvas.drawLine(x, 36f * scale, x, height - 36f * scale, linePaint)
                    x += step
                }
            }
            PaperStyle.BLANK -> Unit
        }
    }

    private fun drawStickers(
        canvas: Canvas,
        stickers: List<StickerPlacement>,
        width: Float,
        height: Float,
        softPink: Int,
        lavender: Int,
        peach: Int,
        softBrown: Int,
        scale: Float = 1f
    ) {
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = softBrown
            textSize = 26f * scale
            textAlign = Paint.Align.CENTER
        }
        stickers.take(5).forEachIndexed { idx, s ->
            val cx = (width * s.xFraction).coerceIn(60f * scale, width - 60f * scale)
            val cy = (height * 0.14f + idx * 54f * scale).coerceAtMost(height - 90f * scale)
            badgePaint.color = when (idx % 3) {
                0 -> lavender
                1 -> peach
                else -> softPink
            }
            canvas.drawCircle(cx, cy, 24f * scale, badgePaint)
            canvas.drawText(s.type.emojiFallback, cx, cy + 9f * scale, textPaint)
        }
    }

    private fun drawPolaroidOnCanvas(
        canvas: Canvas,
        mediaItem: DiaryMediaItem,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        softPink: Int,
        lavender: Int,
        darkText: Int,
        bodyTf: Typeface,
        compact: Boolean = false
    ) {
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(30, 81, 67, 74)
        }
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val pad = if (compact) 8f else 14f
        val captionArea = if (compact) 34f else 64f
        canvas.drawRoundRect(RectF(left + 4f, top + 6f, left + width + 4f, top + height + 6f), 12f, 12f, shadowPaint)
        canvas.drawRoundRect(RectF(left, top, left + width, top + height), 12f, 12f, framePaint)

        val imgRect = RectF(left + pad, top + pad, left + width - pad, top + height - captionArea)
        val fileName = if (mediaItem.type == MediaType.VIDEO) {
            mediaItem.thumbnailFileName
        } else {
            mediaItem.fileName
        }
        val imgFile = fileName?.let { mediaStorage.getMediaFile(it) }
        val bmp = if (imgFile != null && imgFile.exists()) {
            decodeSampledBitmap(imgFile, imgRect.width().toInt().coerceAtLeast(100), imgRect.height().toInt().coerceAtLeast(100))
        } else null

        if (bmp != null) {
            canvas.drawBitmap(bmp, null, imgRect, null)
            bmp.recycle()
        } else {
            val placeholderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lavender }
            canvas.drawRect(imgRect, placeholderPaint)
        }

        if (mediaItem.type == MediaType.VIDEO) {
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(170, 81, 67, 74) }
            canvas.drawCircle(imgRect.centerX(), imgRect.centerY(), if (compact) 16f else 28f, badgePaint)
            val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = if (compact) 12f else 22f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("▶", imgRect.centerX(), imgRect.centerY() + (if (compact) 4f else 8f), labelPaint)
        }

        // Washi tape strip on top center
        val tapePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(210, Color.red(softPink), Color.green(softPink), Color.blue(softPink))
        }
        val tapeW = width * 0.34f
        val tapeH = if (compact) 12f else 22f
        canvas.save()
        canvas.rotate(-6f, left + width / 2f, top)
        canvas.drawRect(left + (width - tapeW) / 2f, top - tapeH / 2f, left + (width + tapeW) / 2f, top + tapeH / 2f, tapePaint)
        canvas.restore()

        val capText = mediaItem.caption.ifBlank {
            if (mediaItem.type == MediaType.VIDEO) "Video Memory" else "Sweet Memory"
        }
        val capPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkText
            textSize = if (compact) 10f else 22f
            typeface = bodyTf
            textAlign = Paint.Align.CENTER
        }
        val truncated = if (capText.length > 28) capText.take(26) + "…" else capText
        canvas.drawText(truncated, left + width / 2f, top + height - (if (compact) 12f else 22f), capPaint)
    }

    private fun decodeSampledBitmap(file: File, reqW: Int, reqH: Int): Bitmap? {
        return runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            var sample = 1
            while (opts.outWidth / sample > reqW * 2 || opts.outHeight / sample > reqH * 2) {
                sample *= 2
            }
            BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply {
                inSampleSize = sample
            })
        }.getOrNull()
    }

    private fun savePngToPublicPictures(source: File, fileName: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        return runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/MyLittleDiary")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            resolver.openOutputStream(uri)?.use { out -> source.inputStream().use { it.copyTo(out) } }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        }.getOrDefault(false)
    }

    private fun savePdfToPublicDownloads(source: File, fileName: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        return runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/MyLittleDiary")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
            resolver.openOutputStream(uri)?.use { out -> source.inputStream().use { it.copyTo(out) } }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        }.getOrDefault(false)
    }

    private fun loadDisplayTypeface(choice: DisplayFontChoice): Typeface {
        val resId = when (choice) {
            DisplayFontChoice.PLAYFAIR_DISPLAY -> R.font.playfair_display
            DisplayFontChoice.CORMORANT_GARAMOND -> R.font.cormorant_garamond
            DisplayFontChoice.LORA -> R.font.lora
        }
        return ResourcesCompat.getFont(context, resId) ?: Typeface.SERIF
    }

    private fun loadCursiveTypeface(choice: CursiveFontChoice): Typeface {
        val resId = when (choice) {
            CursiveFontChoice.PACIFICO -> R.font.pacifico
            CursiveFontChoice.DANCING_SCRIPT -> R.font.dancing_script
            CursiveFontChoice.CAVEAT -> R.font.caveat
        }
        return ResourcesCompat.getFont(context, resId) ?: Typeface.SERIF
    }

    private fun loadBodyTypeface(choice: BodyFontChoice): Typeface {
        val resId = when (choice) {
            BodyFontChoice.QUICKSAND -> R.font.quicksand
            BodyFontChoice.NUNITO -> R.font.nunito
            BodyFontChoice.PLUS_JAKARTA_SANS -> R.font.plus_jakarta_sans
        }
        return ResourcesCompat.getFont(context, resId) ?: Typeface.SANS_SERIF
    }

    private fun sanitizeFilename(name: String): String {
        return name.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(28).ifBlank { "Page" }
    }
}
