package com.marlin.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.R as LucideR

private enum class Drawer { None, Commands, Menu }

/**
 * Keeps the content composed (so the command search still finds its buttons) but, when not [shown],
 * takes no room and is neither drawn nor touchable.
 */
internal fun Modifier.dockKept(shown: Boolean): Modifier = layout { measurable, constraints ->
    val p = measurable.measure(constraints)
    if (shown) {
        layout(p.width, p.height) { p.place(0, 0) }
    } else {
        layout(0, 0) {}
    }
}

/**
 * Everything at the bottom of the canvas, stacked so nothing overlaps: the glass bars, the opened
 * drawer, then the round buttons. The two fixed rows of old live in the drawer.
 */
@Composable
fun BottomDock(
    editor: Editor,
    open: (String) -> Unit,
    modifier: Modifier = Modifier,
    fullscreen: Boolean = false,
    onFullscreen: () -> Unit = {},
    mainBar: @Composable () -> Unit,
) {
    var drawer by remember { mutableStateOf(Drawer.None) }
    // Select and points keep their options behind a button; the other tools need theirs in sight.
    val optional = editor.tool == Tool.Select || editor.tool == Tool.Point
    // A mode that is switched off from those options keeps them in sight too.
    val busy = if (editor.tool == Tool.Select) {
        editor.pick.mode != PickMode.Off || editor.eyedropperOn || editor.scope.isNotEmpty()
    } else {
        editor.tool == Tool.Point && editor.pointMulti
    }
    val context = drawer != Drawer.Menu && (!optional || busy || drawer == Drawer.Commands)
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        MultiSelectBar(editor)
        PointBar(editor)
        Column(Modifier.dockKept(context)) { ContextBar(editor, open) }
        Column(Modifier.dockKept(drawer == Drawer.Menu)) { mainBar() }
        Row(
            Modifier.fillMaxWidth().padding(start = Dimens.pad4, end = Dimens.pad4, bottom = Dimens.pad4),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.pad8),
        ) {
            OnDark {
                Row(Modifier.glass(CircleShape, elevation = Dimens.elevationBar).padding(Dimens.pad2)) {
                    IconTap(iconOf("تراجع"), "تراجع", onClick = { editor.undo() }, enabled = editor.canUndo)
                    IconTap(iconOf("إعادة"), "إعادة", onClick = { editor.redo() }, enabled = editor.canRedo)
                }
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                OnDark {
                    Box(
                        Modifier.glass(RoundedCornerShape(50), elevation = Dimens.elevationBar).padding(horizontal = Dimens.pad12, vertical = Dimens.pad8),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(toolTitle(editor), color = Color.White, fontSize = Dimens.textBody, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if (optional) {
                DockRound(LucideR.drawable.lucide_ic_list_checks, "أوامر", drawer == Drawer.Commands) {
                    drawer = if (drawer == Drawer.Commands) Drawer.None else Drawer.Commands
                }
            }
            ColorDockButton(editor, open)
            DockRound(LucideR.drawable.lucide_ic_grip, "القائمة", drawer == Drawer.Menu) {
                drawer = if (drawer == Drawer.Menu) Drawer.None else Drawer.Menu
            }
            DockRound(
                if (fullscreen) LucideR.drawable.lucide_ic_minimize_2 else LucideR.drawable.lucide_ic_maximize_2,
                if (fullscreen) "إنهاء ملء الشاشة" else "ملء الشاشة",
                fullscreen,
                onFullscreen,
            )
        }
    }
}

@Composable
private fun DockRound(icon: Int, name: String, active: Boolean, onClick: () -> Unit) {
    OnDark {
        Box(Modifier.glass(CircleShape, elevation = Dimens.elevationBar).padding(Dimens.pad2)) {
            IconTap(icon, name, onClick = onClick, active = active)
        }
    }
}

/** The name of the tool in use, as the side rail writes it. */
private fun toolTitle(editor: Editor): String = when (editor.tool) {
    Tool.Select -> "تحديد"
    Tool.Circle -> "دائرة"
    Tool.Square -> "مربع"
    Tool.Line -> "خط"
    Tool.Corner -> "زوايا"
    Tool.Point -> "نقاط"
    Tool.Pen -> if (editor.curvature) "انحناء" else "قلم"
    Tool.Board -> "بورد"
    Tool.Builder -> "بنّاء"
    Tool.Squares -> "مربعات"
    Tool.Knife -> "سكين"
    Tool.Measure -> "قياس المسافة"
    Tool.Gradient -> "تدرج"
    Tool.LivePaint -> "سطل Live Paint"
    Tool.Slice -> "شرائح"
    Tool.Pencil -> when (editor.brush.mode) {
        BrushMode.Pencil -> "قلم حر"
        BrushMode.Blob -> "فرشاة الكتلة"
        BrushMode.Eraser -> "ممحاة"
        BrushMode.PathEraser -> "ممحاة المسار"
        BrushMode.Scissors -> "مقص"
        BrushMode.Scallop -> "تقشير"
        BrushMode.Crystallize -> "تبلور"
        BrushMode.Wrinkle -> "تجعيد"
        BrushMode.Warp -> "دفع"
        BrushMode.Twirl -> "دوّامة"
        BrushMode.Pucker -> "تقعير"
        BrushMode.Bloat -> "انتفاخ"
    }
}
