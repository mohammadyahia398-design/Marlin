package com.marlin.app

import org.junit.Assert.assertEquals
import org.junit.Test

class ThreeFingerTest {
    private fun run(vararg at: Pair<Float, Float>): ThreeFingerMove {
        val t = ThreeFingerTrack(leg = 20f, swipe = 60f)
        for ((x, y) in at) t.add(x, y)
        return t.result
    }

    @Test
    fun dragDownIsSwipe() = assertEquals(ThreeFingerMove.SwipeDown, run(2f to 30f, 5f to 90f))

    @Test
    fun backAndForthIsScrub() = assertEquals(ThreeFingerMove.Scrub, run(30f to 0f, -10f to 2f, 30f to 4f))

    @Test
    fun oneTurnIsNothing() = assertEquals(ThreeFingerMove.None, run(30f to 0f, -10f to 0f))

    @Test
    fun sidewaysDragIsNothing() = assertEquals(ThreeFingerMove.None, run(50f to 70f, 90f to 80f))
}
