package com.marlin.app

import androidx.compose.ui.res.stringResource
import android.graphics.Color as AColor
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindowProvider

/** Most different colors the dialog lists. */
const val RECOLOR_MAX = 24

private fun rgbOf(c: Long): Long = c and 0xFFFFFFL

/** Every color a shape paints with (opaque RGB), in painting order. */
fun shapeColors(s: Shape): List<Long> {
    val out = ArrayList<Long>()
    fun add(c: Long) {
        out.add(rgbOf(c))
    }
    fun paint(first: Long, g: Gradient?) {
        add(first)
        if (g != null) {
            add(g.color2)
            for (m in g.mids) add(m.color)
        }
    }
    val ap = s.appearance
    if (ap != null) {
        for (f in ap.fills) {
            paint(f.color, f.gradient)
            f.pattern?.let { if (((it.bg shr 24) and 0xFFL) != 0L) add(it.bg) }
        }
        for (b in ap.borders) paint(b.color, b.gradient)
    } else {
        paint(s.color, s.gradient)
    }
    return out
}

fun collectColors(list: List<Shape>): List<Long> =
    list.flatMap { shapeColors(it) }.distinct().take(RECOLOR_MAX)

/** The shape with each color found in [map] swapped for its new one; opacity stays. */
fun Shape.recolored(map: Map<Long, Long>): Shape {
    fun c(x: Long): Long {
        val to = map[rgbOf(x)] ?: return x
        return (x and 0xFF000000L) or rgbOf(to)
    }
    fun g(gr: Gradient?): Gradient? = gr?.mapColors { c(it) }
    return copy(
        color = c(color),
        gradient = g(gradient),
        appearance = appearance?.let { ap ->
            Appearance(
                ap.fills.map { it.copy(color = c(it.color), gradient = g(it.gradient), pattern = it.pattern?.let { p -> p.copy(bg = c(p.bg)) }) },
                ap.borders.map { it.copy(color = c(it.color), gradient = g(it.gradient)) },
            )
        },
    )
}

private fun partsOf(c: Long): Triple<Int, Int, Int> =
    Triple(((c shr 16) and 0xFF).toInt(), ((c shr 8) and 0xFF).toInt(), (c and 0xFF).toInt())

private fun fromParts(r: Int, g: Int, b: Int): Long =
    (r.coerceIn(0, 255).toLong() shl 16) or (g.coerceIn(0, 255).toLong() shl 8) or b.coerceIn(0, 255).toLong()

fun invertedColor(c: Long): Long = rgbOf(c) xor 0xFFFFFFL

fun grayColor(c: Long): Long {
    val (r, g, b) = partsOf(rgbOf(c))
    val v = (0.299f * r + 0.587f * g + 0.114f * b).toInt()
    return fromParts(v, v, v)
}

/** Hue turned by [hue] degrees; saturation and brightness changed by percent. */
fun adjustedColor(c: Long, hue: Float, sat: Float, light: Float): Long {
    if (hue == 0f && sat == 0f && light == 0f) return rgbOf(c)
    val (r, g, b) = partsOf(rgbOf(c))
    val hsv = FloatArray(3)
    AColor.colorToHSV(AColor.rgb(r, g, b), hsv)
    hsv[0] = ((hsv[0] + hue) % 360f + 360f) % 360f
    hsv[1] = (hsv[1] * (1f + sat / 100f)).coerceIn(0f, 1f)
    hsv[2] = (hsv[2] * (1f + light / 100f)).coerceIn(0f, 1f)
    return AColor.HSVToColor(hsv).toLong() and 0xFFFFFFL
}

/**
 * Recolor: every color of the selection (or of the whole drawing) in a list; type a new HEX
 * beside any of them, or turn hue, saturation and brightness for all. The result shows live.
 */
@Composable
fun RecolorDialog(editor: Editor, onClose: () -> Unit) {
    DisposableEffect(Unit) { onDispose { editor.clearPreview() } }
    val rows = remember { editor.recolorColors() }
    val texts = remember { mutableStateListOf<String>().apply { addAll(rows.map { hexOf(it) }) } }
    var hue by remember { mutableStateOf("0") }
    var sat by remember { mutableStateOf("0") }
    var light by remember { mutableStateOf("0") }

    fun currentMap(): Map<Long, Long> {
        val h = parseNumber(hue) ?: 0f
        val s = parseNumber(sat) ?: 0f
        val l = parseNumber(light) ?: 0f
        val out = HashMap<Long, Long>()
        rows.forEachIndexed { i, from ->
            val typed = parseHex(texts[i])?.let { rgbOf(it) } ?: from
            out[from] = adjustedColor(typed, h, s, l)
        }
        return out
    }

    LaunchedEffect(texts.joinToString(), hue, sat, light) { editor.previewRecolor(currentMap()) }

    SoftDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.recolor_title, editor.recolorScope.toString()), fontSize = Dimens.textTitle) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                val window = (LocalView.current.parent as? DialogWindowProvider)?.window
                SideEffect { window?.setDimAmount(0.05f) }
                if (rows.isEmpty()) {
                    Text(stringResource(R.string.recolor_t_01))
                }
                rows.forEachIndexed { i, from ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = Dimens.pad4),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(Dimens.thumbSmall).background(Color(0xFF000000L or from), RoundedCornerShape(Dimens.radius)))
                        Spacer(Modifier.width(Dimens.pad8))
                        Text(hexOf(from), fontSize = Dimens.textBody)
                        Spacer(Modifier.width(Dimens.pad8))
                        SoftField(
                            value = texts[i],
                            onValueChange = { texts[i] = it },
                            singleLine = true,
                            isError = parseHex(texts[i]) == null,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    SoftButton(onClick = { rows.forEachIndexed { i, c -> texts[i] = hexOf(invertedColor(c)) } }) { Text(stringResource(R.string.recolor_t_02)) }
                    SoftButton(onClick = { rows.forEachIndexed { i, c -> texts[i] = hexOf(grayColor(c)) } }) { Text(stringResource(R.string.recolor_t_03)) }
                    SoftButton(onClick = { rows.forEachIndexed { i, c -> texts[i] = hexOf(c) } }) { Text(stringResource(R.string.recolor_t_04)) }
                }
                for ((label, value, set) in listOf(
                    Triple(stringResource(R.string.recolor_t_05), hue, { v: String -> hue = v }),
                    Triple(stringResource(R.string.recolor_t_06), sat, { v: String -> sat = v }),
                    Triple(stringResource(R.string.recolor_t_07), light, { v: String -> light = v }),
                )) {
                    SoftField(
                        value = value,
                        onValueChange = set,
                        label = { Text(label) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.pad4),
                    )
                }
            }
        },
        confirmButton = {
            SoftButton(
                onClick = {
                    val m = currentMap()
                    onClose()
                    editor.applyRecolor(m)
                },
                enabled = rows.isNotEmpty(),
            ) { Text(stringResource(R.string.recolor_t_08)) }
        },
        dismissButton = { SoftButton(onClick = onClose) { Text(stringResource(R.string.recolor_t_09)) } },
    )
}
