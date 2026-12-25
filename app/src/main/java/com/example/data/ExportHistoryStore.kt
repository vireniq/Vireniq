package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lightweight persistent store keeping the user's recent exported photos, videos, GIFs,
 * collages, and slideshows so they can preview, re-share, or delete records anytime.
 */
class ExportHistoryStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("vreniq_export_history", Context.MODE_PRIVATE)
    private val key = "items_json"

    private val _items = MutableStateFlow(load())
    val items: StateFlow<List<ExportHistoryItem>> = _items.asStateFlow()

    fun add(item: ExportHistoryItem) {
        val updated = (listOf(item) + _items.value.filterNot { it.uriString == item.uriString }).take(60)
        _items.value = updated
        save(updated)
    }

    fun remove(id: String) {
        val updated = _items.value.filterNot { it.id == id }
        _items.value = updated
        save(updated)
    }

    fun clearAll() {
        _items.value = emptyList()
        prefs.edit().remove(key).apply()
    }

    private fun save(list: List<ExportHistoryItem>) {
        val arr = JSONArray()
        list.forEach { it ->
            arr.put(
                JSONObject().apply {
                    put("id", it.id)
                    put("title", it.title)
                    put("uriString", it.uriString)
                    put("mimeType", it.mimeType)
                    put("formatLabel", it.formatLabel)
                    put("createdAtMs", it.createdAtMs)
                }
            )
        }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    private fun load(): List<ExportHistoryItem> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                val o = arr.optJSONObject(idx) ?: return@mapNotNull null
                val uri = o.optString("uriString").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                ExportHistoryItem(
                    id = o.optString("id", "exp_$idx"),
                    title = o.optString("title", "Vreniq Export"),
                    uriString = uri,
                    mimeType = o.optString("mimeType", "image/jpeg"),
                    formatLabel = o.optString("formatLabel", "Saved"),
                    createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis())
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
