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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
) {
    val texts = remember { mutableStateListOf<String>().apply { addAll(initial) } }
    var bad by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(title, fontSize = 18.sp) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                labels.forEachIndexed { i, label ->
                    OutlinedTextField(
                        value = texts[i],
                        onValueChange = {
                            texts[i] = it
                            bad = false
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
            ) { Text("موافق") }
        },
        dismissButton = { TextButton(onClick = onCancel) { Text("إلغاء") } },
    )
}
