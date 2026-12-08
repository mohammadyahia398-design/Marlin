package com.marlin.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.graphics.Path as APath
import com.composables.icons.lucide.R as LucideR

private enum class PanelTab(val label: String) {
    Layers("طبقات"),
    Style("نمط"),
    Library("مكتبة"),
}

private val LpRowH: Dp = 52.dp

private fun lpKindName(k: ShapeKind): String = when (k) {
    ShapeKind.Circle -> "دائرة"
    ShapeKind.Square -> "مربع"
    ShapeKind.Line -> "خط"
    ShapeKind.Custom -> "شكل"
}

private sealed interface LpRow

private class LpGroup(val id: Long, val name: String) : LpRow

private class LpShape(val shape: Shape) : LpRow

/**
 * The floating side panel: layers (thumbnails, eye, lock, drag to reorder), style shortcuts and the
 * symbol library. It slides in from the right edge and leaves the canvas usable beside it.
 */
@Composable
fun SidePanel(editor: Editor, visible: Boolean, onClose: () -> Unit, open: (String) -> Unit) {
    var tab by remember { mutableStateOf(PanelTab.Layers) }
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
        val w = if (maxWidth * 0.8f < 290.dp) maxWidth * 0.8f else 290.dp
        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn(),
            exit = slideOutHorizontally(spring(stiffness = Spring.StiffnessMedium)) { it } + fadeOut(),
        ) {
            SoftSurface(
                Modifier.padding(8.dp).width(w).fillMaxHeight(0.92f),
                shape = RoundedCornerShape(26.dp),
            ) {
                Column(Modifier.fillMaxSize().background(Soft.surface).padding(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (t in PanelTab.values()) {
                            SoftChip(selected = tab == t, onClick = { tab = t }, label = { Text(t.label) })
                        }
                        Box(Modifier.weight(1f))
                        LpIcon(LucideR.drawable.lucide_ic_x, 20.dp, Soft.ink, onClick = onClose)
                    }
                    Box(Modifier.height(8.dp))
                    when (tab) {
                        PanelTab.Layers -> LpLayers(editor, Modifier.weight(1f))
                        PanelTab.Style -> LpStyle(editor, open, Modifier.weight(1f))
                        PanelTab.Library -> LpLibrary(editor, open, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun LpIcon(res: Int, size: Dp, tint: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.82f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "lpPress",
    )
    Box(
        modifier
            .size(34.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(interactionSource = source, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(res), contentDescription = null, tint = tint, modifier = Modifier.size(size))
    }
}

@Composable
private fun LpLayers(editor: Editor, modifier: Modifier) {
    val rows = ArrayList<LpRow>()
    val seen = HashSet<Long>()
    for (s in editor.shapes.asReversed()) {
        val g = s.groups.firstOrNull()
        if (g != null && seen.add(g.id)) rows.add(LpGroup(g.id, g.name))
        rows.add(LpShape(s))
    }
    if (rows.isEmpty()) {
        Text("لا توجد أشكال بعد", color = Soft.ink.copy(alpha = 0.6f), fontSize = 13.sp, modifier = modifier.padding(8.dp))
        return
    }
    LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        items(rows, key = { r -> if (r is LpGroup) -r.id else (r as LpShape).shape.id }) { row ->
            if (row is LpGroup) {
                LpGroupRow(editor, row)
            } else if (row is LpShape) {
                LpShapeRow(editor, row.shape)
            }
        }
    }
}

@Composable
private fun LpThumb(s: Shape) {
    Canvas(Modifier.size(40.dp).background(Soft.tint, RoundedCornerShape(12.dp))) {
        val box = s.box
        val w = maxOf(box.width(), 1f)
        val h = maxOf(box.height(), 1f)
        val k = minOf(size.width * 0.72f / w, size.height * 0.72f / h)
        drawIntoCanvas { c ->
            val m = android.graphics.Matrix()
            m.postTranslate(-box.centerX(), -box.centerY())
            m.postScale(k, k)
            m.postTranslate(size.width / 2f, size.height / 2f)
            val p = APath(s.path)
            p.transform(m)
            val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
            paint.color = s.color.toInt()
            if (s.style != PaintStyle.Fill) {
                paint.style = android.graphics.Paint.Style.STROKE
                paint.strokeWidth = 2.5f
            }
            c.nativeCanvas.drawPath(p, paint)
        }
    }
}

@Composable
private fun LpGroupRow(editor: Editor, row: LpGroup) {
    val members = editor.groupMembers(row.id)
    val allHidden = members.isNotEmpty() && members.all { it.hidden }
    val allLocked = members.isNotEmpty() && members.all { it.locked }
    val chosen = members.isNotEmpty() && members.all { it.id in editor.selectedIds }
    val bg by animateColorAsState(if (chosen) Soft.accentA.copy(alpha = 0.14f) else Soft.tint, label = "lpGroupBg")
    Row(
        Modifier
            .fillMaxWidth()
            .height(44.dp)
            .background(bg, RoundedCornerShape(16.dp))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { editor.selectGroup(row.id) }
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(painterResource(LucideR.drawable.lucide_ic_layers_2), null, tint = Soft.accentA, modifier = Modifier.size(20.dp))
        Text(
            "${row.name.ifEmpty { "مجموعة" }} (${members.size})",
            Modifier.weight(1f),
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            maxLines = 1,
        )
        LpIcon(
            if (allHidden) LucideR.drawable.lucide_ic_eye_off else LucideR.drawable.lucide_ic_eye,
            18.dp,
            Soft.ink,
        ) { editor.toggleGroupHidden(row.id) }
        LpIcon(
            if (allLocked) LucideR.drawable.lucide_ic_lock else LucideR.drawable.lucide_ic_lock_open,
            18.dp,
            if (allLocked) Soft.accentA else Soft.ink.copy(alpha = 0.5f),
        ) { editor.toggleGroupLocked(row.id) }
    }
}

@Composable
private fun LpShapeRow(editor: Editor, s: Shape) {
    val chosen = s.id in editor.selectedIds
    val bg by animateColorAsState(if (chosen) Soft.accentA.copy(alpha = 0.14f) else Color.Transparent, label = "lpRowBg")
    val stepPx = with(LocalDensity.current) { LpRowH.toPx() }
    var drag by remember { mutableStateOf(0f) }
    Row(
        Modifier
            .fillMaxWidth()
            .height(LpRowH)
            .padding(start = if (s.groups.isNotEmpty()) 14.dp else 0.dp)
            .background(bg, RoundedCornerShape(16.dp))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { editor.selectLayer(s.id) }
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.alpha(if (s.hidden) 0.4f else 1f)) { LpThumb(s) }
        Text(
            "${lpKindName(s.kind)} ${s.id}",
            Modifier.weight(1f).alpha(if (s.hidden) 0.5f else 1f),
            fontWeight = if (chosen) FontWeight.Bold else FontWeight.Normal,
            fontSize = 13.sp,
            maxLines = 1,
        )
        LpIcon(
            if (s.hidden) LucideR.drawable.lucide_ic_eye_off else LucideR.drawable.lucide_ic_eye,
            18.dp,
            Soft.ink,
        ) { editor.toggleHidden(s.id) }
        LpIcon(
            if (s.locked) LucideR.drawable.lucide_ic_lock else LucideR.drawable.lucide_ic_lock_open,
            18.dp,
            if (s.locked) Soft.accentA else Soft.ink.copy(alpha = 0.5f),
        ) { editor.toggleLocked(s.id) }
        // The grip: drag it up or down, and the shape moves one place per row height.
        Box(
            Modifier
                .size(width = 30.dp, height = LpRowH)
                .pointerInput(s.id) {
                    detectDragGestures(
                        onDragStart = { drag = 0f },
                        onDragEnd = { drag = 0f },
                        onDragCancel = { drag = 0f },
                    ) { change, amount ->
                        change.consume()
                        drag += amount.y
                        while (drag <= -stepPx) {
                            editor.moveLayer(s.id, true)
                            drag += stepPx
                        }
                        while (drag >= stepPx) {
                            editor.moveLayer(s.id, false)
                            drag -= stepPx
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(LucideR.drawable.lucide_ic_grip), null, tint = Soft.ink.copy(alpha = 0.4f), modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun LpAction(res: Int, label: String, enabled: Boolean, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.96f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "lpAction",
    )
    val ink = if (enabled) Soft.ink else Soft.ink.copy(alpha = 0.35f)
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .background(Soft.tint, RoundedCornerShape(18.dp))
            .clickable(interactionSource = source, indication = null) { if (enabled) onClick() }
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(painterResource(res), null, tint = if (enabled) Soft.accentA else ink, modifier = Modifier.size(20.dp))
        Text(label, color = ink, fontSize = 14.sp)
    }
}

@Composable
private fun LpStyle(editor: Editor, open: (String) -> Unit, modifier: Modifier) {
    val has = editor.selectedIds.isNotEmpty()
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (!has) {
            Text("حدد شكلًا لتفعيل خيارات النمط", color = Soft.ink.copy(alpha = 0.6f), fontSize = 12.sp, modifier = Modifier.padding(4.dp))
        }
        LpAction(LucideR.drawable.lucide_ic_swatch_book, "مظهر", has) { open("appearance") }
        LpAction(LucideR.drawable.lucide_ic_palette, "اللون", has) { open("color") }
        LpAction(LucideR.drawable.lucide_ic_sparkles, "ظل وتوهج", has) { open("shadow") }
        LpAction(LucideR.drawable.lucide_ic_layers_2, "مزج", has) { open("mix") }
        LpAction(LucideR.drawable.lucide_ic_wand_sparkles, "إعادة التلوين", has) { open("recolor") }
        LpAction(LucideR.drawable.lucide_ic_move_horizontal, "عرض متغير", has) { open("varwidth") }
        LpAction(LucideR.drawable.lucide_ic_move_right, "رؤوس الأسهم", has) { open("arrows") }
    }
}

@Composable
private fun LpLibrary(editor: Editor, open: (String) -> Unit, modifier: Modifier) {
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (editor.symbols.isEmpty()) {
            Text(
                "لا توجد رموز: حدد شكلًا ثم «إنشاء رمز من التحديد»",
                color = Soft.ink.copy(alpha = 0.6f),
                fontSize = 12.sp,
                modifier = Modifier.padding(4.dp),
            )
        }
        for (d in editor.symbols) {
            LpAction(LucideR.drawable.lucide_ic_library, d.name, true) { editor.insertSymbol(d.id) }
        }
        LpAction(LucideR.drawable.lucide_ic_library, "إدارة الرموز (${editor.symbols.size})", true) { open("symbols") }
    }
}
