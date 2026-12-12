package com.marlin.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindowProvider
import java.util.Locale

fun fmt(v: Float): String =
    if (v == v.toInt().toFloat()) v.toInt().toString() else String.format(Locale.US, "%.1f", v)

/** Accepts English and Arabic-Indic digits and both decimal separators. */
fun parseNumber(s: String): Float? {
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
    SoftDialog(
        onDismissRequest = onCancel,
        title = { Text(title, fontSize = Dimens.textTitle) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (onChange != null) {
                    // A light veil, so the preview behind the dialog stays visible.
                    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
                    SideEffect { window?.setDimAmount(0.05f) }
                }
                labels.forEachIndexed { i, label ->
                    SoftField(
                        value = texts[i],
                        onValueChange = {
                            texts[i] = it
                            bad = false
                            report()
                        },
                        label = { Text(label) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.pad4),
                    )
                }
                if (bad) {
                    Text("أدخل أرقامًا صحيحة", color = Soft.danger, fontSize = Dimens.textRead)
                }
            }
        },
        confirmButton = {
            SoftButton(
                onClick = {
                    val parsed = texts.map { parseNumber(it) }
                    val ok = parsed.filterNotNull()
                    if (ok.size != parsed.size) bad = true else onOk(ok)
                },
            ) { Text(okLabel) }
        },
        dismissButton = { SoftButton(onClick = onCancel) { Text("إلغاء") } },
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
    SoftDialog(
        onDismissRequest = onCancel,
        title = { Text(title, fontSize = Dimens.textTitle) },
        text = {
            SoftField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = { SoftButton(onClick = { onOk(text) }) { Text("موافق") } },
        dismissButton = { SoftButton(onClick = onCancel) { Text("إلغاء") } },
    )
}

/** The dot grid of «بورد»: its shape, the distance between dots and the angle it is turned by. */
@Composable
fun GridDialog(editor: Editor, onClose: () -> Unit) {
    var kind by remember { mutableStateOf(editor.gridKind) }
    var dot by remember { mutableStateOf(editor.gridColor) }
    val ctx = LocalContext.current.applicationContext
    val texts = remember { mutableStateListOf(fmt(editor.gridStep), fmt(editor.gridAngle)) }
    var bad by remember { mutableStateOf(false) }
    SoftDialog(
        onDismissRequest = onClose,
        title = { Text("شبكة النقاط", fontSize = Dimens.textTitle) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("النوع", color = Soft.inkNow, fontSize = Dimens.textRead)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.pad8),
                    modifier = Modifier.padding(vertical = Dimens.pad4),
                ) {
                    for (k in GridKind.entries) {
                        SoftChip(selected = kind == k, onClick = { kind = k }, label = { Text(k.label) })
                    }
                }
                SoftNumberField(
                    value = texts[0],
                    onValueChange = {
                        texts[0] = it
                        bad = false
                    },
                    range = 20f..250f,
                    label = { Text("المسافة بين النقاط (20 – 250)") },
                    modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.pad4),
                )
                SoftNumberField(
                    value = texts[1],
                    onValueChange = {
                        texts[1] = it
                        bad = false
                    },
                    range = -180f..180f,
                    label = { Text("الزاوية (-180 – 180)") },
                    modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.pad4),
                )
                Text("لون النقاط", color = Soft.inkNow, fontSize = Dimens.textRead, modifier = Modifier.padding(top = Dimens.pad8))
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).padding(vertical = Dimens.pad4),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.pad8),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SoftChip(selected = dot == null, onClick = { dot = null }, label = { Text("تلقائي") })
                    for (c in builderPalette(ctx)) {
                        val chosen = dot == c
                        Box(
                            Modifier
                                .size(Dimens.touch)
                                .background(Color(c), CircleShape)
                                .border(
                                    if (chosen) Dimens.ringBold else Dimens.hairline,
                                    if (chosen) Palette.pink else Palette.gray400,
                                    CircleShape,
                                )
                                .clickable { dot = c },
                        )
                    }
                }
                if (bad) {
                    Text("أدخل أرقامًا صحيحة", color = Soft.danger, fontSize = Dimens.textRead)
                }
            }
        },
        confirmButton = {
            SoftButton(
                onClick = {
                    val step = parseNumber(texts[0])
                    val angle = parseNumber(texts[1])
                    if (step == null || angle == null) {
                        bad = true
                    } else {
                        onClose()
                        editor.changeGrid(kind, step, angle)
                        editor.chooseGridColor(dot)
                    }
                },
            ) { Text("موافق") }
        },
        dismissButton = { SoftButton(onClick = onClose) { Text("إلغاء") } },
    )
}

/** The corners of the shapes drawn on the dot grid: their style and how much of the side a corner cuts. */
@Composable
fun BoardCornerDialog(editor: Editor, onClose: () -> Unit) {
    var style by remember { mutableStateOf(editor.boardCorner) }
    var cut by remember { mutableStateOf(fmt(editor.boardCut * 100f)) }
    SoftDialog(
        onDismissRequest = onClose,
        title = { Text("زوايا الأشكال", fontSize = Dimens.textTitle) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("النمط", color = Soft.inkNow, fontSize = Dimens.textRead)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.pad8),
                    modifier = Modifier.padding(vertical = Dimens.pad4),
                ) {
                    BOARD_CORNER_NAMES.forEachIndexed { i, name ->
                        SoftChip(selected = style == i, onClick = { style = i }, label = { Text(name) })
                    }
                }
                SoftNumberField(
                    value = cut,
                    onValueChange = { cut = it.take(5) },
                    range = (BOARD_CUT_MIN * 100f)..(BOARD_CUT_MAX * 100f),
                    label = { Text("حجم القطع % (10 – 50)") },
                    modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.pad4),
                )
                Text("يسري على الأشكال الجديدة فقط", color = Soft.inkNow, fontSize = Dimens.textRead)
            }
        },
        confirmButton = {
            SoftButton(
                onClick = {
                    onClose()
                    editor.changeBoardCorner(style, (parseNumber(cut) ?: (BOARD_CUT_DEFAULT * 100f)) / 100f)
                },
            ) { Text("موافق") }
        },
        dismissButton = { SoftButton(onClick = onClose) { Text("إلغاء") } },
    )
}

/** Which page of a PDF with several pages is traced into shapes; [onPick] gets the page counted from 0. */
@Composable
fun PdfPageDialog(count: Int, onPick: (Int) -> Unit, onCancel: () -> Unit) {
    var text by remember { mutableStateOf("1") }
    val page = parseNumber(text)?.toInt()
    val ok = page != null && page in 1..count
    SoftDialog(
        onDismissRequest = onCancel,
        title = { Text("أي صفحة؟", fontSize = Dimens.textTitle) },
        text = {
            Column {
                SoftNumberField(
                    value = text,
                    onValueChange = { text = it.take(5) },
                    range = 1f..count.toFloat(),
                    label = { Text("رقم الصفحة (1 – $count)") },
                    modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.pad4),
                )
                if (!ok) {
                    Text("أدخل رقمًا بين 1 و$count", color = Soft.danger, fontSize = Dimens.textRead)
                }
            }
        },
        confirmButton = {
            SoftButton(onClick = { if (ok && page != null) onPick(page - 1) }) { Text("موافق") }
        },
        dismissButton = { SoftButton(onClick = onCancel) { Text("إلغاء") } },
    )
}
