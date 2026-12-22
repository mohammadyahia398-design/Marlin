package com.marlin.app

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

private val BuilderColors = longArrayOf(
    0xFF1F2937, 0xFFFFFFFF, 0xFFDC2626, 0xFFF59E0B, 0xFF16A34A, 0xFF0D9488, 0xFF2563EB, 0xFF7C3AED,
)

/** The builder's colors: the fixed ones, then the saved ones. */
fun builderPalette(ctx: Context): List<Long> = BuilderColors.toList() + Swatches.load(ctx).filter { it !in BuilderColors }

/** Color circles of the builder (the saved colors follow the fixed ones); tapping the chosen one again goes back to automatic. */
@Composable
fun BuilderSwatches(editor: Editor) {
    val ctx = LocalContext.current.applicationContext
    for (c in builderPalette(ctx)) {
        val chosen = editor.buildColor == c
        Box(
            Modifier
                .size(Dimens.touch)
                .background(Color(c), CircleShape)
                .border(
                    if (chosen) Dimens.ringBold else Dimens.hairline,
                    if (chosen) Palette.pink else Palette.gray400,
                    CircleShape,
                )
                .clickable { editor.chooseBuildColor(if (chosen) null else c) },
        )
    }
}

/** A small heading inside the builder options. */
private fun fmtLimit(v: Float): String = java.lang.String.format(java.util.Locale.US, "%.2f", v).trimEnd('0').trimEnd('.')

@Composable
private fun OptionTitle(text: String) {
    Text(text, color = Soft.inkNow, fontSize = Dimens.textBody)
}

/**
 * «خيارات البنّاء»: every builder option in one window (gap closing, straight stroke, instant apply,
 * the source of the merge color, open filled paths, and how the piece under the finger is marked).
 * They are kept on the device.
 */
@Composable
fun BuilderOptionsDialog(editor: Editor, onClose: () -> Unit, onGaps: () -> Unit) {
    val ctx = LocalContext.current.applicationContext
    SoftDialog(
        onDismissRequest = onClose,
        confirmButton = { SoftButton(onClick = onClose) { Text(stringResource(R.string.builder_done)) } },
        title = { Text(stringResource(R.string.builder_options_title), color = Soft.inkNow) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Dimens.pad8)) {
                OptionTitle(stringResource(R.string.builder_t_01))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Dimens.pad8)) {
                    for ((name, v) in GAP_PRESETS) {
                        SoftChip(selected = editor.gapSize == v, onClick = { editor.pickGapPreset(v) }, label = { Text(name) })
                    }
                    val custom = editor.gapSize > 0f && GAP_PRESETS.none { it.second == editor.gapSize }
                    SoftChip(
                        selected = custom,
                        onClick = onGaps,
                        label = { Text(if (editor.gapSize > 0f) stringResource(R.string.builder_custom_value, fmt(editor.gapSize)) else stringResource(R.string.builder_custom)) },
                    )
                }
                OptionTitle(stringResource(R.string.builder_t_02))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Dimens.pad8)) {
                    SoftChip(selected = editor.buildStraight, onClick = { editor.toggleBuildStraight() }, label = { Text(stringResource(R.string.builder_straight)) })
                    SoftChip(selected = editor.buildInstant, onClick = { editor.toggleBuildInstant() }, label = { Text(stringResource(R.string.builder_instant)) })
                }
                OptionTitle(stringResource(R.string.builder_t_03))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Dimens.pad8)) {
                    SoftChip(selected = editor.buildMergeSwatch, onClick = { if (!editor.buildMergeSwatch) editor.toggleBuildMergeSwatch() }, label = { Text(stringResource(R.string.builder_from_swatches)) })
                    SoftChip(selected = !editor.buildMergeSwatch, onClick = { if (editor.buildMergeSwatch) editor.toggleBuildMergeSwatch() }, label = { Text(stringResource(R.string.builder_from_drawing)) })
                }
                OptionTitle(stringResource(R.string.builder_t_04))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Dimens.pad8)) {
                    SoftChip(selected = editor.buildOpenClosed, onClick = { if (!editor.buildOpenClosed) editor.toggleBuildOpenClosed() }, label = { Text(stringResource(R.string.builder_open_closed)) })
                    SoftChip(selected = !editor.buildOpenClosed, onClick = { if (editor.buildOpenClosed) editor.toggleBuildOpenClosed() }, label = { Text(stringResource(R.string.builder_open_line)) })
                }
                OptionTitle(stringResource(R.string.builder_t_05))
                var sliverText by remember { mutableStateOf(fmtLimit(UiPrefs.sliverLimit)) }
                SoftNumberField(
                    value = sliverText,
                    onValueChange = { sliverText = it },
                    onFinished = {
                        parseNumber(sliverText)?.let { UiPrefs.keepSliver(ctx, it) }
                        sliverText = fmtLimit(UiPrefs.sliverLimit)
                    },
                    range = SLIVER_LIMIT_MIN..SLIVER_LIMIT_MAX,
                    step = 0.1f,
                    label = { Text(stringResource(R.string.builder_sliver_label)) },
                )
                OptionTitle(stringResource(R.string.builder_t_06))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Dimens.pad8)) {
                    for (m in BuildMark.entries) {
                        SoftChip(selected = editor.buildMark == m, onClick = { editor.chooseBuildMark(m) }, label = { Text(m.label) })
                    }
                }
                OptionTitle(stringResource(R.string.builder_t_07))
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.pad8),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SoftChip(selected = editor.buildMarkColor == null, onClick = { editor.chooseBuildMarkColor(null) }, label = { Text(stringResource(R.string.builder_auto)) })
                    for (c in builderPalette(ctx)) {
                        val chosen = editor.buildMarkColor == c
                        Box(
                            Modifier
                                .size(Dimens.touch)
                                .background(Color(c), CircleShape)
                                .border(
                                    if (chosen) Dimens.ringBold else Dimens.hairline,
                                    if (chosen) Palette.pink else Palette.gray400,
                                    CircleShape,
                                )
                                .clickable { editor.chooseBuildMarkColor(c) },
                        )
                    }
                }
            }
        },
    )
}

/** The paint colors behind one circle: it shows the chosen one and opens the row of colors in a sheet. */
@Composable
fun BuilderColorDot(editor: Editor) {
    var open by remember { mutableStateOf(false) }
    val name = stringResource(R.string.color_dock_pick)
    Box(
        Modifier
            .size(Dimens.touchBar)
            .semantics { contentDescription = name }
            .clickable(role = Role.Button) { open = true },
        contentAlignment = Alignment.Center,
    ) {
        val c = editor.buildColor
        Box(
            Modifier
                .size(Dimens.iconLarge)
                .background(if (c != null) Color(c) else Color.Transparent, CircleShape)
                .border(Dimens.rim, Palette.white60, CircleShape),
        )
    }
    if (open) {
        SoftDialog(
            onDismissRequest = { open = false },
            confirmButton = { SoftButton(onClick = { open = false }) { Text(stringResource(R.string.common_done)) } },
            text = {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.pad8),
                ) { BuilderSwatches(editor) }
            },
        )
    }
}
