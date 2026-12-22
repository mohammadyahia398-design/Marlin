package com.marlin.app

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Every size of the interface in one place: touch, icons, rows, gaps and text. Change a number here, not in the files. */
object Dimens {
    /** Smallest touch side of a button or a field. */
    val touch: Dp = 48.dp

    /** The touch side of a button in the top bar and the tool column, and how near they sit to the screen edge. */
    val touchBar: Dp = 40.dp
    /** The slim tool column and the zoom bar. */
    val touchSlim: Dp = 36.dp
    /** The eyedropper ring: wide enough to show around a fingertip. */
    val dropRadius: Dp = 48.dp
    val dropBand: Dp = 16.dp
    val iconCornerStroke: Dp = 1.5.dp
    /** The project name in the top bar: its widest, and the screen width it shows from. */
    val barName: Dp = 120.dp
    val barNameFrom: Dp = 600.dp
    val edgeTight: Dp = 2.dp

    /** A big touch side: a bar button that must be easy to hit. */
    val touchBig: Dp = 40.dp

    /** Narrowest project card in the projects grid: the grid fits as many columns of at least this width. */
    val cardMin: Dp = 96.dp

    /** Icon sizes, three only: small (chevrons, inline), standard, and large (panel header). */
    val iconSmall: Dp = 16.dp
    val icon: Dp = 18.dp
    val iconLarge: Dp = 24.dp

    /** The one corner radius of bars, rows, chips, cards, tiles, thumbnails and swatches. Panels and dialogs keep their own. */
    val radius: Dp = 16.dp

    /** A narrow touch width for the small toggles of a layer row; their height is [touchBig], the row height. */
    val touchNarrow: Dp = 40.dp

    /** The switch of a menu row that turns something on or off: its track (the knob is the height less a [pad4] inset). */
    val switchW: Dp = 44.dp
    val switchH: Dp = 24.dp

    /** Thumbnails of the layer rows (standard and small). */
    val thumb: Dp = 32.dp
    val thumbSmall: Dp = 28.dp

    /** The layers panel: its corner radius (the same as a dialog's), its width on a wide screen and its widest on a phone. */
    val radiusPanel: Dp = 28.dp
    val panelWidth: Dp = 300.dp
    val panelWidthPhone: Dp = 290.dp
    /** The layers panel on a short, wide screen (compact): narrower so the canvas keeps its room. */
    val panelWidthCompact: Dp = 240.dp

    /** Cards of the projects screen, the colour picker's square, the tool rail's top gap and the side slider's track. */
    val thumbBig: Dp = 64.dp
    val contentMax: Dp = 640.dp
    val pickerSize: Dp = 220.dp
    val railTopCompact: Dp = 46.dp
    val sliderTrack: Dp = 128.dp
    val sliderTrackCompact: Dp = 96.dp

    /** The wide capsule of a side slider and its round thumb (which holds the icon). */
    val sliderTrackW: Dp = 40.dp
    val sliderThumb: Dp = 36.dp

    /** How strongly the glass blurs what is under it. */
    val blur: Dp = 24.dp
    /** How deep from its edge [glassSurface] bends the canvas, and how far. */
    val refractHeight: Dp = 12.dp
    val refractAmount: Dp = 16.dp

    /** The thinnest line. */
    val hairline: Dp = 1.dp
    /** The rim of a ring or a round button. */
    val rim: Dp = 1.5.dp

    /** Dialogs and menus: corner radius, widest width, tallest height; the one shadow height; the tall field. */
    val radiusDialog: Dp = 28.dp
    val dialogMax: Dp = 420.dp
    val popupMax: Dp = 280.dp
    /** A menu in library form (a column of category icons beside the commands) is a little wider. */
    val popupLibrary: Dp = 300.dp
    val popupMaxHeight: Dp = 520.dp
    val menuWidth: Dp = 240.dp
    val elevation: Dp = 8.dp
    val fieldTall: Dp = 56.dp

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

    /** Radius of the color disc dragged onto a shape; wider than a fingertip. */
    val dropDisc: Dp = 32.dp

    /** Three fingers: the shortest stroke of a scrub, and how far down a swipe goes. */
    val scrubLeg: Dp = 24.dp
    val swipeDown: Dp = 64.dp

    /** How long the name tip of a long-pressed button stays. */
    const val tipMs: Long = 3000L

    /** The one motion: how a thing arrives (damping, stiffness), how it leaves (stiffness), and the pop of a press or a toggle (damping). */
    const val springDamp: Float = 0.8f
    const val springSlow: Float = 400f
    const val springFast: Float = 1500f
    const val springPop: Float = 0.55f

    /** Opacity of the disc behind a chosen button on a light surface. */
    val activeInk: Float = 0.14f

    /** The bottom sheet of every dialog: how much it dims the canvas and its most height (part of the screen). */
    val sheetDim: Float = 0.12f
    val sheetHeight: Float = 0.6f
    val canvasInset: Dp = 108.dp

    /** Icon drawing: the corner icon (edge, arm, bend), the check mark's width, and the ruler's text and tick. */
    val iconCornerEdge: Dp = 7.dp
    val iconCornerArm: Dp = 6.dp
    val iconCornerBend: Dp = 2.5.dp
    val iconCheck: Dp = 2.4.dp
    val rulerText: Dp = 9.dp
    val rulerTick: Dp = 5.dp

    /** The bold ring of a chosen swatch. */
    val ringBold: Dp = 4.dp

    /** Gaps of the side columns from the top bar and the dock before they are measured (roomy, compact top, compact bottom). */
    val edgeGap: Dp = 50.dp
    val edgeGapTopCompact: Dp = 44.dp
    val edgeGapBottomCompact: Dp = 46.dp

    /** The command search list's height. */
    val searchListHeight: Dp = 260.dp

    /** Height of a layer row. */
    val layerRow: Dp = 48.dp

    /** The spacing scale: every padding and gap is one of these three. */
    val pad4: Dp = 4.dp
    val pad8: Dp = 8.dp
    val pad16: Dp = 16.dp
    /** The side of one square of the fixed backdrop around the board. */
    val backSquare: Dp = 18.dp
    /** The step between 8 and 16: the side padding of a menu row and the gap between its icon and name. */
    val pad12: Dp = 12.dp
    /** The corner of a row inside a container with [pad8] padding: the container radius less that padding, so the corners run parallel. */
    val radiusInner: Dp = 8.dp

    /** The text scale: values, small text, body, titles and headings. */
    val textValue: TextUnit = 12.sp
    val textRead: TextUnit = 12.sp
    val textBody: TextUnit = 14.sp
    val textTitle: TextUnit = 18.sp
    val textHead: TextUnit = 24.sp
}
