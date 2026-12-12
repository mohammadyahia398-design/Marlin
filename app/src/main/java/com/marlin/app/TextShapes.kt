package com.marlin.app

import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PathMeasure
import android.graphics.Rect
import android.graphics.Region
import android.graphics.RegionIterator
import android.graphics.RectF
import android.graphics.Typeface
import java.text.Bidi
import kotlin.math.atan2
import android.graphics.Path as APath

/*
 * Text to outlines using the phone's fonts or one the user added; nothing is added
 * to the APK.
 */

const val MAX_TEXT = 200

private const val ZWJ = "‍"

/** Scripts whose letters can be separated safely; any other word stays one shape. */
private val SplitScripts = setOf(
    Character.UnicodeScript.LATIN, Character.UnicodeScript.CYRILLIC, Character.UnicodeScript.GREEK,
    Character.UnicodeScript.ARABIC, Character.UnicodeScript.HEBREW, Character.UnicodeScript.HAN,
    Character.UnicodeScript.HIRAGANA, Character.UnicodeScript.KATAKANA, Character.UnicodeScript.HANGUL,
    Character.UnicodeScript.ARMENIAN, Character.UnicodeScript.GEORGIAN,
    Character.UnicodeScript.COMMON, Character.UnicodeScript.INHERITED,
)

/** Arabic letters that join only to the letter before them. */
private val RightJoining: Set<Int> = (
    listOf(0x0622, 0x0623, 0x0624, 0x0625, 0x0627, 0x0629, 0x062F, 0x0630, 0x0631, 0x0632, 0x0648) +
        listOf(0x0671, 0x0672, 0x0673, 0x0675, 0x0676, 0x0677) +
        (0x0688..0x0699) +
        listOf(0x06C0) + (0x06C3..0x06CB) +
        listOf(0x06CD, 0x06CF, 0x06D2, 0x06D3, 0x06D5, 0x06EE, 0x06EF)
    ).toSet()

private fun joinsBefore(cp: Int): Boolean =
    cp == 0x0640 || (cp in 0x0620..0x06FF && Character.isLetter(cp) && cp != 0x0621 && cp != 0x0674) ||
        (cp in 0x0750..0x077F)

private fun joinsAfter(cp: Int): Boolean = joinsBefore(cp) && cp !in RightJoining

private fun isMark(cp: Int): Boolean {
    val t = Character.getType(cp)
    return t == Character.NON_SPACING_MARK.toInt() ||
        t == Character.COMBINING_SPACING_MARK.toInt() ||
        t == Character.ENCLOSING_MARK.toInt() ||
        cp == 0x200C || cp == 0x200D
}

private fun isAlef(cp: Int) = cp == 0x0622 || cp == 0x0623 || cp == 0x0625 || cp == 0x0627 || cp == 0x0671

/** A letter with its marks (lam-alef counts as one), as a range of the run. */
private class Cluster(val start: Int, var end: Int, val first: Int, var last: Int)

private fun clustersOf(s: String): List<Cluster> {
    val out = ArrayList<Cluster>()
    var i = 0
    while (i < s.length) {
        val cp = s.codePointAt(i)
        val n = Character.charCount(cp)
        val prev = out.lastOrNull()
        if (prev != null && isMark(cp)) {
            prev.end = i + n
        } else if (prev != null && prev.last == 0x0644 && isAlef(cp)) {
            prev.end = i + n
            prev.last = cp
        } else {
            out.add(Cluster(i, i + n, cp, cp))
        }
        i += n
    }
    return out
}

private fun canSplit(s: String): Boolean {
    var i = 0
    while (i < s.length) {
        val cp = s.codePointAt(i)
        if (Character.UnicodeScript.of(cp) !in SplitScripts) return false
        i += Character.charCount(cp)
    }
    return true
}

/** Overlapping contours inside a glyph (common in variable fonts) become one clean outline. */
private fun cleaned(p: APath): APath {
    val out = APath()
    return if (out.op(p, APath(), APath.Op.UNION) && !out.isEmpty) out else p
}

private fun outlineAt(paint: Paint, s: String, x: Float, y: Float): APath? {
    val p = APath()
    paint.getTextPath(s, 0, s.length, x, y, p)
    return if (p.isEmpty) null else cleaned(p)
}

/** A laid piece: where it starts, which joined chain it belongs to, and which word. */
private class TextPiece(val path: APath, val left: Float, val chain: Int, val word: Int)

/** Arabic kashida: the stroke that lengthens a join. */
private const val TATWEEL = "\u0640"

/** How far a kashida reaches into its two letters, as a part of the text size. */
private const val KASHIDA_OVERLAP = 0.03f

/** One directional run starting at [x]; adds its outlines and returns its width. */
private fun layRun(
    paint: Paint,
    run: String,
    rtl: Boolean,
    x: Float,
    y: Float,
    split: Boolean,
    out: MutableList<TextPiece>,
): Float {
    val n = run.length
    fun advance(to: Int): Float = paint.getRunAdvance(run, 0, n, 0, n, rtl, to)
    val total = advance(n)
    fun leftOf(from: Int, to: Int): Float = if (rtl) x + total - advance(to) else x + advance(from)

    // Words first: spaces never produce shapes.
    var i = 0
    while (i < n) {
        if (run[i].isWhitespace()) {
            i++
            continue
        }
        var j = i
        while (j < n && !run[j].isWhitespace()) j++
        val word = run.substring(i, j)
        if (split && canSplit(word)) {
            val cl = clustersOf(word)
            cl.forEachIndexed { k, c ->
                val before = k > 0 && joinsAfter(cl[k - 1].last) && joinsBefore(c.first)
                val after = k + 1 < cl.size && joinsAfter(c.last) && joinsBefore(cl[k + 1].first)
                // A zero-width joiner asks the font for the same joined form the word would use.
                val piece = (if (before) ZWJ else "") + word.substring(c.start, c.end) +
                    (if (after) ZWJ else "")
                val left = leftOf(i + c.start, i + c.end)
                // A joined letter stays in the chain of the one before it.
                val chain = if (before) out.lastOrNull()?.chain ?: 0 else (out.lastOrNull()?.chain ?: -1) + 1
                outlineAt(paint, piece, left, y)?.let { out.add(TextPiece(it, left, chain, (x.toBits() * 31) + i)) }
            }
        } else {
            val left = leftOf(i, j)
            outlineAt(paint, word, left, y)?.let { out.add(TextPiece(it, left, (out.lastOrNull()?.chain ?: -1) + 1, (x.toBits() * 31) + i)) }
        }
        i = j
    }
    return total
}

/** One line laid out from x = 0 at baseline [y]; returns its outlines and its width. */
private fun layLineRaw(
    paint: Paint,
    line: String,
    y: Float,
    letters: Boolean,
    tracking: Float = 0f,
): Pair<List<APath>, Float> {
    val bidi = Bidi(line, Bidi.DIRECTION_DEFAULT_LEFT_TO_RIGHT)
    val count = bidi.runCount
    val levels = ByteArray(count) { bidi.getRunLevel(it).toByte() }
    val order = Array<Any>(count) { it }
    Bidi.reorderVisually(levels, 0, order, 0, count)
    val out = ArrayList<TextPiece>()
    var x = 0f
    // Spacing works between letters, so a word is split for it even when it stays one shape.
    val split = letters || tracking != 0f
    for (o in order) {
        val r = o as Int
        val run = line.substring(bidi.getRunStart(r), bidi.getRunLimit(r))
        x += layRun(paint, run, levels[r].toInt() % 2 == 1, x, y, split, out)
    }
    // Spacing opens between letters, counted from left to right as they are seen. Inside a joined
    // chain it opens only when a kashida can fill it, so the word never comes apart.
    var shift = 0f
    if (tracking != 0f) {
        val bar = if (tracking > 0f) outlineAt(paint, TATWEEL, 0f, y) else null
        val over = paint.textSize * KASHIDA_OVERLAP
        var last: Int? = null
        val m = Matrix()
        for (p in out.sortedBy { it.left }) {
            val joined = p.chain == last
            val open = last != null && (!joined || bar != null)
            if (open) shift += tracking
            last = p.chain
            m.setTranslate(shift, 0f)
            p.path.transform(m)
            if (joined && bar != null) {
                val from = boundsOf(bar)
                val to = RectF(p.left + shift - tracking - over, from.top, p.left + shift + over, from.bottom)
                val kashida = APath(bar)
                m.setRectToRect(from, to, Matrix.ScaleToFit.FILL)
                kashida.transform(m)
                val both = safeOp(p.path, kashida, APath.Op.UNION)
                if (both != null) p.path.set(both) else p.path.addPath(kashida)
            }
        }
    }
    val shapes = if (letters) {
        out.map { it.path }
    } else {
        out.groupBy { it.word }.values.map { parts ->
            if (parts.size == 1) {
                parts[0].path
            } else {
                val whole = APath()
                parts.forEach { whole.addPath(it.path) }
                cleaned(whole)
            }
        }
    }
    return shapes to x + shift
}

private fun layLine(paint: Paint, line: String, y: Float, letters: Boolean, tracking: Float): List<APath> {
    val (out, x) = layLineRaw(paint, line, y, letters, tracking)
    // Lines are centred on x = 0.
    val m = Matrix()
    m.setTranslate(-x / 2f, 0f)
    out.forEach { it.transform(m) }
    return out
}

/** Outlines of [text] centred on (cx, cy), shrunk if needed to fit the artboard. */
fun textOutlines(
    text: String,
    size: Float,
    face: Typeface,
    letters: Boolean,
    cx: Float,
    cy: Float,
    tracking: Float = 0f,
): List<APath> {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.textSize = size
    paint.typeface = face
    paint.isLinearText = true
    paint.isSubpixelText = true
    // Latin ligatures would glue letters together; Arabic joining is not affected.
    paint.fontFeatureSettings = "'liga' 0, 'clig' 0"
    val out = ArrayList<APath>()
    var y = 0f
    for (line in text.split('\n')) {
        if (line.isNotBlank()) out.addAll(layLine(paint, line, y, letters, tracking))
        y += paint.fontSpacing
    }
    if (out.isEmpty()) return out

    val bounds = RectF(boundsOf(out[0]))
    for (p in out.drop(1)) bounds.union(boundsOf(p))
    val widest = maxOf(bounds.width(), bounds.height())
    val k = if (widest > ARTBOARD * 0.95f) ARTBOARD * 0.95f / widest else 1f
    val m = Matrix()
    m.setTranslate(-bounds.centerX(), -bounds.centerY())
    m.postScale(k, k)
    m.postTranslate(cx, cy)
    out.forEach { it.transform(m) }
    return out
}

/**
 * The letters of the first line of [text] set along [guide] (its first outline), one shape each,
 * centred on the guide's highest point; [reverse] walks the guide the other way. [offset] slides
 * the text along the guide (percent of its length), [lift] raises it off the line and [tracking]
 * opens space between letters that are not joined.
 * Empty when the text is longer than the guide.
 */
fun textOnPath(
    text: String,
    size: Float,
    face: Typeface,
    guide: APath,
    reverse: Boolean,
    offset: Float = 0f,
    lift: Float = 0f,
    tracking: Float = 0f,
): List<APath> {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.textSize = size
    paint.typeface = face
    paint.isLinearText = true
    paint.isSubpixelText = true
    paint.fontFeatureSettings = "'liga' 0, 'clig' 0"
    val measure = PathMeasure(guide, false)
    val total = measure.length
    if (total < 1f) return emptyList()
    val line = text.lineSequence().firstOrNull { it.isNotBlank() } ?: return emptyList()
    val letters = layLine(paint, line, 0f, true, tracking)
    if (letters.isEmpty()) return emptyList()
    val mids = letters.map { boundsOf(it).centerX() }
    if ((mids.max() - mids.min()) > total) return emptyList()
    val pos = FloatArray(2)
    val tan = FloatArray(2)
    var center = 0f
    var top = Float.MAX_VALUE
    for (i in 0..360) {
        val d = total * i / 360f
        measure.getPosTan(d, pos, null)
        if (pos[1] < top) {
            top = pos[1]
            center = d
        }
    }
    val out = ArrayList<APath>()
    letters.forEachIndexed { i, p ->
        val mid = mids[i]
        val along = mid + total * offset / 100f
        val raw = center + (if (reverse) -along else along)
        val d = ((raw % total) + total) % total
        measure.getPosTan(d, pos, tan)
        var deg = Math.toDegrees(atan2(tan[1].toDouble(), tan[0].toDouble())).toFloat()
        if (reverse) deg += 180f
        val m = Matrix()
        m.setTranslate(-mid, -lift)
        m.postRotate(deg)
        m.postTranslate(pos[0], pos[1])
        p.transform(m)
        out.add(p)
    }
    return out
}

/** The text laid out inside an area; [complete] is false when some of it did not fit. */
class AreaText(val shapes: List<APath>, val complete: Boolean)

private const val AREA_SCALE = 4f

private fun mergeSpans(spans: List<Pair<Float, Float>>): List<Pair<Float, Float>> {
    val out = ArrayList<Pair<Float, Float>>()
    for (sp in spans.sortedBy { it.first }) {
        val last = out.lastOrNull()
        if (last != null && sp.first <= last.second + 0.5f) {
            out[out.size - 1] = last.first to maxOf(last.second, sp.second)
        } else {
            out.add(sp)
        }
    }
    return out
}

private fun intersectSpans(
    a: List<Pair<Float, Float>>,
    b: List<Pair<Float, Float>>,
): List<Pair<Float, Float>> {
    val out = ArrayList<Pair<Float, Float>>()
    for (x in a) for (y in b) {
        val lo = maxOf(x.first, y.first)
        val hi = minOf(x.second, y.second)
        if (hi > lo) out.add(lo to hi)
    }
    return mergeSpans(out)
}

/**
 * [text] flowed line by line inside the outline [area], one shape per letter (or per word when
 * [letters] is off). Each line sits where the area is open over the whole height of the text, so
 * a line never touches the edge; [margin] is kept clear on both sides. Lines start at the right
 * for right-to-left text and at the left otherwise. Words wider than the area are dropped.
 */
fun textInArea(
    text: String,
    size: Float,
    face: Typeface,
    letters: Boolean,
    area: APath,
    margin: Float,
): AreaText {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.textSize = size
    paint.typeface = face
    paint.isLinearText = true
    paint.isSubpixelText = true
    paint.fontFeatureSettings = "'liga' 0, 'clig' 0"

    val scaled = APath(area)
    val sm = Matrix()
    sm.setScale(AREA_SCALE, AREA_SCALE)
    scaled.transform(sm)
    val box = boundsOf(scaled)
    if (box.isEmpty) return AreaText(emptyList(), false)
    val big = Region(
        Rect(
            Math.floor(box.left.toDouble()).toInt() - 2, Math.floor(box.top.toDouble()).toInt() - 2,
            Math.ceil(box.right.toDouble()).toInt() + 2, Math.ceil(box.bottom.toDouble()).toInt() + 2,
        ),
    )
    val region = Region()
    if (!region.setPath(scaled, big) || region.isEmpty) return AreaText(emptyList(), false)

    fun rowSpans(y: Float): List<Pair<Float, Float>> {
        val iy = Math.floor((y * AREA_SCALE).toDouble()).toInt()
        val row = Region(region)
        row.op(Rect(big.bounds.left, iy, big.bounds.right, iy + 1), Region.Op.INTERSECT)
        val iter = RegionIterator(row)
        val rc = Rect()
        val raw = ArrayList<Pair<Float, Float>>()
        while (iter.next(rc)) raw.add(rc.left / AREA_SCALE to rc.right / AREA_SCALE)
        return mergeSpans(raw)
    }

    val fm = paint.fontMetrics
    val lineHeight = paint.fontSpacing
    val bounds = boundsOf(area)
    val maxWidth = bounds.width() - 2 * margin
    val out = ArrayList<APath>()
    var complete = true
    var baseline = bounds.top - fm.ascent
    val limit = bounds.bottom + 1f
    var guard = 0

    for (para in text.split('\n')) {
        val rtl = !Bidi(para.ifBlank { "a" }, Bidi.DIRECTION_DEFAULT_LEFT_TO_RIGHT).baseIsLeftToRight()
        val words = ArrayDeque(para.split(Regex("\\s+")).filter { it.isNotEmpty() })
        if (words.isEmpty()) {
            baseline += lineHeight
            continue
        }
        while (words.isNotEmpty()) {
            if (baseline + fm.descent > limit || ++guard > 4000) {
                complete = false
                return AreaText(out, complete)
            }
            if (paint.measureText(words.first()) > maxWidth) {
                // Wider than the whole area: never fits, so it is left out.
                words.removeFirst()
                complete = false
                continue
            }
            // Open ground across the full height of the letters on this line.
            var spans = rowSpans(baseline + fm.ascent * 0.8f)
            for (k in 1..4) {
                spans = intersectSpans(spans, rowSpans(baseline + fm.ascent * 0.8f + (fm.descent - fm.ascent * 0.8f) * k / 4f))
                if (spans.isEmpty()) break
            }
            val usable = spans.map { (it.first + margin) to (it.second - margin) }.filter { it.second > it.first }
            val ordered = if (rtl) usable.reversed() else usable
            for (sp in ordered) {
                if (words.isEmpty()) break
                val room = sp.second - sp.first
                var line = ""
                while (words.isNotEmpty()) {
                    val next = if (line.isEmpty()) words.first() else line + " " + words.first()
                    if (paint.measureText(next) > room) break
                    line = next
                    words.removeFirst()
                }
                if (line.isEmpty()) continue
                val (paths, width) = layLineRaw(paint, line, 0f, letters)
                val m = Matrix()
                m.setTranslate(if (rtl) sp.second - width else sp.first, baseline)
                paths.forEach { it.transform(m); out.add(it) }
            }
            baseline += lineHeight
        }
    }
    return AreaText(out, complete)
}
