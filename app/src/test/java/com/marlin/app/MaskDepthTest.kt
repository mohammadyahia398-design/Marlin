package com.marlin.app

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** B-65: projects whose masks nest deeper than the limit are refused instead of overflowing the stack. */
class MaskDepthTest {
    private fun plain(id: Long) = Shape(id, ShapeKind.Circle, Offset(0f, 0f), Offset(1f, 1f))

    /** A shape holding [levels] masks, each inside the one before. */
    private fun nested(levels: Int): Shape {
        var s = plain(1000L)
        for (i in 1..levels) s = plain(1000L + i).copy(mask = OpacityMask(s))
        return s
    }

    @Test fun limitDepthIsAccepted() {
        val text = projectToJson(listOf(nested(MAX_MASK_DEPTH)))
        assertNotNull(projectFromJson(text))
    }

    @Test fun oneBeyondLimitIsRefused() {
        val text = projectToJson(listOf(nested(MAX_MASK_DEPTH + 1)))
        assertNull(projectFromJson(text))
    }

    @Test fun plainShapeStillOpens() {
        assertNotNull(projectFromJson(projectToJson(listOf(plain(1L)))))
    }
}
