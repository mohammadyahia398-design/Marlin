package com.marlin.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ExportDialog(boardCount: Int = 1, hasSelection: Boolean = false, onOk: (ExportOptions) -> Unit, onCancel: () -> Unit) {
    var svg by remember { mutableStateOf(true) }
    var pdf by remember { mutableStateOf(false) }
    var eps by remember { mutableStateOf(false) }
    var ai by remember { mutableStateOf(false) }
    var allBoards by remember { mutableStateOf(boardCount > 1) }
    val sizes = remember { mutableStateListOf(1024) }
    var transparent by remember { mutableStateOf(true) }
    var crop by remember { mutableStateOf(false) }
    val templates = remember { mutableStateListOf<Template>() }
    var png by remember { mutableStateOf(true) }
    var jpg by remember { mutableStateOf(false) }
    var webp by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var customText by remember { mutableStateOf(UiPrefs.exportCustom) }
    var name by remember { mutableStateOf(UiPrefs.exportName) }
    var selectedOnly by remember { mutableStateOf(false) }
    val custom = customText.toIntOrNull()
    val customBad = customText.isNotBlank() && (custom == null || custom !in 16..4096)
    val widths = (sizes.toList() + listOfNotNull(custom.takeIf { !customBad })).distinct().sorted()
    val raster = png || jpg || webp
    val nothing = !svg && !pdf && !eps && !ai && (widths.isEmpty() || !raster) && templates.isEmpty()

    SoftDialog(
        onDismissRequest = onCancel,
        title = { Text("تصدير", fontSize = Dimens.textTitle) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                CheckRow("SVG (متجه)", svg) { svg = it }
                CheckRow("PDF (متجه، صفحة لكل لوحة)", pdf) { pdf = it }
                CheckRow("EPS (متجه، ألوان مسطحة بلا تدرج)", eps) { eps = it }
                CheckRow("AI (بصيغة PDF، يفتحه Illustrator)", ai) { ai = it }
                Text("صور (العرض بالبكسل)", fontSize = Dimens.textBody, modifier = Modifier.padding(top = Dimens.pad8, bottom = Dimens.pad4))
                CheckRow("PNG", png) { png = it }
                CheckRow("JPG (خلفية بيضاء)", jpg) { jpg = it }
                CheckRow("WebP", webp) { webp = it }
                for (px in EXPORT_SIZES) {
                    CheckRow("$px", px in sizes) { on ->
                        if (on) sizes.add(px) else sizes.remove(px)
                    }
                }
                SoftField(
                    value = customText,
                    onValueChange = { customText = it.filter { c -> c.isDigit() }.take(4) },
                    singleLine = true,
                    isError = customBad,
                    label = { Text("حجم حر (16–4096)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().padding(top = Dimens.pad4),
                )
                Text("قوالب جاهزة (مربعة)", fontSize = Dimens.textBody, modifier = Modifier.padding(top = Dimens.pad8, bottom = Dimens.pad4))
                for (t in Template.entries) {
                    CheckRow(t.label, t in templates) { on ->
                        if (on) templates.add(t) else templates.remove(t)
                    }
                }
                Text("الخيارات", fontSize = Dimens.textBody, modifier = Modifier.padding(top = Dimens.pad8, bottom = Dimens.pad4))
                SoftField(
                    value = name,
                    onValueChange = { name = it.take(80) },
                    singleLine = true,
                    label = { Text("اسم الملف") },
                    modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.pad4),
                )
                CheckRow("خلفية شفافة (PNG وWebP)", transparent) { transparent = it }
                if (hasSelection) {
                    CheckRow("المحدد فقط", selectedOnly) { selectedOnly = it }
                }
                CheckRow("قص حول الرسم", crop) { crop = it }
                if (boardCount > 1) {
                    CheckRow("كل اللوحات (وإلا الحالية فقط)", allBoards) { allBoards = it }
                }
                Text(
                    "يُحفظ في Download/Marlin",
                    fontSize = Dimens.textRead,
                    modifier = Modifier.padding(top = Dimens.pad8),
                )
            }
        },
        confirmButton = {
            SoftButton(
                enabled = !nothing && !customBad,
                onClick = {
                    UiPrefs.keepExport(context, name, customText)
                    onOk(
                        ExportOptions(
                            svg, widths, transparent, crop, templates.toList(),
                            pdf = pdf, allBoards = allBoards && boardCount > 1, eps = eps, ai = ai,
                            png = png, jpg = jpg, webp = webp, name = name,
                            selectedOnly = selectedOnly && hasSelection,
                        ),
                    )
                },
            ) { Text("تصدير") }
        },
        dismissButton = { SoftButton(onClick = onCancel) { Text("إلغاء") } },
    )
}

@Composable
private fun CheckRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onChange)
            .padding(vertical = Dimens.pad4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SoftCheckbox(checked = checked, onCheckedChange = null)
        Text(label, fontSize = Dimens.textBody, modifier = Modifier.padding(start = Dimens.pad8))
    }
}
