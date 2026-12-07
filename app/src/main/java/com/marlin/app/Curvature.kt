package com.marlin.app

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

// منقول من tools/src/draw2.rs في vectorcraft: arc_handle وsmooth_handles وend_handle وcurvature_spline

private const val CV_K = 1f / 3f
private const val CV_TIGHT = 0.2588190451f

private fun cvDot(a: Offset, b: Offset) = a.x * b.x + a.y * b.y
private fun cvCross(a: Offset, b: Offset) = a.x * b.y - a.y * b.x
private fun cvLen(a: Offset) = hypot(a.x, a.y)
private fun cvOk(a: Offset) = a.x.isFinite() && a.y.isFinite()

/** طول المقبض ليتبع المقطع قوس دائرة: |chord| / (3 cos²(α/2)). */
private fun cvArcHandle(chord: Offset, dir: Offset): Float {
    val l = cvLen(chord)
    val ld = cvLen(dir)
    if (!(l > 1e-9f && ld > 1e-12f)) return 0f
    val cos = (cvDot(dir, chord) / (ld * l)).coerceIn(0f, 1f)
    return 2f * CV_K * l / (1f + cos)
}

/** مقبضا (داخل، خارج) نقطة ناعمة بين جارتيها على دائرة تمرّ بالثلاث؛ null حيث لا اتجاه. */
private fun cvSmoothHandles(prev: Offset, p: Offset, next: Offset): Pair<Offset, Offset>? {
    val a = prev - p
    val b = next - p
    val la2 = cvDot(a, a)
    val lb2 = cvDot(b, b)
    if (!(la2.isFinite() && lb2.isFinite()) || la2 <= 1e-18f || lb2 <= 1e-18f) return null
    val la = sqrt(la2)
    val lb = sqrt(lb2)
    if (abs(cvCross(a, b)) <= 1e-9f * la * lb && cvDot(a, b) > 0f) return null
    val t = b / lb2 - a / la2
    val lt = cvLen(t)
    if (!lt.isFinite() || lt * min(la, lb) <= 1e-9f) return null
    val u = t / lt
    val cos = (cvDot(a, b) / (la * lb)).coerceIn(-1f, 1f)
    val r = min(sqrt((1f - cos) / 2f) / CV_TIGHT, 1f)
    val k = r * r
    val hIn = p - u * (k * cvArcHandle(a, -u))
    val hOut = p + u * (k * cvArcHandle(b, u))
    return if (cvOk(hIn) && cvOk(hOut)) hIn to hOut else null
}

/** المقبض الوحيد لطرف مسار مفتوح [p] نحو جارته [q]؛ null إن لم يكن لـ q مقبض. */
private fun cvEndHandle(p: Offset, q: Anchor, forward: Boolean): Offset? {
    var t = if (q.hasOut) q.hOut - q.p else if (q.hasIn) q.p - q.hIn else return null
    if (!forward) t = -t
    val chord = q.p - p
    val lt = cvLen(t)
    val lc = cvLen(chord)
    if (!(lt > 1e-12f && lc > 1e-9f)) return null
    val tn = t / lt
    val c = chord / lc
    var d = c * (2f * cvDot(tn, c)) - tn
    val back = (if (forward) q.hIn else q.hOut) - q.p
    val full = cvArcHandle(p - q.p, back)
    val backLen = cvLen(back)
    val share = if (backLen > 1e-9f && full > 1e-9f) min(backLen / full, 1f) else 1f
    d = c * (1f - share) + d * share
    d = d / max(cvLen(d), 1e-12f)
    val h = p + d * (share * cvArcHandle(chord, d))
    return if (cvOk(h)) h else null
}

/**
 * منحنى يمرّ بالنقاط بقاعدة أداة Curvature: كل ثلاث نقاط على دائرة. النقاط المعلَّمة true زوايا؛
 * ونقطتان خط مستقيم؛ وأطراف المسار المفتوح لها مقبض واحد نحو المنحنى.
 */
fun curvatureSpline(points: List<Pair<Offset, Boolean>>, closed: Boolean): Contour {
    val n = points.size
    val anchors = ArrayList<Anchor>(n)
    for (i in 0 until n) {
        val (p, corner) = points[i]
        val openEnd = !closed && (i == 0 || i + 1 == n)
        val h = if (n >= 3 && !corner && !openEnd) {
            cvSmoothHandles(points[(i + n - 1) % n].first, p, points[(i + 1) % n].first)
        } else {
            null
        }
        anchors.add(if (h != null) Anchor(p, h.first, h.second, true) else Anchor.corner(p))
    }
    if (n >= 3 && !closed) {
        val head = if (!points.first().second) cvEndHandle(anchors[0].p, anchors[1], true) else null
        val tail = if (!points.last().second) cvEndHandle(anchors[n - 1].p, anchors[n - 2], false) else null
        if (head != null) anchors[0] = anchors[0].copy(hOut = head)
        if (tail != null) anchors[n - 1] = anchors[n - 1].copy(hIn = tail)
    }
    return Contour(anchors, closed && n > 2)
}
