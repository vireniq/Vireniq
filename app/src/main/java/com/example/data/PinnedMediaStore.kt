package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

enum class HubMediaKind(val label: String) {
    VIDEO("Video"),
    PHOTO("Photo")
}

enum class HubMediaSource(val label: String) {
    DEVICE_PICKED("Device"),
    EXPORT("Export"),
    DRAFT("Draft")
}

data class HubMediaItem(
    val id: String = "hub_" + UUID.randomUUID().toString().replace("-", "").take(10),
    val title: String,
    val uriString: String,
    val kind: HubMediaKind,
    val source: HubMediaSource,
    val durationMs: Long = 0L,
    val addedAtMs: Long = System.currentTimeMillis(),
    val projectId: String? = null,
    val formatLabel: String = ""
) {
    val uri: Uri get() = Uri.parse(uriString)
}

/**
 * Lightweight zero-permission persistent store holding user-picked device media
 * (photos & videos selected via Photo Picker or OpenDocument) so they appear inside
 * the combined Media Hub alongside Vreniq exports and drafts across restarts.
 */
class PinnedMediaStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("vreniq_pinned_media", Context.MODE_PRIVATE)
    private val key = "pinned_items_json"

    private val _items = MutableStateFlow(load())
    val items: StateFlow<List<HubMediaItem>> = _items.asStateFlow()

    fun addAll(newItems: List<HubMediaItem>) {
        if (newItems.isEmpty()) return
        val incomingUris = newItems.map { it.uriString }.toSet()
        val updated = (newItems + _items.value.filterNot { it.uriString in incomingUris }).take(240)
        _items.value = updated
        save(updated)
    }

    fun remove(id: String) {
        val updated = _items.value.filterNot { it.id == id }
        _items.value = updated
        save(updated)
    }

    fun removeByUri(uriString: String) {
        val updated = _items.value.filterNot { it.uriString == uriString }
        _items.value = updated
        save(updated)
    }

    fun clearAll() {
        _items.value = emptyList()
        prefs.edit().remove(key).apply()
    }

    private fun save(list: List<HubMediaItem>) {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("uriString", item.uriString)
                    put("kind", item.kind.name)
                    put("source", item.source.name)
                    put("durationMs", item.durationMs)
                    put("addedAtMs", item.addedAtMs)
                    put("formatLabel", item.formatLabel)
                }
            )
        }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    private fun load(): List<HubMediaItem> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                val o = arr.optJSONObject(idx) ?: return@mapNotNull null
                val uri = o.optString("uriString").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val kind = runCatching { HubMediaKind.valueOf(o.optString("kind")) }.getOrDefault(HubMediaKind.VIDEO)
                val source = runCatching { HubMediaSource.valueOf(o.optString("source")) }.getOrDefault(HubMediaSource.DEVICE_PICKED)
                HubMediaItem(
                    id = o.optString("id", "hub_$idx"),
                    title = o.optString("title", if (kind == HubMediaKind.VIDEO) "Video" else "Photo"),
                    uriString = uri,
                    kind = kind,
                    source = source,
                    durationMs = o.optLong("durationMs", 0L),
                    addedAtMs = o.optLong("addedAtMs", System.currentTimeMillis()),
                    formatLabel = o.optString("formatLabel", if (kind == HubMediaKind.VIDEO) "VIDEO" else "PHOTO")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

object HubMediaHelper {

    private val thumbCache = object : LruCache<String, Bitmap>(48) {}

    suspend fun resolvePickedItem(
        context: Context,
        uri: Uri,
        forceKind: HubMediaKind? = null
    ): HubMediaItem = withContext(Dispatchers.IO) {
        // Persist read access when supported (e.g., SAF / OpenDocument & Photo Picker grants)
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }

        val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty().lowercase(Locale.US)
        val displayName = queryDisplayName(context, uri)
            ?: uri.lastPathSegment?.substringAfterLast('/')?.substringBefore('?')
            ?: "Media Item"

        val ext = displayName.substringAfterLast('.', "").uppercase(Locale.US).take(6)
        val inferredVideo = forceKind == HubMediaKind.VIDEO ||
            mime.startsWith("video/") ||
            ext in setOf("MP4", "MKV", "MOV", "AVI", "WEBM", "3GP", "M4V", "FLV", "TS")
        val kind = forceKind ?: if (inferredVideo) HubMediaKind.VIDEO else HubMediaKind.PHOTO

        val durationMs = if (kind == HubMediaKind.VIDEO) {
            extractVideoDurationMs(context, uri)
        } else {
            0L
        }

        val formatBadge = when {
            ext.isNotBlank() && ext.length <= 5 -> ext
            mime.contains("mkv") || mime.contains("matroska") -> "MKV"
            mime.contains("mp4") -> "MP4"
            mime.contains("webm") -> "WEBM"
            mime.contains("png") -> "PNG"
            mime.contains("webp") -> "WEBP"
            mime.contains("jpeg") || mime.contains("jpg") -> "JPG"
            kind == HubMediaKind.VIDEO -> "VIDEO"
            else -> "PHOTO"
        }

        HubMediaItem(
            title = displayName,
            uriString = uri.toString(),
            kind = kind,
            source = HubMediaSource.DEVICE_PICKED,
            durationMs = durationMs,
            addedAtMs = System.currentTimeMillis(),
            formatLabel = formatBadge
        )
    }

    suspend fun loadVideoThumbnail(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        val cacheKey = uri.toString()
        thumbCache.get(cacheKey)?.let { return@withContext it }

        val mmr = MediaMetadataRetriever()
        val bmp = try {
            mmr.setDataSource(context, uri)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                mmr.getScaledFrameAtTime(
                    1_000_000L,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                    480,
                    320
                )
            } else {
                mmr.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            }
        } catch (_: Exception) {
            null
        } finally {
            runCatching { mmr.release() }
        }

        if (bmp != null) {
            thumbCache.put(cacheKey, bmp)
        }
        bmp
    }

    fun isUriAccessible(context: Context, uri: Uri): Boolean {
        return try {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
        } catch (_: Exception) {
            false
        }
    }

    fun buildUnifiedHubItems(
        pinned: List<HubMediaItem>,
        exports: List<ExportHistoryItem>,
        projects: List<StudioProject>
    ): List<HubMediaItem> {
        val result = ArrayList<HubMediaItem>(pinned.size + exports.size + projects.size)
        val seenKeys = HashSet<String>()

        // 1. Vreniq saved exports (images, videos, GIFs)
        exports.forEach { exp ->
            val mime = exp.mimeType.lowercase(Locale.US)
            if (!mime.startsWith("audio/")) {
                val kind = if (mime.startsWith("video/")) HubMediaKind.VIDEO else HubMediaKind.PHOTO
                val key = exp.uriString
                if (seenKeys.add(key)) {
                    result.add(
                        HubMediaItem(
                            id = "exp_${exp.id}",
                            title = exp.title,
                            uriString = exp.uriString,
                            kind = kind,
                            source = HubMediaSource.EXPORT,
                            durationMs = 0L,
                            addedAtMs = exp.createdAtMs,
                            formatLabel = exp.formatLabel.ifBlank { if (kind == HubMediaKind.VIDEO) "MP4" else "JPG" }
                        )
                    )
                }
            }
        }

        // 2. Pinned device media picked by user
        pinned.forEach { item ->
            if (seenKeys.add(item.uriString)) {
                result.add(item)
            }
        }

        // 3. Studio drafts (video & photo projects with media attached)
        projects.forEach { p ->
            when (p.kind) {
                ProjectKind.VIDEO -> {
                    val clipUri = p.clips.firstOrNull { !it.uriString.isNullOrBlank() }?.uriString
                    if (!clipUri.isNullOrBlank()) {
                        result.add(
                            HubMediaItem(
                                id = "draft_${p.id}",
                                title = p.title,
                                uriString = clipUri,
                                kind = HubMediaKind.VIDEO,
                                source = HubMediaSource.DRAFT,
                                durationMs = p.totalDurationMs,
                                addedAtMs = p.updatedAtMs,
                                projectId = p.id,
                                formatLabel = p.aspectRatio.label
                            )
                        )
                    }
                }
                ProjectKind.PHOTO -> {
                    val photoUri = p.photoUriString
                    if (!photoUri.isNullOrBlank()) {
                        result.add(
                            HubMediaItem(
                                id = "draft_${p.id}",
                                title = p.title,
                                uriString = photoUri,
                                kind = HubMediaKind.PHOTO,
                                source = HubMediaSource.DRAFT,
                                durationMs = 0L,
                                addedAtMs = p.updatedAtMs,
                                projectId = p.id,
                                formatLabel = "DRAFT"
                            )
                        )
                    }
                }
                ProjectKind.AUDIO -> Unit
            }
        }

        return result.sortedByDescending { it.addedAtMs }
    }

    suspend fun convertAndSavePhoto(
        context: Context,
        sourceUri: Uri,
        title: String,
        format: Bitmap.CompressFormat,
        extension: String,
        mimeType: String,
        quality: Int = 92
    ): Uri? = withContext(Dispatchers.IO) {
        val bmp = try {
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input)
            }
        } catch (_: Exception) {
            null
        } ?: return@withContext null

        val safeName = title.substringBeforeLast('.').replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "vreniq_photo" }
        val fileName = "${safeName}_${System.currentTimeMillis()}.$extension"
        val resolver = context.contentResolver
        val values = android.content.ContentValues().apply {
            put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(android.provider.MediaStore.Images.Media.MIME_TYPE, mimeType)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "${android.os.Environment.DIRECTORY_PICTURES}/Vreniq")
                put(android.provider.MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val outUri = resolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext null
        try {
            resolver.openOutputStream(outUri)?.use { out ->
                bmp.compress(format, quality, out)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(android.provider.MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(outUri, values, null, null)
            }
            outUri
        } catch (_: Exception) {
            runCatching { resolver.delete(outUri, null, null) }
            null
        } finally {
            if (!bmp.isRecycled) bmp.recycle()
        }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) c.getString(idx) else null
                } else null
            }
        }.getOrNull()
    }

    private fun extractVideoDurationMs(context: Context, uri: Uri): Long {
        val mmr = MediaMetadataRetriever()
        return try {
            mmr.setDataSource(context, uri)
            mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            runCatching { mmr.release() }
        }
    }
}
