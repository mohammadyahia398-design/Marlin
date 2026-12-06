package com.marlin.app

import androidx.compose.foundation.layout.Column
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
import java.util.Locale

fun fmt(v: Float): String =
    if (v == v.toInt().toFloat()) v.toInt().toString() else String.format(Locale.US, "%.1f", v)

/** Accepts English and Arabic-Indic digits and both decimal separators. */
private fun parseNumber(s: String): Float? {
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

@Composable
fun NumberDialog(
    title: String,
    labels: List<String>,
    initial: List<String>,
    onOk: (List<Float>) -> Unit,
    onCancel: () -> Unit,
    /** Called with the numbers on every edit (null while a field is not a number): a live preview. */
    onChange: ((List<Float>?) -> Unit)? = null,
    okLabel: String = "موافق",
) {
    val texts = remember { mutableStateListOf<String>().apply { addAll(initial) } }
    var bad by remember { mutableStateOf(false) }
    fun report() {
        val parsed = texts.map { parseNumber(it) }
        onChange?.invoke(if (parsed.any { it == null }) null else parsed.filterNotNull())
    }
    if (onChange != null) LaunchedEffect(Unit) { report() }
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(title, fontSize = 18.sp) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (onChange != null) {
                    // A light veil, so the preview behind the dialog stays visible.
                    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
                    SideEffect { window?.setDimAmount(0.05f) }
                }
                labels.forEachIndexed { i, label ->
                    OutlinedTextField(
                        value = texts[i],
                        onValueChange = {
                            texts[i] = it
                            bad = false
                            report()
                        },
                        label = { Text(label) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    )
                }
                if (bad) {
                    Text("أدخل أرقامًا صحيحة", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val parsed = texts.map { parseNumber(it) }
                    val ok = parsed.filterNotNull()
                    if (ok.size != parsed.size) bad = true else onOk(ok)
                },
            ) { Text(okLabel) }
        },
        dismissButton = { TextButton(onClick = onCancel) { Text("إلغاء") } },
    )
}

/** A path-effect dialog that shows the result live on the selected shapes. */
@Composable
fun EffectDialog(editor: Editor, spec: EffectSpec, onClose: () -> Unit) {
    DisposableEffect(Unit) { onDispose { editor.clearPreview() } }
    NumberDialog(
        title = spec.title,
        labels = spec.labels,
        initial = spec.initial,
        onOk = { v ->
            onClose()
            editor.applyEffect(spec.key, v)
        },
        onCancel = onClose,
        onChange = { editor.previewEffect(spec.key, it) },
    )
}

/** Grid repeat: the copies show live behind the dialog; OK turns them into ordinary copies. */
@Composable
fun GridDialog(editor: Editor, width: Float, height: Float, onClose: () -> Unit) {
    DisposableEffect(Unit) { onDispose { editor.clearGridPreview() } }
    NumberDialog(
        title = "تكرار شبكي",
        labels = listOf(
            "الأعمدة",
            "الصفوف",
            "مسافة الأعمدة (من مركز لمركز)",
            "مسافة الصفوف (من مركز لمركز)",
            "إزاحة الصفوف الفردية (نمط الطوب)",
            "تدوير لكل خطوة (درجة)",
            "تحجيم لكل خطوة (%)",
        ),
        initial = listOf("4", "3", fmt(width + 20f), fmt(height + 20f), "0", "0", "0"),
        onOk = { v ->
            onClose()
            editor.gridRepeat(v)
        },
        onCancel = onClose,
        onChange = { editor.previewGrid(it) },
        okLabel = "تحويل إلى نسخ",
    )
}

/** Asks for a group's name. */
@Composable
fun RenameDialog(
    initial: String,
    onOk: (String) -> Unit,
    onCancel: () -> Unit,
    title: String = "اسم المجموعة",
) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(title, fontSize = 18.sp) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = { TextButton(onClick = { onOk(text) }) { Text("موافق") } },
        dismissButton = { TextButton(onClick = onCancel) { Text("إلغاء") } },
    )
}
