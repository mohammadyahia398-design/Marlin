package com.marlin.app

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import java.io.ByteArrayOutputStream
import java.io.File

/** A font to write with: one of the phone's families, or a file the user added. */
/** [index] picks one font inside a TTC file. */
data class FontChoice(val label: String, val family: String? = null, val file: File? = null, val index: Int = 0) {
    fun typeface(bold: Boolean): Typeface {
        val style = if (bold) Typeface.BOLD else Typeface.NORMAL
        val added = file?.let { loadFont(it, index) }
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

private const val MAX_FONT = 40_000_000
private const val MAX_TTC = 64

private fun fontFolder(ctx: Context) = File(ctx.filesDir, "fonts")

private fun loadFont(file: File, index: Int = 0): Typeface? = try {
    Typeface.Builder(file).setTtcIndex(index).build()
} catch (e: Exception) {
    null
}

/** How many fonts a TTC file holds (its header: "ttcf", version, count); 1 when unreadable. */
private fun ttcCount(file: File): Int = try {
    file.inputStream().use { input ->
        val h = ByteArray(12)
        if (input.read(h) < 12) 1 else {
            val n = ((h[8].toInt() and 255) shl 24) or ((h[9].toInt() and 255) shl 16) or
                ((h[10].toInt() and 255) shl 8) or (h[11].toInt() and 255)
            n.coerceIn(1, MAX_TTC)
        }
    }
} catch (e: Exception) {
    1
}

fun addedFonts(ctx: Context): List<FontChoice> =
    (fontFolder(ctx).listFiles() ?: emptyArray())
        .filter { it.extension.lowercase() in listOf("ttf", "otf", "ttc") }
        .sortedBy { it.name }
        .flatMap { f ->
            if (f.extension.lowercase() == "ttc") {
                List(ttcCount(f)) { i -> FontChoice("${f.nameWithoutExtension} ${i + 1}", file = f, index = i) }
            } else {
                listOf(FontChoice(f.nameWithoutExtension, file = f))
            }
        }

private fun fileName(ctx: Context, uri: Uri): String? =
    ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
        if (it.moveToFirst()) it.getString(0) else null
    }

/** Copies a TTF, OTF or TTC into the app; the fonts it gives (several for a TTC), or none when unusable. Call off the main thread. */
fun importFont(ctx: Context, uri: Uri): List<FontChoice> {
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
        } ?: return emptyList()
        if (bytes.size < 12 || bytes.size > MAX_FONT) return emptyList()
        // The first four bytes tell a real font file apart.
        val tag = String(bytes, 0, 4, Charsets.ISO_8859_1)
        val extension = when (tag) {
            "OTTO" -> "otf"
            "\u0000\u0001\u0000\u0000", "true" -> "ttf"
            "ttcf" -> "ttc"
            else -> return emptyList()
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
            emptyList()
        } else if (extension == "ttc") {
            addedFonts(ctx).filter { it.file == file }
        } else {
            listOf(FontChoice(name, file = file))
        }
    } catch (e: Exception) {
        emptyList()
    }
}
