package com.marlin.app

import androidx.compose.ui.graphics.PathIterator
import androidx.compose.ui.graphics.PathSegment
import androidx.compose.ui.graphics.asComposePath
import kotlin.math.atan2
import kotlin.math.hypot
import android.graphics.Path as APath

/** Direction, in degrees from -90 up to 90, of the longest straight edge of [path]; null when it has none. */
fun longestEdgeAngle(path: APath): Float? {
    val iter = path.asComposePath().iterator(PathIterator.ConicEvaluation.AsQuadratics, 0.25f)
    var best = 0f
    var angle: Float? = null
    while (iter.hasNext()) {
        val seg = iter.next()
        if (seg.type != PathSegment.Type.Line) continue
        val f = seg.points
        if (f.size < 4) continue
        val dx = f[2] - f[0]
        val dy = f[3] - f[1]
        val len = hypot(dx, dy)
        if (len <= best) continue
        best = len
        var a = Math.toDegrees(atan2(dy, dx).toDouble()).toFloat()
        while (a > 90f) a -= 180f
        while (a <= -90f) a += 180f
        angle = a
    }
    return angle
}
