package com.marlin.app

import androidx.compose.foundation.layout.Column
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

/** «ضبابية»: a blur of the selection or its whole layer, live under the finger. */
@Composable
fun BlurDialog(editor: Editor, onClose: () -> Unit) {
    val old = remember { editor.selectedShapes.firstOrNull()?.blur }
    var wholeLayer by remember { mutableStateOf(false) }
    var hard by remember { mutableStateOf(old?.hard ?: false) }
    var strength by remember { mutableStateOf(fmt(old?.sigma ?: 20f)) }
    var angle by remember { mutableStateOf(fmt(old?.angle ?: 0f)) }
    var stretch by remember { mutableStateOf(fmt(old?.stretch ?: 0f)) }
    var done by remember { mutableStateOf(false) }
    fun made(): List<Shape> = editor.blurred(
        wholeLayer,
        (parseNumber(strength) ?: 0f).coerceIn(0f, 100f),
        (parseNumber(angle) ?: 0f).coerceIn(-180f, 180f),
        (parseNumber(stretch) ?: 0f).coerceIn(0f, 100f),
        hard,
    )
    DisposableEffect(Unit) { onDispose { editor.clearPreview() } }
    LaunchedEffect(Unit) {
        // The pictures are made off the main thread and cached; a long drag skips to the newest value.
        snapshotFlow { made() }.conflate().collect { list ->
            withContext(Dispatchers.Default) {
                var i = 0
                while (i < list.size) {
                    if (list[i].blur == null) {
                        i++
                    } else {
                        val run = blurRun(list, i)
                        blurImage(editor.asDrawn(run))
                        i += run.size
                    }
                }
            }
            if (!done) editor.showPreview(list)
        }
    }
    SoftDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.blur_title), fontSize = Dimens.textTitle) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                ScrollRow(Modifier.fillMaxWidth()) {
                    SoftChip(!wholeLayer, { wholeLayer = false }, { Text(stringResource(R.string.blur_selection)) })
                    SoftChip(wholeLayer, { wholeLayer = true }, { Text(stringResource(R.string.blur_layer)) })
                    SoftChip(!hard, { hard = false }, { Text(stringResource(R.string.blur_soft)) })
                    SoftChip(hard, { hard = true }, { Text(stringResource(R.string.blur_hard)) })
                }
                SoftNumberField(strength, { strength = it.take(4) }, 0f..100f, { Text(stringResource(R.string.blur_strength)) }, Modifier.fillMaxWidth())
                SoftNumberField(angle, { angle = it.take(5) }, -180f..180f, { Text(stringResource(R.string.blur_angle)) }, Modifier.fillMaxWidth())
                SoftNumberField(stretch, { stretch = it.take(4) }, 0f..100f, { Text(stringResource(R.string.blur_stretch)) }, Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            SoftButton(onClick = {
                val list = made()
                done = true
                onClose()
                editor.applyBlur(list)
            }) { Text(stringResource(R.string.common_ok)) }
        },
        dismissButton = { SoftButton(onClick = onClose) { Text(stringResource(R.string.common_cancel)) } },
    )
}
