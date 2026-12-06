package com.marlin.app

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import java.io.ByteArrayOutputStream
import java.io.File

/** A font to write with: one of the phone's families, or a file the user added. */
data class FontChoice(val label: String, val family: String? = null, val file: File? = null) {
    fun typeface(bold: Boolean): Typeface {
        val style = if (bold) Typeface.BOLD else Typeface.NORMAL
        val added = file?.let { loadFont(it) }
        return if (added != null) Typeface.create(added, style) else Typeface.create(family ?: "sans-serif", style)
    }
}

val SystemFonts = listOf(
    FontChoice("عادي", "sans-serif"),
    FontChoice("ضيّق", "sans-serif-condensed"),
    FontChoice("ثقيل", "sans-serif-black"),
    FontChoice("خفيف", "sans-serif-light"),
    FontChoice("Serif", "serif"),
    FontChoice("Mono", "monospace"),
    FontChoice("يدوي", "cursive"),
    FontChoice("Casual", "casual"),
)

private const val MAX_FONT = 15_000_000

private fun fontFolder(ctx: Context) = File(ctx.filesDir, "fonts")

private fun loadFont(file: File): Typeface? = try {
    Typeface.Builder(file).build()
} catch (e: Exception) {
    null
}

fun addedFonts(ctx: Context): List<FontChoice> =
    (fontFolder(ctx).listFiles() ?: emptyArray())
        .filter { it.extension.lowercase() in listOf("ttf", "otf") }
        .sortedBy { it.name }
        .map { FontChoice(it.nameWithoutExtension, file = it) }

private fun fileName(ctx: Context, uri: Uri): String? =
    ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
        if (it.moveToFirst()) it.getString(0) else null
    }

/** Copies a TTF or OTF into the app; null when the file is not a usable font. Call off the main thread. */
fun importFont(ctx: Context, uri: Uri): FontChoice? {
    return try {
        val bytes = ctx.contentResolver.openInputStream(uri)?.use { input ->
            val out = ByteArrayOutputStream()
            val chunk = ByteArray(65536)
            while (out.size() <= MAX_FONT) {
                val n = input.read(chunk)
                if (n < 0) break
                out.write(chunk, 0, n)
            }
            out.toByteArray()
        } ?: return null
        if (bytes.size < 12 || bytes.size > MAX_FONT) return null
        // The first four bytes tell a real font file apart.
        val tag = String(bytes, 0, 4, Charsets.ISO_8859_1)
        val extension = when (tag) {
            "OTTO" -> "otf"
            "\u0000\u0001\u0000\u0000", "true" -> "ttf"
            else -> return null
        }
        val name = (fileName(ctx, uri) ?: "font")
            .substringBeforeLast('.')
            .replace(Regex("[^\\p{L}\\p{N} _-]"), "")
            .take(40)
            .ifBlank { "font" }
        val folder = fontFolder(ctx)
        folder.mkdirs()
        val file = File(folder, "$name.$extension")
        file.writeBytes(bytes)
        if (loadFont(file) == null) {
            file.delete()
            null
        } else {
            FontChoice(name, file = file)
        }
    } catch (e: Exception) {
        null
    }
}
