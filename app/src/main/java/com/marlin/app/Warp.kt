package com.marlin.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

/** Group warp styles: the label and the envelope style it runs. */
private val WARP_STYLES = listOf(
    R.string.warp_style_arc to 1,
    R.string.warp_style_wave to 5,
    R.string.warp_style_flag to 2,
    R.string.warp_style_bulge to 3,
    R.string.warp_style_round to 6,
    R.string.warp_style_arc_low to 7,
    R.string.warp_style_arc_up to 8,
    R.string.warp_style_barrel to 9,
    R.string.warp_style_shell_low to 10,
    R.string.warp_style_shell_up to 11,
    R.string.warp_style_fish to 12,
    R.string.warp_style_rise to 13,
    R.string.warp_style_fisheye to 14,
    R.string.warp_style_squeeze to 15,
)

/** «تشويه جماعي»: the whole selection bends as one block, shown live behind the dialog. */
@Composable
fun WarpDialog(editor: Editor, onClose: () -> Unit) {
    var style by remember { mutableStateOf(1) }
    var bend by remember { mutableStateOf("40") }
    fun amount() = (parseNumber(bend) ?: 0f).coerceIn(-100f, 100f)
    DisposableEffect(Unit) { onDispose { editor.clearPreview() } }
    LaunchedEffect(style, bend) { editor.previewWarp(style, amount()) }
    SoftDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.warp_title), fontSize = Dimens.textTitle) },
        text = {
            Column {
                ScrollRow(Modifier.fillMaxWidth()) {
                    for ((labelRes, id) in WARP_STYLES) {
                        SoftChip(selected = style == id, onClick = { style = id }, label = { Text(stringResource(labelRes)) })
                    }
                }
                SoftNumberField(
                    value = bend,
                    onValueChange = { bend = it.take(4) },
                    range = -100f..100f,
                    label = { Text(stringResource(R.string.warp_strength)) },
                    modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.pad4),
                )
            }
        },
        confirmButton = {
            SoftButton(onClick = {
                val v = amount()
                onClose()
                editor.warpSelected(style, v)
            }) { Text(stringResource(R.string.common_ok)) }
        },
        dismissButton = { SoftButton(onClick = onClose) { Text(stringResource(R.string.common_cancel)) } },
    )
}

/** «حد خارجي»: how thick the outline behind the selection is. */
@Composable
fun BackOutlineDialog(editor: Editor, onClose: () -> Unit) {
    NumberDialog(
        title = stringResource(R.string.warp_outline_title),
        labels = listOf(stringResource(R.string.warp_outline_thickness)),
        initial = listOf("16"),
        onOk = { v ->
            onClose()
            editor.addOutlineBehind(v[0].coerceIn(1f, 100f))
        },
        onCancel = onClose,
    )
}

/** «ظل مقطوع»: how far the hard shadow falls, and which way. */
@Composable
fun CutShadowDialog(editor: Editor, onClose: () -> Unit) {
    NumberDialog(
        title = stringResource(R.string.warp_cut_shadow_title),
        labels = listOf(stringResource(R.string.warp_cut_shadow_distance), stringResource(R.string.warp_angle_right_down)),
        initial = listOf("20", "45"),
        onOk = { v ->
            onClose()
            editor.addCutShadow(v[0].coerceIn(1f, 200f), v[1])
        },
        onCancel = onClose,
    )
}

/** «دمج الحروف»: openings up to this wide are sealed. */
@Composable
fun WeldDialog(editor: Editor, onClose: () -> Unit) {
    NumberDialog(
        title = stringResource(R.string.warp_weld_title),
        labels = listOf(stringResource(R.string.warp_weld_gaps)),
        initial = listOf("0"),
        onOk = { v ->
            onClose()
            editor.weldSelected(v[0].coerceIn(0f, 50f))
        },
        onCancel = onClose,
    )
}

/** «بروز 3D زائف»: how deep the flat side goes, and which way. */
@Composable
fun ExtrudeDialog(editor: Editor, onClose: () -> Unit) {
    NumberDialog(
        title = stringResource(R.string.warp_extrude_title),
        labels = listOf(stringResource(R.string.warp_extrude_depth), stringResource(R.string.warp_angle_right_down)),
        initial = listOf("30", "45"),
        onOk = { v ->
            onClose()
            editor.addExtrude(v[0].coerceIn(1f, 200f), v[1])
        },
        onCancel = onClose,
    )
}

/** «ستنسل»: empty bars across the selection. */
@Composable
fun StencilDialog(editor: Editor, onClose: () -> Unit) {
    NumberDialog(
        title = stringResource(R.string.warp_stencil_title),
        labels = listOf(stringResource(R.string.warp_stencil_thickness), stringResource(R.string.warp_stencil_count), stringResource(R.string.warp_stencil_angle)),
        initial = listOf("10", "1", "0"),
        onOk = { v ->
            onClose()
            editor.cutStencil(v[0].coerceIn(1f, 100f), v[1].toInt().coerceIn(1, 20), v[2])
        },
        onCancel = onClose,
    )
}
