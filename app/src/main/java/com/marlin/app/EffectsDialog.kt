package com.marlin.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, fontSize = 11.sp) },
        singleLine = true,
        keyboardOptions = if (hex) KeyboardOptions.Default else fieldKeys,
        modifier = modifier.padding(vertical = 3.dp),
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
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("ظل وتوهج", fontSize = 18.sp) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                val window = (LocalView.current.parent as? DialogWindowProvider)?.window
                SideEffect { window?.setDimAmount(0.05f) }
                rows.forEachIndexed { i, r ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        for (k in FxKind.entries) {
                            TextButton(onClick = { rows[i] = r.copy(kind = k) }) {
                                Text(if (r.kind == k) "✓ ${k.label}" else k.label, fontSize = 12.sp)
                            }
                        }
                    }
                    if (r.kind != FxKind.Outer) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FxField("إزاحة X", r.dx, Modifier.weight(1f), { bad = false; rows[i] = r.copy(dx = it) })
                            FxField("إزاحة Y", r.dy, Modifier.weight(1f), { bad = false; rows[i] = r.copy(dy = it) })
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FxField("تمويه", r.blur, Modifier.weight(1f), { bad = false; rows[i] = r.copy(blur = it) })
                        FxField("شفافية %", r.opacity, Modifier.weight(1f), { bad = false; rows[i] = r.copy(opacity = it) })
                    }
                    FxField("اللون #RRGGBB", r.hex, Modifier.fillMaxWidth(), { bad = false; rows[i] = r.copy(hex = it) }, hex = true)
                    TextButton(onClick = { rows.removeAt(i) }) { Text("حذف هذا التأثير", fontSize = 12.sp) }
                }
                if (rows.size < SHADOWS_MAX) {
                    TextButton(onClick = { rows.add(newRow()) }) { Text("+ إضافة تأثير") }
                }
                if (bad) Text("أدخل أرقامًا وألوانًا صحيحة", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val parsed = rows.map { it.toFx() }
                    if (parsed.any { it == null }) {
                        bad = true
                    } else {
                        onClose()
                        editor.applyShadows(parsed.filterNotNull())
                    }
                },
            ) { Text("موافق") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("إلغاء") } },
    )
}

/** Blend between the two selected shapes, shown live behind the dialog. */
@Composable
fun BlendDialog(editor: Editor, onClose: () -> Unit) {
    DisposableEffect(Unit) { onDispose { editor.clearBlendPreview() } }
    NumberDialog(
        title = "تمازج (Blend)",
        labels = listOf("عدد الخطوات (1 – $BLEND_MAX)", "انحناء المسار % (0 = مستقيم، سالب = الجهة الأخرى)"),
        initial = listOf("5", "0"),
        onOk = { v ->
            onClose()
            editor.blendSelected(v)
        },
        onCancel = onClose,
        onChange = { editor.previewBlendSteps(it) },
        okLabel = "تحويل إلى أشكال",
    )
}
