package com.marlin.app

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.RandomAccessFile

/** A font to write with: one of the phone's families, or a file the user added. */
/** [index] picks one font inside a TTC file. */
data class FontChoice(val label: String, val family: String? = null, val file: File? = null, val index: Int = 0) {
    /** [axes] are variable-font settings by tag (e.g. wght); when given they replace the bold switch. */
    fun typeface(bold: Boolean, axes: Map<String, Float> = emptyMap()): Typeface {
        if (file != null && axes.isNotEmpty()) {
            val settings = axes.entries.joinToString(",") { "'${it.key}' ${it.value}" }
            val made = try {
                Typeface.Builder(file).setTtcIndex(index).setFontVariationSettings(settings).build()
            } catch (e: Exception) {
                null
            }
            if (made != null) return made
        }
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

/** One axis of a variable font: its 4-letter [tag], range and default. */
data class FontAxis(val tag: String, val min: Float, val def: Float, val max: Float)

/** The axes of a variable font (its fvar table); empty for an ordinary font or an unreadable file. */
fun fontAxes(file: File, index: Int = 0): List<FontAxis> = try {
    RandomAccessFile(file, "r").use { f ->
        fun u16(at: Long): Int {
            f.seek(at)
            return (f.read() shl 8) or f.read()
        }
        fun u32(at: Long): Long {
            f.seek(at)
            return (f.read().toLong() shl 24) or (f.read().toLong() shl 16) or (f.read().toLong() shl 8) or f.read().toLong()
        }
        fun fixed(at: Long): Float = u32(at).toInt() / 65536f
        f.seek(0)
        val head = ByteArray(4)
        f.readFully(head)
        var base = 0L
        if (String(head, Charsets.ISO_8859_1) == "ttcf") {
            if (index >= u32(8).toInt()) return@use emptyList<FontAxis>()
            base = u32(12L + 4L * index)
        }
        val tables = u16(base + 4)
        var fvar = -1L
        for (i in 0 until tables.coerceAtMost(200)) {
            val rec = base + 12L + 16L * i
            f.seek(rec)
            val tag = ByteArray(4)
            f.readFully(tag)
            if (String(tag, Charsets.ISO_8859_1) == "fvar") {
                fvar = u32(rec + 8)
                break
            }
        }
        if (fvar < 0) return@use emptyList<FontAxis>()
        val first = fvar + u16(fvar + 4)
        val count = u16(fvar + 8).coerceAtMost(16)
        val size = u16(fvar + 10)
        if (size < 20) return@use emptyList<FontAxis>()
        (0 until count).map { i ->
            val at = first + size.toLong() * i
            f.seek(at)
            val tag = ByteArray(4)
            f.readFully(tag)
            FontAxis(String(tag, Charsets.ISO_8859_1), fixed(at + 4), fixed(at + 8), fixed(at + 12))
        }.filter { it.max > it.min }
    }
} catch (e: Exception) {
    emptyList()
}
