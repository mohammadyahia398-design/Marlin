package com.marlin.app

import java.io.ByteArrayOutputStream
import java.io.InputStream

/** B-61: reads at most [max] bytes in chunks; returns null as soon as the stream is larger. */
fun readCapped(input: InputStream, max: Int): ByteArray? {
    val out = ByteArrayOutputStream(minOf(max, 65_536))
    val buf = ByteArray(65_536)
    var total = 0
    while (true) {
        val n = input.read(buf)
        if (n < 0) break
        total += n
        if (total > max) return null
        out.write(buf, 0, n)
    }
    return out.toByteArray()
}
