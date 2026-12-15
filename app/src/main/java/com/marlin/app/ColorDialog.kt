@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.marlin.app

import java.util.Locale
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.error
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import com.composables.icons.lucide.R as LucideR
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource

internal val SwatchRows: List<List<Long>> = listOf(
    listOf(0xFF1F2937, 0xFF000000, 0xFFFFFFFF, 0xFF9CA3AF, 0xFFDC2626, 0xFFEA580C),
    listOf(0xFFF59E0B, 0xFFFACC15, 0xFF16A34A, 0xFF0D9488, 0xFF06B6D4, 0xFF2563EB),
    listOf(0xFF1E3A8A, 0xFF4F46E5, 0xFF7C3AED, 0xFFDB2777, 0xFF92400E, 0xFFF5E6C8),
)

@Composable
fun ColorDialog(
    first: Shape,
    onOk: (Long, Gradient?, Long?) -> Unit,
    onCancel: () -> Unit,
    extra: (@Composable () -> Unit)? = null,
    opacity: Boolean = true,
) {
    val g = first.gradient
    val startAlpha = ((first.color shr 24) and 0xFFL) / 255f
    var alpha by remember { mutableFloatStateOf(startAlpha) }
    val modes = listOf(stringResource(R.string.color_mode_single), stringResource(R.string.color_mode_linear), stringResource(R.string.color_mode_radial))
    var mode by remember { mutableIntStateOf(if (g == null) 0 else if (g.radial) 2 else 1) }
    var one by remember { mutableStateOf(hexOf(first.color)) }
    var two by remember { mutableStateOf(hexOf(g?.color2 ?: 0xFFF59E0B)) }
    var angle by remember { mutableStateOf(fmt(g?.angle ?: 0f)) }
    val mids = remember {
        mutableStateListOf<MidRow>().apply { g?.mids?.forEach { add(MidRow.from(it)) } }
    }
    val midValues = midsFrom(mids, 0xFFL)
    // Which of the two colors the swatches change.
    var editing by remember { mutableIntStateOf(0) }
    val c1 = parseHex(one)
    val c2 = parseHex(two)
    val valid = c1 != null && (mode == 0 || (c2 != null && midValues != null))
    val ctx = LocalContext.current.applicationContext
    var saved by remember { mutableStateOf(Swatches.load(ctx)) }
    var recent by remember { mutableStateOf(Swatches.loadRecent(ctx)) }
    val picture = LocalPicture.current

    CompositionLocalProvider(LocalSoftFloating provides true) {
    SoftDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.color_title), fontSize = Dimens.textTitle) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                extra?.invoke()
                // The three kinds as tabs of one row, each 48dp tall.
                Row(Modifier.fillMaxWidth().padding(bottom = Dimens.pad8), horizontalArrangement = Arrangement.spacedBy(Dimens.pad8)) {
                    modes.forEachIndexed { i, label ->
                        SoftChip(
                            selected = mode == i,
                            onClick = {
                                mode = i
                                if (i == 0) editing = 0
                            },
                            label = {
                                Box(Modifier.fillMaxWidth().heightIn(min = Dimens.thumb), contentAlignment = Alignment.Center) { Text(label, maxLines = 1) }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                if (valid) {
                    val a = Color(c1 ?: 0L)
                    val stops = if (mode == 0) {
                        arrayOf(0f to a, 1f to a)
                    } else {
                        Gradient(mode == 2, c2 ?: 0L, 0f, midValues ?: emptyList())
                            .stopsFrom(c1 ?: 0L).map { it.pos to Color(it.color) }.toTypedArray()
                    }
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = Dimens.pad8)
                            .height(Dimens.thumb)
                            .clip(RoundedCornerShape(Dimens.pad8))
                            .drawBehind { checker(0f, size.height) }
                            .background(
                                if (mode == 2) Brush.radialGradient(*stops) else Brush.horizontalGradient(*stops),
                                alpha = if (opacity) alpha else 1f,
                            )
                            .border(Dimens.hairline, Palette.gray400, RoundedCornerShape(Dimens.pad8)),
                    )
                }
                ColorPicker(
                    if (editing == 1 && mode != 0) two else one,
                    { if (editing == 1 && mode != 0) two = it else one = it },
                    alpha = if (opacity) alpha else null,
                    onAlpha = { alpha = it },
                )
                HexField(if (mode == 0) stringResource(R.string.color_hex) else stringResource(R.string.color_hex_first), one, editing == 0, { editing = 0 }) {
                    one = it
                    editing = 0
                }
                if (mode != 0) {
                    HexField(stringResource(R.string.color_hex_second), two, editing == 1, { editing = 1 }) {
                        two = it
                        editing = 1
                    }
                }
                if (mode != 0) MidStopsEditor(mids)
                if (mode == 1) {
                    SoftField(
                        value = angle,
                        onValueChange = { angle = it.take(5) },
                        label = { Text(stringResource(R.string.color_gradient_angle)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.pad4),
                    )
                }
                val activeHex = (if (editing == 1 && mode != 0) two else one).uppercase()
                val current = if (editing == 1 && mode != 0) c2 else c1
                // Recent and mine sit right under the hex; the numbers, harmony and ready colors follow.
                val recentWhy = stringResource(R.string.color_recent_empty)
                SectionHeader(stringResource(R.string.color_recent)) {
                    val clearOn = recent.isNotEmpty()
                    SoftButton(
                        modifier = Modifier.semantics { if (!clearOn) stateDescription = recentWhy },
                        enabled = clearOn,
                        onClick = {
                            recent = emptyList()
                            Swatches.saveRecent(ctx, recent)
                        },
                    ) { Text(stringResource(R.string.color_recent_clear)) }
                }
                if (recent.isEmpty()) {
                    Text(recentWhy, fontSize = Dimens.textRead, modifier = Modifier.padding(bottom = Dimens.pad4))
                } else {
                    ScrollRow(Modifier.fillMaxWidth().padding(vertical = Dimens.pad4)) {
                        for (c in recent) {
                            SwatchTile(c, hexOf(c) == activeHex) { if (editing == 1 && mode != 0) two = hexOf(c) else one = hexOf(c) }
                        }
                    }
                }
                SectionHeader(stringResource(R.string.color_my_colors))
                val saveWhy = if (current == null) stringResource(R.string.color_save_need) else stringResource(R.string.color_save_exists)
                val saveOn = current != null && !saved.contains(current)
                ScrollRow(Modifier.fillMaxWidth().padding(vertical = Dimens.pad4)) {
                    AddTile(saveOn, saveWhy, stringResource(R.string.color_add_mine)) {
                        current?.let {
                            saved = (saved + it).takeLast(40)
                            Swatches.save(ctx, saved)
                        }
                    }
                    for (c in saved.asReversed()) {
                        SwatchTile(c, hexOf(c) == activeHex) { if (editing == 1 && mode != 0) two = hexOf(c) else one = hexOf(c) }
                    }
                }
                Row {
                    val dropOn = current != null && saved.contains(current)
                    val dropWhy = stringResource(R.string.color_unsave_need)
                    SoftButton(
                        modifier = Modifier.semantics { if (!dropOn) stateDescription = dropWhy },
                        enabled = dropOn,
                        onClick = {
                            current?.let {
                                saved = saved - it
                                Swatches.save(ctx, saved)
                            }
                        },
                    ) { Text(stringResource(R.string.color_delete_saved)) }
                }
                picture?.let { image ->
                    SoftButton(
                        onClick = {
                            saved = (saved + mainColors(image).filter { it !in saved }).takeLast(40)
                            Swatches.save(ctx, saved)
                        },
                    ) { Text(stringResource(R.string.color_from_picture)) }
                }
                SectionHeader(stringResource(R.string.color_section_values))
                ColorValues(if (editing == 1 && mode != 0) two else one, { if (editing == 1 && mode != 0) two = it else one = it })
                GamutRow(
                    if (editing == 1 && mode != 0) c2 else c1,
                    { if (editing == 1 && mode != 0) two = hexOf(it) else one = hexOf(it) },
                )
                HarmonyRow(
                    if (editing == 1 && mode != 0) c2 else c1,
                    { if (editing == 1 && mode != 0) two = hexOf(it) else one = hexOf(it) },
                    { list ->
                        saved = (saved + list.filter { it !in saved }).takeLast(40)
                        Swatches.save(ctx, saved)
                    },
                )
                if (current != null) {
                    val shown = Color(current)
                    Text(
                        stringResource(
                            R.string.color_contrast,
                            String.format(Locale.US, "%.1f", contrastRatio(shown, Palette.white)),
                            String.format(Locale.US, "%.1f", contrastRatio(shown, Palette.black)),
                        ),
                        fontSize = Dimens.textBody,
                        modifier = Modifier.padding(top = Dimens.pad8),
                    )
                }
                SectionHeader(stringResource(R.string.color_section_presets))
                for (row in SwatchRows) {
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = Dimens.pad4),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        for (c in row) {
                            Box(
                                Modifier
                                    .size(Dimens.touch)
                                    .clip(SquircleShape())
                                    .background(Color(c))
                                    .border(Dimens.hairline, Palette.gray400, SquircleShape())
                                    .swatchTap(c, hexOf(c) == activeHex) { if (editing == 1 && mode != 0) two = hexOf(c) else one = hexOf(c) },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            SoftButton(
                enabled = valid,
                onClick = {
                    val color = c1 ?: return@SoftButton
                    Swatches.recordRecent(ctx, if (mode == 0) listOf(color) else listOfNotNull(color, c2))
                    val gradient = if (mode == 0) {
                        null
                    } else {
                        val deg = angle.trim().toIntOrNull()?.toFloat() ?: 0f
                        Gradient(mode == 2, c2 ?: color, deg, midValues ?: emptyList())
                    }
                    // Null while the bar is untouched, so each shape keeps its own opacity.
                    onOk(color, gradient, if (alpha != startAlpha) Math.round(alpha * 255f).toLong() else null)
                },
            ) { Text(stringResource(R.string.common_ok)) }
        },
        dismissButton = { SoftButton(onClick = onCancel) { Text(stringResource(R.string.common_cancel)) } },
    )
    }
}

/**
 * The hex under the color values: a fixed "#" and six digits. Pasting "#ff00aa", "ff 00 aa" or
 * "F0A" works; the error shows only after the field is left, the digits stay, and the reason sits under it.
 */
@Composable
internal fun HexField(label: String, value: String, active: Boolean, onPick: () -> Unit, radio: Boolean = true, onChange: (String) -> Unit) {
    var text by remember { mutableStateOf(value.removePrefix("#").uppercase()) }
    var focused by remember { mutableStateOf(false) }
    var left by remember { mutableStateOf(false) }
    // A color changed elsewhere (picker, swatch) refills the digits; digits that already mean this color stay.
    LaunchedEffect(value) {
        val typed = parseHex(text)
        if (typed == null || hexOf(typed) != value.uppercase()) text = value.removePrefix("#").uppercase()
    }
    val bad = left && !focused && parseHex(text) == null
    val why = stringResource(R.string.color_hex_bad)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = Dimens.pad4)
            .onFocusChanged {
                if (focused && !it.hasFocus) left = true
                focused = it.hasFocus
            },
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            if (radio) Box(Modifier.height(Dimens.touch), contentAlignment = Alignment.Center) { SoftRadio(selected = active, onClick = onPick) }
            Box(Modifier.height(Dimens.touch).padding(horizontal = Dimens.pad8).clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
                Text("#", fontSize = Dimens.textBody, color = Soft.inkNow.copy(alpha = 0.6f))
            }
            SoftField(
                value = text,
                onValueChange = { raw ->
                    val digits = raw.filter { it in "0123456789abcdefABCDEF" }.uppercase().take(6)
                    text = digits
                    parseHex(digits)?.let { onChange(hexOf(it)) }
                },
                label = { Text(label) },
                singleLine = true,
                isError = bad,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Done,
                ),
                modifier = Modifier.weight(1f).semantics { if (bad) error(why) },
            )
        }
        if (bad) {
            Text(
                why,
                fontSize = Dimens.textRead,
                color = Soft.danger,
                modifier = Modifier.padding(start = Dimens.touch + Dimens.pad8, top = Dimens.pad4),
            )
        }
    }
}

/** One color tile (48dp, squircle) for the recent and saved rows; its name is its hex. */
@Composable
internal fun SwatchTile(c: Long, chosen: Boolean, onPick: () -> Unit) {
    Box(
        Modifier
            .size(Dimens.touch)
            .clip(SquircleShape())
            .background(Color(c))
            .border(Dimens.hairline, Palette.gray400, SquircleShape())
            .swatchTap(c, chosen, onPick),
    )
}

/** The "+" tile that opens "ألواني": a translucent tile on the glass panel; it saves the color now chosen. */
@Composable
internal fun AddTile(enabled: Boolean, why: String, name: String, onAdd: () -> Unit) {
    val ink = Soft.inkNow.copy(alpha = if (enabled) 1f else 0.5f)
    Box(
        Modifier
            .size(Dimens.touch)
            .clip(SquircleShape())
            .background(Soft.tintNow)
            .border(Dimens.hairline, Palette.gray400, SquircleShape())
            .semantics {
                contentDescription = name
                if (!enabled) stateDescription = why
            }
            .clickable(enabled = enabled, role = Role.Button, onClick = onAdd),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painterResource(LucideR.drawable.lucide_ic_plus),
            contentDescription = null,
            colorFilter = ColorFilter.tint(ink),
            modifier = Modifier.size(Dimens.iconLarge),
        )
    }
}

/** A group title in the color panel: a hairline above it, the name as a heading for the reader, and an optional action at the end. */
@Composable
internal fun SectionHeader(title: String, trailing: (@Composable () -> Unit)? = null) {
    val dark = LocalSoftDark.current
    Box(Modifier.fillMaxWidth().padding(top = Dimens.pad8).height(Dimens.hairline).background(if (dark) Palette.white20 else Palette.inkTrack))
    Row(
        Modifier.fillMaxWidth().padding(top = Dimens.pad8),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, fontSize = Dimens.textBody, modifier = Modifier.semantics { heading() })
        trailing?.invoke()
    }
}
