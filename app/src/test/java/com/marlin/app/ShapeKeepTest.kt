package com.marlin.app

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** B-59: a shape rebuilt around a new outline must keep what is not the outline. */
class ShapeKeepTest {
    private fun plain(id: Long) = Shape(id, ShapeKind.Circle, Offset(0f, 0f), Offset(1f, 1f))

    private val mixed = MixMode.entries.first { it != MixMode.Normal }

    private val old = plain(1).copy(
        groups = listOf(GroupRef(7L, "g")),
        mix = mixed,
        mask = OpacityMask(plain(2)),
        name = "logo",
        layer = 5L,
        hidden = true,
        locked = true,
    )

    @Test
    fun rebuiltShapeKeepsMetadata() {
        val kept = plain(1).keepFrom(old)
        assertEquals(old.groups, kept.groups)
        assertEquals(mixed, kept.mix)
        assertNotNull(kept.mask)
        assertEquals("logo", kept.name)
        assertEquals(5L, kept.layer)
        assertTrue(kept.hidden)
        assertTrue(kept.locked)
    }

    @Test
    fun valuesSetOnTheNewShapeWin() {
        val kept = plain(1).copy(name = "new", layer = 9L).keepFrom(old)
        assertEquals("new", kept.name)
        assertEquals(9L, kept.layer)
    }
}
