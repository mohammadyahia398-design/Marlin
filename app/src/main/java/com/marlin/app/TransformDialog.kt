package com.marlin.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.res.stringResource

/**
 * «قيم»: X, Y, width, height and angle of the selection about one of nine reference points.
 * With «Absolute» the fields hold the final values; without it they hold a move, a size in % and a turn.
 */
@Composable
fun TransformDialog(editor: Editor, onClose: () -> Unit) {
    val b = remember { editor.selectionBounds() }
    if (b == null) {
        LaunchedEffect(Unit) { onClose() }
        return
    }
    val angle = remember { editor.boxAngle }
    var fx by remember { mutableFloatStateOf(0.5f) }
    var fy by remember { mutableFloatStateOf(0.5f) }
    var absolute by remember { mutableStateOf(true) }
    var bad by remember { mutableStateOf(false) }

    fun exact(): List<Float> = if (absolute) {
        listOf(b.left + b.width() * fx, b.top + b.height() * fy, b.width(), b.height(), angle)
    } else {
        listOf(0f, 0f, 100f, 100f, 0f)
    }
    val texts = remember { mutableStateListOf<String>().apply { addAll(exact().map { fmt(it) }) } }
    fun reset() {
        exact().forEachIndexed { i, v -> texts[i] = fmt(v) }
        bad = false
    }
    val labels = if (absolute) {
        listOf("X", "Y", stringResource(R.string.transform_width), stringResource(R.string.transform_height), stringResource(R.string.transform_angle))
    } else {
        listOf(stringResource(R.string.transform_move_x), stringResource(R.string.transform_move_y), stringResource(R.string.transform_width_pct), stringResource(R.string.transform_height_pct), stringResource(R.string.transform_rotate))
    }

    SoftDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.transform_title), fontSize = Dimens.textTitle) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(verticalArrangement = Arrangement.spacedBy(Dimens.pad4)) {
                        for (y in listOf(0f, 0.5f, 1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.pad4)) {
                                for (x in listOf(0f, 0.5f, 1f)) {
                                    SoftChip(
                                        selected = fx == x && fy == y,
                                        onClick = {
                                            fx = x
                                            fy = y
                                            reset()
                                        },
                                        label = { Text("•", fontSize = Dimens.textBody) },
                                    )
                                }
                            }
                        }
                    }
                    Column(Modifier.padding(start = Dimens.pad8)) {
                        Text(stringResource(R.string.transform_ref_point), fontSize = Dimens.textRead)
                        SoftChip(
                            selected = absolute,
                            onClick = {
                                absolute = !absolute
                                reset()
                            },
                            label = { Text("Absolute", fontSize = Dimens.textBody) },
                            modifier = Modifier.padding(top = Dimens.pad8),
                        )
                    }
                }
                labels.forEachIndexed { i, label ->
                    SoftField(
                        value = texts[i],
                        onValueChange = {
                            texts[i] = it
                            bad = false
                        },
                        label = { Text(label) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.pad4),
                    )
                }
                if (bad) {
                    Text(stringResource(R.string.common_bad_numbers), color = Soft.danger, fontSize = Dimens.textRead)
                }
            }
        },
        confirmButton = {
            SoftButton(
                onClick = {
                    val start = exact()
                    // An untouched field keeps its exact value, so rounding in the text moves nothing.
                    val v = texts.mapIndexed { i, t -> if (t == fmt(start[i])) start[i] else parseNumber(t) }
                    if (v.any { it == null }) {
                        bad = true
                    } else {
                        onClose()
                        editor.transformSelection(v.filterNotNull(), fx, fy, absolute)
                    }
                },
            ) { Text(stringResource(R.string.common_ok)) }
        },
        dismissButton = { SoftButton(onClick = onClose) { Text(stringResource(R.string.common_cancel)) } },
    )
}
