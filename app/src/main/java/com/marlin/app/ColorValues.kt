package com.marlin.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.roundToInt

private val Systems = listOf("RGB", "HSB", "CMYK")
private val SystemLabels = listOf(listOf("R", "G", "B"), listOf("H", "S", "B"), listOf("C", "M", "Y", "K"))
private val SystemMax = listOf(listOf(255, 255, 255), listOf(360, 100, 100), listOf(100, 100, 100, 100))

private fun rgbParts(c: Long): Triple<Int, Int, Int> =
    Triple(((c shr 16) and 0xFF).toInt(), ((c shr 8) and 0xFF).toInt(), (c and 0xFF).toInt())

private fun packRgb(r: Int, g: Int, b: Int): Long =
    0xFF000000L or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()

/** The numbers of [c] in system [sys] (0 RGB, 1 HSB, 2 CMYK) as text. */
private fun valuesOf(sys: Int, c: Long): List<String> {
    val (r, g, b) = rgbParts(c)
    return when (sys) {
        0 -> listOf(r, g, b).map { it.toString() }
        1 -> {
            val f = FloatArray(3)
            android.graphics.Color.RGBToHSV(r, g, b, f)
            listOf(f[0].roundToInt(), (f[1] * 100f).roundToInt(), (f[2] * 100f).roundToInt()).map { it.toString() }
        }
        else -> {
            val k = 1f - max(r, max(g, b)) / 255f
            if (k >= 1f) {
                listOf("0", "0", "0", "100")
            } else {
                fun part(x: Int): String = (((1f - x / 255f - k) / (1f - k)) * 100f).roundToInt().coerceIn(0, 100).toString()
                listOf(part(r), part(g), part(b), (k * 100f).roundToInt().toString())
            }
        }
    }
}

/** The color of the typed numbers, or null while one is missing or out of range. */
private fun colorFrom(sys: Int, f: List<String>): Long? {
    val n = List(SystemMax[sys].size) { i -> f[i].toIntOrNull()?.takeIf { it in 0..SystemMax[sys][i] } }
    if (n.any { it == null }) return null
    val v = n.map { it ?: 0 }
    return when (sys) {
        0 -> packRgb(v[0], v[1], v[2])
        1 -> android.graphics.Color.HSVToColor(floatArrayOf(v[0].toFloat(), v[1] / 100f, v[2] / 100f)).toLong() and 0xFFFFFFFFL
        else -> {
            val k = 1f - v[3] / 100f
            fun part(x: Int): Int = (255f * (1f - x / 100f) * k).roundToInt().coerceIn(0, 255)
            packRgb(part(v[0]), part(v[1]), part(v[2]))
        }
    }
}

/**
 * The same color as numbers: RGB, HSB or CMYK. Typing a full valid set sends the color on; a color
 * changed elsewhere refills the numbers.
 */
@Composable
fun ColorValues(hex: String, onPick: (String) -> Unit, modifier: Modifier = Modifier) {
    var sys by remember { mutableIntStateOf(0) }
    val fields = remember { mutableStateListOf("", "", "", "") }
    var emitted by remember { mutableStateOf("") }
    val pick by rememberUpdatedState(onPick)

    fun fill(c: Long) {
        val v = valuesOf(sys, c)
        for (i in 0 until 4) fields[i] = v.getOrElse(i) { "" }
    }
    LaunchedEffect(sys) { parseHex(hex)?.let { fill(it) } }
    LaunchedEffect(hex) {
        val c = parseHex(hex)
        if (c != null && !hex.equals(emitted, ignoreCase = true)) fill(c)
    }

    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(vertical = Dimens.pad4), horizontalArrangement = Arrangement.spacedBy(Dimens.pad8)) {
            Systems.forEachIndexed { i, label ->
                val on = sys == i
                Box(
                    Modifier
                        .weight(1f)
                        .height(Dimens.touch)
                        .clip(RoundedCornerShape(Dimens.radius))
                        .background(if (on) Soft.accent else Brush.linearGradient(listOf(Soft.tintNow, Soft.tintNow)))
                        .clickable { sys = i },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, fontSize = Dimens.textBody, color = if (on) Palette.white else Soft.inkNow)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.pad4)) {
            SystemLabels[sys].forEachIndexed { i, label ->
                SoftField(
                    value = fields[i],
                    onValueChange = { text ->
                        fields[i] = text.filter { it.isDigit() }.take(3)
                        colorFrom(sys, fields)?.let {
                            emitted = hexOf(it)
                            pick(emitted)
                        }
                    },
                    label = { Text(label) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
