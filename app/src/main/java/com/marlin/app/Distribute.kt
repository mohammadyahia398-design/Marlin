package com.marlin.app

import kotlin.math.abs
import kotlin.math.round

/** A shape's extent along one axis. */
class Span(val id: Long, val from: Float, val to: Float)

/** How far each shape must move so that the gaps between neighbours are equal. */
fun evenGaps(spans: List<Span>): Map<Long, Float> {
    val order = spans.sortedBy { it.from + it.to }
    if (order.size < 3) return emptyMap()
    val first = order.first()
    val last = order.last()
    val inner = order.subList(1, order.size - 1)
    val used = inner.fold(0f) { sum, s -> sum + (s.to - s.from) }
    val gap = (last.from - first.to - used) / (order.size - 1)
    var at = first.to + gap
    val out = HashMap<Long, Float>()
    for (s in inner) {
        out[s.id] = at - s.from
        at += s.to - s.from + gap
    }
    return out
}

/** Shift that puts the closest of [values] on a grid line, with that line; null when none is near. */
fun gridPull(values: FloatArray, step: Float, tol: Float): Pair<Float, Float>? {
    var best: Pair<Float, Float>? = null
    for (v in values) {
        val line = round(v / step) * step
        val d = line - v
        val current = best
        if (abs(d) <= tol && (current == null || abs(d) < abs(current.first))) best = d to line
    }
    return best
}
