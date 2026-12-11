package com.marlin.app

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Every size of the interface in one place: touch, icons, rows, gaps and text. Change a number here, not in the files. */
object Dimens {
    /** Smallest touch side of a button or a field. */
    val touch: Dp = 40.dp

    /** A big touch side: a bar button that must be easy to hit. */
    val touchBig: Dp = 48.dp

    /** Icon sizes: small (chevrons), inline, standard, and panel header. */
    val iconSmall: Dp = 16.dp
    val iconInline: Dp = 17.dp
    val icon: Dp = 20.dp
    val iconLarge: Dp = 22.dp

    /** Corner radius of a floating bar (the shortcuts bar). */
    val radiusBar: Dp = 20.dp

    /** A narrow touch width for the small toggles of a layer row (their height stays [touch]). */
    val touchNarrow: Dp = 32.dp

    /** Thumbnails of the layer rows (standard and small) and the corner radii of rows and thumbnails. */
    val thumb: Dp = 32.dp
    val thumbSmall: Dp = 28.dp
    val radiusRow: Dp = 16.dp
    val radiusThumb: Dp = 12.dp

    /** The layers panel: its corner radius, its width on a wide screen and its widest on a phone, and the radius of a chip. */
    val radiusPanel: Dp = 26.dp
    val panelWidth: Dp = 300.dp
    val panelWidthPhone: Dp = 290.dp
    val radiusChip: Dp = 18.dp

    /** Cards and tiles of the projects screen, the colour picker's square, the tool rail's top gap and the side slider's track. */
    val radiusCard: Dp = 22.dp
    val radiusTile: Dp = 14.dp
    val thumbBig: Dp = 64.dp
    val contentMax: Dp = 640.dp
    val pickerSize: Dp = 220.dp
    val railTop: Dp = 50.dp
    val railTopCompact: Dp = 46.dp
    val sliderTrack: Dp = 116.dp
    val sliderTrackCompact: Dp = 84.dp

    /** The thinnest line. */
    val hairline: Dp = 1.dp
    /** The rim of a ring or a round button. */
    val rim: Dp = 1.5.dp

    /** Dialogs and menus: corner radius, widest width, tallest height; shadow heights; the tall field; the width where the top bar turns roomy. */
    val radiusDialog: Dp = 28.dp
    val dialogMax: Dp = 420.dp
    val popupMax: Dp = 280.dp
    val popupMaxHeight: Dp = 520.dp
    val menuWidth: Dp = 220.dp
    val elevation: Dp = 10.dp
    val elevationMenu: Dp = 14.dp
    val elevationDialog: Dp = 18.dp
    val fieldTall: Dp = 56.dp
    val topRoomy: Dp = 336.dp

    /** Canvas marks: line widths, dot radii and dash lengths drawn over the artboard (before dividing by the zoom). */
    val strokeMid: Dp = 2.dp
    val strokeBold: Dp = 3.dp
    val strokeSelect: Dp = 1.8.dp
    val markDot: Dp = 4.dp
    val markDotMid: Dp = 5.dp
    val markDotBig: Dp = 6.dp
    val markDotLarge: Dp = 7.dp
    val dashLong: Dp = 8.dp
    val dashMid: Dp = 6.dp
    val dashShort: Dp = 4.dp

    /** Canvas touch: hit radii of handles, points, corners, guides, the board grid and the end of a stroke; the drag slop; the view inset. */
    val hitHandle: Dp = 28.dp
    val hitPoint: Dp = 22.dp
    val hitCorner: Dp = 20.dp
    val hitBoard: Dp = 18.dp
    val hitTolerance: Dp = 16.dp
    val hitSnap: Dp = 12.dp
    val hitGuide: Dp = 10.dp
    val hitEnd: Dp = 8.dp
    val dragSlop: Dp = 6.dp

    /** The loupe over a dragged point: its side, how far it floats above the finger, and how much it magnifies. */
    val loupeSize: Dp = 96.dp
    val loupeLift: Dp = 72.dp
    const val loupeZoom: Float = 2f

    /** Bars dim to this while a finger drags on the canvas (fade time in ms); a tap with 2 or 3 fingers lasts at most [tapMs] and lands within [landMs]. */
    val barDim: Float = 0.3f
    const val dimMs: Int = 150
    const val tapMs: Long = 350L
    const val landMs: Long = 200L

    /** Opacity of the disc behind a chosen button on a light surface. */
    val activeInk: Float = 0.14f
    val canvasInset: Dp = 108.dp

    /** Icon drawing: the corner icon (edge, arm, bend), the check mark's width, and the ruler's text and tick. */
    val iconCornerEdge: Dp = 7.dp
    val iconCornerArm: Dp = 6.dp
    val iconCornerBend: Dp = 2.5.dp
    val iconCheck: Dp = 2.4.dp
    val rulerText: Dp = 9.dp
    val rulerTick: Dp = 5.dp

    /** Floating bars: shadow height of a bar and of a small chip, the bold ring of a chosen swatch, a swatch's corner. */
    val elevationBar: Dp = 12.dp
    val elevationLow: Dp = 6.dp
    val ringBold: Dp = 4.dp
    val radiusSwatch: Dp = 6.dp

    /** Gaps of the side columns from the top bar and the dock before they are measured (roomy, compact top, compact bottom). */
    val edgeGap: Dp = 50.dp
    val edgeGapTopCompact: Dp = 44.dp
    val edgeGapBottomCompact: Dp = 46.dp

    /** The command search list's height and a side section menu's width. */
    val searchListHeight: Dp = 260.dp
    val sectionMenuWidth: Dp = 184.dp

    /** Height of a layer row. */
    val layerRow: Dp = 48.dp

    /** Gaps: tight (between icon buttons), normal (between rows), wide (between groups). */
    val gapTight: Dp = 2.dp
    val gap: Dp = 4.dp
    val gapWide: Dp = 8.dp

    /** The spacing scale: every padding and gap is one of these six. */
    val pad2: Dp = 2.dp
    val pad4: Dp = 4.dp
    val pad8: Dp = 8.dp
    val pad12: Dp = 12.dp
    val pad16: Dp = 16.dp
    val pad24: Dp = 24.dp

    /** The text scale: values, small text, body, titles and headings. */
    val textValue: TextUnit = 10.sp
    val textRead: TextUnit = 12.sp
    val textBody: TextUnit = 14.sp
    val textTitle: TextUnit = 18.sp
    val textHead: TextUnit = 24.sp
}
