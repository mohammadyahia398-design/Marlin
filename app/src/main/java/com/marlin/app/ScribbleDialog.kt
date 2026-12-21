package com.marlin.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.withContext

private val SCRIBBLE_PRESETS = listOf(
    R.string.scribble_pro to Scribble(35f, 5f, 8f, 5f, 5f, 10f, 6f, 3f),
    R.string.scribble_childlike to Scribble(45f, 4f, 4f, 4f, 15f, 30f, 8f, 3f),
    R.string.scribble_dense to Scribble(30f, 0f, 0f, 6f, 0f, 0f, 4f, 0f),
    R.string.scribble_loose to Scribble(30f, 0f, 2f, 4f, 20f, 40f, 24f, 6f),
    R.string.scribble_moire to Scribble(0f, 0f, 0f, 2f, 80f, 10f, 6f, 1f),
    R.string.scribble_sharp to Scribble(30f, 0f, 0f, 4f, 0f, 0f, 6f, 0f),
    R.string.scribble_sketch to Scribble(30f, -2f, 1f, 4f, 10f, 15f, 12f, 2f),
    R.string.scribble_snarl to Scribble(15f, 6f, 6f, 8f, 40f, 50f, 16f, 8f),
    R.string.scribble_swash to Scribble(60f, 10f, 4f, 10f, 30f, 20f, 20f, 4f),
    R.string.scribble_tight to Scribble(30f, 0f, 0f, 6f, 5f, 0f, 4f, 0.4f),
    R.string.scribble_zigzag to Scribble(90f, 0f, 0f, 6f, 0f, 0f, 16f, 0f),
)

/** «خربشة»: the canvas follows every chip, typed digit and slider move, before the finger lifts. */
@Composable
fun ScribbleDialog(editor: Editor, onClose: () -> Unit) {
    var preset by remember { mutableStateOf(0) }
    val first = SCRIBBLE_PRESETS[0].second
    var angle by remember { mutableStateOf(fmt(first.angle)) }
    var spacing by remember { mutableStateOf(fmt(first.spacing)) }
    var width by remember { mutableStateOf(fmt(first.width)) }
    var curve by remember { mutableStateOf(fmt(first.curve)) }
    var done by remember { mutableStateOf(false) }
    fun settings(): Scribble {
        val base = SCRIBBLE_PRESETS[preset].second
        return base.copy(
            angle = (parseNumber(angle) ?: base.angle).coerceIn(-180f, 180f),
            spacing = (parseNumber(spacing) ?: base.spacing).coerceIn(2f, 60f),
            width = (parseNumber(width) ?: base.width).coerceIn(1f, 30f),
            curve = (parseNumber(curve) ?: base.curve).coerceIn(0f, 100f),
        )
    }
    DisposableEffect(Unit) { onDispose { editor.clearPreview() } }
    LaunchedEffect(Unit) {
        // Conflated, not restarted: a long drag keeps showing the newest finished frame.
        snapshotFlow { settings() }.conflate().collect { p ->
            val picked = editor.selectedShapes
            val made = withContext(Dispatchers.Default) { picked.mapNotNull { scribbled(it, p) } }
            if (!done) editor.showPreview(made)
        }
    }
    SoftDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.scribble_title), fontSize = Dimens.textTitle) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                ScrollRow(Modifier.fillMaxWidth()) {
                    SCRIBBLE_PRESETS.forEachIndexed { i, (name, p) ->
                        SoftChip(
                            selected = preset == i,
                            onClick = {
                                preset = i
                                angle = fmt(p.angle)
                                spacing = fmt(p.spacing)
                                width = fmt(p.width)
                                curve = fmt(p.curve)
                            },
                            label = { Text(stringResource(name)) },
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.pad8)) {
                    SoftNumberField(angle, { angle = it.take(5) }, -180f..180f, { Text(stringResource(R.string.scribble_angle)) }, Modifier.weight(1f))
                    SoftNumberField(spacing, { spacing = it.take(4) }, 2f..60f, { Text(stringResource(R.string.scribble_spacing)) }, Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.pad8)) {
                    SoftNumberField(width, { width = it.take(4) }, 1f..30f, { Text(stringResource(R.string.scribble_width)) }, Modifier.weight(1f))
                    SoftNumberField(curve, { curve = it.take(3) }, 0f..100f, { Text(stringResource(R.string.scribble_curve)) }, Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            SoftButton(onClick = {
                val p = settings()
                done = true
                onClose()
                editor.applyScribble(p)
            }) { Text(stringResource(R.string.common_ok)) }
        },
        dismissButton = { SoftButton(onClick = onClose) { Text(stringResource(R.string.common_cancel)) } },
    )
}
