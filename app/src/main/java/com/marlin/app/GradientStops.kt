package com.marlin.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Digits in either script and either decimal separator, as one number. */
private fun stopNumber(s: String): Float? {
    val t = buildString {
        for (c in s.trim()) {
            append(
                when (c) {
                    in '\u0660'..'\u0669' -> '0' + (c - '\u0660')
                    '\u066B', '\u060C', ',' -> '.'
                    else -> c
                },
            )
        }
    }
    return t.toFloatOrNull()?.takeIf { it.isFinite() }
}

/** The text fields of one middle gradient stop: a position in percent and a color. */
class MidRow(pos: String, hex: String) {
    var pos by mutableStateOf(pos)
    var hex by mutableStateOf(hex)

    private fun position(): Float? = stopNumber(pos)?.takeIf { it in 0f..100f }

    val valid: Boolean get() = position() != null && parseHex(hex) != null

    /** The stop with this opacity (alpha 0 to 255); null when a field is not valid. */
    fun toStop(alpha: Long): GradStop? {
        val p = position() ?: return null
        val rgb = parseHex(hex) ?: return null
        return GradStop(p / 100f, (rgb and 0x00FFFFFFL) or (alpha shl 24))
    }

    companion object {
        fun from(stop: GradStop): MidRow = MidRow(fmt(stop.pos * 100f), hexOf(stop.color))
    }
}

/** Every row as a stop with this opacity; null when any row is not valid. */
fun midsFrom(rows: List<MidRow>, alpha: Long): List<GradStop>? {
    val out = ArrayList<GradStop>()
    for (r in rows) out.add(r.toStop(alpha) ?: return null)
    return out
}

/** Middle stops of a gradient: add, remove and edit them. */
@Composable
fun MidStopsEditor(rows: SnapshotStateList<MidRow>) {
    Text(stringResource(R.string.gradient_mid_title), fontSize = Dimens.textRead, modifier = Modifier.padding(top = Dimens.pad4))
    rows.forEach { row ->
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.pad4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SoftField(
                value = row.pos,
                onValueChange = { row.pos = it.take(5) },
                label = { Text(stringResource(R.string.gradient_position)) },
                singleLine = true,
                isError = stopNumber(row.pos)?.let { it !in 0f..100f } ?: true,
                modifier = Modifier.weight(1f).padding(vertical = Dimens.pad4),
            )
            SoftField(
                value = row.hex,
                onValueChange = { row.hex = it.take(7) },
                label = { Text("HEX") },
                singleLine = true,
                isError = parseHex(row.hex) == null,
                modifier = Modifier.weight(1.3f).padding(vertical = Dimens.pad4),
            )
            SoftButton(onClick = { rows.remove(row) }) { Text(stringResource(R.string.common_delete)) }
        }
    }
    SoftButton(
        enabled = rows.size < GRAD_MIDS_MAX,
        onClick = { rows.add(MidRow("50", "#FFFFFF")) },
    ) { Text(stringResource(R.string.gradient_add_stop)) }
}
