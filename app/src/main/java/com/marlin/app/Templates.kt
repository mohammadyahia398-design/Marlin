package com.marlin.app

import kotlin.math.hypot
import kotlin.math.max

/**
 * A ready square PNG. The drawing fills [share] of the side; with [round] its diagonal is what
 * must fit, so nothing is lost inside a circular mask.
 */
enum class Template(
    val label: String,
    val file: String,
    val size: Int,
    val share: Float,
    val round: Boolean,
    val opaque: Boolean,
) {
    Store("أيقونة متجر 512", "store-512", 512, 0.72f, false, true),
    App("أيقونة تطبيق 1024", "app-1024", 1024, 0.72f, false, true),
    Adaptive("أيقونة أندرويد التكيفية 432", "adaptive-432", 432, 0.61f, true, false),
    Profile("صورة حساب دائرية 1080", "profile-1080", 1080, 0.86f, true, true),
    WebSmall("أيقونة موقع 48", "web-48", 48, 0.92f, false, false),
    WebLarge("أيقونة موقع 192", "web-192", 192, 0.92f, false, false),
}

/** Pixels per drawing unit for content of [w] by [h]. */
fun templateScale(t: Template, w: Float, h: Float): Float {
    val extent = if (t.round) hypot(w, h) else max(w, h)
    return t.size * t.share / extent
}
