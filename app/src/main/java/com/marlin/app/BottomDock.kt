package com.marlin.app

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.R as LucideR

/** Whether the menu drawer is open; held by the screen so the top bar (compact) and the dock (roomy) share it. */
class DockState {
    var menu by mutableStateOf(false)
}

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
 * drawer, then the round buttons. The menu drawer holds the main bar and, with select or points, the commands.
 */
@Composable
fun BottomDock(
    editor: Editor,
    open: (String) -> Unit,
    modifier: Modifier = Modifier,
    fullscreen: Boolean = false,
    onFullscreen: () -> Unit = {},
    dock: DockState = remember { DockState() },
    panelOpen: Boolean = false,
    mainBar: @Composable () -> Unit,
) {
    val compact = LocalCompact.current
    val narrow = LocalNarrow.current
    val menuOpen = dock.menu
    // Select and points keep their options behind a button; the other tools need theirs in sight.
    val optional = editor.tool == Tool.Select || editor.tool == Tool.Point
    // A mode that is switched off from those options keeps them in sight too.
    val busy = if (editor.tool == Tool.Select) {
        editor.pick.mode != PickMode.Off || editor.eyedropperOn || editor.scope.isNotEmpty() || editor.multiSelect
    } else {
        editor.tool == Tool.Point && (editor.pointMulti || editor.single != null)
    }
    // «القائمة» also opens the selection commands; the other tools keep «تم» and «إلغاء» in sight with it.
    val context = menuOpen || !optional || busy
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        // Compact (a short, wide screen): the context bar and the main bar share one line instead of two stacked ones.
        if (compact && context && menuOpen) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { ContextBar(editor, open) }
                Column(Modifier.weight(1f)) { mainBar() }
            }
        } else {
            Column(Modifier.dockKept(context)) { ContextBar(editor, open) }
            Column(Modifier.dockKept(menuOpen)) { mainBar() }
        }
        // Compact: the round buttons live in the top bar (see [DockControls]), so this row takes no height.
        // Roomy: one glass capsule (color, undo, redo, the layers button on a narrow screen, the menu) and a round full screen button.
        if (!compact) Row(
            Modifier.fillMaxWidth().padding(start = Dimens.edgeTight, end = Dimens.edgeTight, bottom = Dimens.edgeTight),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            OnDark {
                Row(
                    Modifier.glass(CircleShape, elevation = Dimens.elevation).padding(horizontal = Dimens.pad4),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Roomy screens carry the color button in the top bar.
                    if (narrow) ColorDockButton(editor, open, glassed = false)
                    IconTap(iconOf("تراجع"), stringResource(R.string.topbar_undo), onClick = { editor.undo() }, enabled = editor.canUndo, modifier = Modifier.size(Dimens.touchBar))
                    IconTap(iconOf("إعادة"), stringResource(R.string.topbar_redo), onClick = { editor.redo() }, enabled = editor.canRedo, modifier = Modifier.size(Dimens.touchBar))
                    // Narrow portrait: the layers button lives here, so the top bar has room for the project name.
                    if (narrow) IconTap(
                        LucideR.drawable.lucide_ic_layers, stringResource(R.string.topbar_layers), active = panelOpen, modifier = Modifier.size(Dimens.touchBar),
                        onClick = {
                            editor.selectTool(Tool.Select)
                            open("layers")
                        },
                    )
                    // A dot tells that a selection waits for its commands inside «القائمة».
                    val waiting = !menuOpen && editor.tool == Tool.Select && editor.selectedShapes.isNotEmpty()
                    Box {
                        IconTap(
                            LucideR.drawable.lucide_ic_grip, stringResource(R.string.dock_menu),
                            onClick = { dock.menu = !dock.menu }, active = menuOpen, modifier = Modifier.size(Dimens.touchBar),
                            state = if (waiting) stringResource(R.string.dock_menu_waiting) else null,
                        )
                        if (waiting) Box(Modifier.align(Alignment.TopEnd).size(Dimens.pad8).background(Palette.coral, CircleShape))
                    }
                }
            }
            if (!narrow) DockRound(
                if (fullscreen) LucideR.drawable.lucide_ic_minimize_2 else LucideR.drawable.lucide_ic_maximize_2,
                if (fullscreen) stringResource(R.string.dock_fullscreen_exit) else stringResource(R.string.dock_fullscreen),
                fullscreen,
                onClick = onFullscreen,
            )
        }
    }
}

/** Compact screens: undo, redo, color, menu and full screen as one group inside the top bar's glass capsule. */
@Composable
fun RowScope.DockControls(editor: Editor, open: (String) -> Unit, dock: DockState, fullscreen: Boolean, onFullscreen: () -> Unit) {
    val waiting = !dock.menu && editor.tool == Tool.Select && editor.selectedShapes.isNotEmpty()
    IconTap(iconOf("تراجع"), stringResource(R.string.topbar_undo), onClick = { editor.undo() }, enabled = editor.canUndo, modifier = Modifier.size(Dimens.touchBar))
    IconTap(iconOf("إعادة"), stringResource(R.string.topbar_redo), onClick = { editor.redo() }, enabled = editor.canRedo, modifier = Modifier.size(Dimens.touchBar))
    ColorDockButton(editor, open, glassed = false)
    Box {
        IconTap(
            LucideR.drawable.lucide_ic_grip, stringResource(R.string.dock_menu),
            onClick = { dock.menu = !dock.menu }, active = dock.menu, modifier = Modifier.size(Dimens.touchBar),
            state = if (waiting) stringResource(R.string.dock_menu_waiting) else null,
        )
        if (waiting) Box(Modifier.align(Alignment.TopEnd).size(Dimens.pad8).background(Palette.coral, CircleShape))
    }
    IconTap(
        if (fullscreen) LucideR.drawable.lucide_ic_minimize_2 else LucideR.drawable.lucide_ic_maximize_2,
        if (fullscreen) stringResource(R.string.dock_fullscreen_exit) else stringResource(R.string.dock_fullscreen),
        onClick = onFullscreen, active = fullscreen, modifier = Modifier.size(Dimens.touchBar),
    )
}

@Composable
private fun DockRound(icon: Int, name: String, active: Boolean, badge: Boolean = false, onClick: () -> Unit) {
    OnDark {
        Box(Modifier.glass(CircleShape, elevation = Dimens.elevation)) {
            IconTap(icon, name, onClick = onClick, active = active, big = true, state = if (badge) stringResource(R.string.dock_menu_waiting) else null)
            if (badge) Box(Modifier.align(Alignment.TopEnd).size(Dimens.pad8).background(Palette.coral, CircleShape))
        }
    }
}
