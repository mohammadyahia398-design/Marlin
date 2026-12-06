package com.marlin.app

import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import android.graphics.Path as APath
import android.graphics.PathIterator as APathIterator

private const val EPS = 1e-3f

/** A point on an outline with its two Bézier handles (a handle equal to [p] means "none"). */
data class Anchor(val p: Offset, val hIn: Offset, val hOut: Offset, val smooth: Boolean = false) {
    val hasIn: Boolean get() = (hIn - p).getDistance() > EPS
    val hasOut: Boolean get() = (hOut - p).getDistance() > EPS

    fun moved(d: Offset) = Anchor(p + d, hIn + d, hOut + d, smooth)

    companion object {
        fun corner(p: Offset) = Anchor(p, p, p, false)
    }
}

/** A cubic Bézier piece between two anchors. */
class Bezier(val p0: Offset, val p1: Offset, val p2: Offset, val p3: Offset) {
    fun at(t: Float): Offset {
        val a = lerpO(p0, p1, t)
        val b = lerpO(p1, p2, t)
        val c = lerpO(p2, p3, t)
        return lerpO(lerpO(a, b, t), lerpO(b, c, t), t)
    }

    fun split(t: Float): Pair<Bezier, Bezier> {
        val a = lerpO(p0, p1, t)
        val b = lerpO(p1, p2, t)
        val c = lerpO(p2, p3, t)
        val d = lerpO(a, b, t)
        val e = lerpO(b, c, t)
        val m = lerpO(d, e, t)
        return Bezier(p0, a, d, m) to Bezier(m, e, c, p3)
    }

    /** Parameter of the point nearest [q], and its distance. */
    fun nearest(q: Offset): Pair<Float, Float> {
        var bestT = 0f
        var best = Float.MAX_VALUE
        val steps = 48
        for (i in 0..steps) {
            val d = (at(i / steps.toFloat()) - q).getDistance()
            if (d < best) {
                best = d
                bestT = i / steps.toFloat()
            }
        }
        var span = 1f / steps
        repeat(4) {
            val lo = (bestT - span).coerceAtLeast(0f)
            val hi = (bestT + span).coerceAtMost(1f)
            for (i in 0..8) {
                val t = lo + (hi - lo) * i / 8f
                val d = (at(t) - q).getDistance()
                if (d < best) {
                    best = d
                    bestT = t
                }
            }
            span /= 4f
        }
        return bestT to best
    }
}

private fun lerpO(a: Offset, b: Offset, t: Float) = a + (b - a) * t

/** One outline: anchors in order, closed or open. */
data class Contour(val anchors: List<Anchor>, val closed: Boolean) {
    val segmentCount: Int
        get() = if (anchors.size < 2) 0 else if (closed) anchors.size else anchors.size - 1

    fun segment(i: Int): Bezier {
        val n = anchors.size
        val a = anchors[i % n]
        val b = anchors[(i + 1) % n]
        return Bezier(a.p, a.hOut, b.hIn, b.p)
    }

    fun isLine(i: Int): Boolean {
        val n = anchors.size
        return !anchors[i % n].hasOut && !anchors[(i + 1) % n].hasIn
    }

    fun replace(i: Int, a: Anchor): Contour =
        copy(anchors = anchors.toMutableList().also { it[i] = a })

    /** Splits segment [seg] at [t] with a new anchor; returns the contour and the new anchor's index. */
    fun inserted(seg: Int, t: Float): Pair<Contour, Int> {
        val n = anchors.size
        val c = segment(seg)
        val i0 = seg % n
        val i1 = (seg + 1) % n
        val list = anchors.toMutableList()
        val mid: Anchor
        if (isLine(seg)) {
            mid = Anchor.corner(c.at(t))
        } else {
            val (l, r) = c.split(t)
            list[i0] = list[i0].copy(hOut = l.p1)
            list[i1] = list[i1].copy(hIn = r.p2)
            mid = Anchor(l.p3, l.p2, r.p1, true)
        }
        list.add(seg + 1, mid)
        return Contour(list, closed) to (seg + 1)
    }

    /** Neighbour points of anchor [i] (null at an open end). */
    fun neighbours(i: Int): Pair<Offset?, Offset?> {
        val n = anchors.size
        val prev = if (i > 0) anchors[i - 1].p else if (closed) anchors[n - 1].p else null
        val next = if (i + 1 < n) anchors[i + 1].p else if (closed) anchors[0].p else null
        return prev to next
    }
}

/** Moves one handle; a smooth anchor keeps its other handle in line, at its own length. */
fun Anchor.withHandle(out: Boolean, pos: Offset): Anchor {
    val moved = if (out) copy(hOut = pos) else copy(hIn = pos)
    if (!smooth) return moved
    val other = if (out) hIn else hOut
    val len = (other - p).getDistance()
    val dir = p - pos
    val l = dir.getDistance()
    if (l < 1e-6f || len < EPS) return moved
    val turned = p + dir * (len / l)
    return if (out) moved.copy(hIn = turned) else moved.copy(hOut = turned)
}

/** Makes the anchor smooth between its neighbours; null when they give no direction. */
fun Anchor.smoothed(prev: Offset?, next: Offset?): Anchor? {
    if (smooth && hasIn && hasOut) return this
    val pp = prev ?: p
    val nn = next ?: p
    val dir = nn - pp
    val l = dir.getDistance()
    if (l <= 1e-6f) return null
    val u = dir / l
    return Anchor(p, p - u * ((p - pp).getDistance() / 3f), p + u * ((nn - p).getDistance() / 3f), true)
}

fun markSmooth(list: List<Anchor>): List<Anchor> = list.map { a ->
    if (a.hasIn && a.hasOut) {
        val v1 = a.hIn - a.p
        val v2 = a.hOut - a.p
        val cross = v1.x * v2.y - v1.y * v2.x
        val dot = v1.x * v2.x + v1.y * v2.y
        val tol = 1e-3f * maxOf(v1.getDistance(), 1f) * maxOf(v2.getDistance(), 1f)
        a.copy(smooth = abs(cross) <= tol && dot < 0f)
    } else {
        a
    }
}

/** Outline as anchors and handles. Quadratics and conics become cubics. */
fun pathToContours(path: APath): List<Contour> {
    val out = ArrayList<Contour>()
    var cur = ArrayList<Anchor>()
    val pts = FloatArray(8)
    fun pt(i: Int) = Offset(pts[i * 2], pts[i * 2 + 1])
    fun setOut(c: Offset) {
        if (cur.isNotEmpty()) cur[cur.size - 1] = cur.last().copy(hOut = c)
    }
    fun finish(closed: Boolean) {
        var list: List<Anchor> = cur
        cur = ArrayList()
        if (closed && list.size > 1 && (list.last().p - list.first().p).getDistance() < 0.05f) {
            val last = list.last()
            val head = list.dropLast(1).toMutableList()
            head[0] = head[0].copy(hIn = last.hIn)
            list = head
        }
        if (list.size >= 2) out.add(Contour(markSmooth(list), closed))
    }
    fun addEnd(c1: Offset, c2: Offset, end: Offset) {
        setOut(c1)
        cur.add(Anchor(end, c2, end))
    }

    val iter = path.getPathIterator()
    while (true) {
        when (iter.next(pts, 0)) {
            APathIterator.VERB_MOVE -> {
                finish(false)
                cur.add(Anchor.corner(pt(0)))
            }
            APathIterator.VERB_LINE -> {
                if (cur.isNotEmpty() && (pt(1) - cur.last().p).getDistance() > 0.05f) {
                    cur.add(Anchor.corner(pt(1)))
                }
            }
            APathIterator.VERB_QUAD -> {
                val a = pt(0)
                val m = pt(1)
                val b = pt(2)
                addEnd(lerpO(a, m, 2f / 3f), lerpO(b, m, 2f / 3f), b)
            }
            APathIterator.VERB_CONIC -> {
                val a = pt(0)
                val m = pt(1)
                val b = pt(2)
                val w = pts[6]
                val k = 4f * w / (3f * (1f + w))
                addEnd(lerpO(a, m, k), lerpO(b, m, k), b)
            }
            APathIterator.VERB_CUBIC -> addEnd(pt(1), pt(2), pt(3))
            APathIterator.VERB_CLOSE -> finish(true)
            else -> break
        }
    }
    finish(false)
    return out
}

/** Anchors and handles back to an outline. */
fun contoursToPath(cs: List<Contour>, fill: APath.FillType): APath {
    val p = APath()
    p.fillType = fill
    for (c in cs) {
        val n = c.anchors.size
        if (n < 2) continue
        p.moveTo(c.anchors[0].p.x, c.anchors[0].p.y)
        for (i in 0 until c.segmentCount) {
            val a = c.anchors[i % n]
            val b = c.anchors[(i + 1) % n]
            if (!a.hasOut && !b.hasIn) {
                p.lineTo(b.p.x, b.p.y)
            } else {
                p.cubicTo(a.hOut.x, a.hOut.y, b.hIn.x, b.hIn.y, b.p.x, b.p.y)
            }
        }
        if (c.closed) p.close()
    }
    return p
}

/** An open pen path becomes a filled outline as thick as a line, so it behaves like any shape. */
fun strokeOutline(open: APath, width: Float = LINE_WIDTH): APath {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = width
    paint.strokeCap = Paint.Cap.ROUND
    paint.strokeJoin = Paint.Join.ROUND
    val out = APath()
    paint.getFillPath(open, out)
    return out
}

data class AnchorRef(val c: Int, val i: Int)

data class HandleHit(val out: Boolean, val at: Offset)

data class SegHit(val c: Int, val seg: Int, val t: Float)
