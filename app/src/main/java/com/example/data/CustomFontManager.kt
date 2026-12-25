package com.example.data

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.ui.text.font.FontFamily
import java.io.File
import java.io.FileOutputStream

data class ImportedFont(
    val name: String,
    val path: String
)

/**
 * Manages user-imported .ttf / .otf fonts saved safely inside app-private filesDir/fonts/
 * using zero-permission OpenDocument picker.
 */
object CustomFontManager {
    private const val PREFS_NAME = "vreniq_custom_fonts"
    private const val KEY_LIST = "fonts_list"
    private val cache = mutableMapOf<String, FontFamily>()

    fun listFonts(context: Context): List<ImportedFont> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LIST, "")
            .orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split("\n")
            .mapNotNull { line ->
                val parts = line.split("|", limit = 2)
                if (parts.size == 2 && File(parts[1]).exists()) ImportedFont(parts[0], parts[1]) else null
            }
    }

    fun importFont(context: Context, uri: Uri, displayNameHint: String? = null): Result<ImportedFont> = runCatching {
        val dir = File(context.filesDir, "fonts").apply { mkdirs() }
        val resolvedName = (displayNameHint ?: queryDisplayName(context, uri) ?: "Custom Font")
            .substringBeforeLast(".")
            .replace("|", " ")
            .trim()
            .ifBlank { "Custom Font" }
        val safeFile = resolvedName.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(28)
        val dest = File(dir, "${safeFile}_${System.currentTimeMillis()}.ttf")
        context.contentResolver.openInputStream(uri)?.use { inp ->
            FileOutputStream(dest).use { out -> inp.copyTo(out) }
        } ?: error("Cannot read selected font file")

        // Validate font actually parses
        val tf = Typeface.createFromFile(dest)
            ?: error("Unsupported font format")
        cache[dest.absolutePath] = FontFamily(tf)

        val item = ImportedFont(name = resolvedName, path = dest.absolutePath)
        val existing = listFonts(context).filterNot { it.path == item.path }
        val updated = listOf(item) + existing
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LIST, updated.joinToString("\n") { "${it.name}|${it.path}" })
            .apply()
        item
    }

    fun resolveFontFamily(path: String?): FontFamily? {
        if (path.isNullOrBlank()) return null
        cache[path]?.let { return it }
        val file = File(path)
        if (!file.exists()) return null
        return runCatching {
            val tf = Typeface.createFromFile(file)
            FontFamily(tf).also { cache[path] = it }
        }.getOrNull()
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()
}
