package com.marlin.app

import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import android.graphics.Path as APath

// v0.131 full live paint: faces from shapes, lines and closed gaps; a bucket for faces and edges.

/** What a touch does with the Live Paint bucket. */
enum class LivePaintMode(val label: String) { Fill("تلوين المناطق"), Edge("تلوين الحدود"), Clear("محو الحد") }

/** The name of the group the faces sit in. */
const val LP_GROUP = "Live Paint"

/** The name of a painted edge, so it is told apart from a face. */
const val LP_EDGE_NAME = "حد Live Paint"

/** The widest painted edge. */
const val LP_WIDTH_MAX = 60f

/** The paint of a face nobody painted yet: it draws nothing but can be touched. */
const val LP_UNPAINTED = 0x00FFFFFFL

/** The group of a face or an edge made by Live Paint; null for any other shape. */
fun lpGroupOf(s: Shape): Long? = s.groups.lastOrNull { it.name == LP_GROUP }?.id

private fun lpOp(a: APath, b: APath, type: APath.Op): APath? {
    val out = APath()
    return if (out.op(a, b, type)) out else null
}

private fun lpSolid(p: APath): Boolean {
    if (p.isEmpty) return false
    val r = boundsOf(p)
    return r.width() > 0.5f && r.height() > 0.5f
}

/** The outline of [path] as a band [width] wide, centred on it. */
fun lpBand(path: APath, width: Float): APath {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = width
    paint.strokeJoin = Paint.Join.ROUND
    paint.strokeCap = Paint.Cap.ROUND
    val out = APath()
    paint.getFillPath(path, out)
    return out
}

/**
 * [s] as a filled shape the face maker can cut with: a filled shape stays as it is; a line or a
 * shape with only a border becomes the band its border covers, so it walls faces off like ink.
 */
fun lpSource(s: Shape): Shape? {
    if (s.hidden) return null
    if (s.isFilled()) return s
    val border = s.appearance?.borders?.firstOrNull()
    val w = border?.width ?: STROKE_WIDTH
    val color = border?.color ?: s.color
    val pos = border?.position ?: s.style
    val body: APath = when {
        s.kind == ShapeKind.Line -> s.path
        pos == PaintStyle.Inside -> lpOp(lpBand(s.path, w * 2f), s.path, APath.Op.INTERSECT)
        pos == PaintStyle.Outside -> lpOp(lpBand(s.path, w * 2f), s.path, APath.Op.DIFFERENCE)
        else -> lpBand(s.path, w)
    } ?: return null
    if (!lpSolid(body)) return null
    return customShape(s.id, body, PaintStyle.Fill, color, border?.gradient).copy(groups = s.groups, layer = s.layer, shadows = s.shadows)
}

/**
 * The faces the [sources] (back to front) make: every piece of the plane they cut and every
 * closed gap between them. A piece keeps the paint of the front-most shape over it; a gap starts
 * unpainted. With a [gapSize] above zero, openings up to that wide count as closed. Null on failure.
 */
fun livePaintFaces(sources: List<Shape>, gapSize: Float, newId: () -> Long): List<Shape>? {
    val state = startBuild(sources, LP_UNPAINTED, gapSize) ?: return null
    val out = ArrayList<Shape>()
    for (r in state.regions) {
        val s = r.shape
        val fill = s.appearance?.fills?.firstOrNull()
        val color = fill?.color ?: s.color
        val gradient = if (s.appearance != null) fill?.gradient else s.gradient
        out.add(customShape(newId(), s.path, PaintStyle.Fill, color, gradient).copy(shadows = s.shadows))
    }
    return out
}

/** An edge found under a touch: the face group, the face it belongs to, and the band to paint. */
class LiveEdge(val group: Long, val lead: Shape, val band: APath)

/**
 * The edge at [p]: the band [width] wide along what two faces share, or along the outer side of a
 * lone face. [reach] is how far from [p] a face still counts as touching it. Null when no face is near.
 */
fun lpEdgeAt(faces: List<Shape>, p: Offset, reach: Float, width: Float): LiveEdge? {
    val seen = LinkedHashMap<Long, Int>()
    fun probe(q: Offset) {
        val f = faces.lastOrNull { it.contains(q, 0f) } ?: return
        seen[f.id] = (seen[f.id] ?: 0) + 1
    }
    probe(p)
    for (i in 0 until 8) {
        val a = i * (PI / 4.0)
        probe(Offset(p.x + (reach * cos(a)).toFloat(), p.y + (reach * sin(a)).toFloat()))
    }
    if (seen.isEmpty()) return null
    val ranked = seen.entries.sortedByDescending { it.value }.mapNotNull { e -> faces.firstOrNull { it.id == e.key } }
    val lead = ranked.firstOrNull() ?: return null
    val group = lpGroupOf(lead) ?: return null
    val other = ranked.drop(1).firstOrNull { lpGroupOf(it) == group }
    val ring = lpBand(lead.path, width)
    val raw: APath? = if (other != null) {
        lpOp(ring, lpBand(other.path, width), APath.Op.INTERSECT)
    } else {
        var rest: APath? = ring
        for (m in faces) {
            if (m.id == lead.id || lpGroupOf(m) != group) continue
            val r = rest ?: break
            rest = lpOp(r, lpBand(m.path, width), APath.Op.DIFFERENCE)
        }
        rest
    }
    val band = raw ?: return null
    if (!lpSolid(band)) return null
    return LiveEdge(group, lead, band)
}
