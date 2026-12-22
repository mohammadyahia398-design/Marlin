package com.marlin.app

import kotlin.math.abs

/** What a three finger drag turned out to be: Procreate's swipe down (copy and paste) or scrub (clear the layer). */
enum class ThreeFingerMove { None, SwipeDown, Scrub }

/** Follows the mean travel of three fingers. [leg] is the shortest stroke of a scrub, [swipe] the drop of a swipe, in px. */
class ThreeFingerTrack(private val leg: Float, private val swipe: Float) {
    private var x = 0f
    private var y = 0f
    private var far = 0f
    private var way = 0
    private var turns = 0
    private var widest = 0f

    /** [dx] and [dy]: how far the fingers are, on average, from where they landed. */
    fun add(dx: Float, dy: Float) {
        x = dx
        y = dy
        widest = maxOf(widest, abs(dx))
        if (way == 0) {
            if (abs(dx) >= leg) {
                way = if (dx > 0) 1 else -1
                far = dx
            }
        } else if ((dx - far) * way > 0) {
            far = dx
        } else if (abs(dx - far) >= leg) {
            way = -way
            far = dx
            turns++
        }
    }

    /** Three strokes (two turns) are a scrub; a mostly downward drag with no turn is a swipe. */
    val result: ThreeFingerMove
        get() = when {
            turns >= 2 -> ThreeFingerMove.Scrub
            turns == 0 && y >= swipe && y > 2 * maxOf(widest, abs(x)) -> ThreeFingerMove.SwipeDown
            else -> ThreeFingerMove.None
        }
}
