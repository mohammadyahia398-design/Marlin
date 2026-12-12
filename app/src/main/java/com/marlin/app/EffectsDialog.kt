package com.marlin.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindowProvider
import kotlin.math.roundToInt

private data class FxRow(
    val kind: FxKind,
    val dx: String,
    val dy: String,
    val blur: String,
    val hex: String,
    val opacity: String,
)

private fun FxRow.toFx(): ShadowFx? {
    val x = parseNumber(dx) ?: return null
    val y = parseNumber(dy) ?: return null
    val b = parseNumber(blur) ?: return null
    val o = parseNumber(opacity) ?: return null
    val c = parseHex(hex) ?: return null
    val a = (o.coerceIn(0f, 100f) * 2.55f).roundToInt().toLong()
    return ShadowFx(kind, x, y, b.coerceIn(0f, 200f), (c and 0xFFFFFF) or (a shl 24))
}

private fun ShadowFx.toRow() = FxRow(
    kind, fmt(dx), fmt(dy), fmt(blur), hexOf(color), fmt(((color shr 24) and 0xFF) / 2.55f),
)

private fun newRow() = FxRow(FxKind.Drop, "6", "6", "8", "#000000", "40")

private val fieldKeys = KeyboardOptions(keyboardType = KeyboardType.Decimal)

@Composable
private fun FxField(label: String, value: String, modifier: Modifier, onChange: (String) -> Unit, hex: Boolean = false) {
    SoftField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, fontSize = Dimens.textRead) },
        singleLine = true,
        keyboardOptions = if (hex) KeyboardOptions.Default else fieldKeys,
        modifier = modifier.padding(vertical = Dimens.pad4),
    )
}

/** Shadows and glows of the selected shapes, shown live behind the dialog. */
@Composable
fun ShadowDialog(editor: Editor, onClose: () -> Unit) {
    val rows = remember {
        mutableStateListOf<FxRow>().apply {
            val have = editor.selectedShadows
            if (have.isEmpty()) add(newRow()) else addAll(have.map { it.toRow() })
        }
    }
    var bad by remember { mutableStateOf(false) }
    DisposableEffect(Unit) { onDispose { editor.clearPreview() } }
    val snapshot = rows.toList()
    LaunchedEffect(snapshot) {
        val parsed = snapshot.map { it.toFx() }
        editor.previewShadows(if (parsed.any { it == null }) null else parsed.filterNotNull())
    }
    SoftDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.effects_title), fontSize = Dimens.textTitle) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                val window = (LocalView.current.parent as? DialogWindowProvider)?.window
                SideEffect { window?.setDimAmount(0.05f) }
                rows.forEachIndexed { i, r ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.pad4)) {
                        for (k in FxKind.entries) {
                            SoftButton(onClick = { rows[i] = r.copy(kind = k) }) {
                                val name = stringResource(k.labelRes)
                                Text(if (r.kind == k) "✓ $name" else name, fontSize = Dimens.textRead)
                            }
                        }
                    }
                    if (r.kind != FxKind.Outer) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.pad8)) {
                            FxField(stringResource(R.string.effects_dx), r.dx, Modifier.weight(1f), { bad = false; rows[i] = r.copy(dx = it) })
                            FxField(stringResource(R.string.effects_dy), r.dy, Modifier.weight(1f), { bad = false; rows[i] = r.copy(dy = it) })
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.pad8)) {
                        FxField(stringResource(R.string.effects_blur), r.blur, Modifier.weight(1f), { bad = false; rows[i] = r.copy(blur = it) })
                        FxField(stringResource(R.string.effects_opacity), r.opacity, Modifier.weight(1f), { bad = false; rows[i] = r.copy(opacity = it) })
                    }
                    FxField(stringResource(R.string.effects_hex), r.hex, Modifier.fillMaxWidth(), { bad = false; rows[i] = r.copy(hex = it) }, hex = true)
                    SoftButton(onClick = { rows.removeAt(i) }) { Text(stringResource(R.string.effects_remove), fontSize = Dimens.textRead) }
                }
                if (rows.size < SHADOWS_MAX) {
                    SoftButton(onClick = { rows.add(newRow()) }) { Text(stringResource(R.string.effects_add)) }
                }
                if (bad) Text(stringResource(R.string.effects_bad), color = Soft.danger, fontSize = Dimens.textRead)
            }
        },
        confirmButton = {
            SoftButton(
                onClick = {
                    val parsed = rows.map { it.toFx() }
                    if (parsed.any { it == null }) {
                        bad = true
                    } else {
                        onClose()
                        editor.applyShadows(parsed.filterNotNull())
                    }
                },
            ) { Text(stringResource(R.string.common_ok)) }
        },
        dismissButton = { SoftButton(onClick = onClose) { Text(stringResource(R.string.common_cancel)) } },
    )
}

/** Blend between the two selected shapes, shown live behind the dialog. */
@Composable
fun BlendDialog(editor: Editor, onClose: () -> Unit) {
    DisposableEffect(Unit) { onDispose { editor.clearBlendPreview() } }
    NumberDialog(
        title = stringResource(R.string.blend_title),
        labels = listOf(stringResource(R.string.blend_steps, BLEND_MAX), stringResource(R.string.blend_curve)),
        initial = listOf("5", "0"),
        onOk = { v ->
            onClose()
            editor.blendSelected(v)
        },
        onCancel = onClose,
        onChange = { editor.previewBlendSteps(it) },
        okLabel = stringResource(R.string.common_convert_to_shapes),
    )
}
