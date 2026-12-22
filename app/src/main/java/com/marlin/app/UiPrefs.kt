package com.marlin.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

private const val UI_PREFS = "marlin_ui"

/** The tool groups of the side rail that «تخصيص الشريط» can hide; «تحديد» always shows. */
val QUICK_TOOLS = listOf("أشكال", "قلم", "بناء", "قياس", "لوحة")

/** Which parts of the screen show. Kept on the device, not in the project. */
object UiPrefs {
    var railOn by mutableStateOf(true)
        private set
    var slidersOn by mutableStateOf(false)
        private set
    var hiddenQuick by mutableStateOf<Set<String>>(emptySet())
        private set

    /** Hides the status and navigation bars, from the moment the app opens. */
    var fullOn by mutableStateOf(false)
        private set

    /** A loupe floats above the finger while it drags a point, a handle or the pen. */
    var loupeOn by mutableStateOf(true)
        private set

    /** Remembered between sessions: builder gap size, Live Paint edge width, export file name and free PNG size. */
    var gapSize = 0f
        private set
    var lpWidth = 4f
        private set
    var exportName = "Marlin-logo"
        private set
    var exportCustom = ""
        private set

    /** Builder options: straight stroke, merge color from the swatches, instant apply. */
    var buildStraight = false
        private set
    var buildSwatch = true
        private set
    var buildInstant = false
        private set

    /** More builder options: an open filled path counts as closed, how the piece under the finger is marked, and the mark's color (null = automatic). */
    var buildOpenClosed = true
        private set
    var buildMark = BuildMark.Shade
        private set
    var buildMarkColor: Long? = null
        private set

    /** The dot grid of «بورد»: its shape and the angle it is turned by. */
    var gridKind = GridKind.Square
        private set
    var gridAngle = 0f
        private set
    var gridColor: Long? = null
        private set
    var boardCorner = 0
    var canvasColor = CANVAS_WHITE
        private set
    var boardCut = BOARD_CUT_DEFAULT
        private set
    /** A result whose area / perimeter is under this counts as a hair-thin leftover (see [isSliver]). */
    var sliverLimit = SLIVER_LIMIT_DEFAULT
        private set
    /** New shapes are drawn as a border only (no fill), with this border width. */
    var newOutline by mutableStateOf(true)
        private set
    var newBorderWidth by mutableStateOf(STROKE_WIDTH)
        private set
    private var loaded = false
    private var app: Context? = null

    fun load(ctx: Context) {
        if (loaded) return
        loaded = true
        app = ctx.applicationContext
        val p = ctx.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE)
        railOn = p.getBoolean("rail", true)
        slidersOn = p.getBoolean("sliders", false)
        loupeOn = p.getBoolean("loupe", true)
        fullOn = p.getBoolean("fullScreen", false)
        hiddenQuick = (p.getString("hiddenGroups", "") ?: "").split("|").filter { it in QUICK_TOOLS }.toSet()
        gapSize = p.getFloat("gap", 0f)
        lpWidth = p.getFloat("lpWidth", 4f)
        exportName = p.getString("exportName", "Marlin-logo") ?: "Marlin-logo"
        exportCustom = p.getString("exportCustom", "") ?: ""
        buildStraight = p.getBoolean("buildStraight", false)
        buildSwatch = p.getBoolean("buildSwatch", true)
        buildInstant = p.getBoolean("buildInstant", false)
        buildOpenClosed = p.getBoolean("buildOpenClosed", true)
        buildMark = BuildMark.entries.firstOrNull { it.name == p.getString("buildMark", "") } ?: BuildMark.Shade
        buildMarkColor = if (p.contains("buildMarkColor")) p.getLong("buildMarkColor", 0L) else null
        NewShapeColor.value = p.getLong("shapeColorInk", SHAPE_COLOR_INITIAL)
        newOutline = p.getBoolean("newOutline", true)
        newBorderWidth = p.getFloat("newBorderWidth", STROKE_WIDTH).coerceIn(0.5f, 200f)
        gridKind = GridKind.entries.firstOrNull { it.name == p.getString("gridKind", "") } ?: GridKind.Square
        gridAngle = p.getFloat("gridAngle", 0f)
        gridColor = if (p.contains("gridColor")) p.getLong("gridColor", 0L) else null
        boardCorner = p.getInt("boardCorner", 0)
        canvasColor = p.getLong("canvasColor", CANVAS_WHITE)
        boardCut = p.getFloat("boardCut", BOARD_CUT_DEFAULT)
        sliverLimit = p.getFloat("sliverLimit", SLIVER_LIMIT_DEFAULT).coerceIn(SLIVER_LIMIT_MIN, SLIVER_LIMIT_MAX)
    }

    /** The sliver limit, kept for the next session. */
    fun keepSliver(ctx: Context, limit: Float) {
        val v = limit.coerceIn(SLIVER_LIMIT_MIN, SLIVER_LIMIT_MAX)
        if (v == sliverLimit) return
        sliverLimit = v
        ctx.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE).edit().putFloat("sliverLimit", v).apply()
    }

    fun keepGrid(ctx: Context, kind: GridKind, angle: Float) {
        if (kind == gridKind && angle == gridAngle) return
        gridKind = kind
        gridAngle = angle
        ctx.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE).edit()
            .putString("gridKind", kind.name)
            .putFloat("gridAngle", angle)
            .apply()
    }

    /** The board color, kept for the next session. */
    fun keepCanvasColor(ctx: Context, color: Long) {
        if (color == canvasColor) return
        canvasColor = color
        ctx.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE).edit().putLong("canvasColor", color).apply()
    }

    /** The corner style of «بورد», its cut and the dot color, kept for the next session. */
    fun keepBoardLook(ctx: Context, style: Int, cut: Float, color: Long?) {
        if (style == boardCorner && cut == boardCut && color == gridColor) return
        boardCorner = style
        boardCut = cut
        gridColor = color
        val edit = ctx.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE).edit()
            .putInt("boardCorner", style)
            .putFloat("boardCut", cut)
        if (color == null) edit.remove("gridColor") else edit.putLong("gridColor", color)
        edit.apply()
    }

    /** The color new shapes get, kept for the next session. */
    fun keepShapeColor(color: Long) {
        NewShapeColor.value = color
        app?.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE)?.edit()?.putLong("shapeColorInk", color)?.apply()
    }

    /** Whether new shapes are border-only, and the border width they get, kept for the next session. */
    fun keepNewLook(outline: Boolean, width: Float) {
        val w = width.coerceIn(0.5f, 200f)
        newOutline = outline
        newBorderWidth = w
        app?.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("newOutline", outline)
            ?.putFloat("newBorderWidth", w)
            ?.apply()
    }

    fun keepToolSizes(ctx: Context, gap: Float, edge: Float) {
        if (gap == gapSize && edge == lpWidth) return
        gapSize = gap
        lpWidth = edge
        ctx.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE).edit()
            .putFloat("gap", gap)
            .putFloat("lpWidth", edge)
            .apply()
    }

    fun keepBuilder(
        ctx: Context,
        straight: Boolean,
        swatch: Boolean,
        instant: Boolean,
        openClosed: Boolean,
        mark: BuildMark,
        markColor: Long?,
    ) {
        if (straight == buildStraight && swatch == buildSwatch && instant == buildInstant &&
            openClosed == buildOpenClosed && mark == buildMark && markColor == buildMarkColor
        ) return
        buildStraight = straight
        buildSwatch = swatch
        buildInstant = instant
        buildOpenClosed = openClosed
        buildMark = mark
        buildMarkColor = markColor
        val edit = ctx.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("buildStraight", straight)
            .putBoolean("buildSwatch", swatch)
            .putBoolean("buildInstant", instant)
            .putBoolean("buildOpenClosed", openClosed)
            .putString("buildMark", mark.name)
        if (markColor == null) edit.remove("buildMarkColor") else edit.putLong("buildMarkColor", markColor)
        edit.apply()
    }

    fun keepExport(ctx: Context, name: String, custom: String) {
        exportName = name
        exportCustom = custom
        ctx.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE).edit()
            .putString("exportName", name)
            .putString("exportCustom", custom)
            .apply()
    }

    private fun save(ctx: Context) {
        ctx.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("rail", railOn)
            .putBoolean("sliders", slidersOn)
            .putBoolean("loupe", loupeOn)
            .putBoolean("fullScreen", fullOn)
            .putString("hiddenGroups", hiddenQuick.joinToString("|"))
            .apply()
    }

    fun toggleRail(ctx: Context) {
        railOn = !railOn
        save(ctx)
    }

    fun toggleSliders(ctx: Context) {
        slidersOn = !slidersOn
        save(ctx)
    }

    fun toggleLoupe(ctx: Context) {
        loupeOn = !loupeOn
        save(ctx)
    }

    fun toggleFull(ctx: Context) {
        fullOn = !fullOn
        save(ctx)
    }

    fun toggleQuick(ctx: Context, label: String) {
        hiddenQuick = if (label in hiddenQuick) hiddenQuick - label else hiddenQuick + label
        save(ctx)
    }

    fun reset(ctx: Context) {
        railOn = true
        slidersOn = true
        hiddenQuick = emptySet()
        save(ctx)
    }
}
