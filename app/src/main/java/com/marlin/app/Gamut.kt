package com.marlin.app

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Print range check. Without an ICC profile this is an approximation: the most vivid color
 * (saturation x brightness) a typical CMYK press can reproduce is listed per hue, and a color
 * above that limit is called outside the range.
 */

private val HueLimits = listOf(
    0f to 0.90f, 60f to 1.00f, 120f to 0.80f, 180f to 0.70f, 240f to 0.85f, 300f to 0.90f, 360f to 0.90f,
)

private fun limitAt(h: Float): Float {
    for (i in 1 until HueLimits.size) {
        val (h1, l1) = HueLimits[i]
        val (h0, l0) = HueLimits[i - 1]
        if (h <= h1) return l0 + (l1 - l0) * (h - h0) / (h1 - h0)
    }
    return HueLimits.last().second
}

private fun hsvOf(c: Long): FloatArray {
    val f = FloatArray(3)
    android.graphics.Color.RGBToHSV(((c shr 16) and 0xFF).toInt(), ((c shr 8) and 0xFF).toInt(), (c and 0xFF).toInt(), f)
    return f
}

/** True when [c] is more vivid than a CMYK press can print (approximate). */
fun outOfPrint(c: Long): Boolean {
    val f = hsvOf(c)
    return f[1] * f[2] > limitAt(f[0]) + 0.005f
}

/** The same hue and brightness with just enough saturation removed to be printable. */
fun nearestPrintable(c: Long): Long {
    val f = hsvOf(c)
    if (f[2] <= 0f) return c
    val s = minOf(f[1], limitAt(f[0]) / f[2])
    val out = android.graphics.Color.HSVToColor(floatArrayOf(f[0], s, f[2]))
    return 0xFF000000L or (out.toLong() and 0xFFFFFFL)
}

/** Says whether the color prints as is, and offers the nearest printable one when it does not. */
@Composable
fun GamutRow(color: Long?, onPick: (Long) -> Unit) {
    if (color == null) return
    if (!outOfPrint(color)) {
        Text(stringResource(R.string.gamut_inside), fontSize = Dimens.textRead, modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.pad4))
    } else {
        Text(stringResource(R.string.gamut_outside), fontSize = Dimens.textRead, modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.pad4))
        SoftButton(onClick = { onPick(nearestPrintable(color)) }) { Text(stringResource(R.string.gamut_nearest)) }
    }
}
