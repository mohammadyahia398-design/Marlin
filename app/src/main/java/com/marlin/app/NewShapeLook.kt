package com.marlin.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

/** The look new shapes get: filled or border only, and the border width. Applies at once; shown in the color dialog when nothing is selected. */
@Composable
fun NewShapeLookRows() {
    var widthText by remember { mutableStateOf(fmt(UiPrefs.newBorderWidth)) }
    Text(stringResource(R.string.newlook_title), fontSize = Dimens.textBody)
    Row(Modifier.padding(vertical = Dimens.pad4), horizontalArrangement = Arrangement.spacedBy(Dimens.pad8)) {
        SoftChip(
            selected = !UiPrefs.newOutline,
            onClick = { UiPrefs.keepNewLook(false, UiPrefs.newBorderWidth) },
            label = { Text(stringResource(R.string.newlook_filled)) },
        )
        SoftChip(
            selected = UiPrefs.newOutline,
            onClick = { UiPrefs.keepNewLook(true, UiPrefs.newBorderWidth) },
            label = { Text(stringResource(R.string.newlook_frame_only)) },
        )
    }
    if (UiPrefs.newOutline) {
        SoftNumberField(
            value = widthText,
            onValueChange = {
                widthText = it
                parseNumber(it)?.let { v -> UiPrefs.keepNewLook(true, v) }
            },
            onFinished = { widthText = fmt(UiPrefs.newBorderWidth) },
            range = 0.5f..200f,
            step = 0.5f,
            label = { Text(stringResource(R.string.newlook_border_width)) },
            modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.pad4),
        )
    }
}

/** «لون الإطار» / «لون التعبئة»: the color dialog for one layer; the border one also has the border width (applied only if changed). */
@Composable
fun LayerColorDialog(editor: Editor, border: Boolean, onDone: () -> Unit) {
    val first = editor.selectedShapes.firstOrNull { it.kind != ShapeKind.Line }
    if (first != null) {
        val startWidth = remember { editor.layerWidth() }
        var widthText by remember { mutableStateOf(fmt(startWidth)) }
        ColorDialog(
            first = first.copy(color = editor.layerColor(border) ?: first.color, gradient = null),
            onOk = { color, _, alpha ->
                onDone()
                val typed = parseNumber(widthText)
                val changed = if (border && typed != null && widthText != fmt(startWidth)) typed.coerceIn(0.5f, 200f) else null
                editor.paintLayer(color, border, changed, alpha)
            },
            onCancel = onDone,
            extra = {
                if (border) {
                    SoftNumberField(
                        value = widthText,
                        onValueChange = { widthText = it },
                        onFinished = { parseNumber(widthText)?.let { widthText = fmt(it.coerceIn(0.5f, 200f)) } },
                        range = 0.5f..200f,
                        step = 0.5f,
                        label = { Text(stringResource(R.string.newlook_border_width)) },
                        modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.pad4),
                    )
                }
            },
        )
    }
}
