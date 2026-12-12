package com.marlin.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource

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
        title = { Text(stringResource(R.string.export_title), fontSize = Dimens.textTitle) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                CheckRow(stringResource(R.string.export_svg), svg) { svg = it }
                CheckRow(stringResource(R.string.export_pdf), pdf) { pdf = it }
                CheckRow(stringResource(R.string.export_eps), eps) { eps = it }
                CheckRow(stringResource(R.string.export_ai), ai) { ai = it }
                Text(stringResource(R.string.export_images), fontSize = Dimens.textBody, modifier = Modifier.padding(top = Dimens.pad8, bottom = Dimens.pad4))
                CheckRow("PNG", png) { png = it }
                CheckRow(stringResource(R.string.export_jpg), jpg) { jpg = it }
                CheckRow("WebP", webp) { webp = it }
                for (px in EXPORT_SIZES) {
                    CheckRow("$px", px in sizes) { on ->
                        if (on) sizes.add(px) else sizes.remove(px)
                    }
                }
                SoftNumberField(
                    value = customText,
                    onValueChange = { customText = it.filter { c -> c.isDigit() }.take(4) },
                    range = 16f..4096f,
                    label = { Text(stringResource(R.string.export_custom_size)) },
                    modifier = Modifier.fillMaxWidth().padding(top = Dimens.pad4),
                )
                if (customBad) {
                    Text(stringResource(R.string.export_size_error), color = Soft.danger, fontSize = Dimens.textRead)
                }
                Text(stringResource(R.string.export_templates), fontSize = Dimens.textBody, modifier = Modifier.padding(top = Dimens.pad8, bottom = Dimens.pad4))
                for (t in Template.entries) {
                    CheckRow(t.label, t in templates) { on ->
                        if (on) templates.add(t) else templates.remove(t)
                    }
                }
                Text(stringResource(R.string.export_options), fontSize = Dimens.textBody, modifier = Modifier.padding(top = Dimens.pad8, bottom = Dimens.pad4))
                SoftField(
                    value = name,
                    onValueChange = { name = it.take(80) },
                    singleLine = true,
                    label = { Text(stringResource(R.string.export_file_name)) },
                    modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.pad4),
                )
                CheckRow(stringResource(R.string.export_transparent), transparent) { transparent = it }
                if (hasSelection) {
                    CheckRow(stringResource(R.string.export_selected_only), selectedOnly) { selectedOnly = it }
                }
                CheckRow(stringResource(R.string.export_crop), crop) { crop = it }
                if (boardCount > 1) {
                    CheckRow(stringResource(R.string.export_all_boards), allBoards) { allBoards = it }
                }
                Text(
                    stringResource(R.string.export_saved_in),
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
            ) { Text(stringResource(R.string.export_title)) }
        },
        dismissButton = { SoftButton(onClick = onCancel) { Text(stringResource(R.string.common_cancel)) } },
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
