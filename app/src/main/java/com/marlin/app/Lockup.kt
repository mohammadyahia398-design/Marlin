package com.marlin.app

import android.graphics.RectF
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindowProvider
import kotlin.math.min
import kotlin.math.roundToInt

/** Logo and text arrangement (منسّق الشعار). The largest item is the mark, the rest is the text. */
enum class LockupLayout(val labelRes: Int) {
    Right(R.string.lockup_layout_right),
    Left(R.string.lockup_layout_left),
    Below(R.string.lockup_layout_below),
}

/** Gap as a share of the mark's smaller side. */
enum class LockupGap(val labelRes: Int, val ratio: Float) {
    Tight(R.string.lockup_gap_tight, 0.15f),
    Balanced(R.string.lockup_gap_balanced, 0.25f),
    Golden(R.string.lockup_gap_golden, 0.382f),
    Wide(R.string.lockup_gap_wide, 0.5f),
}

class LockupPlan(
    val shifts: Map<Long, Offset>,
    val gap: Float,
    val mark: RectF,
    val text: RectF,
    val whole: RectF,
)

private class LockupItem(val ids: List<Long>, val box: RectF)

private fun lockupItems(list: List<Shape>): List<LockupItem> {
    val order = ArrayList<Long>()
    val byKey = HashMap<Long, MutableList<Shape>>()
    for (s in list) {
        // Shapes of one outer group move together; others stand alone.
        val key = s.groups.firstOrNull()?.id?.let { -it - 1L } ?: s.id
        if (key !in byKey) order.add(key)
        byKey.getOrPut(key) { ArrayList() }.add(s)
    }
    return order.map { k ->
        val members = byKey.getValue(k)
        val box = RectF(boundsOf(members[0].path))
        for (m in members.drop(1)) box.union(boundsOf(m.path))
        LockupItem(members.map { it.id }, box)
    }
}

/** Where every selected shape goes; null unless the selection holds a mark and some text. */
fun lockupPlan(list: List<Shape>, layout: LockupLayout, gap: LockupGap, center: Boolean): LockupPlan? {
    val items = lockupItems(list)
    if (items.size < 2) return null
    val mark = items.maxByOrNull { it.box.width() * it.box.height() } ?: return null
    val rest = items.filter { it !== mark }
    val tb = RectF(rest[0].box)
    for (it in rest.drop(1)) tb.union(it.box)
    val g = gap.ratio * min(mark.box.width(), mark.box.height())
    val left: Float
    val top: Float
    when (layout) {
        LockupLayout.Right -> {
            left = mark.box.right + g
            top = mark.box.centerY() - tb.height() / 2f
        }
        LockupLayout.Left -> {
            left = mark.box.left - g - tb.width()
            top = mark.box.centerY() - tb.height() / 2f
        }
        LockupLayout.Below -> {
            left = mark.box.centerX() - tb.width() / 2f
            top = mark.box.bottom + g
        }
    }
    val textShift = Offset(left - tb.left, top - tb.top)
    val placed = RectF(tb).also { it.offset(textShift.x, textShift.y) }
    val whole = RectF(mark.box).also { it.union(placed) }
    val all = if (center) Offset(ARTBOARD / 2f - whole.centerX(), ARTBOARD / 2f - whole.centerY()) else Offset.Zero
    val shifts = HashMap<Long, Offset>()
    for (id in mark.ids) shifts[id] = all
    for (r in rest) for (id in r.ids) shifts[id] = textShift + all
    whole.offset(all.x, all.y)
    return LockupPlan(shifts, g, RectF(mark.box).also { it.offset(all.x, all.y) }, placed.also { it.offset(all.x, all.y) }, whole)
}

private fun n1(v: Float): String = ((v * 10f).roundToInt() / 10f).toString()

/** Logo and text placed by a layout and a gap, shown live with the measurements. */
@Composable
fun LockupDialog(editor: Editor, onClose: () -> Unit) {
    var layout by remember { mutableStateOf(LockupLayout.Right) }
    var gap by remember { mutableStateOf(LockupGap.Golden) }
    var center by remember { mutableStateOf(true) }
    val plan = lockupPlan(editor.selectedShapes, layout, gap, center)
    DisposableEffect(Unit) { onDispose { editor.clearPreview() } }
    LaunchedEffect(layout, gap, center) { editor.previewLockup(plan?.shifts) }
    SoftDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.lockup_title), fontSize = Dimens.textTitle) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                val window = (LocalView.current.parent as? DialogWindowProvider)?.window
                SideEffect { window?.setDimAmount(0.05f) }
                Text(stringResource(R.string.lockup_hint), fontSize = Dimens.textRead)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.pad4)) {
                    for (l in LockupLayout.entries) {
                        SoftButton(onClick = { layout = l }) {
                            val name = stringResource(l.labelRes)
                            Text(if (layout == l) "✓ $name" else name, fontSize = Dimens.textRead)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.pad4)) {
                    for (g in LockupGap.entries) {
                        SoftButton(onClick = { gap = g }) {
                            val name = stringResource(g.labelRes)
                            Text(if (gap == g) "✓ $name" else name, fontSize = Dimens.textRead)
                        }
                    }
                }
                SoftButton(onClick = { center = !center }) {
                    val name = stringResource(R.string.lockup_center)
                    Text(if (center) "✓ $name" else name, fontSize = Dimens.textRead)
                }
                if (plan == null) {
                    Text(stringResource(R.string.lockup_need_two), fontSize = Dimens.textRead)
                } else {
                    Text(stringResource(R.string.lockup_measures), fontSize = Dimens.textBody)
                    Text(stringResource(R.string.lockup_gap_value, n1(plan.gap)), fontSize = Dimens.textRead)
                    Text(stringResource(R.string.lockup_mark_size, n1(plan.mark.width()), n1(plan.mark.height())), fontSize = Dimens.textRead)
                    Text(stringResource(R.string.lockup_text_size, n1(plan.text.width()), n1(plan.text.height())), fontSize = Dimens.textRead)
                    Text(stringResource(R.string.lockup_whole_size, n1(plan.whole.width()), n1(plan.whole.height())), fontSize = Dimens.textRead)
                }
            }
        },
        confirmButton = {
            SoftButton(
                onClick = {
                    onClose()
                    if (plan != null) editor.applyLockup(plan.shifts)
                },
                enabled = plan != null,
            ) { Text(stringResource(R.string.common_ok)) }
        },
        dismissButton = { SoftButton(onClick = onClose) { Text(stringResource(R.string.common_cancel)) } },
    )
}
