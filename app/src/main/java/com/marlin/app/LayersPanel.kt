package com.marlin.app

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.Image
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalContentColor
import android.content.res.Resources
import android.graphics.Path as APath
import kotlin.math.roundToInt
import com.composables.icons.lucide.R as LucideR

private enum class PanelTab(val nameRes: Int, val icon: Int) {
    Select(R.string.lyr_tab_select, LucideR.drawable.lucide_ic_mouse_pointer_2),
    Layers(R.string.lyr_tab_layers, LucideR.drawable.lucide_ic_layers),
    Style(R.string.lyr_tab_style, LucideR.drawable.lucide_ic_paintbrush),
    Library(R.string.lyr_tab_library, LucideR.drawable.lucide_ic_library),
}

private val LpRowH: Dp = Dimens.layerRow
private val LpAccent = Palette.layerAccent
private val LpTint = Palette.layerTint

/** The panel is dark glass: its text and icons are white, its faint fills translucent white, its accent the warm orange. */
private val LpInk = Palette.white
private val LpFaint = Palette.white12
private val LpPercents = listOf(100, 75, 50, 25, 10, 0)

/** The entries every row's menu ends with: hide or lock the others, bring everything back (only when needed). */
private fun lpOthersMenu(editor: Editor, keep: Set<Long>): List<MenuEntry> {
    val out = ArrayList<MenuEntry>()
    out.add(MenuEntry("تحديد الموقع") { editor.locateShapes(keep) }.withIcon(LucideR.drawable.lucide_ic_scan_search).shownAs(R.string.lyr_locate))
    // The clip window is the front shape of the selection, so it needs two or more.
    if (editor.selectedIds.size >= 2) {
        out.add(MenuEntry("قناع القص") { editor.clipSelected() }.withIcon(LucideR.drawable.lucide_ic_crop).shownAs(R.string.selm_clip_mask))
        out.add(MenuEntry("دمج") { editor.mergeSelected() }.withIcon(LucideR.drawable.lucide_ic_merge).shownAs(R.string.ctx_build_merge))
        out.add(MenuEntry("عكس الترتيب") { editor.reverseSelected() }.withIcon(LucideR.drawable.lucide_ic_arrow_up_down).shownAs(R.string.lyr_reverse_order))
    }
    if (editor.shapes.any { it.id !in keep && !it.hidden }) {
        out.add(MenuEntry("إخفاء الآخرين") { editor.hideOthers(keep) }.withIcon(LucideR.drawable.lucide_ic_eye_off).shownAs(R.string.lyr_hide_others))
    }
    if (editor.shapes.any { it.id !in keep && !it.locked }) {
        out.add(MenuEntry("قفل الآخرين") { editor.lockOthers(keep) }.withIcon(LucideR.drawable.lucide_ic_lock).shownAs(R.string.lyr_lock_others))
    }
    if (editor.shapes.any { it.hidden }) {
        out.add(MenuEntry("إظهار الكل") { editor.showAll() }.withIcon(LucideR.drawable.lucide_ic_eye).shownAs(R.string.lyr_show_all))
    }
    if (editor.shapes.any { it.locked }) {
        out.add(MenuEntry("فتح الكل") { editor.unlockAll() }.withIcon(LucideR.drawable.lucide_ic_lock_open).shownAs(R.string.lyr_unlock_all))
    }
    return out
}

/** The Arabic key of a shape kind (menu matching); [lpKindRes] is the name shown. */
private fun lpKindName(k: ShapeKind): String = when (k) {
    ShapeKind.Circle -> "دائرة"
    ShapeKind.Square -> "مربع"
    ShapeKind.Line -> "خط"
    ShapeKind.Custom -> "شكل"
}

private fun lpKindRes(k: ShapeKind): Int = when (k) {
    ShapeKind.Circle -> R.string.lyr_kind_circle
    ShapeKind.Square -> R.string.lyr_kind_square
    ShapeKind.Line -> R.string.lyr_kind_line
    ShapeKind.Custom -> R.string.lyr_kind_shape
}

private sealed interface LpRow

/**
 * Search and filter of the layers list (vectorcraft's Search All + Filter): a row stays when its name holds
 * the text, its kind is one ticked and it is in one of the states ticked (a section with nothing ticked
 * takes every row), or when a row inside it stays. It changes neither the document nor the selection.
 */
private data class LpFilter(
    val text: String = "",
    val hidden: Boolean = false,
    val locked: Boolean = false,
    val kinds: Set<ShapeKind> = emptySet(),
) {
    val ticks: Boolean get() = hidden || locked || kinds.isNotEmpty()
    val active: Boolean get() = text.isNotBlank() || ticks

    fun passes(r: Resources, s: Shape): Boolean {
        if (!active) return true
        val name = s.name.ifEmpty { "${r.getString(lpKindRes(s.kind))} ${s.id}" }
        if (text.isNotBlank() && !name.contains(text.trim(), ignoreCase = true)) return false
        if (kinds.isNotEmpty() && s.kind !in kinds) return false
        if ((hidden || locked) && !((hidden && s.hidden) || (locked && s.locked))) return false
        return true
    }

    /** A group's own name counts only for the text, with no kind or state ticked. */
    fun passesGroup(r: Resources, name: String): Boolean =
        active && !ticks && name.ifEmpty { r.getString(R.string.lyr_group) }.contains(text.trim(), ignoreCase = true)
}

private class LpLayer(val layer: Layer, val depth: Int = 0) : LpRow

private class LpGroup(val id: Long, val name: String, val depth: Int, val layerId: Long) : LpRow

private class LpShape(val shape: Shape, val depth: Int) : LpRow

/** [list] is front first. A group is listed where its front member is, with its members under it unless folded. */
private fun lpTree(list: List<Shape>, depth: Int, folded: Set<Long>, out: MutableList<LpRow>, r: Resources, f: LpFilter = LpFilter()) {
    val seen = HashSet<Long>()
    for (s in list) {
        val g = s.groups.getOrNull(depth)
        if (g == null) {
            if (f.passes(r, s)) out.add(LpShape(s, depth))
        } else if (seen.add(g.id)) {
            // Rows that hold others show open while a filter is on.
            val inner = ArrayList<LpRow>()
            if (g.id !in folded || f.active) lpTree(list.filter { it.groups.getOrNull(depth)?.id == g.id }, depth + 1, folded, inner, r, f)
            if (!f.active || inner.isNotEmpty() || f.passesGroup(r, g.name)) {
                out.add(LpGroup(g.id, g.name, depth, s.layer))
                out.addAll(inner)
            }
        }
    }
}

private fun lpOpacity(s: Shape): Int {
    val c = s.appearance?.fills?.firstOrNull()?.color ?: s.appearance?.borders?.firstOrNull()?.color ?: s.color
    return Math.round(((c shr 24) and 0xFFL) / 2.55f)
}

private fun lpIndent(depth: Int): Dp = (minOf(depth, 4) * 10).dp

/**
 * The floating side panel: layers (thumbnails, eye, lock, drag to reorder), style shortcuts and the
 * symbol library. It slides in from the right edge and leaves the canvas usable beside it.
 */
@Composable
fun SidePanel(editor: Editor, visible: Boolean, onClose: () -> Unit, pinned: Boolean = false, title: String = stringResource(R.string.lyr_default_title), reference: Reference? = null, open: (String) -> Unit) {
    var tab by remember { mutableStateOf(PanelTab.Layers) }
    // Folded groups are remembered while the editor screen lives, even with the panel closed.
    var folded by remember { mutableStateOf(emptySet<Long>()) }
    var searching by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf(LpFilter()) }
    val body: @Composable (Modifier) -> Unit = { frame ->
      Column(frame, verticalArrangement = Arrangement.spacedBy(Dimens.pad8)) {
        // The four tabs float above the panel on their own glass capsule, icons only; the name is spoken and shows on a long press.
        Box(Modifier.fillMaxWidth().glass(CircleShape)) {
            CompositionLocalProvider(LocalSoftDark provides true, LocalOnDark provides true, LocalContentColor provides Palette.white) {
                Row(Modifier.fillMaxWidth().padding(Dimens.pad4), horizontalArrangement = Arrangement.spacedBy(Dimens.pad4)) {
                    for (t in PanelTab.values()) {
                        IconTap(t.icon, stringResource(t.nameRes), onClick = { tab = t }, modifier = Modifier.weight(1f), active = tab == t, big = true)
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().weight(1f).glass(RoundedCornerShape(Dimens.radiusPanel), tint = Palette.glassPanel)) {
          CompositionLocalProvider(LocalSoftDark provides true, LocalOnDark provides true, LocalContentColor provides Palette.white) {
            Column(Modifier.fillMaxSize().padding(Dimens.pad8)) {
                // The layers tab carries the title and the close button in its own header line.
                if (tab != PanelTab.Layers) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(tab.nameRes), color = LpInk, fontSize = Dimens.textBody, modifier = Modifier.padding(start = Dimens.pad8).weight(1f))
                        LpIcon(LucideR.drawable.lucide_ic_x, Dimens.icon, LpInk, onClick = onClose)
                    }
                    Box(Modifier.height(Dimens.pad4))
                }
                when (tab) {
                    PanelTab.Layers -> {
                        LpHeader(editor, open, searching, filter, onClose) { on, f ->
                            searching = on
                            filter = f
                        }
                        LpDivider()
                        val allShut = !filter.active && Long.MIN_VALUE in folded
                        if (!filter.active) {
                            LpRootRow(editor, title, allShut) {
                                folded = if (allShut) folded - Long.MIN_VALUE else folded + Long.MIN_VALUE
                            }
                        }
                        if (allShut) {
                            Box(Modifier.weight(1f))
                        } else {
                            LpLayers(editor, folded, { id -> folded = if (id in folded) folded - id else folded + id }, filter, Modifier.weight(1f))
                        }
                        if (reference != null && !filter.active) LpReferenceRow(reference, open)
                        LpDivider()
                        LpOpacityFooter(editor)
                    }
                    PanelTab.Select -> LpSelect(editor, open, Modifier.weight(1f))
                    PanelTab.Style -> LpStyle(editor, open, Modifier.weight(1f))
                    PanelTab.Library -> LpLibrary(editor, open, Modifier.weight(1f))
                }
            }
          }
        }
      }
    }
    if (pinned) {
        // Beside the canvas, not over it: the canvas gives up its width while the panel is open.
        AnimatedVisibility(
            visible = visible,
            enter = expandHorizontally(enterSpring()) + fadeIn(),
            exit = shrinkHorizontally(exitSpring()) + fadeOut(),
        ) {
            body(Modifier.clearOfBars().padding(Dimens.pad8).width(if (LocalCompact.current) Dimens.panelWidthCompact else Dimens.panelWidth).fillMaxHeight())
        }
    } else {
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
            val cap = if (LocalCompact.current) Dimens.panelWidthCompact else Dimens.panelWidthPhone
            val w = if (maxWidth * 0.8f < cap) maxWidth * 0.8f else cap
            AnimatedVisibility(
                visible = visible,
                enter = slideInHorizontally(enterSpring()) { it } + fadeIn(),
                exit = slideOutHorizontally(exitSpring()) { it } + fadeOut(),
            ) {
                body(Modifier.clearOfBars().padding(Dimens.pad8).width(w).fillMaxHeight(0.92f))
            }
        }
    }
}

@Composable
private fun LpIcon(res: Int, size: Dp, tint: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    LpRound(res, size, tint, Color.Unspecified, modifier, onClick)
}

/** A row button: the icon alone, with no ring. A screen reader hears its state too. */
@Composable
private fun LpRound(res: Int, size: Dp, tint: Color, ring: Color, modifier: Modifier, onClick: () -> Unit) {
    LpRoundBase(res, size, tint, ring, modifier, true, onClick)
}

/** [LpRound] that can be switched off: dimmed to 40% and not touchable. */
@Composable
private fun LpRoundBase(res: Int, size: Dp, tint: Color, ring: Color, modifier: Modifier, enabled: Boolean, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.82f else 1f,
        pressSpring(),
        label = "lpPress",
    )
    val state = lpStateName(res)
    Box(
        modifier
            .size(Dimens.touchBig)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.4f
            }
            .semantics { if (state != null) stateDescription = state }
            .clickable(interactionSource = source, indication = null, role = Role.Button, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        // No ring around an icon: the shape of the icon (closed or open lock) carries the state.
        Icon(painterResource(res), contentDescription = lpIconName(res), tint = tint, modifier = Modifier.size(size))
    }
}

/** The state a toggle is in, for screen readers: shape (circle with a check, empty circle, closed or open lock) carries it, not colour alone. */
@Composable
private fun lpStateName(res: Int): String? = when (res) {
    LucideR.drawable.lucide_ic_lock -> stringResource(R.string.layers_locked)
    LucideR.drawable.lucide_ic_lock_open -> stringResource(R.string.layers_unlocked)
    LucideR.drawable.lucide_ic_circle_check -> stringResource(R.string.layers_visible)
    LucideR.drawable.lucide_ic_circle -> stringResource(R.string.layers_hidden)
    else -> null
}

/** What a panel button does, for screen readers; the icon alone says nothing. */
@Composable
private fun lpIconName(res: Int): String? = when (res) {
    LucideR.drawable.lucide_ic_x -> stringResource(R.string.lyr_i_close)
    LucideR.drawable.lucide_ic_search -> stringResource(R.string.lyr_i_search)
    LucideR.drawable.lucide_ic_plus -> stringResource(R.string.lyr_i_add)
    LucideR.drawable.lucide_ic_copy -> stringResource(R.string.layers_duplicate)
    LucideR.drawable.lucide_ic_trash_2 -> stringResource(R.string.layers_delete)
    LucideR.drawable.lucide_ic_list_checks -> stringResource(R.string.lyr_i_filter)
    LucideR.drawable.lucide_ic_eye -> stringResource(R.string.lyr_i_hide)
    LucideR.drawable.lucide_ic_eye_off -> stringResource(R.string.lyr_i_show)
    LucideR.drawable.lucide_ic_circle_check -> stringResource(R.string.lyr_i_hide)
    LucideR.drawable.lucide_ic_circle -> stringResource(R.string.lyr_i_show)
    LucideR.drawable.lucide_ic_chevron_right -> stringResource(R.string.lyr_i_open)
    LucideR.drawable.lucide_ic_chevron_down -> stringResource(R.string.lyr_i_fold)
    LucideR.drawable.lucide_ic_lock -> stringResource(R.string.lyr_i_unlock)
    LucideR.drawable.lucide_ic_lock_open -> stringResource(R.string.lyr_i_lock)
    else -> null
}

/** A hairline between the fixed header or footer and the scrolling list. */
@Composable
private fun LpDivider() {
    Box(Modifier.fillMaxWidth().height(Dimens.hairline).background(LpFaint))
}

/** The footer never scrolls: the opacity of the selected shapes as a slider with its percent. One history step per touch. */
@Composable
private fun LpOpacityFooter(editor: Editor) {
    val targets = editor.selectedShapes
    val has = targets.isNotEmpty()
    val saved = if (has) lpOpacity(targets.first()).toFloat() else 100f
    var live by remember { mutableStateOf<Float?>(null) }
    val shown = Math.round(live ?: saved).toFloat()
    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = Dimens.pad4)
            .alpha(if (has) 1f else 0.4f)
            .semantics(mergeDescendants = true) {
                // A screen reader gets the value and a non-drag way to change it.
                stateDescription = "${shown.toInt()}%"
                progressBarRangeInfo = ProgressBarRangeInfo(shown, 0f..100f, 19)
                setProgress { v ->
                    if (has) editor.setOpacity(v.coerceIn(0f, 100f))
                    has
                }
                if (!has) disabled()
            },
    ) {
        SoftNumberField(
            value = fmt(shown),
            onValueChange = { t -> parseNumber(t)?.let { live = it.coerceIn(0f, 100f) } },
            range = 0f..100f,
            label = { Text(stringResource(R.string.layers_opacity_pct)) },
            onFinished = {
                live?.let { editor.setOpacity(it) }
                live = null
            },
            trackHeight = Dimens.touchBig,
            hollowThumb = true,
        )
        // Nothing selected: the footer shows but does not take touches.
        if (!has) Box(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures { } })
    }
}

@Composable
private fun LpHeader(editor: Editor, open: (String) -> Unit, searching: Boolean, filter: LpFilter, onClose: () -> Unit, onSearch: (Boolean, LpFilter) -> Unit) {
    var menu by remember { mutableStateOf(false) }
    var fmenu by remember { mutableStateOf(false) }
    // The header never scrolls: title on the start side, then the fixed actions (duplicate and delete follow the selection), add, close; narrow buttons leave the title its room.
    val has = editor.selectedIds.isNotEmpty()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(PanelTab.Layers.nameRes), Modifier.weight(1f).padding(start = Dimens.pad8), color = LpInk, fontSize = Dimens.textBody, maxLines = 1)
        LpRoundBase(LucideR.drawable.lucide_ic_copy, Dimens.iconLarge, LpInk, Color.Unspecified, Modifier.size(Dimens.touchNarrow, Dimens.touchBig), has) { editor.duplicateSelected() }
        LpRoundBase(LucideR.drawable.lucide_ic_trash_2, Dimens.iconLarge, LpInk, Color.Unspecified, Modifier.size(Dimens.touchNarrow, Dimens.touchBig), has) { editor.deleteSelected() }
        Box {
            LpIcon(LucideR.drawable.lucide_ic_plus, Dimens.iconLarge, LpInk, Modifier.size(Dimens.touchNarrow, Dimens.touchBig)) { menu = true }
            PopMenu(
                menu,
                listOf(
                    MenuEntry("طبقة جديدة") { editor.addLayer() }.withIcon(LucideR.drawable.lucide_ic_layers).shownAs(R.string.lyr_new_layer),
                    MenuEntry("طبقة فرعية") { editor.addSublayer(editor.currentLayer) }.withIcon(LucideR.drawable.lucide_ic_layers).shownAs(R.string.lyr_sublayer),
                    MenuEntry("تجميع", editor.canGroup) { editor.groupSelected() }.shownAs(R.string.ctx_group),
                    MenuEntry("تسطيح", editor.shapes.any { it.hidden || it.groups.any { g -> g.symbol == 0L } }) { editor.flattenArtwork() }
                        .withIcon(LucideR.drawable.lucide_ic_layers).shownAs(R.string.lyr_flatten),
                ) + addShapeEntries(open),
            ) { menu = false }
        }
        LpIcon(LucideR.drawable.lucide_ic_x, Dimens.icon, LpInk, Modifier.size(Dimens.touchNarrow, Dimens.touchBig), onClick = onClose)
    }
    // Select mode and search sit on a quiet line under the header. Closing the search clears it.
    Row(Modifier.fillMaxWidth().padding(bottom = Dimens.pad4), verticalAlignment = Alignment.CenterVertically) {
        SoftChip(selected = editor.multiSelect, onClick = { editor.toggleMultiSelect() }, label = { Text(stringResource(R.string.lyr_select)) })
        Box(Modifier.weight(1f))
        LpIcon(LucideR.drawable.lucide_ic_search, Dimens.iconLarge, if (searching) LpAccent else LpInk) {
            onSearch(!searching, LpFilter())
        }
    }
    if (searching) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = Dimens.pad4),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.pad4),
        ) {
            SoftField(
                value = filter.text,
                onValueChange = { onSearch(true, filter.copy(text = it)) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Box {
                LpIcon(LucideR.drawable.lucide_ic_list_checks, Dimens.iconLarge, if (filter.ticks) LpAccent else LpInk) { fmenu = true }
                PopMenu(
                    fmenu,
                    listOf(
                        MenuEntry((if (filter.hidden) "✓ " else "") + "مخفي") { onSearch(true, filter.copy(hidden = !filter.hidden)) }.shownAs(R.string.lyr_hidden),
                        MenuEntry((if (filter.locked) "✓ " else "") + "مقفل") { onSearch(true, filter.copy(locked = !filter.locked)) }.shownAs(R.string.lyr_locked),
                    ) + ShapeKind.entries.map { k ->
                        MenuEntry((if (k in filter.kinds) "✓ " else "") + lpKindName(k)) {
                            onSearch(true, filter.copy(kinds = if (k in filter.kinds) filter.kinds - k else filter.kinds + k))
                        }.shownAs(lpKindRes(k))
                    } + MenuEntry("مسح التصفية", filter.active) { onSearch(true, LpFilter()) }.shownAs(R.string.lyr_clear_filter),
                ) { fmenu = false }
            }
        }
    }
}

private fun lpKey(r: LpRow): Any = when (r) {
    is LpLayer -> "L${r.layer.id}"
    is LpGroup -> "G${r.layerId}_${r.id}"
    is LpShape -> r.shape.id
}

/** What a row needs to be dragged: its state and the four gesture callbacks. */
private class LpDragHandlers(
    val dragging: Boolean,
    val offset: Float,
    val onStart: () -> Unit,
    val onDrag: (Float) -> Unit,
    val onEnd: () -> Unit,
    val onCancel: () -> Unit,
)

private fun Modifier.lpLift(d: LpDragHandlers): Modifier = this
    .zIndex(if (d.dragging) 1f else 0f)
    .graphicsLayer {
        translationY = if (d.dragging) d.offset else 0f
        alpha = if (d.dragging) 0.85f else 1f
    }

/** The grip at the end of a layer or group row: drag it over the rows. [content] is the row's menu. */
@Composable
private fun LpGrip(d: LpDragHandlers, ink: Color, content: @Composable () -> Unit) {
    val startNow by rememberUpdatedState(d.onStart)
    val dragNow by rememberUpdatedState(d.onDrag)
    val endNow by rememberUpdatedState(d.onEnd)
    val cancelNow by rememberUpdatedState(d.onCancel)
    Box(
        Modifier
            .size(width = Dimens.touchNarrow, height = Dimens.layerRow)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { startNow() },
                    onDragEnd = { endNow() },
                    onDragCancel = { cancelNow() },
                ) { change, amount ->
                    change.consume()
                    dragNow(amount.y)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(LucideR.drawable.lucide_ic_grip), null, tint = ink.copy(alpha = 0.5f), modifier = Modifier.size(Dimens.iconSmall))
        content()
    }
}

@Composable
private fun LpLayers(editor: Editor, folded: Set<Long>, onFold: (Long) -> Unit, filter: LpFilter, modifier: Modifier) {
    val res = LocalContext.current.resources
    val rows = ArrayList<LpRow>()
    // Top layer first; a layer's fold key is minus its id (group ids are positive).
    // A sublayer sits right below its parent in this order; it is indented, and hidden while an ancestor is folded.
    val byId = editor.layers.associateBy { it.id }
    for (ly in editor.layers.asReversed()) {
        var depth = 0
        var shut = false
        var p = ly.parent
        while (p != 0L && depth < 16) {
            if (-p in folded) shut = true
            depth++
            p = byId[p]?.parent ?: 0L
        }
        if (shut && !filter.active) continue
        val inner = ArrayList<LpRow>()
        if (-ly.id !in folded || filter.active) lpTree(editor.layerShapes(ly.id).asReversed(), 0, folded, inner, res, filter)
        if (!filter.active || inner.isNotEmpty() || filter.passesGroup(res, ly.name)) {
            rows.add(LpLayer(ly, depth))
            rows.addAll(
                if (depth == 0) inner else inner.map { r ->
                    when (r) {
                        is LpShape -> LpShape(r.shape, r.depth + depth)
                        is LpGroup -> LpGroup(r.id, r.name, r.depth + depth, r.layerId)
                        else -> r
                    }
                },
            )
        }
    }
    var dragKey by remember { mutableStateOf<Any?>(null) }
    var dragDy by remember { mutableStateOf(0f) }
    val listState = rememberLazyListState()
    val stepPx = with(LocalDensity.current) { (LpRowH + Dimens.pad4).toPx() }
    // While a row is held near the top or bottom edge, the list scrolls and the row keeps its place under the finger.
    LaunchedEffect(dragKey) {
        if (dragKey == null) return@LaunchedEffect
        while (true) {
            delay(16)
            val info = listState.layoutInfo
            val item = info.visibleItemsInfo.firstOrNull { it.key == dragKey } ?: continue
            val y = item.offset + dragDy
            val edge = stepPx * 0.6f
            val want = when {
                y < info.viewportStartOffset + edge -> -14f
                y + item.size > info.viewportEndOffset - edge -> 14f
                else -> 0f
            }
            if (want != 0f) dragDy += listState.scrollBy(want)
        }
    }
    if (rows.isEmpty()) {
        Text(stringResource(if (filter.active) R.string.lyr_no_results else R.string.lyr_no_shapes), color = LpInk.copy(alpha = 0.7f), fontSize = Dimens.textBody, modifier = modifier.padding(Dimens.pad8))
        return
    }
    val from = if (dragKey == null) -1 else rows.indexOfFirst { lpKey(it) == dragKey }
    val raw = if (from < 0) 0 else from + Math.round(dragDy / stepPx)
    val handlers: (Any) -> LpDragHandlers = { key ->
        LpDragHandlers(
            dragging = dragKey == key,
            offset = dragDy,
            onStart = { dragKey = key; dragDy = 0f },
            onDrag = { dragDy += it },
            onEnd = {
                if (from >= 0) lpDropRow(editor, rows, from, raw)
                dragKey = null
                dragDy = 0f
            },
            onCancel = { dragKey = null; dragDy = 0f },
        )
    }
    LazyColumn(modifier, state = listState, verticalArrangement = Arrangement.spacedBy(Dimens.pad4)) {
        itemsIndexed(rows, key = { _, r -> lpKey(r) }) { i, row ->
            val mark = lpMarkAt(rows, from, raw, i)
            if (row is LpLayer) {
                LpLayerRow(editor, row.layer, row.depth, -row.layer.id in folded, mark, handlers(lpKey(row))) { onFold(-row.layer.id) }
            } else if (row is LpGroup) {
                LpGroupRow(editor, row, row.id in folded, mark, handlers(lpKey(row))) { onFold(row.id) }
            } else if (row is LpShape) {
                val d = handlers(lpKey(row))
                LpShapeRow(
                    editor, row.shape, row.depth, mark,
                    dragging = d.dragging,
                    offset = d.offset,
                    onDragStart = d.onStart,
                    onDrag = d.onDrag,
                    onDragEnd = d.onEnd,
                    onDragCancel = d.onCancel,
                )
            }
        }
    }
}

/** 0 none, 1 line above the row, 2 line below it, 3 box (drop into the group). */
private fun lpMarkAt(rows: List<LpRow>, from: Int, raw: Int, i: Int): Int {
    if (from < 0) return 0
    if (raw < 0 && i == 0) return 1
    if (raw > rows.lastIndex && i == rows.lastIndex) return 2
    val to = raw.coerceIn(0, rows.lastIndex)
    if (i != to || to == from) return 0
    val down = to > from
    return if ((rows[i] is LpGroup || rows[i] is LpLayer) && down) 3 else if (down) 2 else 1
}

private fun lpDropRow(editor: Editor, rows: List<LpRow>, from: Int, raw: Int) {
    when (val src = rows[from]) {
        is LpShape -> lpDropShape(editor, rows, from, raw, src.shape.id)
        is LpGroup -> lpDropGroup(editor, rows, from, raw, src.id)
        is LpLayer -> lpDropLayer(editor, rows, from, raw, src.layer.id)
    }
}

/** A layer dropped on a layer row (going down) nests inside it; anywhere else it lands beside the layer that row belongs to. */
private fun lpDropLayer(editor: Editor, rows: List<LpRow>, from: Int, raw: Int, id: Long) {
    if (raw < 0) {
        editor.moveLayerToEdge(id, true)
        return
    }
    if (raw > rows.lastIndex) {
        editor.moveLayerToEdge(id, false)
        return
    }
    if (raw == from) return
    val down = raw > from
    val t = rows[raw]
    val target = when (t) {
        is LpLayer -> t.layer.id
        is LpGroup -> t.layerId
        is LpShape -> t.shape.layer
    }
    if (t is LpLayer && down) editor.nestLayer(id, target) else editor.placeLayerBeside(id, target, !down)
}

private fun lpDropGroup(editor: Editor, rows: List<LpRow>, from: Int, raw: Int, gid: Long) {
    if (raw < 0) {
        editor.dropGroupRoot(gid, true)
        return
    }
    if (raw > rows.lastIndex) {
        editor.dropGroupRoot(gid, false)
        return
    }
    if (raw == from) return
    val down = raw > from
    when (val t = rows[raw]) {
        is LpLayer -> {
            val at = editor.layers.indexOfFirst { it.id == t.layer.id }
            if (down) {
                editor.dropGroupOnLayer(gid, t.layer.id, true)
            } else if (at >= 0 && at < editor.layers.lastIndex) {
                editor.dropGroupOnLayer(gid, editor.layers[at + 1].id, false)
            } else {
                editor.dropGroupRoot(gid, true)
            }
        }
        is LpGroup -> editor.dropGroup(gid, t.id, true, down)
        is LpShape -> editor.dropGroup(gid, t.shape.id, false, down)
    }
}

private fun lpDropShape(editor: Editor, rows: List<LpRow>, from: Int, raw: Int, id: Long) {
    if (raw < 0) {
        editor.dropLayerRoot(id, true)
        return
    }
    if (raw > rows.lastIndex) {
        editor.dropLayerRoot(id, false)
        return
    }
    if (raw == from) return
    val down = raw > from
    when (val t = rows[raw]) {
        is LpLayer -> {
            val at = editor.layers.indexOfFirst { it.id == t.layer.id }
            if (down) {
                editor.dropOnLayer(id, t.layer.id, true)
            } else if (at >= 0 && at < editor.layers.lastIndex) {
                editor.dropOnLayer(id, editor.layers[at + 1].id, false)
            } else {
                editor.dropLayerRoot(id, true)
            }
        }
        is LpGroup -> editor.dropLayer(id, t.id, true, down)
        is LpShape -> editor.dropLayer(id, t.shape.id, false, down)
    }
}

private fun Modifier.lpMark(mark: Int): Modifier = if (mark == 0) this else drawBehind {
    val t = Dimens.strokeBold.toPx()
    when (mark) {
        1 -> drawRect(LpAccent, Offset(0f, 0f), Size(size.width, t))
        2 -> drawRect(LpAccent, Offset(0f, size.height - t), Size(size.width, t))
        else -> drawRoundRect(LpAccent, style = Stroke(Dimens.strokeMid.toPx()), cornerRadius = CornerRadius(Dimens.radius.toPx()))
    }
}

/** The row's opacity in percent, always shown under its name; touching it lists the values to give these shapes. */
@Composable
private fun LpPercent(editor: Editor, targets: List<Shape>, tint: Color) {
    var menu by remember { mutableStateOf(false) }
    val values = targets.map { lpOpacity(it) }.distinct()
    val free = targets.filter { !it.locked }.map { it.id }
    val figure = if (values.size == 1) "${values[0]}%" else "—"
    val label = stringResource(R.string.layers_opacity)
    Box {
        Box(
            Modifier
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) {
                    if (free.isNotEmpty()) menu = true
                }
                .semantics { contentDescription = "$label $figure" }
                .padding(vertical = Dimens.pad4),
        ) {
            Text(figure, color = tint, fontSize = Dimens.textValue, maxLines = 1)
        }
        PopMenu(menu, LpPercents.map { p -> MenuEntry("$p%") { editor.setOpacityOf(free, p.toFloat()) } }) { menu = false }
    }
}

/** The layer's own opacity, under its name: it multiplies its art's, without changing the shapes. */
@Composable
private fun LpLayerPercent(editor: Editor, layer: Layer, tint: Color) {
    var menu by remember { mutableStateOf(false) }
    val figure = "${Math.round(layer.opacity * 100f)}%"
    val label = stringResource(R.string.layers_opacity)
    Box {
        Box(
            Modifier
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) { menu = true }
                .semantics { contentDescription = "$label $figure" }
                .padding(vertical = Dimens.pad4),
        ) {
            Text(figure, color = tint, fontSize = Dimens.textValue, maxLines = 1)
        }
        PopMenu(menu, LpPercents.map { p -> MenuEntry("$p%") { editor.setLayerOpacity(layer.id, p.toInt()) } }) { menu = false }
    }
}

/** A row's name on one line: a long name ends in an ellipsis and its [tail] (the count) always stays whole. */
@Composable
private fun LpName(name: String, tail: String, ink: Color, weight: FontWeight, dim: Float = 1f) {
    Row(Modifier.fillMaxWidth().alpha(dim)) {
        Text(name, Modifier.weight(1f, fill = false), color = ink, fontWeight = weight, fontSize = Dimens.textBody, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (tail.isNotEmpty()) Text(tail, color = ink, fontWeight = weight, fontSize = Dimens.textBody, maxLines = 1)
    }
}

/** The tracing picture under all layers: touch it to place it, the check hides it. It is never exported. */
@Composable
private fun LpReferenceRow(reference: Reference, open: (String) -> Unit) {
    val image = reference.image ?: return
    val context = LocalContext.current
    // The clearness to return to when the eye is opened again.
    var last by remember { mutableStateOf(40f) }
    val shown = reference.opacity > 0f
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = Dimens.pad4)
            .height(Dimens.layerRow)
            .background(LpFaint, RoundedCornerShape(Dimens.radius))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) { open("image") }
            .padding(horizontal = Dimens.pad8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.pad8),
    ) {
        Image(image, contentDescription = null, modifier = Modifier.size(Dimens.thumbSmall))
        Text(stringResource(R.string.lyr_reference_image), Modifier.weight(1f), color = LpInk, fontSize = Dimens.textBody, maxLines = 1)
        Text("${Math.round(reference.opacity)}%", color = LpInk, fontSize = Dimens.textValue, maxLines = 1)
        LpIcon(
            if (shown) LucideR.drawable.lucide_ic_circle_check else LucideR.drawable.lucide_ic_circle,
            Dimens.icon,
            LpInk,
            Modifier.size(Dimens.touchBig),
        ) {
            if (shown) last = reference.opacity
            reference.place(context, reference.size, reference.x, reference.y, if (shown) 0f else last)
        }
    }
}

/** The row above all layers: the whole drawing under the project's name. Touching it folds the list. */
@Composable
private fun LpRootRow(editor: Editor, title: String, closed: Boolean, onFold: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = Dimens.pad4)
            .height(Dimens.layerRow)
            .background(LpTint, RoundedCornerShape(Dimens.radius))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onFold)
            .padding(horizontal = Dimens.pad4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.pad4),
    ) {
        LpIcon(
            if (closed) LucideR.drawable.lucide_ic_chevron_right else LucideR.drawable.lucide_ic_chevron_down,
            Dimens.iconSmall,
            LpInk,
            Modifier.size(Dimens.touchBig),
            onFold,
        )
        LpGroupThumb(editor.shapes, Dimens.thumbSmall)
        Text(title, Modifier.weight(1f), color = LpInk, fontWeight = FontWeight.Bold, fontSize = Dimens.textBody, maxLines = 1)
    }
}

@Composable
private fun LpThumb(s: Shape) {
    Canvas(Modifier.size(Dimens.thumb).background(LpFaint, RoundedCornerShape(Dimens.radius))) {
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

/** A group's thumbnail: its visible shapes (all of them if every one is hidden) drawn together in one box. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LpLayerRow(editor: Editor, layer: Layer, depth: Int, closed: Boolean, mark: Int, drag: LpDragHandlers, onFold: () -> Unit) {
    val members = editor.layerShapes(layer.id)
    val hidden = editor.layerHidden(layer)
    val locked = editor.layerLocked(layer)
    val current = editor.currentLayer == layer.id
    val chosen = members.isNotEmpty() && members.all { it.id in editor.selectedIds }
    var menu by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var colorMenu by remember { mutableStateOf(false) }
    val bg by animateColorAsState(if (chosen) LpAccent else if (current) LpTint else LpFaint, label = "lpLayerBg")
    // Dark text only on the chosen accent fill; white on the glass and on the soft tint of the current layer.
    val onLight = chosen
    val ink = if (onLight) Soft.ink else LpInk
    Row(
        Modifier
            .lpLift(drag)
            .fillMaxWidth()
            .height(Dimens.layerRow)
            .padding(start = lpIndent(depth))
            .background(bg, RoundedCornerShape(Dimens.radius))
            .lpMark(mark)
            .semantics { selected = chosen }
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onLongClick = { menu = true },
            ) { editor.chooseLayer(layer.id) }
            .padding(horizontal = Dimens.pad4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.pad4),
    ) {
        LpIcon(
            if (closed) LucideR.drawable.lucide_ic_chevron_right else LucideR.drawable.lucide_ic_chevron_down,
            Dimens.iconSmall,
            ink,
            Modifier.size(Dimens.touchNarrow, Dimens.touchBig),
            onFold,
        )
        LpGroupThumb(editor.layerTreeShapes(layer.id), Dimens.thumbSmall)
        if (layer.color != 0) Box(Modifier.size(Dimens.pad8).background(Color(layer.color), RoundedCornerShape(Dimens.pad4)))
        val masked = editor.activeMasks()[layer.id] != null
        if (masked) Icon(painterResource(LucideR.drawable.lucide_ic_venetian_mask), stringResource(R.string.lyr_clip_mask_desc), tint = ink, modifier = Modifier.size(Dimens.iconSmall))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            LpName(layer.name, " (${members.size})", ink, FontWeight.Bold)
            LpLayerPercent(editor, layer, ink)
        }
        val lockInk = if (onLight) Soft.ink else if (locked) LpAccent else LpInk.copy(alpha = 0.7f)
        LpRound(
            if (locked) LucideR.drawable.lucide_ic_lock else LucideR.drawable.lucide_ic_lock_open,
            Dimens.iconSmall,
            lockInk,
            lockInk,
            Modifier.size(Dimens.touchNarrow, Dimens.touchBig),
        ) { editor.toggleLayerLocked(layer.id) }
        LpRound(
            if (hidden) LucideR.drawable.lucide_ic_circle else LucideR.drawable.lucide_ic_circle_check,
            Dimens.icon,
            ink,
            Color.Unspecified,
            Modifier.size(Dimens.touchNarrow, Dimens.touchBig),
        ) { editor.toggleLayerHidden(layer.id) }
        // The grip drags the layer (onto another layer row to nest it). Long press opens the menu.
        LpGrip(drag, ink) {
            PopMenu(
                colorMenu,
                LAYER_COLORS.map { (name, c) ->
                    MenuEntry((if (layer.color == c) "✓ " else "") + name) { editor.setLayerColor(layer.id, c) }
                },
            ) { colorMenu = false }
            PopMenu(
                menu,
                listOf(
                    MenuEntry("تسمية") { renaming = true }.shownAs(R.string.selm_rename),
                    MenuEntry("تكرار الطبقة") { editor.duplicateLayer(layer.id) }.shownAs(R.string.lyr_duplicate_layer),
                    MenuEntry("لون الطبقة") { colorMenu = true }.shownAs(R.string.lyr_layer_color),
                    MenuEntry("طبقة فرعية جديدة") { editor.addSublayer(layer.id) }.withIcon(LucideR.drawable.lucide_ic_layers).shownAs(R.string.lyr_new_sublayer),
                    MenuEntry("تحديد الأشكال", editor.layerTreeShapes(layer.id).isNotEmpty()) { editor.selectLayerShapes(layer.id) }.shownAs(R.string.lyr_select_shapes),
                    MenuEntry("نقل التحديد إلى هنا", editor.selectedIds.isNotEmpty()) { editor.moveSelectedToLayer(layer.id) }.shownAs(R.string.lyr_move_here),
                    MenuEntry("رفع الطبقة", editor.canMoveLayer(layer.id, true)) { editor.moveLayerOrder(layer.id, true) }.shownAs(R.string.lyr_raise_layer),
                    MenuEntry("خفض الطبقة", editor.canMoveLayer(layer.id, false)) { editor.moveLayerOrder(layer.id, false) }.shownAs(R.string.lyr_lower_layer),
                    MenuEntry("إخراج من الطبقة الأب", layer.parent != 0L) { editor.unnestLayer(layer.id) }.shownAs(R.string.lyr_unnest),
                    MenuEntry(if (masked) "إلغاء قناع الطبقة" else "قناع من الشكل العلوي", masked || editor.layerTreeShapes(layer.id).size > 1) { editor.toggleLayerMask(layer.id) }
                        .withIcon(LucideR.drawable.lucide_ic_venetian_mask).shownAs(if (masked) R.string.lyr_layer_unmask else R.string.lyr_mask_from_top),
                    MenuEntry(if (layer.id in editor.outlineLayers) "✓ مخطط الطبقة" else "مخطط الطبقة") { editor.toggleLayerOutline(layer.id) }
                        .withIcon(LucideR.drawable.lucide_ic_pen_tool).shownAs(R.string.lyr_outline_layer),
                    MenuEntry("إلغاء كل المخططات", editor.outlineLayers.isNotEmpty()) { editor.clearLayerOutlines() }
                        .withIcon(LucideR.drawable.lucide_ic_eye).shownAs(R.string.lyr_clear_outlines),
                    MenuEntry("حذف الطبقة", editor.layers.size > 1) { editor.deleteLayer(layer.id) }.shownAs(R.string.lyr_delete_layer),
                ),
            ) { menu = false }
        }
    }
    if (renaming) {
        RenameDialog(
            initial = layer.name,
            onOk = { text ->
                renaming = false
                editor.renameLayer(layer.id, text)
            },
            onCancel = { renaming = false },
        )
    }
}

@Composable
private fun LpGroupThumb(members: List<Shape>, side: Dp = Dimens.thumb) {
    val shown = members.filter { !it.hidden }.ifEmpty { members }
    Canvas(Modifier.size(side).background(Soft.surface, RoundedCornerShape(Dimens.radius))) {
        if (shown.isEmpty()) return@Canvas
        val all = android.graphics.RectF(shown[0].box)
        for (m in shown.drop(1)) all.union(m.box)
        val w = maxOf(all.width(), 1f)
        val h = maxOf(all.height(), 1f)
        val k = minOf(size.width * 0.72f / w, size.height * 0.72f / h)
        drawIntoCanvas { c ->
            val mx = android.graphics.Matrix()
            mx.postTranslate(-all.centerX(), -all.centerY())
            mx.postScale(k, k)
            mx.postTranslate(size.width / 2f, size.height / 2f)
            for (m in shown) {
                val p = APath(m.path)
                p.transform(mx)
                val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
                paint.color = m.color.toInt()
                if (m.style != PaintStyle.Fill) {
                    paint.style = android.graphics.Paint.Style.STROKE
                    paint.strokeWidth = 2.5f
                }
                c.nativeCanvas.drawPath(p, paint)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LpGroupRow(editor: Editor, row: LpGroup, closed: Boolean, mark: Int, drag: LpDragHandlers, onFold: () -> Unit) {
    val members = editor.groupMembers(row.id)
    val allHidden = members.isNotEmpty() && members.all { it.hidden }
    val allLocked = members.isNotEmpty() && members.all { it.locked }
    val chosen = members.isNotEmpty() && members.all { it.id in editor.selectedIds }
    val holds = members.any { it.id in editor.selectedIds }
    var menu by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    val bg by animateColorAsState(if (chosen) LpAccent else if (holds) LpTint else LpFaint, label = "lpGroupBg")
    val onLight = chosen
    val ink = if (onLight) Soft.ink else LpInk
    Row(
        Modifier
            .lpLift(drag)
            .fillMaxWidth()
            .height(Dimens.layerRow)
            .padding(start = lpIndent(row.depth))
            .background(bg, RoundedCornerShape(Dimens.radius))
            .lpMark(mark)
            .semantics { selected = chosen }
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onLongClick = { menu = true },
            ) { editor.selectGroup(row.id) }
            .padding(horizontal = Dimens.pad4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.pad4),
    ) {
        LpIcon(
            if (closed) LucideR.drawable.lucide_ic_chevron_right else LucideR.drawable.lucide_ic_chevron_down,
            Dimens.iconSmall,
            ink,
            Modifier.size(Dimens.touchBig),
            onFold,
        )
        if (members.isEmpty()) {
            Icon(painterResource(LucideR.drawable.lucide_ic_layers_2), null, tint = if (onLight) Soft.ink else LpAccent, modifier = Modifier.size(Dimens.iconSmall))
        } else {
            LpGroupThumb(members)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            LpName(row.name.ifEmpty { stringResource(R.string.lyr_group) }, " (${members.size})", ink, FontWeight.Bold)
            LpPercent(editor, members, ink)
        }
        val lockInk = if (onLight) Soft.ink else if (allLocked) LpAccent else LpInk.copy(alpha = 0.7f)
        LpRound(
            if (allLocked) LucideR.drawable.lucide_ic_lock else LucideR.drawable.lucide_ic_lock_open,
            Dimens.iconSmall,
            lockInk,
            lockInk,
            Modifier.size(Dimens.touchBig),
        ) { editor.toggleGroupLocked(row.id) }
        LpRound(
            if (allHidden) LucideR.drawable.lucide_ic_circle else LucideR.drawable.lucide_ic_circle_check,
            Dimens.icon,
            ink,
            Color.Unspecified,
            Modifier.size(Dimens.touchBig),
        ) { editor.toggleGroupHidden(row.id) }
        // The grip drags the whole group. Long press opens the menu.
        LpGrip(drag, ink) {
            PopMenu(
                menu,
                listOf(
                    MenuEntry("تسمية") { renaming = true }.shownAs(R.string.selm_rename),
                    MenuEntry("تكرار") { editor.duplicateGroupById(row.id) }.shownAs(R.string.layers_duplicate),
                    MenuEntry("فك التجميع") { editor.ungroupById(row.id) }.shownAs(R.string.ctx_ungroup),
                    MenuEntry("عزل") { editor.enterGroupById(row.id) }.withIcon(LucideR.drawable.lucide_ic_log_in).shownAs(R.string.lyr_isolate),
                    MenuEntry("حذف") { editor.deleteGroupById(row.id) }.shownAs(R.string.layers_delete),
                ) + lpOthersMenu(editor, members.map { it.id }.toSet()),
            ) { menu = false }
        }
    }
    if (renaming) {
        RenameDialog(
            initial = row.name,
            onOk = { text ->
                renaming = false
                editor.renameGroupById(row.id, text)
            },
            onCancel = { renaming = false },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LpShapeRow(
    editor: Editor,
    s: Shape,
    depth: Int,
    mark: Int,
    dragging: Boolean,
    offset: Float,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
) {
    val chosen = s.id in editor.selectedIds
    val bg by animateColorAsState(if (chosen) LpAccent else Color.Transparent, label = "lpRowBg")
    val ink = if (chosen) Soft.ink else LpInk
    val startNow by rememberUpdatedState(onDragStart)
    val dragNow by rememberUpdatedState(onDrag)
    val endNow by rememberUpdatedState(onDragEnd)
    val cancelNow by rememberUpdatedState(onDragCancel)
    var menu by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    Row(
        Modifier
            .zIndex(if (dragging) 1f else 0f)
            .graphicsLayer {
                translationY = if (dragging) offset else 0f
                alpha = if (dragging) 0.85f else 1f
            }
            .fillMaxWidth()
            .height(LpRowH)
            .padding(start = lpIndent(depth))
            .background(bg, RoundedCornerShape(Dimens.radius))
            .lpMark(mark)
            .semantics { selected = chosen }
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onLongClick = { menu = true },
            ) { editor.selectLayer(s.id) }
            .padding(horizontal = Dimens.pad4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.pad4),
    ) {
        Box(Modifier.alpha(if (s.hidden) 0.4f else 1f)) { LpThumb(s) }
        if (editor.layers.any { it.mask == s.id }) Icon(painterResource(LucideR.drawable.lucide_ic_venetian_mask), stringResource(R.string.lyr_mask_desc), tint = ink, modifier = Modifier.size(Dimens.iconSmall))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            LpName(s.name.ifEmpty { "${stringResource(lpKindRes(s.kind))} ${s.id}" }, "", ink, if (chosen) FontWeight.Bold else FontWeight.Normal, if (s.hidden) 0.5f else 1f)
            LpPercent(editor, listOf(s), ink)
        }
        val lockInk = if (chosen) Soft.ink else if (s.locked) LpAccent else LpInk.copy(alpha = 0.7f)
        LpRound(
            if (s.locked) LucideR.drawable.lucide_ic_lock else LucideR.drawable.lucide_ic_lock_open,
            Dimens.iconSmall,
            lockInk,
            lockInk,
            Modifier.size(Dimens.touchBig),
        ) { editor.toggleLocked(s.id) }
        LpRound(
            if (s.hidden) LucideR.drawable.lucide_ic_circle else LucideR.drawable.lucide_ic_circle_check,
            Dimens.icon,
            ink,
            Color.Unspecified,
            Modifier.size(Dimens.touchBig),
        ) { editor.toggleHidden(s.id) }
        // The grip: drag it over the rows. Dropping on a group row enters it; dropping beside a row outside it leaves.
        Box(
            Modifier
                .size(width = Dimens.iconLarge, height = LpRowH)
                .pointerInput(s.id) {
                    detectDragGestures(
                        onDragStart = { startNow() },
                        onDragEnd = { endNow() },
                        onDragCancel = { cancelNow() },
                    ) { change, amount ->
                        change.consume()
                        dragNow(amount.y)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(LucideR.drawable.lucide_ic_grip), null, tint = ink.copy(alpha = 0.5f), modifier = Modifier.size(Dimens.iconSmall))
            PopMenu(
                menu,
                listOf(
                    MenuEntry("تسمية") { renaming = true }.shownAs(R.string.selm_rename),
                    MenuEntry("تكرار") { editor.duplicateShapeById(s.id) }.shownAs(R.string.layers_duplicate),
                    MenuEntry("حذف") { editor.deleteShapeById(s.id) }.shownAs(R.string.layers_delete),
                ) + (if (s.groups.isEmpty()) emptyList() else listOf(MenuEntry("عزل") { editor.enterGroupById(s.groups.last().id) }.withIcon(LucideR.drawable.lucide_ic_log_in).shownAs(R.string.lyr_isolate))) +
                    lpOthersMenu(editor, setOf(s.id)),
            ) { menu = false }
        }
    }
    if (renaming) {
        RenameDialog(
            initial = s.name,
            title = stringResource(R.string.dlg_layer_name),
            onOk = { text ->
                renaming = false
                editor.renameShape(s.id, text)
            },
            onCancel = { renaming = false },
        )
    }
}

@Composable
private fun LpAction(res: Int, label: String, enabled: Boolean, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.96f else 1f,
        pressSpring(),
        label = "lpAction",
    )
    val ink = if (enabled) LpInk else LpInk.copy(alpha = 0.6f)
    Row(
        Modifier
            .fillMaxWidth()
            .height(Dimens.layerRow)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .background(LpFaint, RoundedCornerShape(Dimens.radius))
            .clickable(interactionSource = source, indication = null, role = Role.Button) { if (enabled) onClick() }
            .padding(horizontal = Dimens.pad8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.pad8),
    ) {
        Icon(painterResource(res), null, tint = if (enabled) LpAccent else ink, modifier = Modifier.size(Dimens.icon))
        Text(label, color = ink, fontSize = Dimens.textBody)
    }
}

@Composable
private fun LpNumber(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier) {
    SoftField(
        value = value,
        onValueChange = onChange,
        modifier = modifier,
        label = { Text(label) },
        singleLine = true,
        isError = value.isNotEmpty() && parseNumber(value) == null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    )
}

@Composable
private fun LpSelect(editor: Editor, open: (String) -> Unit, modifier: Modifier) {
    val has = editor.selectedIds.isNotEmpty()
    val b = editor.selectionBounds()
    val badValues = stringResource(R.string.lyr_bad_values)
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Dimens.pad8)) {
        if (b == null) {
            Text(stringResource(R.string.lyr_pick_for_size), color = LpInk.copy(alpha = 0.7f), fontSize = Dimens.textRead, modifier = Modifier.padding(Dimens.pad4))
        } else {
            Text(stringResource(R.string.lyr_n_selected, editor.selectedIds.size), color = LpInk, fontSize = Dimens.textBody, modifier = Modifier.padding(horizontal = Dimens.pad4))
            // The fields follow the selection whenever it moves or changes size.
            val key = listOf(b.left, b.top, b.width(), b.height())
            var x by remember(key) { mutableStateOf(fmt(b.left)) }
            var y by remember(key) { mutableStateOf(fmt(b.top)) }
            var w by remember(key) { mutableStateOf(fmt(b.width())) }
            var h by remember(key) { mutableStateOf(fmt(b.height())) }
            var lock by remember { mutableStateOf(true) }
            val ratio = if (b.width() > 0f && b.height() > 0f) b.height() / b.width() else 1f
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.pad8)) {
                LpNumber(stringResource(R.string.lyr_x), x, { x = it }, Modifier.weight(1f))
                LpNumber(stringResource(R.string.lyr_y), y, { y = it }, Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.pad8)) {
                LpNumber(stringResource(R.string.lyr_width), w, { t ->
                    w = t
                    if (lock) parseNumber(t)?.let { v -> h = fmt(v * ratio) }
                }, Modifier.weight(1f))
                LpNumber(stringResource(R.string.lyr_height), h, { t ->
                    h = t
                    if (lock) parseNumber(t)?.let { v -> if (ratio > 0f) w = fmt(v / ratio) }
                }, Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SoftChip(selected = lock, onClick = { lock = !lock }, label = { Text(stringResource(R.string.lyr_lock_ratio)) })
                Box(Modifier.weight(1f))
                SoftChip(
                    selected = false,
                    onClick = {
                        // A field left as shown keeps the exact value, not its rounded text.
                        val texts = listOf(x, y, w, h)
                        val shown = listOf(fmt(b.left), fmt(b.top), fmt(b.width()), fmt(b.height()))
                        val nums = texts.mapIndexed { i, t -> if (t == shown[i]) null else parseNumber(t) }
                        if (texts.indices.any { texts[it] != shown[it] && nums[it] == null }) {
                            editor.message = badValues
                        } else {
                            editor.setSelectionBox(nums[0], nums[1], nums[2], nums[3])
                        }
                    },
                    label = { Text(stringResource(R.string.lyr_apply)) },
                )
            }
            var angle by remember { mutableStateOf("90") }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.pad8), verticalAlignment = Alignment.Bottom) {
                LpNumber(stringResource(R.string.lyr_rotate_angle), angle, { angle = it }, Modifier.weight(1f))
                SoftChip(
                    selected = false,
                    onClick = {
                        val a = parseNumber(angle)
                        if (a == null) editor.message = badValues else editor.rotateSelected(a)
                    },
                    label = { Text(stringResource(R.string.selm_rotate)) },
                )
            }
        }
        LpAction(LucideR.drawable.lucide_ic_scaling, stringResource(R.string.dlg_pos_size), editor.single != null) { open("box") }
        LpAction(LucideR.drawable.lucide_ic_flip_horizontal, stringResource(R.string.ctx_flip_h), has) { editor.flipSelected(true) }
        LpAction(LucideR.drawable.lucide_ic_flip_vertical, stringResource(R.string.ctx_flip_v), has) { editor.flipSelected(false) }
        LpAction(LucideR.drawable.lucide_ic_scaling, stringResource(R.string.selm_transform_each), has) { open("each") }
        LpAction(LucideR.drawable.lucide_ic_copy, stringResource(R.string.layers_duplicate), has) { editor.duplicateSelected() }
        LpAction(LucideR.drawable.lucide_ic_trash_2, stringResource(R.string.layers_delete), has) { editor.deleteSelected() }
    }
}

@Composable
private fun LpStyle(editor: Editor, open: (String) -> Unit, modifier: Modifier) {
    val has = editor.selectedIds.isNotEmpty()
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Dimens.pad8)) {
        if (!has) {
            Text(stringResource(R.string.lyr_pick_for_style), color = LpInk.copy(alpha = 0.7f), fontSize = Dimens.textRead, modifier = Modifier.padding(Dimens.pad4))
        }
        LpAction(LucideR.drawable.lucide_ic_swatch_book, stringResource(R.string.selm_appearance), has) { open("appearance") }
        LpAction(LucideR.drawable.lucide_ic_palette, stringResource(R.string.lyr_color_the), has) { open("color") }
        LpAction(LucideR.drawable.lucide_ic_sparkles, stringResource(R.string.selm_shadow_glow), has) { open("shadow") }
        LpAction(LucideR.drawable.lucide_ic_layers_2, stringResource(R.string.lyr_mix), has) { open("mix") }
        LpAction(LucideR.drawable.lucide_ic_wand_sparkles, stringResource(R.string.lyr_recolor), has) { open("recolor") }
        LpAction(LucideR.drawable.lucide_ic_move_horizontal, stringResource(R.string.selm_var_width), has) { open("varwidth") }
        LpAction(LucideR.drawable.lucide_ic_move_right, stringResource(R.string.arrow_title), has) { open("arrows") }
    }
}

@Composable
private fun LpLibrary(editor: Editor, open: (String) -> Unit, modifier: Modifier) {
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Dimens.pad8)) {
        if (editor.symbols.isEmpty()) {
            Text(
                stringResource(R.string.lyr_no_symbols),
                color = LpInk.copy(alpha = 0.7f),
                fontSize = Dimens.textRead,
                modifier = Modifier.padding(Dimens.pad4),
            )
        }
        for (d in editor.symbols) {
            LpAction(LucideR.drawable.lucide_ic_library, d.name, true) { editor.insertSymbol(d.id) }
        }
        LpAction(LucideR.drawable.lucide_ic_library, stringResource(R.string.lyr_manage_symbols, editor.symbols.size), true) { open("symbols") }
    }
}
