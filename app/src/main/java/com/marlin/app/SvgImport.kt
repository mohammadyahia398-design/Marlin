package com.marlin.app

import android.graphics.Matrix
import android.graphics.RectF
import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan
import android.graphics.Path as APath

// SVG import: paths, basic shapes, groups, transforms, colors, linear and radial gradients (all stops,
// stop opacity) on fills, and <use> / <symbol>. Gradients on borders become their first stop color;
// text, images, clips, masks and filters are skipped.

private const val SVG_MAX_SHAPES = 500
private const val SVG_MAX_NODES = 20_000
private const val SVG_MAX_DEPTH = 40

private class Node(val name: String, val attrs: Map<String, String>) {
    val kids = ArrayList<Node>()
}

private fun readTree(text: String): Node? {
    val parser = Xml.newPullParser()
    parser.setInput(StringReader(text))
    val stack = ArrayList<Node>()
    var root: Node? = null
    var count = 0
    var event = parser.eventType
    while (event != XmlPullParser.END_DOCUMENT) {
        when (event) {
            XmlPullParser.START_TAG -> {
                val attrs = HashMap<String, String>()
                for (i in 0 until parser.attributeCount) {
                    attrs[parser.getAttributeName(i).substringAfter(':')] = parser.getAttributeValue(i)
                }
                val node = Node(parser.name.substringAfter(':'), attrs)
                if (stack.isEmpty()) {
                    if (root == null) root = node
                } else {
                    stack.last().kids.add(node)
                }
                stack.add(node)
                count++
                if (count > SVG_MAX_NODES || stack.size > SVG_MAX_DEPTH) return null
            }
            XmlPullParser.END_TAG -> if (stack.isNotEmpty()) stack.removeAt(stack.size - 1)
        }
        event = parser.next()
    }
    return root
}

private val NUMBER = Regex("^\\s*[-+]?(\\d+\\.?\\d*|\\.\\d+)([eE][-+]?\\d+)?")

private fun num(s: String?, default: Float): Float {
    if (s == null) return default
    val m = NUMBER.find(s) ?: return default
    return m.value.trim().toFloatOrNull() ?: default
}

private val NAMED = mapOf(
    "black" to 0x000000L, "white" to 0xFFFFFFL, "red" to 0xFF0000L, "green" to 0x008000L,
    "blue" to 0x0000FFL, "yellow" to 0xFFFF00L, "orange" to 0xFFA500L, "gray" to 0x808080L,
    "grey" to 0x808080L, "purple" to 0x800080L, "pink" to 0xFFC0CBL, "brown" to 0xA52A2AL,
    "cyan" to 0x00FFFFL, "aqua" to 0x00FFFFL, "magenta" to 0xFF00FFL, "fuchsia" to 0xFF00FFL,
    "lime" to 0x00FF00L, "navy" to 0x000080L, "teal" to 0x008080L, "silver" to 0xC0C0C0L,
    "maroon" to 0x800000L, "olive" to 0x808000L, "gold" to 0xFFD700L, "currentcolor" to 0x000000L,
)

/** A flat ARGB color, or null for "none". Gradients give their first stop; unknown values give gray. */
private fun svgColor(text: String, grads: Map<String, String>, depth: Int = 0): Long? {
    val t = text.trim()
    val lower = t.lowercase()
    if (lower == "none" || lower == "transparent" || lower.isEmpty()) return null
    if (lower.startsWith("#")) return parseHex(lower) ?: 0xFF808080
    if (lower.startsWith("rgb")) {
        val parts = lower.substringAfter('(').substringBefore(')').split(',', ' ', '/').filter { it.isNotBlank() }
        if (parts.size < 3) return 0xFF808080
        fun channel(s: String): Long {
            val v = if (s.endsWith("%")) num(s, 0f) * 2.55f else num(s, 0f)
            return v.coerceIn(0f, 255f).toLong()
        }
        return 0xFF000000L or (channel(parts[0]) shl 16) or (channel(parts[1]) shl 8) or channel(parts[2])
    }
    if (lower.startsWith("url(")) {
        if (depth > 3) return 0xFF808080
        val id = t.substringAfter('#').substringBefore(')').trim().trim('\'', '"')
        val first = grads[id] ?: return 0xFF808080
        return svgColor(first, grads, depth + 1)
    }
    return NAMED[lower]?.let { 0xFF000000L or it } ?: 0xFF808080
}

private fun withAlpha(c: Long, k: Float): Long {
    val a = (((c shr 24) and 255L) * k.coerceIn(0f, 1f)).toLong().coerceIn(0L, 255L)
    return (c and 0x00FFFFFFL) or (a shl 24)
}

private fun styleOf(attrs: Map<String, String>): Map<String, String> {
    val out = HashMap(attrs)
    attrs["style"]?.split(';')?.forEach { decl ->
        val k = decl.substringBefore(':', "").trim()
        val v = decl.substringAfter(':', "").trim()
        if (k.isNotEmpty() && v.isNotEmpty()) out[k] = v
    }
    return out
}

private fun matrixOf(text: String?): Matrix {
    val total = Matrix()
    if (text.isNullOrBlank()) return total
    for (m in Regex("(\\w+)\\s*\\(([^)]*)\\)").findAll(text)) {
        val a = m.groupValues[2].trim().split(Regex("[\\s,]+")).filter { it.isNotEmpty() }.map { num(it, 0f) }
        val local = Matrix()
        when (m.groupValues[1]) {
            "matrix" -> if (a.size >= 6) local.setValues(floatArrayOf(a[0], a[2], a[4], a[1], a[3], a[5], 0f, 0f, 1f))
            "translate" -> local.setTranslate(a.getOrElse(0) { 0f }, a.getOrElse(1) { 0f })
            "scale" -> local.setScale(a.getOrElse(0) { 1f }, a.getOrElse(1) { a.getOrElse(0) { 1f } })
            "rotate" -> local.setRotate(a.getOrElse(0) { 0f }, a.getOrElse(1) { 0f }, a.getOrElse(2) { 0f })
            "skewX" -> local.setSkew(tan(Math.toRadians(a.getOrElse(0) { 0f }.toDouble())).toFloat(), 0f)
            "skewY" -> local.setSkew(0f, tan(Math.toRadians(a.getOrElse(0) { 0f }.toDouble())).toFloat())
        }
        total.preConcat(local)
    }
    return total
}

// ---- path data ----

private class Scan(val s: String) {
    var i = 0

    fun skip() {
        while (i < s.length && (s[i].isWhitespace() || s[i] == ',')) i++
    }

    fun more(): Boolean {
        skip()
        return i < s.length
    }

    fun number(): Float? {
        skip()
        val start = i
        if (i < s.length && (s[i] == '-' || s[i] == '+')) i++
        var digits = false
        while (i < s.length && s[i].isDigit()) {
            i++
            digits = true
        }
        if (i < s.length && s[i] == '.') {
            i++
            while (i < s.length && s[i].isDigit()) {
                i++
                digits = true
            }
        }
        if (!digits) {
            i = start
            return null
        }
        if (i < s.length && (s[i] == 'e' || s[i] == 'E')) {
            var j = i + 1
            if (j < s.length && (s[j] == '-' || s[j] == '+')) j++
            if (j < s.length && s[j].isDigit()) {
                while (j < s.length && s[j].isDigit()) j++
                i = j
            }
        }
        return s.substring(start, i).toFloatOrNull()
    }

    fun flag(): Boolean? {
        skip()
        if (i >= s.length) return null
        val c = s[i]
        if (c != '0' && c != '1') return null
        i++
        return c == '1'
    }
}

private fun arcCubics(
    p: APath,
    x0: Float,
    y0: Float,
    rx0: Float,
    ry0: Float,
    rot: Float,
    large: Boolean,
    sweep: Boolean,
    x: Float,
    y: Float,
) {
    if (x0 == x && y0 == y) return
    var rx = abs(rx0).toDouble()
    var ry = abs(ry0).toDouble()
    if (rx == 0.0 || ry == 0.0) {
        p.lineTo(x, y)
        return
    }
    val phi = Math.toRadians(rot.toDouble())
    val cp = cos(phi)
    val sp = sin(phi)
    val dx = (x0 - x) / 2.0
    val dy = (y0 - y) / 2.0
    val x1 = cp * dx + sp * dy
    val y1 = -sp * dx + cp * dy
    val lam = x1 * x1 / (rx * rx) + y1 * y1 / (ry * ry)
    if (lam > 1.0) {
        val k = sqrt(lam)
        rx *= k
        ry *= k
    }
    val num = rx * rx * ry * ry - rx * rx * y1 * y1 - ry * ry * x1 * x1
    val den = rx * rx * y1 * y1 + ry * ry * x1 * x1
    var co = if (den == 0.0) 0.0 else sqrt(max(0.0, num / den))
    if (large == sweep) co = -co
    val cxp = co * rx * y1 / ry
    val cyp = -co * ry * x1 / rx
    val cxc = cp * cxp - sp * cyp + (x0 + x) / 2.0
    val cyc = sp * cxp + cp * cyp + (y0 + y) / 2.0
    val ux = (x1 - cxp) / rx
    val uy = (y1 - cyp) / ry
    val vx = (-x1 - cxp) / rx
    val vy = (-y1 - cyp) / ry
    val start = atan2(uy, ux)
    var span = atan2(ux * vy - uy * vx, ux * vx + uy * vy)
    if (!sweep && span > 0) span -= 2 * PI
    if (sweep && span < 0) span += 2 * PI
    val segs = ceil(abs(span) / (PI / 2) - 1e-9).toInt().coerceAtLeast(1)
    val delta = span / segs
    val t = 4.0 / 3.0 * tan(delta / 4)
    var a = start
    fun mapX(u: Double, v: Double) = (cp * rx * u - sp * ry * v + cxc).toFloat()
    fun mapY(u: Double, v: Double) = (sp * rx * u + cp * ry * v + cyc).toFloat()
    for (k in 0 until segs) {
        val b = a + delta
        val ca = cos(a)
        val sa = sin(a)
        val cb = cos(b)
        val sb = sin(b)
        p.cubicTo(
            mapX(ca - t * sa, sa + t * ca), mapY(ca - t * sa, sa + t * ca),
            mapX(cb + t * sb, sb - t * cb), mapY(cb + t * sb, sb - t * cb),
            mapX(cb, sb), mapY(cb, sb),
        )
        a = b
    }
}

/** The drawn part of path data [d]; stops quietly at the first thing it cannot read. */
private fun pathData(d: String): APath? {
    val sc = Scan(d)
    val p = APath()
    var cx = 0f
    var cy = 0f
    var sx = 0f
    var sy = 0f
    var lx = 0f
    var ly = 0f
    var prevCubic = false
    var prevQuad = false
    var cmd = ' '
    var drew = false
    var guard = 0
    while (sc.more()) {
        if (++guard > 200_000) break
        val ch = sc.s[sc.i]
        if (ch.isLetter()) {
            cmd = ch
            sc.i++
            if (cmd == 'Z' || cmd == 'z') {
                p.close()
                cx = sx
                cy = sy
                prevCubic = false
                prevQuad = false
                continue
            }
        } else if (cmd == ' ' || cmd == 'Z' || cmd == 'z') {
            break
        }
        val rel = cmd.isLowerCase()
        val ox = if (rel) cx else 0f
        val oy = if (rel) cy else 0f
        when (cmd.uppercaseChar()) {
            'M' -> {
                val x = sc.number() ?: break
                val y = sc.number() ?: break
                cx = ox + x
                cy = oy + y
                sx = cx
                sy = cy
                p.moveTo(cx, cy)
                cmd = if (rel) 'l' else 'L'
                prevCubic = false
                prevQuad = false
            }
            'L' -> {
                val x = sc.number() ?: break
                val y = sc.number() ?: break
                cx = ox + x
                cy = oy + y
                p.lineTo(cx, cy)
                drew = true
                prevCubic = false
                prevQuad = false
            }
            'H' -> {
                val x = sc.number() ?: break
                cx = ox + x
                p.lineTo(cx, cy)
                drew = true
                prevCubic = false
                prevQuad = false
            }
            'V' -> {
                val y = sc.number() ?: break
                cy = oy + y
                p.lineTo(cx, cy)
                drew = true
                prevCubic = false
                prevQuad = false
            }
            'C' -> {
                val a = sc.number() ?: break
                val b = sc.number() ?: break
                val c = sc.number() ?: break
                val e = sc.number() ?: break
                val f = sc.number() ?: break
                val g = sc.number() ?: break
                p.cubicTo(ox + a, oy + b, ox + c, oy + e, ox + f, oy + g)
                lx = ox + c
                ly = oy + e
                cx = ox + f
                cy = oy + g
                drew = true
                prevCubic = true
                prevQuad = false
            }
            'S' -> {
                val c = sc.number() ?: break
                val e = sc.number() ?: break
                val f = sc.number() ?: break
                val g = sc.number() ?: break
                val x1 = if (prevCubic) 2 * cx - lx else cx
                val y1 = if (prevCubic) 2 * cy - ly else cy
                p.cubicTo(x1, y1, ox + c, oy + e, ox + f, oy + g)
                lx = ox + c
                ly = oy + e
                cx = ox + f
                cy = oy + g
                drew = true
                prevCubic = true
                prevQuad = false
            }
            'Q' -> {
                val a = sc.number() ?: break
                val b = sc.number() ?: break
                val f = sc.number() ?: break
                val g = sc.number() ?: break
                p.quadTo(ox + a, oy + b, ox + f, oy + g)
                lx = ox + a
                ly = oy + b
                cx = ox + f
                cy = oy + g
                drew = true
                prevCubic = false
                prevQuad = true
            }
            'T' -> {
                val f = sc.number() ?: break
                val g = sc.number() ?: break
                val x1 = if (prevQuad) 2 * cx - lx else cx
                val y1 = if (prevQuad) 2 * cy - ly else cy
                p.quadTo(x1, y1, ox + f, oy + g)
                lx = x1
                ly = y1
                cx = ox + f
                cy = oy + g
                drew = true
                prevCubic = false
                prevQuad = true
            }
            'A' -> {
                val rx = sc.number() ?: break
                val ry = sc.number() ?: break
                val rot = sc.number() ?: break
                val large = sc.flag() ?: break
                val sweep = sc.flag() ?: break
                val x = sc.number() ?: break
                val y = sc.number() ?: break
                arcCubics(p, cx, cy, rx, ry, rot, large, sweep, ox + x, oy + y)
                cx = ox + x
                cy = oy + y
                drew = true
                prevCubic = false
                prevQuad = false
            }
            else -> break
        }
    }
    return if (drew) p else null
}

// ---- elements ----

private class Raw(
    val path: APath,
    val fill: Long?,
    val stroke: Long?,
    val width: Float,
    val cap: CapKind,
    val join: JoinKind,
    val grad: Gradient? = null,
)

private val SKIPPED = setOf(
    "defs", "clipPath", "mask", "symbol", "pattern", "marker", "linearGradient", "radialGradient",
    "style", "title", "desc", "metadata", "text", "image", "filter", "script", "foreignObject",
)

private fun numbers(text: String?): List<Float> {
    val sc = Scan(text.orEmpty())
    val out = ArrayList<Float>()
    while (out.size < 200_000) out.add(sc.number() ?: break)
    return out
}

private fun elementPath(n: Node): APath? {
    val a = n.attrs
    when (n.name) {
        "path" -> return pathData(a["d"].orEmpty())
        "rect" -> {
            val x = num(a["x"], 0f)
            val y = num(a["y"], 0f)
            val w = num(a["width"], 0f)
            val h = num(a["height"], 0f)
            if (w <= 0f || h <= 0f) return null
            var rx = num(a["rx"], -1f)
            var ry = num(a["ry"], -1f)
            if (rx < 0f && ry < 0f) {
                rx = 0f
                ry = 0f
            } else if (rx < 0f) {
                rx = ry
            } else if (ry < 0f) {
                ry = rx
            }
            rx = min(rx, w / 2f)
            ry = min(ry, h / 2f)
            val p = APath()
            if (rx > 0f && ry > 0f) {
                p.addRoundRect(RectF(x, y, x + w, y + h), rx, ry, APath.Direction.CW)
            } else {
                p.addRect(x, y, x + w, y + h, APath.Direction.CW)
            }
            return p
        }
        "circle" -> {
            val r = num(a["r"], 0f)
            if (r <= 0f) return null
            return APath().apply { addCircle(num(a["cx"], 0f), num(a["cy"], 0f), r, APath.Direction.CW) }
        }
        "ellipse" -> {
            val rx = num(a["rx"], 0f)
            val ry = num(a["ry"], 0f)
            if (rx <= 0f || ry <= 0f) return null
            val cx = num(a["cx"], 0f)
            val cy = num(a["cy"], 0f)
            return APath().apply { addOval(RectF(cx - rx, cy - ry, cx + rx, cy + ry), APath.Direction.CW) }
        }
        "line" -> return APath().apply {
            moveTo(num(a["x1"], 0f), num(a["y1"], 0f))
            lineTo(num(a["x2"], 0f), num(a["y2"], 0f))
        }
        "polyline", "polygon" -> {
            val v = numbers(a["points"])
            if (v.size < 4) return null
            val p = APath()
            p.moveTo(v[0], v[1])
            var i = 2
            while (i + 1 < v.size) {
                p.lineTo(v[i], v[i + 1])
                i += 2
            }
            if (n.name == "polygon") p.close()
            return p
        }
    }
    return null
}

private fun firstStops(root: Node): Map<String, String> {
    val byId = HashMap<String, Node>()
    fun index(n: Node) {
        n.attrs["id"]?.let { byId[it] = n }
        n.kids.forEach { index(it) }
    }
    index(root)
    val out = HashMap<String, String>()
    for ((id, node) in byId) {
        if (node.name != "linearGradient" && node.name != "radialGradient") continue
        var cur: Node? = node
        var hops = 0
        while (cur != null && hops < 4) {
            val stop = cur.kids.firstOrNull { it.name == "stop" }
            if (stop != null) {
                val st = styleOf(stop.attrs)
                out[id] = st["stop-color"] ?: "#000000"
                break
            }
            cur = cur.attrs["href"]?.removePrefix("#")?.let { byId[it] }
            hops++
        }
    }
    return out
}

private fun idIndex(root: Node): Map<String, Node> {
    val byId = HashMap<String, Node>()
    fun index(n: Node) {
        n.attrs["id"]?.let { byId[it] = n }
        n.kids.forEach { index(it) }
    }
    index(root)
    return byId
}

private fun fraction(s: String?, default: Float): Float {
    if (s == null) return default
    return if (s.trim().endsWith("%")) num(s, default * 100f) / 100f else num(s, default)
}

/** The stops of a gradient (following href to the one that holds them): offset and ARGB color with stop-opacity. */
private fun gradientStops(node: Node, defs: Map<String, Node>): List<Pair<Float, Long>> {
    var cur: Node? = node
    var hops = 0
    while (cur != null && hops < 5) {
        val stops = cur.kids.filter { it.name == "stop" }
        if (stops.isNotEmpty()) {
            var last = 0f
            return stops.map { stop ->
                val st = styleOf(stop.attrs)
                last = max(last, fraction(st["offset"] ?: stop.attrs["offset"], 0f).coerceIn(0f, 1f))
                val color = svgColor(st["stop-color"] ?: "#000000", emptyMap()) ?: 0xFF000000L
                last to withAlpha(color, num(st["stop-opacity"], 1f))
            }
        }
        cur = cur.attrs["href"]?.removePrefix("#")?.let { defs[it] }
        hops++
    }
    return emptyList()
}

/** The first stop's color and the gradient for a paint like url(#id); null when it is not a usable gradient. */
private fun gradientFor(text: String, defs: Map<String, Node>, total: Matrix): Pair<Long, Gradient>? {
    val t = text.trim()
    if (!t.startsWith("url(")) return null
    val id = t.substringAfter('#').substringBefore(')').trim().trim('\'', '"')
    val node = defs[id] ?: return null
    val radial = node.name == "radialGradient"
    if (!radial && node.name != "linearGradient") return null
    val stops = gradientStops(node, defs)
    if (stops.size < 2) return null
    var angle = 0f
    if (!radial) {
        val v = floatArrayOf(
            fraction(node.attrs["x2"], 1f) - fraction(node.attrs["x1"], 0f),
            fraction(node.attrs["y2"], 0f) - fraction(node.attrs["y1"], 0f),
        )
        matrixOf(node.attrs["gradientTransform"]).mapVectors(v)
        total.mapVectors(v)
        if (abs(v[0]) > 1e-6f || abs(v[1]) > 1e-6f) {
            angle = Math.toDegrees(atan2(v[1].toDouble(), v[0].toDouble())).toFloat()
        }
    }
    val mids = stops.drop(1).dropLast(1).map { GradStop(it.first, it.second) }
    return stops.first().second to Gradient(radial, stops.last().second, angle, mids)
}

private val INHERITED = listOf(
    "fill", "stroke", "stroke-width", "stroke-linecap", "stroke-linejoin", "fill-opacity", "stroke-opacity",
    "fill-rule", "visibility",
)

private fun collect(
    n: Node,
    inherited: Map<String, String>,
    matrix: Matrix,
    opacity: Float,
    grads: Map<String, String>,
    defs: Map<String, Node>,
    out: MutableList<Raw>,
    hops: Int = 0,
) {
    if (out.size >= SVG_MAX_SHAPES || (n.name in SKIPPED && !(n.name == "symbol" && hops > 0))) return
    val st = styleOf(n.attrs)
    if (st["display"] == "none") return
    val props = HashMap(inherited)
    for (k in INHERITED) st[k]?.let { props[k] = it }
    val total = Matrix(matrix)
    total.preConcat(matrixOf(st["transform"]))
    val alpha = opacity * num(st["opacity"], 1f).coerceIn(0f, 1f)
    if (n.name == "use") {
        val target = n.attrs["href"]?.removePrefix("#")?.let { defs[it] }
        if (target != null && hops < 8) {
            val at = Matrix(total)
            at.preTranslate(num(n.attrs["x"], 0f), num(n.attrs["y"], 0f))
            collect(target, props, at, alpha, grads, defs, out, hops + 1)
        }
        return
    }
    val path = elementPath(n)
    if (path != null && props["visibility"] != "hidden") {
        val closedKind = n.name != "line"
        var fill = svgColor(props["fill"] ?: "black", grads)
        val stroke = svgColor(props["stroke"] ?: "none", grads)
        if (!closedKind) fill = null
        val v = FloatArray(9)
        total.getValues(v)
        val scale = sqrt(abs(v[Matrix.MSCALE_X] * v[Matrix.MSCALE_Y] - v[Matrix.MSKEW_X] * v[Matrix.MSKEW_Y]))
        val width = num(props["stroke-width"], 1f) * scale
        if (props["fill-rule"] == "evenodd") path.fillType = APath.FillType.EVEN_ODD
        path.transform(total)
        val cap = when (props["stroke-linecap"]) {
            "round" -> CapKind.Round
            "square" -> CapKind.Square
            else -> CapKind.Butt
        }
        val join = when (props["stroke-linejoin"]) {
            "miter" -> JoinKind.Miter
            "bevel" -> JoinKind.Bevel
            else -> JoinKind.Round
        }
        val fillK = num(props["fill-opacity"], 1f) * alpha
        val gradFill = if (closedKind && fill != null) props["fill"]?.let { gradientFor(it, defs, total) } else null
        val f = if (gradFill != null) withAlpha(gradFill.first, fillK) else fill?.let { withAlpha(it, fillK) }
        val g = gradFill?.second?.mapColors { withAlpha(it, fillK) }
        val s = stroke?.let { withAlpha(it, num(props["stroke-opacity"], 1f) * alpha) }
        if (f != null || (s != null && width > 0f)) out.add(Raw(path, f, if (width > 0f) s else null, width, cap, join, g))
    }
    for (kid in n.kids) collect(kid, props, total, alpha, grads, defs, out, hops)
}

/** The drawing in [svg] fitted to 80% of [board] and centered on it; null when nothing could be read. */
fun svgShapes(svg: String, board: RectF, newId: () -> Long): List<Shape>? {
    val root = readTree(svg) ?: return null
    if (root.name != "svg") return null
    val raws = ArrayList<Raw>()
    collect(root, emptyMap(), Matrix(), 1f, firstStops(root), idIndex(root), raws)
    if (raws.isEmpty()) return null
    val box = RectF(boundsOf(raws[0].path))
    for (r in raws.drop(1)) box.union(boundsOf(r.path))
    val widest = max(box.width(), box.height())
    if (widest.isNaN() || widest.isInfinite() || widest <= 0f) return null
    val k = 0.8f * min(board.width(), board.height()) / widest
    val m = Matrix()
    m.setTranslate(-box.centerX(), -box.centerY())
    m.postScale(k, k)
    m.postTranslate(board.centerX(), board.centerY())
    val out = ArrayList<Shape>()
    for (r in raws) {
        val p = APath(r.path)
        p.transform(m)
        val width = max(r.width * k, 0.5f)
        val appearance = if (r.stroke != null) {
            Appearance(
                if (r.fill != null) listOf(FillLayer(r.fill, r.grad)) else emptyList(),
                listOf(BorderLayer(r.stroke, width, PaintStyle.Center, cap = r.cap, join = r.join)),
            )
        } else {
            null
        }
        out.add(customShape(newId(), p, PaintStyle.Fill, r.fill ?: r.stroke ?: SHAPE_COLOR, if (appearance == null) r.grad else null, appearance))
    }
    return out
}
