@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.marlin.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Color harmony rules: hue shifts in degrees from the base color; null shifts mean brightness steps. */
private val HarmonyRules: List<Pair<String, List<Float>?>> = listOf(
    "متمم" to listOf(180f),
    "متمم منقسم" to listOf(150f, 210f),
    "ثلاثي" to listOf(120f, 240f),
    "رباعي" to listOf(90f, 180f, 270f),
    "متجانس" to listOf(-30f, 30f),
    "أحادي" to null,
)

/** The colors of rule [rule] built on [base], base first. */
fun harmonyOf(base: Long, rule: Int): List<Long> {
    val r = ((base shr 16) and 0xFF).toInt()
    val g = ((base shr 8) and 0xFF).toInt()
    val b = (base and 0xFF).toInt()
    val hsv = FloatArray(3)
    android.graphics.Color.RGBToHSV(r, g, b, hsv)
    fun pack(h: Float, s: Float, v: Float): Long {
        val c = android.graphics.Color.HSVToColor(floatArrayOf(((h % 360f) + 360f) % 360f, s.coerceIn(0f, 1f), v.coerceIn(0f, 1f)))
        return 0xFF000000L or (c.toLong() and 0xFFFFFFL)
    }
    val shifts = HarmonyRules[rule].second
    val out = ArrayList<Long>()
    out.add(base)
    if (shifts != null) {
        for (d in shifts) out.add(pack(hsv[0] + d, hsv[1], hsv[2]))
    } else {
        // Same hue: darker and lighter steps; a very dark base is lightened instead.
        val v = hsv[2]
        val steps = if (v < 0.3f) listOf(0.45f, 0.6f, 0.8f) else listOf(v * 0.5f, v * 0.75f, minOf(1f, v + (1f - v) * 0.5f))
        for (k in steps) out.add(pack(hsv[0], hsv[1], k))
    }
    return out
}

/** Chips for the rule and the resulting colors; tapping one picks it, the button saves them all. */
@Composable
fun HarmonyRow(base: Long?, onPick: (Long) -> Unit, onSaveAll: (List<Long>) -> Unit) {
    var rule by remember { mutableIntStateOf(0) }
    Text("تناغم الألوان", fontSize = Dimens.textBody, modifier = Modifier.padding(top = Dimens.pad8))
    FlowRow(
        Modifier.fillMaxWidth().padding(vertical = Dimens.pad4),
        horizontalArrangement = Arrangement.spacedBy(Dimens.pad8),
        verticalArrangement = Arrangement.spacedBy(Dimens.pad8),
    ) {
        HarmonyRules.forEachIndexed { i, (label, _) ->
            SoftChip(selected = rule == i, onClick = { rule = i }, label = { Text(label) })
        }
    }
    if (base != null) {
        val colors = harmonyOf(base, rule)
        FlowRow(
            Modifier.fillMaxWidth().padding(vertical = Dimens.pad4),
            horizontalArrangement = Arrangement.spacedBy(Dimens.pad8),
            verticalArrangement = Arrangement.spacedBy(Dimens.pad8),
        ) {
            for (c in colors) {
                Box(
                    Modifier
                        .size(Dimens.touch)
                        .clip(SquircleShape())
                        .background(Color(c))
                        .border(Dimens.hairline, Color.Gray, SquircleShape())
                        .clickable { onPick(c) },
                )
            }
        }
        SoftButton(onClick = { onSaveAll(colors) }) { Text("+ حفظها في «ألواني»") }
    }
}
