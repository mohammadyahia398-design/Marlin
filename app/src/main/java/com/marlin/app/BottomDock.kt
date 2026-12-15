package com.marlin.app

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.R as LucideR

/** Whether the menu drawer is open; held by the screen so the top bar (compact) and the dock (roomy) share it. */
class DockState {
    var menu by mutableStateOf(false)

    /** Whether the selection bar ([SelectBar]) is open; it takes the place of the menu's bar, so only one of the two is open. */
    var select by mutableStateOf(false)

    /** Whether the transform bar ([TransformBar]) is open; like the selection bar it takes the menu bar's place. */
    var transform by mutableStateOf(false)

    /** Whether the drawing guides bar ([GuidesBar]) is open (from «عرض» ← «الدلائل»); like the other bars it takes the menu bar's place. */
    var guides by mutableStateOf(false)

    fun openGuides() {
        guides = true
        menu = false
        select = false
        transform = false
    }

    fun toggleMenu() {
        menu = !menu
        if (menu) {
            select = false
            transform = false
            guides = false
        }
    }

    fun toggleSelect() {
        select = !select
        if (select) {
            menu = false
            transform = false
            guides = false
        }
    }

    fun toggleTransform() {
        transform = !transform
        if (transform) {
            menu = false
            select = false
            guides = false
        }
    }

    /** «القائمة»: the selection's commands. With nothing selected it has none, so it opens the selection bar instead. */
    fun menuTap(editor: Editor) {
        val bare = editor.tool == Tool.Select && editor.selectedShapes.isEmpty() && editor.scope.isEmpty()
        if (bare && !menu) toggleSelect() else toggleMenu()
    }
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
 * drawer, then the round buttons. The menu drawer holds, with select or points, the commands.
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
) {
    val compact = LocalCompact.current
    val narrow = LocalNarrow.current
    val menuOpen = dock.menu
    // Select and points keep their options behind a button; the other tools need theirs in sight.
    val optional = editor.tool == Tool.Select || editor.tool == Tool.Point
    // A mode that is switched off from those options keeps them in sight too (the ways of selecting live in the selection bar).
    val busy = if (editor.tool == Tool.Select) {
        editor.eyedropperOn || editor.scope.isNotEmpty()
    } else {
        editor.tool == Tool.Point && (editor.pointMulti || editor.single != null)
    }
    // «القائمة» also opens the selection commands; the other tools keep «تم» and «إلغاء» in sight with it.
    // The selection bar, when open, takes the place of the options bar: never two bars above the dock.
    val selectOpen = dock.select && editor.tool == Tool.Select
    val transformOpen = dock.transform && editor.tool == Tool.Select && !selectOpen && (editor.selectedIds.isNotEmpty() || editor.perspCorners != null)
    // The free corners keep «تم» and «إلغاء» in sight when the transform bar is shut (when it is open they are in it).
    val guidesOpen = dock.guides && !selectOpen && !transformOpen
    // The «تحرير الشكل» bar (after the Shaper made a shape) also takes the options bar's place.
    val shapeEditOpen = editor.shapeEditOpen && !selectOpen && !transformOpen && !guidesOpen
    val context = (menuOpen || !optional || busy || editor.perspCorners != null) && !selectOpen && !transformOpen && !guidesOpen && !shapeEditOpen
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.dockKept(context)) { ContextBar(editor, open) }
        Column(Modifier.dockKept(selectOpen)) { SelectBar(editor) }
        Column(Modifier.dockKept(transformOpen)) { TransformBar(editor) }
        Column(Modifier.dockKept(guidesOpen)) { GuidesBar(editor, dock, open) }
        Column(Modifier.dockKept(shapeEditOpen)) { ShapeEditBar(editor) }
        // Compact: the round buttons live in the top bar (see [DockControls]), so this row takes no height.
        // Roomy: one glass capsule (color, undo, redo, the layers button on a narrow screen, the menu) and a round full screen button.
        if (!compact) Row(
            Modifier.fillMaxWidth().padding(start = Dimens.edgeTight, end = Dimens.edgeTight, bottom = Dimens.edgeTight),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            OnDark {
                // The pen's and the knife's buttons join the capsule (never a second bar); it scrolls sideways if they do not fit.
                val toolItems = dockToolItems(editor)
                Row(
                    Modifier.glass(CircleShape, elevation = Dimens.elevation).horizontalScroll(rememberScrollState()).padding(horizontal = Dimens.pad4),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (toolItems != null) DockToolButtons(toolItems)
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
                    if (editor.tool == Tool.Select) SelectBarToggle(editor, dock)
                    TransformBarToggle(editor, dock)
                    Box {
                        IconTap(
                            LucideR.drawable.lucide_ic_grip, stringResource(R.string.dock_menu),
                            onClick = { dock.menuTap(editor) }, active = menuOpen, modifier = Modifier.size(Dimens.touchBar),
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
    if (editor.tool == Tool.Select) SelectBarToggle(editor, dock)
    TransformBarToggle(editor, dock)
    Box {
        IconTap(
            LucideR.drawable.lucide_ic_grip, stringResource(R.string.dock_menu),
            onClick = { dock.menuTap(editor) }, active = dock.menu, modifier = Modifier.size(Dimens.touchBar),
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

/** The buttons of the pen or the knife inside the dock's capsule, then a hairline; same names and command search as a bar's. */
@Composable
private fun DockToolButtons(items: List<ActionList.Item>) {
    val res = LocalContext.current.resources
    Searchable("", items.map { e -> MenuEntry(e.label, e.enabled, e.onClick).also { it.res = e.nameRes; it.args = e.args } })
    for (e in items) {
        val name = if (e.nameRes != null) resText(res, e.nameRes, e.args) else e.label.removePrefix("✓ ")
        val icon = iconOf(e.label)
        IconTap(
            icon, name, onClick = e.onClick, enabled = e.enabled, active = e.label.startsWith("✓ "),
            tint = if (e.label.startsWith("حذف")) Soft.danger else null,
            modifier = if (icon != null) Modifier.size(Dimens.touchBar) else Modifier,
        )
    }
    Box(Modifier.width(Dimens.hairline).height(Dimens.icon).background(Palette.white20))
}
