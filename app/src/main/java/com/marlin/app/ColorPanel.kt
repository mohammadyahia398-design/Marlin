package com.marlin.app

import android.view.Gravity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider

/** The four tabs of the color panel: icon and spoken name. */
private val PanelTabs = listOf(
    R.drawable.ph_ic_circle to R.string.color_panel_disc,
    R.drawable.ph_ic_square to R.string.color_panel_classic,
    R.drawable.ph_ic_sliders_horizontal to R.string.color_panel_value,
    R.drawable.ph_ic_layout_grid to R.string.color_panel_palettes,
)

/**
 * The color of the selection as a glass panel under the color button, on the model of Procreate's
 * Colors popover: the title with the earlier and the present color, one tab body (disc, classic board,
 * values, palettes) and the four tab icons below. One plain color only: [onGradient] hands a gradient
 * to the old dialog. The change is applied once, when the panel closes; [onOk] gets the color and the
 * new opacity (null while it is untouched).
 */
@Composable
fun ColorPanel(first: Shape, onOk: (Long, Long?) -> Unit, onClose: () -> Unit, onGradient: (() -> Unit)? = null) {
    val ctx = LocalContext.current.applicationContext
    val startHex = remember { hexOf(first.color) }
    val startAlpha = remember { ((first.color shr 24) and 0xFFL) / 255f }
    var hex by remember { mutableStateOf(startHex) }
    var alpha by remember { mutableFloatStateOf(startAlpha) }
    var tab by remember { mutableIntStateOf(0) }
    var saved by remember { mutableStateOf(Swatches.load(ctx)) }
    var recent by remember { mutableStateOf(Swatches.loadRecent(ctx)) }
    val current = parseHex(hex)
    val direction = androidx.compose.ui.platform.LocalLayoutDirection.current

    fun commit() {
        val color = current ?: return
        if (hex == startHex && alpha == startAlpha) return
        Swatches.recordRecent(ctx, listOf(color))
        onOk(color, if (alpha != startAlpha) Math.round(alpha * 255f).toLong() else null)
    }

    val away = remember { MutableInteractionSource() }
    val inside = remember { MutableInteractionSource() }
    Dialog(
        onDismissRequest = {
            commit()
            onClose()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides direction) {
            val window = (LocalView.current.parent as? DialogWindowProvider)?.window
            SideEffect {
                window?.setDimAmount(0f)
                window?.setGravity(Gravity.TOP)
            }
            BoxWithConstraints(
                Modifier
                    .fillMaxSize()
                    .clickable(interactionSource = away, indication = null) {
                        commit()
                        onClose()
                    }
                    // Under the top bar, at the right edge where the color button is.
                    .padding(top = Dimens.touchBar + Dimens.pad16, start = Dimens.pad8, end = Dimens.pad8, bottom = Dimens.pad8),
                contentAlignment = Alignment.TopEnd,
            ) {
                Column(
                    Modifier
                        .widthIn(max = Dimens.panelWidth)
                        .fillMaxWidth()
                        .heightIn(max = maxHeight)
                        .glass(RoundedCornerShape(Dimens.radiusPanel), tint = Palette.glassPanel)
                        .clickable(interactionSource = inside, indication = null) {}
                        .padding(Dimens.pad8),
                ) {
                    CompositionLocalProvider(LocalSoftDark provides true, LocalOnDark provides true) {
                        Row(
                            Modifier.fillMaxWidth().padding(start = Dimens.pad8),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Dimens.pad8),
                        ) {
                            BasicText(
                                stringResource(R.string.color_title),
                                Modifier.weight(1f).semantics { heading() },
                                style = TextStyle(color = Palette.white, fontSize = Dimens.textTitle, fontWeight = FontWeight.SemiBold),
                            )
                            if (onGradient != null) {
                                IconTap(
                                    R.drawable.ph_ic_blend,
                                    stringResource(R.string.color_panel_gradient),
                                    onClick = {
                                        commit()
                                        onGradient()
                                    },
                                )
                            }
                            ColorCapsule(startHex, stringResource(R.string.color_panel_before)) {
                                hex = startHex
                                alpha = startAlpha
                            }
                            ColorCapsule(hex, stringResource(R.string.color_panel_now), null)
                        }
                        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                            val activeHex = hex.uppercase()
                            when (tab) {
                                0, 1 -> {
                                    ColorPicker(hex, { hex = it }, alpha = alpha, onAlpha = { alpha = it }, fixedKind = if (tab == 0) 0 else 3)
                                    if (recent.isNotEmpty()) {
                                        SectionHeader(stringResource(R.string.color_recent)) {
                                            SoftButton(
                                                onClick = {
                                                    recent = emptyList()
                                                    Swatches.saveRecent(ctx, recent)
                                                },
                                            ) { BasicText(stringResource(R.string.color_recent_clear), style = TextStyle(color = Palette.white, fontSize = Dimens.textBody)) }
                                        }
                                        ScrollRow(Modifier.fillMaxWidth().padding(vertical = Dimens.pad4)) {
                                            for (c in recent) SwatchTile(c, hexOf(c) == activeHex) { hex = hexOf(c) }
                                        }
                                    }
                                }
                                2 -> {
                                    ColorValues(hex, { hex = it })
                                    HexField(stringResource(R.string.color_hex), hex, true, {}, radio = false) { hex = it }
                                }
                                else -> {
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
                                        for (c in saved.asReversed()) SwatchTile(c, hexOf(c) == activeHex) { hex = hexOf(c) }
                                    }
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
                                    ) { BasicText(stringResource(R.string.color_delete_saved), style = TextStyle(color = Palette.white, fontSize = Dimens.textBody)) }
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
                                                        .swatchTap(c, hexOf(c) == activeHex) { hex = hexOf(c) },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth().padding(top = Dimens.pad8), horizontalArrangement = Arrangement.spacedBy(Dimens.pad4)) {
                            PanelTabs.forEachIndexed { i, (icon, name) ->
                                IconTap(icon, stringResource(name), onClick = { tab = i }, modifier = Modifier.weight(1f), active = tab == i)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** One of the two color capsules of the header; the earlier one (with [onClick]) takes the color back. */
@Composable
private fun ColorCapsule(hex: String, name: String, onClick: (() -> Unit)?) {
    val shape = RoundedCornerShape(Dimens.pad8)
    Box(
        Modifier
            .size(width = Dimens.touch, height = Dimens.touchBar)
            .clip(shape)
            .background(Color(parseHex(hex) ?: 0L))
            .border(Dimens.hairline, Palette.white40, shape)
            .semantics { contentDescription = name }
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
    )
}
