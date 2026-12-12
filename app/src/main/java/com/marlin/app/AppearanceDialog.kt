@file:OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.marlin.app

import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private fun numOf(s: String): Float? {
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

private fun percentOf(c: Long): Float = Math.round(((c shr 24) and 0xFF).toFloat() / 2.55f).toFloat()

/** "#RRGGBB" and a percent to a color with that opacity; null when either is not valid. */
private fun colorOf(hex: String, percent: String): Long? {
    val rgb = parseHex(hex) ?: return null
    val pct = numOf(percent)?.takeIf { it in 0f..100f } ?: return null
    val a = Math.round(pct * 2.55f).toLong()
    return (rgb and 0x00FFFFFFL) or (a shl 24)
}

private class FillRow(fill: FillLayer) {
    private val g = fill.gradient
    private val pat = fill.pattern
    private val patBg = pat != null && ((pat.bg shr 24) and 0xFFL) != 0L
    var hex by mutableStateOf(hexOf(fill.color))
    var opacity by mutableStateOf(fmt(percentOf(fill.color)))
    var mode by mutableIntStateOf(if (pat != null) 3 else if (g == null) 0 else if (g.radial) 2 else 1)
    var hex2 by mutableStateOf(hexOf(if (pat != null && patBg) pat.bg else g?.color2 ?: 0xFFF59E0B))
    var kind by mutableIntStateOf(pat?.kind?.ordinal ?: 0)
    var bgOn by mutableStateOf(patBg)
    var pSize by mutableStateOf(fmt(pat?.size ?: 24f))
    var pMark by mutableStateOf(fmt(pat?.mark ?: 40f))
    var pAngle by mutableStateOf(fmt(pat?.angle ?: 0f))
    var angle by mutableStateOf(fmt(g?.angle ?: 0f))
    val mids = mutableStateListOf<MidRow>().apply { g?.mids?.forEach { add(MidRow.from(it)) } }

    fun toFill(): FillLayer? {
        val color = colorOf(hex, opacity) ?: return null
        if (mode == 0) return FillLayer(color)
        if (mode == 3) {
            val size = numOf(pSize)?.takeIf { it in PATTERN_SIZE_MIN..PATTERN_SIZE_MAX } ?: return null
            val mark = numOf(pMark)?.takeIf { it in PATTERN_MARK_MIN..PATTERN_MARK_MAX } ?: return null
            val turn = numOf(pAngle) ?: return null
            val bg = if (bgOn) {
                colorOf(hex2, opacity) ?: return null
            } else {
                0L
            }
            return FillLayer(color, null, PatternFill(PatternKind.entries[kind], bg, size, mark, turn))
        }
        val second = colorOf(hex2, opacity) ?: return null
        val deg = numOf(angle) ?: return null
        val middle = midsFrom(mids, (color shr 24) and 0xFFL) ?: return null
        return FillLayer(color, Gradient(mode == 2, second, deg, middle))
    }
}

private class BorderRow(border: BorderLayer) {
    /** A gradient border from an older shape passes through unchanged. */
    val gradient = border.gradient
    var hex by mutableStateOf(hexOf(border.color))
    var opacity by mutableStateOf(fmt(percentOf(border.color)))
    var width by mutableStateOf(fmt(border.width))
    var cap by mutableIntStateOf(border.cap.ordinal)
    var join by mutableIntStateOf(border.join.ordinal)
    var dash by mutableStateOf(fmt(border.dash))
    var gap by mutableStateOf(fmt(border.gap))
    var position by mutableIntStateOf(
        when (border.position) {
            PaintStyle.Inside -> 0
            PaintStyle.Outside -> 2
            else -> 1
        },
    )

    fun toBorder(): BorderLayer? {
        val color = colorOf(hex, opacity) ?: return null
        val w = numOf(width)?.takeIf { it in 0.5f..200f } ?: return null
        val place = when (position) {
            0 -> PaintStyle.Inside
            2 -> PaintStyle.Outside
            else -> PaintStyle.Center
        }
        val d = numOf(dash)?.takeIf { it == 0f || it in 0.5f..500f } ?: return null
        val gp = if (d == 0f) 0f else numOf(gap)?.takeIf { it in 0.5f..500f } ?: return null
        return BorderLayer(color, w, place, gradient, CapKind.entries[cap], JoinKind.entries[join], d, gp)
    }
}

@Composable
fun AppearanceDialog(
    initial: Appearance,
    onOk: (Appearance) -> Unit,
    onReset: () -> Unit,
    onCancel: () -> Unit,
) {
    val fills = remember { mutableStateListOf<FillRow>().apply { addAll(initial.fills.map { FillRow(it) }) } }
    val borders = remember { mutableStateListOf<BorderRow>().apply { addAll(initial.borders.map { BorderRow(it) }) } }
    val fillValues = fills.map { it.toFill() }
    val borderValues = borders.map { it.toBorder() }
    val valid = (fills.isNotEmpty() || borders.isNotEmpty()) &&
        fillValues.none { it == null } && borderValues.none { it == null }

    SoftDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.appearance_title), fontSize = Dimens.textTitle) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.appearance_fills_title), fontSize = Dimens.textBody)
                fills.forEachIndexed { i, row ->
                    FillEditor(i, row) { fills.remove(row) }
                }
                SoftButton(
                    enabled = fills.size < APPEARANCE_MAX,
                    onClick = { fills.add(FillRow(FillLayer(SHAPE_COLOR))) },
                ) { Text(stringResource(R.string.appearance_add_fill)) }
                Text(stringResource(R.string.appearance_borders_title), fontSize = Dimens.textBody, modifier = Modifier.padding(top = Dimens.pad8))
                borders.forEachIndexed { i, row ->
                    BorderEditor(i, row) { borders.remove(row) }
                }
                SoftButton(
                    enabled = borders.size < APPEARANCE_MAX,
                    onClick = { borders.add(BorderRow(BorderLayer(SHAPE_COLOR, STROKE_WIDTH, PaintStyle.Center))) },
                ) { Text(stringResource(R.string.appearance_add_border)) }
                SoftButton(onClick = onReset) { Text(stringResource(R.string.appearance_reset)) }
            }
        },
        confirmButton = {
            SoftButton(
                enabled = valid,
                onClick = { onOk(Appearance(fillValues.filterNotNull(), borderValues.filterNotNull())) },
            ) { Text(stringResource(R.string.common_ok)) }
        },
        dismissButton = { SoftButton(onClick = onCancel) { Text(stringResource(R.string.common_cancel)) } },
    )
}

@Composable
private fun Card(title: String, onDelete: () -> Unit, content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = Dimens.pad4)
            .border(Dimens.hairline, Palette.gray300, RoundedCornerShape(Dimens.radius))
            .padding(Dimens.pad8),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, modifier = Modifier.weight(1f))
            SoftButton(onClick = onDelete) { Text(stringResource(R.string.common_delete)) }
        }
        content()
    }
}

@Composable
private fun Field(label: String, value: String, error: Boolean, onChange: (String) -> Unit) {
    SoftField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        isError = error,
        modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.pad4),
    )
}

@Composable
private fun Choices(labels: List<String>, chosen: Int, onPick: (Int) -> Unit) {
    ScrollRow(Modifier.fillMaxWidth()) {
        labels.forEachIndexed { i, label ->
            SoftChip(selected = chosen == i, onClick = { onPick(i) }, label = { Text(label) })
        }
    }
}

@Composable
private fun FillEditor(index: Int, row: FillRow, onDelete: () -> Unit) {
    Card(stringResource(R.string.appearance_fill_n, index + 1), onDelete) {
        Choices(
            listOf(
                stringResource(R.string.appearance_mode_color),
                stringResource(R.string.color_mode_linear),
                stringResource(R.string.color_mode_radial),
                stringResource(R.string.appearance_mode_pattern),
            ),
            row.mode,
        ) { row.mode = it }
        val firstLabel = when (row.mode) {
            0 -> stringResource(R.string.appearance_hex)
            3 -> stringResource(R.string.appearance_hex_marks)
            else -> stringResource(R.string.color_hex_first)
        }
        Field(firstLabel, row.hex, parseHex(row.hex) == null) { row.hex = it.take(7) }
        if (row.mode == 1 || row.mode == 2) {
            Field(stringResource(R.string.color_hex_second), row.hex2, parseHex(row.hex2) == null) { row.hex2 = it.take(7) }
            MidStopsEditor(row.mids)
        }
        if (row.mode == 1) {
            Field(stringResource(R.string.appearance_gradient_angle), row.angle, numOf(row.angle) == null) { row.angle = it.take(6) }
        }
        if (row.mode == 3) PatternFields(row)
        Field(stringResource(R.string.appearance_opacity), row.opacity, colorOf("#000", row.opacity) == null) { row.opacity = it.take(6) }
    }
}

@Composable
private fun PatternFields(row: FillRow) {
    Text(stringResource(R.string.appearance_shape), fontSize = Dimens.textRead, modifier = Modifier.padding(top = Dimens.pad4))
    Choices(PatternKind.entries.map { stringResource(it.labelRes) }, row.kind) { row.kind = it }
    Field(
        stringResource(R.string.appearance_cell_size),
        row.pSize,
        numOf(row.pSize)?.let { it !in PATTERN_SIZE_MIN..PATTERN_SIZE_MAX } ?: true,
    ) { row.pSize = it.take(6) }
    if (row.kind != PatternKind.Checker.ordinal) {
        Field(
            stringResource(R.string.appearance_mark_width),
            row.pMark,
            numOf(row.pMark)?.let { it !in PATTERN_MARK_MIN..PATTERN_MARK_MAX } ?: true,
        ) { row.pMark = it.take(6) }
    }
    Field(stringResource(R.string.appearance_pattern_angle), row.pAngle, numOf(row.pAngle) == null) { row.pAngle = it.take(6) }
    Text(stringResource(R.string.appearance_background), fontSize = Dimens.textRead, modifier = Modifier.padding(top = Dimens.pad4))
    Choices(listOf(stringResource(R.string.appearance_bg_none), stringResource(R.string.appearance_bg_on)), if (row.bgOn) 1 else 0) { row.bgOn = it == 1 }
    if (row.bgOn) {
        Field(stringResource(R.string.appearance_bg_hex), row.hex2, parseHex(row.hex2) == null) { row.hex2 = it.take(7) }
    }
    PatternPreview(row.toFill())
}

/** A strip showing the pattern as it is typed; nothing while a value is not valid. */
@Composable
private fun PatternPreview(fill: FillLayer?) {
    val f = fill ?: return
    val p = f.pattern ?: return
    val shape = RoundedCornerShape(Dimens.pad8)
    Canvas(
        Modifier
            .fillMaxWidth()
            .padding(top = Dimens.pad8)
            .height(Dimens.fieldTall)
            .clip(shape)
            .border(Dimens.hairline, Palette.gray300, shape),
    ) {
        drawRect(Palette.gray100)
        drawRect(patternBrush(RectF(0f, 0f, size.width, size.height), f.color, p))
    }
}

@Composable
private fun BorderEditor(index: Int, row: BorderRow, onDelete: () -> Unit) {
    Card(stringResource(R.string.appearance_border_n, index + 1), onDelete) {
        Choices(
            listOf(
                stringResource(R.string.appearance_pos_inside),
                stringResource(R.string.appearance_pos_middle),
                stringResource(R.string.appearance_pos_outside),
            ),
            row.position,
        ) { row.position = it }
        if (row.gradient != null) Text(stringResource(R.string.appearance_border_gradient_note), fontSize = Dimens.textRead)
        Field(stringResource(R.string.appearance_hex), row.hex, parseHex(row.hex) == null) { row.hex = it.take(7) }
        Field(stringResource(R.string.appearance_width), row.width, numOf(row.width)?.let { it !in 0.5f..200f } ?: true) { row.width = it.take(6) }
        Field(stringResource(R.string.appearance_opacity), row.opacity, colorOf("#000", row.opacity) == null) { row.opacity = it.take(6) }
        Text(stringResource(R.string.appearance_corners), fontSize = Dimens.textRead, modifier = Modifier.padding(top = Dimens.pad4))
        Choices(JoinKind.entries.map { stringResource(it.labelRes) }, row.join) { row.join = it }
        Text(stringResource(R.string.appearance_ends), fontSize = Dimens.textRead, modifier = Modifier.padding(top = Dimens.pad4))
        Choices(CapKind.entries.map { stringResource(it.labelRes) }, row.cap) { row.cap = it }
        Field(
            stringResource(R.string.appearance_dash),
            row.dash,
            numOf(row.dash)?.let { it != 0f && it !in 0.5f..500f } ?: true,
        ) { row.dash = it.take(6) }
        if ((numOf(row.dash) ?: 0f) > 0f) {
            Field(stringResource(R.string.appearance_gap), row.gap, numOf(row.gap)?.let { it !in 0.5f..500f } ?: true) {
                row.gap = it.take(6)
            }
        }
    }
}
