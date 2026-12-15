@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.marlin.app

import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.concurrent.thread
import androidx.compose.ui.res.stringResource

/** Letter spacing, and where text on a path sits: [offset] along it in percent, [lift] off it. */
data class TextPlace(val tracking: Float = 0f, val offset: Float = 0f, val lift: Float = 0f)

/** Things the text tool lacks yet: off, and their names say so (each one has its idea in `SUGGESTIONS.md`). */
@Composable
private fun SoonRow(vararg names: Int) {
    FlowRow(Modifier.fillMaxWidth().padding(vertical = Dimens.pad4), horizontalArrangement = Arrangement.spacedBy(Dimens.pad8)) {
        for (n in names) SoftButton(onClick = {}, enabled = false) { Text(stringResource(n) + ": " + stringResource(R.string.adjust_soon), fontSize = Dimens.textRead) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextDialog(
    canPath: Boolean,
    onOk: (text: String, size: Float, face: Typeface, letters: Boolean, onPath: Boolean, reverse: Boolean, inArea: Boolean, margin: Float, place: TextPlace) -> Unit,
    onCancel: () -> Unit,
) {
    var text by remember { mutableStateOf("") }
    var size by remember { mutableStateOf("200") }
    var bold by remember { mutableStateOf(true) }
    var letters by remember { mutableStateOf(true) }
    var onPath by remember { mutableStateOf(false) }
    var reverse by remember { mutableStateOf(false) }
    var inArea by remember { mutableStateOf(false) }
    var margin by remember { mutableStateOf("8") }
    var tracking by remember { mutableStateOf("0") }
    var caps by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf(0) }
    var offset by remember { mutableStateOf("0") }
    var lift by remember { mutableStateOf("0") }
    val app = LocalContext.current.applicationContext
    var added by remember { mutableStateOf(addedFonts(app)) }
    var font by remember { mutableStateOf(SystemFonts[0]) }
    var note by remember { mutableStateOf<String?>(null) }
    val axes = remember(font) { font.file?.let { fontAxes(it, font.index) } ?: emptyList() }
    val axisValues = remember(font) { mutableStateMapOf<String, String>() }
    val main = remember { Handler(Looper.getMainLooper()) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            note = app.getString(R.string.text_fonts_adding)
            thread {
                val made = uris.flatMap { importFont(app, it) }
                main.post {
                    if (made.isEmpty()) {
                        note = app.getString(R.string.text_font_invalid)
                    } else {
                        added = addedFonts(app)
                        font = made[0]
                        note = app.getString(R.string.text_fonts_added, made.size)
                    }
                }
            }
        }
    }
    SoftDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.text_title), fontSize = Dimens.textTitle) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                SoftField(
                    value = text,
                    onValueChange = { text = it.take(MAX_TEXT) },
                    label = { Text(stringResource(R.string.text_input)) },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.pad4),
                )
                // The four tabs follow Procreate's text panel: font, style, design, attributes.
                ScrollRow(Modifier.fillMaxWidth()) {
                    val tabs = listOf(R.string.text_tab_font, R.string.text_tab_style, R.string.text_tab_design, R.string.text_tab_attrs)
                    tabs.forEachIndexed { i, r -> SoftChip(selected = tab == i, onClick = { tab = i }, label = { Text(stringResource(r)) }) }
                }
                when (tab) {
                    0 -> {
                        ScrollRow(Modifier.fillMaxWidth()) {
                            for (f in SystemFonts + added) {
                                SoftChip(selected = f == font, onClick = { font = f }, label = { Text(f.label) })
                            }
                        }
                        SoftButton(onClick = { picker.launch(arrayOf("*/*")) }) { Text(stringResource(R.string.text_add_font)) }
                        note?.let { Text(it, fontSize = Dimens.textRead) }
                    }
                    1 -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SoftCheckbox(checked = bold, onCheckedChange = { bold = it })
                            Text(stringResource(R.string.text_bold))
                        }
                        for (a in axes) {
                            SoftField(
                                value = axisValues[a.tag] ?: fmt(a.def),
                                onValueChange = { axisValues[a.tag] = it.take(7) },
                                label = { Text("${a.tag} (${fmt(a.min)} – ${fmt(a.max)})") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.pad4),
                            )
                        }
                        SoonRow(R.string.text_italic)
                    }
                    2 -> {
                        SoftField(
                            value = size,
                            onValueChange = { size = it.take(4) },
                            label = { Text(stringResource(R.string.text_size)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.pad4),
                        )
                        if (!inArea) {
                            SoftNumberField(
                                value = tracking,
                                onValueChange = { tracking = it.take(4) },
                                range = -20f..100f,
                                label = { Text(stringResource(R.string.text_tracking)) },
                                modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.pad4),
                            )
                        }
                        SoonRow(R.string.text_kerning, R.string.text_leading, R.string.text_baseline, R.string.text_opacity)
                    }
                    else -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SoftCheckbox(checked = letters, onCheckedChange = { letters = it })
                            Text(stringResource(R.string.text_letters))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SoftCheckbox(checked = caps, onCheckedChange = { caps = it })
                            Text(stringResource(R.string.text_caps))
                        }
                        SoonRow(R.string.text_align, R.string.text_underline, R.string.text_outline, R.string.text_vertical)
                    if (canPath) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SoftCheckbox(checked = onPath, onCheckedChange = { onPath = it; if (it) inArea = false })
                            Text(stringResource(R.string.text_on_path))
                        }
                        if (onPath) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SoftCheckbox(checked = reverse, onCheckedChange = { reverse = it })
                                Text(stringResource(R.string.text_reverse))
                            }
                            SoftNumberField(
                                value = offset,
                                onValueChange = { offset = it.take(4) },
                                range = -50f..50f,
                                label = { Text(stringResource(R.string.text_path_offset)) },
                                modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.pad4),
                            )
                            SoftNumberField(
                                value = lift,
                                onValueChange = { lift = it.take(4) },
                                range = -200f..200f,
                                label = { Text(stringResource(R.string.text_path_lift)) },
                                modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.pad4),
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SoftCheckbox(checked = inArea, onCheckedChange = { inArea = it; if (it) onPath = false })
                            Text(stringResource(R.string.text_in_area))
                        }
                        if (inArea) {
                            SoftField(
                                value = margin,
                                onValueChange = { margin = it.take(3) },
                                label = { Text(stringResource(R.string.text_margin)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.pad4),
                            )
                        }
                    }
                    }
                }
            }
        },
        confirmButton = {
            SoftButton(
                enabled = text.isNotBlank(),
                onClick = {
                    // toIntOrNull also reads Arabic-Indic digits.
                    val v = size.trim().toIntOrNull()?.toFloat() ?: 200f
                    onOk(if (caps) text.uppercase(java.util.Locale.ROOT) else text, v.coerceIn(20f, 800f), font.typeface(bold, axes.associate { a -> a.tag to (axisValues[a.tag]?.trim()?.toFloatOrNull() ?: a.def).coerceIn(a.min, a.max) }), letters, canPath && onPath, reverse, canPath && inArea,
                        (margin.trim().toIntOrNull() ?: 8).coerceIn(0, 100).toFloat(),
                        TextPlace(
                            (parseNumber(tracking) ?: 0f).coerceIn(-20f, 100f),
                            (parseNumber(offset) ?: 0f).coerceIn(-50f, 50f),
                            (parseNumber(lift) ?: 0f).coerceIn(-200f, 200f),
                        ))
                },
            ) { Text(stringResource(R.string.common_ok)) }
        },
        dismissButton = { SoftButton(onClick = onCancel) { Text(stringResource(R.string.common_cancel)) } },
    )
}
