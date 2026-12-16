package com.marlin.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val CORNER_STEP = 2f

/** True while the corner panel is on screen; other floating pieces step aside for it. */
fun cornerPanelShown(editor: Editor): Boolean {
    if (editor.tool != Tool.Select || !editor.cornerHandlesShown) return false
    val sel = editor.single ?: return false
    val index = editor.activeCorner ?: return false
    return sel.cornerList.getOrNull(index) != null
}

/** The small panel of the picked corner of the selected shape; it takes no room while none is picked. */
@Composable
fun CornerPanel(editor: Editor, top: Dp = Dimens.touchBig, onHeight: (Int) -> Unit = {}) {
    if (editor.tool != Tool.Select || !editor.cornerHandlesShown) return
    val sel = editor.single ?: return
    val index = editor.activeCorner ?: return
    val corner = sel.cornerList.getOrNull(index) ?: return
    val kind = sel.cornerKinds[index] ?: sel.cornerKind
    val on = index !in sel.cornersOff
    val radius = (sel.corners[index] ?: 0f).coerceAtMost(corner.maxRadius)
    var text by remember(sel.id, index, radius) { mutableStateOf(fmt(radius)) }
    val group = editor.cornerGroup()
    Box(Modifier.fillMaxSize().padding(top = top), contentAlignment = Alignment.TopCenter) {
        val shape = RoundedCornerShape(Dimens.radius)
        CompositionLocalProvider(LocalSoftDark provides true, LocalOnDark provides true, LocalContentColor provides Palette.white) {
            Column(
                Modifier
                    .onSizeChanged { onHeight(it.height) }
                    .glassSurface(shape, Palette.glassDialog)
                    .padding(Dimens.pad8),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row {
                    for (k in CornerKind.entries) {
                        IconTap(null, k.label, { editor.setCornerKind(index, k) }, active = on && kind == k, outlined = true)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTap(iconOf("نقص"), stringResource(R.string.corner_decrease), { editor.nudgeCornerRadius(index, -CORNER_STEP) })
                    SoftNumberField(
                        value = text,
                        onValueChange = {
                            text = it
                            parseNumber(it)?.let { v -> editor.setCornerRadiusLive(index, v) }
                        },
                        onFinished = { editor.endCornerLive() },
                        range = 0f..corner.maxRadius,
                        label = { Text(stringResource(R.string.corner_radius)) },
                        modifier = Modifier.width(Dimens.panelWidthPhone / 2),
                    )
                    IconTap(iconOf("زيادة"), stringResource(R.string.corner_increase), { editor.nudgeCornerRadius(index, CORNER_STEP) })
                    val toggleKey = if (on) "تعطيل الزاوية" else "تفعيل الزاوية"
                    val toggle = stringResource(if (on) R.string.corner_disable else R.string.corner_enable)
                    IconTap(iconOf(toggleKey), toggle, { editor.toggleCornerOn(index) })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTap(null, stringResource(R.string.corner_multi).let { if (editor.cornerMulti) "✓ $it" else it }, { editor.toggleCornerMulti() }, active = editor.cornerMulti, outlined = true)
                    if (group.size > 1) Text(stringResource(R.string.corner_selected, group.size), fontSize = Dimens.textBody, color = Palette.white)
                }
                Row {
                    IconTap(iconOf("حادة"), stringResource(R.string.corner_sharp), { editor.sharpenCornerAt(index) })
                    IconTap(iconOf("تطبيق على الكل"), stringResource(R.string.corner_apply_all), { editor.applyCornerToAll(index) })
                    IconTap(iconOf("إغلاق اللوحة"), stringResource(R.string.corner_close_panel), { editor.closeCornerPanel() })
                }
            }
        }
    }
}
