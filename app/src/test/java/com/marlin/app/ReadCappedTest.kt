package com.marlin.app

import java.io.ByteArrayInputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** B-61: capped reads accept up to the limit and refuse anything above it. */
class ReadCappedTest {
    private fun data(n: Int) = ByteArray(n) { (it % 251).toByte() }

    @Test fun underLimitIsReadWhole() {
        val d = data(100_000)
        assertArrayEquals(d, readCapped(ByteArrayInputStream(d), 200_000))
    }

    @Test fun exactlyAtLimitIsAccepted() {
        val d = data(70_000)
        assertArrayEquals(d, readCapped(ByteArrayInputStream(d), 70_000))
    }

    @Test fun overLimitIsRefused() {
        assertNull(readCapped(ByteArrayInputStream(data(70_001)), 70_000))
    }

    @Test fun emptyStreamGivesEmptyArray() {
        assertArrayEquals(ByteArray(0), readCapped(ByteArrayInputStream(ByteArray(0)), 10))
    }
}
