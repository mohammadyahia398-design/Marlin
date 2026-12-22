package com.marlin.app

import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.rememberGraphicsLayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.alpha
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.IOException
import kotlin.concurrent.thread

class MainActivity : ComponentActivity() {
    override fun onResume() {
        super.onResume()
        MotionPrefs.refresh(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MotionPrefs.refresh(this)
        enableEdgeToEdge()
        setContent {
            // «ملء الشاشة» from the settings holds on every screen, from the start.
            val window = LocalContext.current
            remember { UiPrefs.load(window) }
            LaunchedEffect(UiPrefs.fullOn) { setFullscreen(window, UiPrefs.fullOn) }
            CompositionLocalProvider(LocalTextStyle provides AppBaseTextStyle) {
                MarlinScreen()
            }
        }
        Prediction.attach(window.decorView)
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        Prediction.feed(ev)
        Stylus.feed(ev)
        return super.dispatchTouchEvent(ev)
    }
}

/** The app's screens: the projects list first, then the editor of the chosen project. */
@Composable
fun MarlinScreen() {
    var projectId by rememberSaveable { mutableStateOf<String?>(null) }
    val id = projectId
    if (id == null) {
        ProjectsScreen(onOpen = { projectId = it })
    } else {
        // A new editor per project, so nothing of one drawing leaks into another.
        // The editor keeps its bars in fixed places, so it stays left to right in every language (B-16).
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            key(id) { EditorScreen(id) { projectId = null } }
        }
    }
}

@Composable
fun EditorScreen(projectId: String, onExit: () -> Unit) {
    val editor = remember { Editor() }
    val reference = remember { Reference(projectId) }
    androidx.compose.runtime.SideEffect { editor.referenceSampler = { p -> reference.colorAt(p) } }
    var dialog by remember { mutableStateOf<String?>(null) }
    // A wide window (tablet, landscape) pins the layers panel beside the canvas; a short one shrinks the bars.
    val config = LocalConfiguration.current
    val wide = config.screenWidthDp >= 600
    val compact = config.screenHeightDp < 480
    var panel by remember(wide, compact) { mutableStateOf(wide && !compact) }
    var note by remember { mutableStateOf<String?>(null) }
    // Sizes of the floating pieces, so the ones that move (shortcuts, hint, corner panel) keep clear of them.
    var railW by remember { mutableIntStateOf(0) }
    var slidersW by remember { mutableIntStateOf(0) }
    var topH by remember { mutableIntStateOf(0) }
    var dockH by remember { mutableIntStateOf(0) }
    var cornerH by remember { mutableIntStateOf(0) }
    val context = LocalContext.current
    editor.res = context.resources
    var projectName by remember { mutableStateOf(ProjectStore.name(context.applicationContext, projectId)) }
    val main = remember { Handler(Looper.getMainLooper()) }
    fun flash(msg: String) {
        note = msg
        main.postDelayed({ if (note == msg) note = null }, 6000)
    }
    val saveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            val bytes = projectToJson(editor.shapes, editor.boards, editor.symbols, editor.rulerGuides, editor.layers, editor.boxAnglesSaved, editor.viewAngle, editor.slices).toByteArray(Charsets.UTF_8)
            val resolver = context.contentResolver
            thread {
                val msg = try {
                    val out = resolver.openOutputStream(uri, "wt") ?: throw IOException("no stream")
                    out.use { it.write(bytes) }
                    context.getString(R.string.main_t_01)
                } catch (e: Exception) {
                    context.getString(R.string.main_t_02)
                }
                main.post { flash(msg) }
            }
        }
    }
    val openLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val resolver = context.contentResolver
            note = context.getString(R.string.main_t_03)
            thread {
                var openedGuides = emptyList<RulerGuide>()
                var openedLayers = emptyList<Layer>()
                var openedAngles = emptyMap<Long, Float>()
                var openedView = 0f
                var openedSlices = emptyList<SliceArea>()
                val loaded = try {
                    val bytes = resolver.openInputStream(uri)?.use { readCapped(it, 20_000_000) }
                    if (bytes != null) {
                        val text = String(bytes, Charsets.UTF_8)
                        openedGuides = guidesFromProject(text)
                        openedLayers = layersFromProject(text)
                        openedAngles = boxAnglesFromProject(text)
                        openedView = viewAngleFromProject(text)
                        openedSlices = slicesFromProject(text)
                        projectFromJson(text)?.let { Triple(it, boardsFromProject(text), symbolsFromProject(text)) }
                    } else {
                        null
                    }
                } catch (e: Exception) {
                    null
                }
                main.post {
                    if (loaded == null) {
                        flash(context.getString(R.string.main_t_04))
                    } else {
                        editor.loadBoards(loaded.second)
                        editor.loadSymbols(loaded.third)
                        editor.loadLayers(openedLayers)
                        editor.loadGuides(openedGuides)
                        editor.loadProject(loaded.first)
                        editor.loadBoxAngles(openedAngles)
                        editor.loadViewAngle(openedView)
                        editor.loadSlices(openedSlices)
                        flash(context.getString(R.string.main_t_05))
                    }
                }
            }
        }
    }

    val svgLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val resolver = context.contentResolver
            note = context.getString(R.string.main_t_06)
            thread {
                val text = try {
                    val bytes = resolver.openInputStream(uri)?.use { readCapped(it, 5_000_000) }
                    if (bytes != null) String(bytes, Charsets.UTF_8) else null
                } catch (e: Exception) {
                    null
                }
                main.post {
                    if (text == null) {
                        flash(context.getString(R.string.main_t_07))
                    } else {
                        editor.importSvg(text)
                        flash(editor.message ?: context.getString(R.string.main_t_08))
                    }
                }
            }
        }
    }

    val brushSvgLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val resolver = context.contentResolver
            note = context.getString(R.string.main_t_09)
            thread {
                val bytes = try {
                    resolver.openInputStream(uri)?.use { readCapped(it, 40_000_000) }
                } catch (e: Exception) {
                    null
                }
                val binary = bytes != null && bytes.size > 4 &&
                    (bytes[0] == 0x50.toByte() || bytes[0] == 0x89.toByte() || bytes[0] == 0xFF.toByte())
                val pattern = if (binary) brushPatternFromFile(context.applicationContext, bytes!!) else null
                val text = if (bytes != null && !binary && bytes.size <= 5_000_000) String(bytes, Charsets.UTF_8) else null
                main.post {
                    if (bytes == null) {
                        flash(context.getString(R.string.main_t_10))
                    } else if (pattern != null) {
                        val path = pattern.first
                        if (path == null) {
                            flash(pattern.second)
                        } else if (editor.importBrushPath(path, pattern.second)) {
                            dialog = "brush"
                        } else {
                            flash(editor.message ?: context.getString(R.string.main_t_11))
                        }
                    } else if (text == null) {
                        flash(context.getString(R.string.main_t_12))
                    } else if (editor.importBrushSvg(text)) {
                        dialog = "brush"
                    } else {
                        flash(editor.message ?: context.getString(R.string.main_t_11))
                    }
                }
            }
        }
    }

    val imageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val app = context.applicationContext
            note = context.getString(R.string.main_t_13)
            thread {
                val bitmap = importReference(app, uri, projectId)
                main.post {
                    if (bitmap == null) {
                        flash(context.getString(R.string.main_t_14))
                    } else {
                        reference.show(bitmap)
                        reference.place(app, 100f, ARTBOARD / 2f, ARTBOARD / 2f, 40f)
                        flash(context.getString(R.string.main_t_15))
                    }
                }
            }
        }
    }
    // A picture picked to become a shape waits here while its dialog is open.
    var placeBmp by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    val placeLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val app = context.applicationContext
            note = context.getString(R.string.main_t_13)
            thread {
                val bitmap = decodePicked(app, uri)
                main.post {
                    note = null
                    if (bitmap == null) {
                        flash(context.getString(R.string.main_t_14))
                    } else {
                        placeBmp = bitmap
                        dialog = "placeimage"
                    }
                }
            }
        }
    }
    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val app = context.applicationContext
            note = context.getString(R.string.main_t_16)
            thread {
                val bitmap = importPdfReference(app, uri, projectId)
                main.post {
                    if (bitmap == null) {
                        flash(context.getString(R.string.main_t_17))
                    } else {
                        reference.show(bitmap)
                        reference.place(app, 100f, ARTBOARD / 2f, ARTBOARD / 2f, 40f)
                        flash(context.getString(R.string.main_t_18))
                    }
                }
            }
        }
    }
    // A PDF with several pages waits here while the user picks which page to trace.
    var pdfPick by remember { mutableStateOf<Pair<android.net.Uri, Int>?>(null) }
    fun tracePdf(uri: android.net.Uri, page: Int) {
        val app = context.applicationContext
        note = context.getString(R.string.main_t_19)
        thread {
            val r = pdfPageContours(app, uri, page)
            main.post {
                val cs = r.first
                if (cs == null) {
                    flash(r.second)
                } else {
                    note = null
                    editor.addTraced(cs)
                    flash(r.second)
                }
            }
        }
    }
    val pdfShapesLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val app = context.applicationContext
            note = context.getString(R.string.main_t_20)
            thread {
                val c = pdfPageCount(app, uri)
                main.post {
                    val n = c.first
                    if (n == null) {
                        flash(c.second)
                    } else if (n == 1) {
                        tracePdf(uri, 0)
                    } else {
                        note = null
                        pdfPick = Pair(uri, n)
                    }
                }
            }
        }
    }
    Autosave(editor, reference, projectId)
    // Back closes the floating layers panel first, then returns to the projects list.
    BackHandler { if (panel && !wide) panel = false else onExit() }

    val backLayer = rememberGraphicsLayer()
    val backdrop = remember(editor, backLayer) {
        Backdrop(backLayer) {
            editor.scale
            editor.offset
            editor.viewAngle
            editor.shapes
            editor.canvasColor
        }
    }
    remember { UiPrefs.load(context) }
    remember(editor) { editor.restoreToolSizes(UiPrefs.gapSize, UiPrefs.lpWidth) }
    LaunchedEffect(editor, editor.gapSize, editor.lpWidth) { UiPrefs.keepToolSizes(context, editor.gapSize, editor.lpWidth) }
    remember(editor) {
        editor.restoreBuilder(
            UiPrefs.buildStraight, UiPrefs.buildSwatch, UiPrefs.buildInstant,
            UiPrefs.buildOpenClosed, UiPrefs.buildMark, UiPrefs.buildMarkColor,
        )
    }
    LaunchedEffect(
        editor, editor.buildStraight, editor.buildMergeSwatch, editor.buildInstant,
        editor.buildOpenClosed, editor.buildMark, editor.buildMarkColor,
    ) {
        UiPrefs.keepBuilder(
            context, editor.buildStraight, editor.buildMergeSwatch, editor.buildInstant,
            editor.buildOpenClosed, editor.buildMark, editor.buildMarkColor,
        )
    }
    remember(editor) { editor.restoreGrid(UiPrefs.gridKind, UiPrefs.gridAngle) }
    LaunchedEffect(editor, editor.gridKind, editor.gridAngle) { UiPrefs.keepGrid(context, editor.gridKind, editor.gridAngle) }
    remember(editor) { editor.chooseCanvasColor(UiPrefs.canvasColor) }
    LaunchedEffect(editor, editor.canvasColor) { UiPrefs.keepCanvasColor(context, editor.canvasColor) }
    remember(editor) { editor.restoreBoardLook(UiPrefs.boardCorner, UiPrefs.boardCut, UiPrefs.gridColor) }
    LaunchedEffect(editor, editor.boardCorner, editor.boardCut, editor.gridColor) {
        UiPrefs.keepBoardLook(context, editor.boardCorner, editor.boardCut, editor.gridColor)
    }
    LaunchedEffect(UiPrefs.railOn) { if (!UiPrefs.railOn) railW = 0 }
    var viewBar by remember { mutableStateOf(false) }
    var viewBarH by remember { mutableStateOf(0) }
    var refWin by remember { mutableStateOf(false) }
    val dock = remember { DockState() }
    // Hidden: the bars fade away and the canvas is view only (drag and pinch); the corner button, or Back, brings them back.
    var hidden by remember { mutableStateOf(false) }
    BackHandler(hidden) { hidden = false }
    CompositionLocalProvider(LocalCompact provides compact, LocalNarrow provides (!wide && !compact), LocalBackdrop provides backdrop) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Palette.canvasBack)
            .clearOfSides(),
    ) {
        Row(Modifier.weight(1f).fillMaxWidth()) {
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                CanvasArea(editor, reference, Modifier.fillMaxSize().backdropSource(backdrop, Palette.canvasBack))
                if (editor.eyedropperOn && !hidden) EyedropperOverlay(editor, backLayer, Modifier.fillMaxSize())
                if (!hidden) Box(Modifier.align(Alignment.Center)) { ClipMenu(editor) }
                // Takes every touch before the canvas: a tap does nothing, a drag or a pinch moves the view.
                if (hidden) Box(Modifier.fillMaxSize().pointerInput(editor) {
                    detectTransformGestures { centroid, pan, zoom, _ -> editor.zoomPan(zoom, pan, centroid) }
                })
                // The sliders sit just right of the tool column, so the moving pieces keep clear of both.
                val slidersLeft = if (slidersW > 0) slidersW + with(LocalDensity.current) { Dimens.pad4.roundToPx() } else 0
                if (!hidden) DimensionLabel(editor, left = railW + slidersLeft, top = topH, bottom = dockH, modifier = Modifier.fillMaxSize())
                if (!hidden) SelectionShortcuts(editor, left = railW + slidersLeft + with(LocalDensity.current) { Dimens.pad8.roundToPx() }, top = topH + if (viewBar) viewBarH else 0, bottom = dockH)
                // Before the dock, so its opened bars draw over the columns. LTR: CenterStart = left.
                // Under the top bar by its measured height, not by a guessed number.
                val topGap = if (topH > 0) (with(LocalDensity.current) { topH.toDp() } + Dimens.pad4) else if (compact) Dimens.edgeGapTopCompact else Dimens.edgeGap
                val bottomGap = if (dockH > 0 || compact) (with(LocalDensity.current) { dockH.toDp() } + Dimens.pad4) else Dimens.edgeGap
                // The bars fade while a finger drags on the canvas; they still take touches.
                val barAlpha by animateFloatAsState(if (hidden) 0f else if (editor.dragging) Dimens.barDim else 1f, tween(Dimens.dimMs), label = "barDim")
                val barsOn = !hidden || barAlpha > 0.01f
                // The side column next to the tool column: the sliders (when on), then undo and redo.
                if (barsOn) Column(
                    Modifier.align(Alignment.CenterStart).alpha(barAlpha).padding(start = with(LocalDensity.current) { railW.toDp() } + Dimens.pad4, top = topGap, bottom = bottomGap).onSizeChanged { slidersW = it.width },
                    verticalArrangement = Arrangement.spacedBy(Dimens.pad8),
                ) {
                    if (UiPrefs.slidersOn) SideSliders(editor)
                    SideHistory(editor)
                } else SideEffect { slidersW = 0 }
                val files = FileActions(
                    hasImage = reference.image != null,
                    onSave = { saveLauncher.launch("Marlin-project.json") },
                    onOpen = { openLauncher.launch(arrayOf("*/*")) },
                    onImage = { imageLauncher.launch(arrayOf("image/*")) },
                    onPlaceImage = { placeLauncher.launch(arrayOf("image/*")) },
                    onPdf = { pdfLauncher.launch(arrayOf("application/pdf")) },
                    onPdfShapes = { pdfShapesLauncher.launch(arrayOf("application/pdf")) },
                    onSvg = { svgLauncher.launch(arrayOf("*/*")) },
                    onBrushSvg = { brushSvgLauncher.launch(arrayOf("*/*")) },
                    onProjects = onExit,
                    onRemoveImage = { reference.remove(context) },
                )
                if (UiPrefs.railOn && barsOn) ToolRail(editor, Modifier.align(Alignment.CenterStart).alpha(barAlpha).padding(top = topGap, bottom = bottomGap).onSizeChanged { railW = it.width }, files = files) { dialog = it }
                if (barsOn) BottomDock(editor, { dialog = it }, Modifier.align(Alignment.BottomCenter).alpha(barAlpha).onSizeChanged { dockH = it.height; editor.bottomInset = it.height.toFloat() }.navigationBarsPadding(), dock = dock, panelOpen = panel)
                if (barsOn) TopBar(
                    editor,
                    projectName = projectName,
                    panelOpen = panel,
                    onBack = onExit,
                    onRename = { dialog = "renameProject" },
                    open = { k ->
                        if (k.startsWith("shareAs:")) {
                            shareDrawing(context, editor, k.removePrefix("shareAs:"))
                        } else {
                            dialog = k
                        }
                    },
                    files = files,
                    trailing = if (compact) ({ DockControls(editor, { dialog = it }, dock) }) else null,
                    modifier = Modifier.align(Alignment.TopCenter).alpha(barAlpha).onSizeChanged { topH = it.height }.statusBarsPadding(),
                )
                if (refWin && !hidden) ReferenceWindow(reference, files, { dialog = it }, { refWin = false }, Modifier.align(Alignment.TopEnd).padding(top = topGap, end = Dimens.pad8))
                if (!hidden) CornerPanel(editor, top = topGap) { cornerH = it }
                if (!hidden && (!wide || compact)) SidePanel(editor, panel, { panel = false }, title = projectName, reference = reference) { dialog = it }
                val cornerOpen = cornerPanelShown(editor)
                val underTop = if (cornerOpen) topGap + with(LocalDensity.current) { cornerH.toDp() } + Dimens.pad4 else topGap
                if (!hidden) ViewBar(editor, viewBar, { viewBar = it }, Modifier.align(Alignment.TopCenter).padding(top = underTop).onSizeChanged { viewBarH = it.height })
                val hintShown = if (cornerOpen) note != null || editor.message != null
                else !compact || editor.tool != Tool.Select || note != null || editor.message != null
                val hint = if (!hintShown) null else note ?: editor.message ?: when {
                        editor.tool == Tool.Corner -> when {
                            editor.single == null -> context.getString(R.string.main_t_21)
                            editor.single?.cornerList.isNullOrEmpty() -> context.getString(R.string.main_t_22)
                            else -> context.getString(R.string.main_t_23)
                        }
                        editor.tool == Tool.Measure ->
                            if (editor.measureLine == null) context.getString(R.string.main_t_24) else context.getString(R.string.main_t_25)
                        editor.tool == Tool.Slice ->
                            if (editor.slices.isEmpty()) context.getString(R.string.main_t_26) else context.getString(R.string.main_t_27)
                        editor.tool == Tool.Squares -> context.getString(R.string.main_t_28)
                        editor.tool == Tool.Builder -> when (editor.buildActing) {
                            BuildMode.Merge -> context.getString(R.string.main_t_29)
                            BuildMode.Delete -> if (editor.buildHeld) context.getString(R.string.main_t_30) else context.getString(R.string.main_t_31)
                            BuildMode.Paint -> context.getString(R.string.main_t_32)
                        }
                        editor.tool == Tool.Point && editor.pointMulti && editor.single != null ->
                            context.getString(R.string.main_t_33)
                        editor.tool == Tool.Point -> when {
                            editor.single == null -> context.getString(R.string.main_t_34)
                            editor.activeAnchor == null -> context.getString(R.string.main_t_35)
                            else -> context.getString(R.string.main_t_36)
                        }
                        editor.tool == Tool.LivePaint -> when (editor.lpMode) {
                            LivePaintMode.Fill -> context.getString(R.string.main_t_37)
                            LivePaintMode.Edge -> context.getString(R.string.main_t_38)
                            LivePaintMode.Clear -> context.getString(R.string.main_t_39)
                        }
                        editor.tool == Tool.Gradient ->
                            if (editor.selectedIds.isEmpty()) context.getString(R.string.main_t_40) else context.getString(R.string.main_t_41)
                        editor.tool == Tool.Knife ->
                            if (editor.selectedIds.isEmpty()) context.getString(R.string.main_t_40) else context.getString(R.string.main_t_42)
                        editor.tool == Tool.Pencil -> when (editor.brush.mode) {
                            BrushMode.Eraser -> context.getString(R.string.main_t_43)
                            BrushMode.PathEraser -> context.getString(R.string.main_t_44)
                            BrushMode.Scissors -> context.getString(R.string.main_t_45)
                            BrushMode.Scallop -> context.getString(R.string.main_t_46)
                            BrushMode.Crystallize -> context.getString(R.string.main_t_47)
                            BrushMode.Wrinkle -> context.getString(R.string.main_t_48)
                            BrushMode.Warp -> context.getString(R.string.main_t_49)
                            BrushMode.Twirl -> context.getString(R.string.main_t_50)
                            BrushMode.Pucker -> context.getString(R.string.main_t_51)
                            BrushMode.Bloat -> context.getString(R.string.main_t_52)
                            BrushMode.Blob -> context.getString(R.string.main_t_53)
                            BrushMode.Pencil -> context.getString(R.string.main_t_54)
                        }
                        editor.tool == Tool.Pen -> if (editor.curvature) context.getString(R.string.main_t_55) else context.getString(R.string.main_t_56)
                        editor.tool == Tool.Board -> context.getString(R.string.main_t_57)
                        editor.multiSelect -> context.getString(R.string.main_t_58)
                        editor.tool != Tool.Select -> context.getString(R.string.main_t_59)
                        else -> context.getString(R.string.main_t_60)
                    }

                // A hint says its piece, then leaves; a new one, a new tool or the same message again brings it back.
                var hintSeen by remember { mutableStateOf(false) }
                // A tool hint is said once; a note or a message always shows.
                val saidHints = remember { mutableStateListOf<String>() }
                val toolHint = note == null && editor.message == null
                LaunchedEffect(hint, editor.tool, editor.brush.mode, editor.messageStamp) {
                    hintSeen = false
                    delay(4000)
                    hintSeen = true
                    if (hint != null && hint !in saidHints) saidHints.add(hint)
                }
                if (!hidden && !(panel && (!wide || compact)) && hint != null && !hintSeen && !viewBar && !(toolHint && hint in saidHints)) Text(
                    hint,
                    color = Palette.white,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        // While the corner panel is open the message sits under it, not over it.
                        .padding(start = Dimens.pad8, end = Dimens.pad8, top = underTop, bottom = Dimens.pad8)
                        .glass(RoundedCornerShape(Dimens.radius), tint = Palette.glassSurfaceDeep)
                        .padding(horizontal = Dimens.pad8, vertical = Dimens.pad8),
                    fontSize = Dimens.textRead,
                )
                // Always on screen: it hides the app's bars and panels, and brings them back.
                Box(Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(Dimens.edgeTight)) {
                    DockRound(
                        if (hidden) R.drawable.ph_ic_minimize else R.drawable.ph_ic_maximize,
                        stringResource(if (hidden) R.string.ui_show else R.string.ui_hide),
                        active = false,
                        onClick = { hidden = !hidden },
                    )
                }
            }
            if (!hidden && wide && !compact) SidePanel(editor, panel, { panel = false }, pinned = true, title = projectName, reference = reference) { dialog = it }
        }
    }
    }
    ColorDropOverlay(editor)

    val b = editor.selectionBounds()
    pdfPick?.let { (uri, count) ->
        PdfPageDialog(
            count = count,
            onPick = { page ->
                pdfPick = null
                tracePdf(uri, page)
            },
            onCancel = { pdfPick = null },
        )
    }
    CompositionLocalProvider(LocalPicture provides reference.image) {
        when (dialog) {
            "search" -> CommandSearch { dialog = null }
            "help" -> SoftDialog(
                onDismissRequest = { dialog = null },
                confirmButton = { SoftButton(onClick = { dialog = null }) { Text(stringResource(R.string.common_done)) } },
                title = { Text(stringResource(R.string.help_title), color = Soft.inkNow) },
                text = {
                    Column {
                        for (id in listOf(R.string.help_1, R.string.help_2, R.string.help_3, R.string.help_4)) {
                            Text(stringResource(id), color = Soft.inkNow, fontSize = Dimens.textBody)
                        }
                    }
                },
            )
            "about" -> SoftDialog(
                onDismissRequest = { dialog = null },
                confirmButton = { SoftButton(onClick = { dialog = null }) { Text(stringResource(R.string.common_done)) } },
                title = { Text(stringResource(R.string.help_about), color = Soft.inkNow) },
                text = {
                    val version = remember {
                        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(Dimens.pad8)) {
                        Text(stringResource(R.string.about_line), color = Soft.inkNow, fontSize = Dimens.textBody)
                        Text(stringResource(R.string.about_version, version), color = Soft.inkNow, fontSize = Dimens.textBody)
                    }
                },
            )
            "export" -> ExportDialog(
                boardCount = editor.boards.size,
                hasSelection = editor.selectedIds.isNotEmpty(),
                onOk = { o ->
                    dialog = null
                    note = context.getString(R.string.main_t_61)
                    val picked = editor.selectedIds.toHashSet()
                    val shapes = if (o.selectedOnly && picked.isNotEmpty()) editor.artShapes.filter { it.id in picked } else editor.artShapes
                    val boards = editor.boards
                    val active = editor.activeBoard
                    val app = context.applicationContext
                    thread {
                        val msg = exportAll(app, shapes, o, boards, active)
                        val main = Handler(Looper.getMainLooper())
                        main.post { note = msg }
                        main.postDelayed({ if (note == msg) note = null }, 6000)
                    }
                },
                onCancel = { dialog = null },
            )
            "radial" -> if (b != null) {
                val r = maxOf(maxOf(b.width(), b.height()) * 1.2f, 10f)
                NumberDialog(
                    title = stringResource(R.string.dlg_radial),
                    labels = listOf(stringResource(R.string.field_97), stringResource(R.string.field_28), stringResource(R.string.field_98), stringResource(R.string.field_99), stringResource(R.string.field_03), stringResource(R.string.field_04)),
                    initial = listOf("6", fmt(r), "0", "360", fmt(b.centerX()), fmt(b.centerY() + r)),
                    onOk = { v ->
                        dialog = null
                        editor.radialRepeat(v[0].toInt(), v[1], v[2], v[3], v[4], v[5])
                    },
                    onCancel = { dialog = null },
                )
            }
            "scribble" -> if (editor.selectedIds.isNotEmpty()) ScribbleDialog(editor) { dialog = null }
            "blur" -> if (editor.selectedIds.isNotEmpty()) BlurDialog(editor) { dialog = null }
            "flare" -> NumberDialog(
                title = stringResource(R.string.dlg_flare),
                labels = listOf(stringResource(R.string.field_90), stringResource(R.string.field_91), stringResource(R.string.field_92), stringResource(R.string.field_93), stringResource(R.string.field_94), stringResource(R.string.field_95), stringResource(R.string.field_96)),
                initial = listOf("30", "160", "12", "220", "4", "320", "30"),
                onOk = { v ->
                    dialog = null
                    editor.flare(v)
                },
                onCancel = { dialog = null },
            )
            "tangents" -> NumberDialog(
                title = stringResource(R.string.dlg_tangents),
                labels = listOf(stringResource(R.string.field_89)),
                initial = listOf("0"),
                onOk = { v ->
                    dialog = null
                    editor.commonTangentLines(v)
                },
                onCancel = { dialog = null },
            )
            "tangentCircle" -> NumberDialog(
                title = stringResource(R.string.dlg_tangent_circle),
                labels = listOf(stringResource(R.string.field_28), stringResource(R.string.field_87), stringResource(R.string.field_88)),
                initial = listOf("50", "1", "1"),
                onOk = { v ->
                    dialog = null
                    editor.tangentCircle(v)
                },
                onCancel = { dialog = null },
            )
            "bridge" -> NumberDialog(
                title = stringResource(R.string.dlg_bridge),
                labels = listOf(stringResource(R.string.field_86)),
                initial = listOf("40"),
                onOk = { v ->
                    dialog = null
                    editor.smoothBridge(v)
                },
                onCancel = { dialog = null },
            )
            "trimCross" -> NumberDialog(
                title = stringResource(R.string.dlg_trim_cross),
                labels = listOf(stringResource(R.string.field_85)),
                initial = listOf("20"),
                onOk = { v ->
                    dialog = null
                    editor.trimAtCrossings(v)
                },
                onCancel = { dialog = null },
            )
            "extend" -> NumberDialog(
                title = stringResource(R.string.dlg_extend),
                labels = listOf(stringResource(R.string.field_82), stringResource(R.string.field_83), stringResource(R.string.field_84)),
                initial = listOf("1", "50", "2"),
                onOk = { v ->
                    dialog = null
                    editor.extendPath(v)
                },
                onCancel = { dialog = null },
            )
            "dashSplit" -> NumberDialog(
                title = stringResource(R.string.dlg_dash_split),
                labels = listOf(stringResource(R.string.field_79), stringResource(R.string.field_80), stringResource(R.string.field_81)),
                initial = listOf("20", "10", "0"),
                onOk = { v ->
                    dialog = null
                    editor.dashSplit(v)
                },
                onCancel = { dialog = null },
            )
            "onPath" -> NumberDialog(
                title = stringResource(R.string.dlg_on_path),
                labels = listOf(stringResource(R.string.field_76), stringResource(R.string.field_77), stringResource(R.string.field_78)),
                initial = listOf("8", "1", "0"),
                onOk = { v ->
                    dialog = null
                    editor.objectsOnPath(v)
                },
                onCancel = { dialog = null },
            )
            "spray" -> NumberDialog(
                title = stringResource(R.string.dlg_spray),
                labels = listOf(stringResource(R.string.field_72), stringResource(R.string.field_73), stringResource(R.string.field_74), stringResource(R.string.field_75)),
                initial = listOf("20", "30", "180", "1"),
                onOk = { v ->
                    dialog = null
                    editor.spray(v)
                },
                onCancel = { dialog = null },
            )
            "grow", "shrink" -> if (editor.selectedIds.isNotEmpty()) {
                val grow = dialog == "grow"
                NumberDialog(
                    title = if (grow) context.getString(R.string.main_t_62) else context.getString(R.string.main_t_63),
                    labels = listOf(stringResource(R.string.field_70), stringResource(R.string.field_71)),
                    initial = listOf("10", "0"),
                    choices = mapOf(1 to listOf(NumberChoice(0f, R.string.choice_round), NumberChoice(1f, R.string.choice_sharp))),
                    onOk = { v ->
                        dialog = null
                        val d = kotlin.math.abs(v[0])
                        editor.offsetSelected(if (grow) d else -d, v[1] >= 0.5f)
                    },
                    onCancel = { dialog = null },
                )
            }
            "simplify" -> if (editor.selectedIds.isNotEmpty()) {
                NumberDialog(
                    title = stringResource(R.string.dlg_simplify),
                    labels = listOf(stringResource(R.string.field_69)),
                    initial = listOf("2"),
                    onOk = { v ->
                        dialog = null
                        editor.simplifySelected(v[0].coerceIn(0.2f, 50f))
                    },
                    onCancel = { dialog = null },
                )
            }
            "smooth", "pucker", "zigzag", "roughen", "twist", "envelope", "perspective" -> {
                val spec = effectSpec(dialog.orEmpty())
                if (spec != null && editor.selectedIds.isNotEmpty()) EffectDialog(editor, spec) { dialog = null }
            }
            "slices" -> if (editor.slices.isNotEmpty()) NumberDialog(
                title = stringResource(R.string.dlg_slices_export),
                labels = listOf(stringResource(R.string.field_68)),
                initial = listOf("2"),
                onOk = { v ->
                    dialog = null
                    note = context.getString(R.string.main_t_61)
                    val areas = editor.slices
                    val shapes = editor.artShapes
                    val factor = v[0].coerceIn(1f, 8f)
                    val app = context.applicationContext
                    thread {
                        val msg = exportSlices(app, shapes, areas, factor)
                        val main = Handler(Looper.getMainLooper())
                        main.post { note = msg }
                        main.postDelayed({ if (note == msg) note = null }, 6000)
                    }
                },
                onCancel = { dialog = null },
            )
            "shadow" -> if (editor.selectedIds.isNotEmpty()) ShadowDialog(editor) { dialog = null }
            "mix" -> if (editor.selectedIds.isNotEmpty()) MixDialog(editor) { dialog = null }
            "warp" -> if (editor.selectedIds.isNotEmpty()) WarpDialog(editor) { dialog = null }
            "placeimage" -> placeBmp?.let { bmp ->
                PlaceImageDialog(
                    editor = editor,
                    bmp = bmp,
                    onCancel = {
                        dialog = null
                        placeBmp = null
                    },
                    onApply = { v ->
                        dialog = null
                        placeBmp = null
                        note = context.getString(R.string.main_t_64)
                        thread {
                            val cs = try {
                                traceForPlacement(bmp, v)
                            } catch (e: Throwable) {
                                null
                            }
                            main.post {
                                note = null
                                if (cs.isNullOrEmpty()) {
                                    flash(context.getString(R.string.main_t_65))
                                } else {
                                    editor.addTraced(cs)
                                }
                            }
                        }
                    },
                )
            }
            "createoutline" -> if (editor.selectedIds.isNotEmpty()) CreateOutlineDialog(editor) { dialog = null }
            "backoutline" -> if (editor.selectedIds.isNotEmpty()) BackOutlineDialog(editor) { dialog = null }
            "cutshadow" -> if (editor.selectedIds.isNotEmpty()) CutShadowDialog(editor) { dialog = null }
            "weld" -> if (editor.selectedIds.isNotEmpty()) WeldDialog(editor) { dialog = null }
            "extrude" -> if (editor.selectedIds.isNotEmpty()) ExtrudeDialog(editor) { dialog = null }
            "scene3d" -> if (editor.selectedIds.isNotEmpty()) Scene3DDialog(editor) { dialog = null }
            "stencil" -> if (editor.selectedIds.isNotEmpty()) StencilDialog(editor) { dialog = null }
            "lockup" -> if (editor.selectedIds.size >= 2) LockupDialog(editor) { dialog = null }
            "blend" -> if (editor.canBlend) BlendDialog(editor) { dialog = null }
            "text" -> TextDialog(
                canPath = editor.single != null,
                onOk = { text, size, face, letters, onPath, reverse, inArea, margin, place ->
                    dialog = null
                    editor.addText(text, size, face, letters, onPath, reverse, inArea, margin, place)
                },
                onCancel = { dialog = null },
            )
            "grid" -> GridDialog(editor) { dialog = null }
            "boardCorner" -> BoardCornerDialog(editor) { dialog = null }
            "canvasColor" -> ColorPanel(
                first = Shape(0L, ShapeKind.Line, Offset.Zero, Offset.Zero, color = editor.canvasColor),
                onOk = { color, _ -> editor.chooseCanvasColor(color) },
                onClose = { dialog = null },
            )
            "bordercolor", "fillcolor" -> LayerColorDialog(editor, dialog == "bordercolor") { dialog = null }
            "color", "colorgrad" -> {
                val first = editor.selectedShapes.firstOrNull()
                if (first != null && dialog == "color" && first.gradient == null) {
                    ColorPanel(
                        first = first,
                        onOk = { color, alpha -> editor.paintSelected(color, null, alpha) },
                        onClose = { dialog = null },
                        onGradient = { dialog = "colorgrad" },
                    )
                } else if (first != null) {
                    ColorDialog(
                        first = first,
                        onOk = { color, gradient, alpha ->
                            dialog = null
                            editor.paintSelected(color, gradient, alpha)
                        },
                        onCancel = { dialog = null },
                    )
                } else {
                    // Nothing selected: the color is the one new shapes get (a gradient is not kept).
                    ColorDialog(
                        first = Shape(0L, ShapeKind.Square, androidx.compose.ui.geometry.Offset.Zero, androidx.compose.ui.geometry.Offset.Zero),
                        onOk = { color, _, alpha ->
                            dialog = null
                            UiPrefs.keepShapeColor(if (alpha == null) color else (color and 0x00FFFFFFL) or (alpha shl 24))
                            editor.message = context.getString(R.string.main_t_66)
                        },
                        onCancel = { dialog = null },
                        extra = { NewShapeLookRows() },
                    )
                }
            }
            "trace" -> if (reference.image != null) {
                NumberDialog(
                    title = stringResource(R.string.dlg_trace),
                    labels = listOf(
                        stringResource(R.string.field_63),
                        stringResource(R.string.field_64),
                        stringResource(R.string.field_65),
                        stringResource(R.string.field_66),
                        stringResource(R.string.field_67),
                    ),
                    initial = listOf("128", "1.5", "12", "1", "0"),
                    choices = mapOf(
                        3 to listOf(NumberChoice(1f, R.string.choice_curves), NumberChoice(0f, R.string.choice_straight)),
                        4 to listOf(NumberChoice(0f, R.string.choice_dark), NumberChoice(1f, R.string.choice_light)),
                    ),
                    onOk = { v ->
                        dialog = null
                        val img = reference.image
                        if (img != null) {
                            val bmp = img.asAndroidBitmap()
                            val k = ARTBOARD / maxOf(img.width, img.height) * reference.size / 100f
                            val ox = reference.x - img.width * k / 2f
                            val oy = reference.y - img.height * k / 2f
                            val opts = TraceOptions(
                                v[0].toInt().coerceIn(0, 255), v[1], v[2].coerceAtLeast(0f), v[3] >= 0.5f, v[4] >= 0.5f,
                            )
                            note = context.getString(R.string.main_t_64)
                            thread {
                                val cs = try {
                                    traceBitmap(bmp, opts, ox, oy, k)
                                } catch (e: Throwable) {
                                    null
                                }
                                main.post {
                                    if (cs == null) {
                                        flash(context.getString(R.string.main_t_67))
                                    } else {
                                        note = null
                                        editor.addTraced(cs)
                                    }
                                }
                            }
                        }
                    },
                    onCancel = { dialog = null },
                )
            }
            "newBoard" -> NumberDialog(
                title = stringResource(R.string.dlg_new_board),
                labels = listOf(stringResource(R.string.field_61), stringResource(R.string.field_62)),
                initial = listOf("1000", "1000"),
                onOk = { v ->
                    dialog = null
                    editor.addBoard(v[0], v[1])
                },
                onCancel = { dialog = null },
            )
            "svgUrl" -> RenameDialog(
                initial = "https://",
                onOk = { link ->
                    dialog = null
                    note = context.getString(R.string.main_t_68)
                    thread {
                        val text = downloadSvg(link.trim())
                        main.post {
                            if (text == null) {
                                flash(context.getString(R.string.main_t_69))
                            } else {
                                editor.importSvg(text)
                                flash(editor.message ?: context.getString(R.string.main_t_08))
                            }
                        }
                    }
                },
                onCancel = { dialog = null },
                title = stringResource(R.string.dlg_svg_url),
            )
            "renameProject" -> RenameDialog(
                initial = projectName,
                onOk = { text ->
                    dialog = null
                    ProjectStore.rename(context.applicationContext, projectId, text)
                    projectName = ProjectStore.name(context.applicationContext, projectId)
                },
                onCancel = { dialog = null },
                title = stringResource(R.string.dlg_project_name),
            )
            "reference" -> LaunchedEffect(Unit) {
                refWin = true
                dialog = null
            }
            "settings" -> SettingsDialog(editor, { dialog = it }) { dialog = null }
            "railCustom" -> SoftDialog(
                onDismissRequest = { dialog = null },
                confirmButton = { SoftButton(onClick = { dialog = null }) { Text(stringResource(R.string.common_done)) } },
                title = { Text(stringResource(R.string.rail_custom_title), color = Soft.inkNow) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(Dimens.pad8)) {
                        Text(stringResource(R.string.rail_custom_hint), color = Soft.inkNow, fontSize = Dimens.textBody)
                        for (name in QUICK_TOOLS) {
                            val shown = name !in UiPrefs.hiddenQuick
                            val stateText = stringResource(if (shown) R.string.rail_on else R.string.rail_off)
                            SoftChip(
                                selected = shown,
                                onClick = { UiPrefs.toggleQuick(context, name) },
                                label = { Text(name) },
                                modifier = Modifier.semantics { stateDescription = stateText },
                            )
                        }
                    }
                },
            )
            "confirmDeleteBoard" -> SoftDialog(
                onDismissRequest = { dialog = null },
                title = { Text(stringResource(R.string.confirm_board_title), color = Soft.inkNow) },
                text = { Text(stringResource(R.string.confirm_board_msg), color = Soft.inkNow, fontSize = Dimens.textBody) },
                confirmButton = { SoftButton(onClick = { dialog = null; editor.deleteActiveBoard() }) { Text(stringResource(R.string.common_delete)) } },
                dismissButton = { SoftButton(onClick = { dialog = null }) { Text(stringResource(R.string.common_cancel)) } },
            )
            "confirmClearGuides" -> SoftDialog(
                onDismissRequest = { dialog = null },
                title = { Text(stringResource(R.string.confirm_guides_title), color = Soft.inkNow) },
                text = { Text(stringResource(R.string.confirm_guides_msg, editor.rulerGuides.size), color = Soft.inkNow, fontSize = Dimens.textBody) },
                confirmButton = { SoftButton(onClick = { dialog = null; editor.clearRulerGuides() }) { Text(stringResource(R.string.common_delete)) } },
                dismissButton = { SoftButton(onClick = { dialog = null }) { Text(stringResource(R.string.common_cancel)) } },
            )
            "confirmClearSlices" -> SoftDialog(
                onDismissRequest = { dialog = null },
                title = { Text(stringResource(R.string.confirm_slices_title), color = Soft.inkNow) },
                text = { Text(stringResource(R.string.confirm_slices_msg, editor.slices.size), color = Soft.inkNow, fontSize = Dimens.textBody) },
                confirmButton = { SoftButton(onClick = { dialog = null; editor.clearSlices() }) { Text(stringResource(R.string.common_delete)) } },
                dismissButton = { SoftButton(onClick = { dialog = null }) { Text(stringResource(R.string.common_cancel)) } },
            )
            "renameBoard" -> RenameDialog(
                initial = editor.boards.getOrNull(editor.activeBoard)?.name.orEmpty(),
                onOk = { text ->
                    dialog = null
                    editor.renameActiveBoard(text)
                },
                onCancel = { dialog = null },
                title = stringResource(R.string.dlg_board_name),
            )
            "share" -> SoftDialog(
                onDismissRequest = { dialog = null },
                confirmButton = { SoftButton(onClick = { dialog = null }) { Text(stringResource(R.string.common_close)) } },
                title = { Text(stringResource(R.string.share_title), color = Soft.inkNow) },
                text = {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.pad8)) {
                        for ((label, fmt) in listOf("PNG" to "png", "SVG" to "svg", "PDF" to "pdf")) {
                            SoftButton(
                                onClick = {
                                    dialog = null
                                    shareDrawing(context, editor, fmt)
                                },
                                modifier = Modifier.weight(1f),
                            ) { Text(label) }
                        }
                    }
                },
            )
            "preview" -> PreviewDialog(editor.artShapes) { dialog = null }
            "layers" -> LaunchedEffect(Unit) {
                panel = !panel
                dialog = null
            }
            "recolor" -> RecolorDialog(editor) { dialog = null }
            "brush" -> BrushDialog(editor) { dialog = null }
            "varwidth" -> WidthDialog(editor) { dialog = null }
            "arrows" -> ArrowDialog(editor) { dialog = null }
            "mesh" -> MeshDialog(editor) { dialog = null }
            "chart" -> ChartDialog(editor) { dialog = null }
            "symbols" -> SymbolsDialog(editor) { dialog = null }
            "symbolNew" -> RenameDialog(
                initial = context.getString(R.string.main_symbol_n, editor.symbols.size + 1),
                onOk = { text ->
                    dialog = null
                    editor.makeSymbol(text)
                },
                onCancel = { dialog = null },
                title = stringResource(R.string.dlg_symbol_name),
            )
            "repeatGrid" -> if (b != null) GridDialog(editor, b.width(), b.height()) { dialog = null }
            "each" -> if (editor.selectedIds.isNotEmpty()) TransformEachDialog(editor) { dialog = null }
            "transform" -> if (editor.selectedIds.isNotEmpty()) TransformDialog(editor) { dialog = null }
            "rename" -> editor.currentGroupName?.let { name ->
                RenameDialog(
                    initial = name,
                    onOk = { text ->
                        dialog = null
                        editor.renameGroup(text)
                    },
                    onCancel = { dialog = null },
                )
            }
            "squares" -> NumberDialog(
                title = stringResource(R.string.dlg_squares_grid),
                labels = listOf(stringResource(R.string.field_59), stringResource(R.string.field_60)),
                initial = listOf("${editor.squares.cols}", "${editor.squares.rows}"),
                onOk = { v ->
                    dialog = null
                    editor.resizeSquares(v[0].toInt(), v[1].toInt())
                },
                onCancel = { dialog = null },
            )
            "exact" -> editor.exactKind?.let { kind ->
                val circle = kind == ShapeKind.Circle
                NumberDialog(
                    title = if (circle) context.getString(R.string.main_t_70) else context.getString(R.string.main_t_71),
                    labels = if (circle) listOf(stringResource(R.string.field_12), stringResource(R.string.field_13), stringResource(R.string.field_28)) else listOf(stringResource(R.string.field_56), stringResource(R.string.field_57), stringResource(R.string.field_23), stringResource(R.string.field_58)),
                    initial = editor.exactInitial().map { fmt(it) },
                    onOk = { v ->
                        dialog = null
                        editor.applyExact(v)
                    },
                    onCancel = {
                        dialog = null
                        editor.cancelExact()
                    },
                    onChange = { v -> editor.previewExact(v) },
                )
            }
            "nodes" -> editor.activeAnchorData?.let {
                NumberDialog(
                    title = stringResource(R.string.dlg_point_numbers),
                    labels = listOf("X", "Y", stringResource(R.string.field_52), stringResource(R.string.field_53), stringResource(R.string.field_54), stringResource(R.string.field_55)),
                    initial = editor.nodeInitial().map { fmt(it) },
                    onOk = { v ->
                        dialog = null
                        editor.applyNodes(v)
                    },
                    onCancel = {
                        dialog = null
                        editor.cancelNodes()
                    },
                    onChange = { v -> editor.previewNodes(v) },
                )
            }
            "logoGrid" -> NumberDialog(
                title = stringResource(R.string.dlg_logo_grid),
                labels = listOf(stringResource(R.string.field_48), stringResource(R.string.field_49), stringResource(R.string.field_50), stringResource(R.string.field_51)),
                initial = listOf("6", fmt(ARTBOARD * 0.25f), "1.618", "45"),
                onOk = { v ->
                    dialog = null
                    editor.logoGrid(v)
                },
                onCancel = { dialog = null },
            )
            "guides" -> LaunchedEffect(Unit) {
                dock.openGuides()
                dialog = null
            }
            "guideGrid" -> NumberDialog(
                title = stringResource(R.string.dlg_build_grid),
                labels = listOf(stringResource(R.string.field_47)),
                initial = listOf(fmt(editor.guideStep)),
                onOk = { v ->
                    dialog = null
                    editor.changeGuideStep(v[0])
                },
                onCancel = { dialog = null },
            )
            "image" -> NumberDialog(
                title = stringResource(R.string.dlg_image_fit),
                labels = listOf(stringResource(R.string.field_45), stringResource(R.string.field_03), stringResource(R.string.field_04), stringResource(R.string.field_46)),
                initial = listOf(fmt(reference.size), fmt(reference.x), fmt(reference.y), fmt(reference.opacity)),
                onOk = { v ->
                    dialog = null
                    reference.place(context, v[0], v[1], v[2], v[3])
                },
                onCancel = { dialog = null },
            )
            "appearance" -> editor.selectedShapes.firstOrNull()?.let { first ->
                AppearanceDialog(
                    initial = first.appearanceOrDefault(),
                    onOk = { ap ->
                        dialog = null
                        editor.setAppearance(ap)
                    },
                    onReset = {
                        dialog = null
                        editor.setAppearance(null)
                    },
                    onCancel = { dialog = null },
                )
            }
            "opacity" -> editor.selectedShapes.firstOrNull()?.let { first ->
                val pct = Math.round(((first.color shr 24) and 0xFF).toFloat() / 2.55f).toFloat()
                NumberDialog(
                    title = stringResource(R.string.dlg_opacity),
                    labels = listOf(stringResource(R.string.field_44)),
                    initial = listOf(fmt(pct)),
                    onOk = { v ->
                        dialog = null
                        editor.setOpacity(v[0])
                    },
                    onCancel = { dialog = null },
                )
            }
            "strokewidth" -> editor.borderWidth()?.let { w ->
                NumberDialog(
                    title = stringResource(R.string.dlg_border_width),
                    labels = listOf(stringResource(R.string.field_43)),
                    initial = listOf(fmt(w)),
                    onOk = { v ->
                        dialog = null
                        editor.endBorderPreview(v[0])
                    },
                    onCancel = {
                        dialog = null
                        editor.endBorderPreview(null)
                    },
                    onChange = { v -> editor.previewBorderWidth(v?.getOrNull(0)) },
                )
            }
            "builderopts" -> BuilderOptionsDialog(editor, onClose = { dialog = null }, onGaps = { dialog = "gaps" })
            "gaps" -> NumberDialog(
                title = stringResource(R.string.dlg_close_gaps),
                labels = listOf(stringResource(R.string.field_42, GAP_SIZE_MAX.toInt())),
                initial = listOf(fmt(if (editor.gapSize > 0f) editor.gapSize else 8f)),
                onOk = { v ->
                    dialog = null
                    editor.changeGapSize(v[0])
                },
                onCancel = {
                    dialog = null
                    editor.previewGapSize(null)
                },
                onChange = { v -> editor.previewGapSize(v?.getOrNull(0)) },
            )
            "lpwidth" -> NumberDialog(
                title = stringResource(R.string.dlg_border_thickness),
                labels = listOf(stringResource(R.string.field_41, LP_WIDTH_MAX.toInt())),
                initial = listOf(fmt(editor.lpWidth)),
                onOk = { v ->
                    dialog = null
                    editor.changeLpWidth(v[0])
                },
                onCancel = { dialog = null },
            )
            "pencil" -> NumberDialog(
                title = stringResource(R.string.dlg_freehand),
                labels = listOf(stringResource(R.string.field_39), stringResource(R.string.field_40)),
                initial = listOf(fmt(editor.pencilWidth), fmt(editor.pencilSmooth)),
                onOk = { v ->
                    dialog = null
                    editor.changePencil(v[0], v[1])
                },
                onCancel = { dialog = null },
            )
            "polygon" -> NumberDialog(
                title = stringResource(R.string.dlg_polygon),
                labels = listOf(stringResource(R.string.field_38), stringResource(R.string.field_28), stringResource(R.string.field_12), stringResource(R.string.field_13)),
                initial = listOf("6", "200", "500", "500"),
                onOk = { v ->
                    dialog = null
                    editor.addPolygon(v[0].toInt(), v[1], v[2], v[3])
                },
                onCancel = { dialog = null },
            )
            "gear" -> NumberDialog(
                title = stringResource(R.string.dlg_gear),
                labels = listOf(stringResource(R.string.field_35), stringResource(R.string.field_28), stringResource(R.string.field_36), stringResource(R.string.field_37), stringResource(R.string.field_12), stringResource(R.string.field_13)),
                initial = listOf("12", "250", "18", "30", "500", "500"),
                onOk = { v ->
                    dialog = null
                    editor.addGear(v[0].toInt(), v[1], v[2], v[3], v[4], v[5])
                },
                onCancel = { dialog = null },
            )
            "crescent" -> NumberDialog(
                title = stringResource(R.string.dlg_crescent),
                labels = listOf(stringResource(R.string.field_28), stringResource(R.string.field_33), stringResource(R.string.field_34), stringResource(R.string.field_12), stringResource(R.string.field_13)),
                initial = listOf("250", "85", "40", "500", "500"),
                onOk = { v ->
                    dialog = null
                    editor.addCrescent(v[0], v[1], v[2], v[3], v[4])
                },
                onCancel = { dialog = null },
            )
            "squircle" -> NumberDialog(
                title = stringResource(R.string.dlg_squircle),
                labels = listOf(stringResource(R.string.field_30), stringResource(R.string.field_31), stringResource(R.string.field_32), stringResource(R.string.field_12), stringResource(R.string.field_13)),
                initial = listOf("250", "250", "4", "500", "500"),
                onOk = { v ->
                    dialog = null
                    editor.addSquircle(v[0], v[1], v[2], v[3], v[4])
                },
                onCancel = { dialog = null },
            )
            "flower" -> NumberDialog(
                title = stringResource(R.string.dlg_rose),
                labels = listOf(stringResource(R.string.field_27), stringResource(R.string.field_28), stringResource(R.string.field_29), stringResource(R.string.field_12), stringResource(R.string.field_13)),
                initial = listOf("8", "250", "25", "500", "500"),
                onOk = { v ->
                    dialog = null
                    editor.addFlower(v[0].toInt(), v[1], v[2], v[3], v[4])
                },
                onCancel = { dialog = null },
            )
            "arrow" -> NumberDialog(
                title = stringResource(R.string.dlg_arrow),
                labels = listOf(stringResource(R.string.field_23), stringResource(R.string.field_24), stringResource(R.string.field_25), stringResource(R.string.field_26), stringResource(R.string.field_12), stringResource(R.string.field_13)),
                initial = listOf("500", "200", "80", "35", "500", "500"),
                onOk = { v ->
                    dialog = null
                    editor.addArrow(v[0], v[1], v[2], v[3], v[4], v[5])
                },
                onCancel = { dialog = null },
            )
            "plus" -> NumberDialog(
                title = stringResource(R.string.dlg_cross),
                labels = listOf(stringResource(R.string.field_01), stringResource(R.string.field_22), stringResource(R.string.field_12), stringResource(R.string.field_13)),
                initial = listOf("400", "120", "500", "500"),
                onOk = { v ->
                    dialog = null
                    editor.addPlus(v[0], v[1], v[2], v[3])
                },
                onCancel = { dialog = null },
            )
            "star" -> NumberDialog(
                title = stringResource(R.string.dlg_star),
                labels = listOf(stringResource(R.string.field_20), stringResource(R.string.field_06), stringResource(R.string.field_21), stringResource(R.string.field_12), stringResource(R.string.field_13)),
                initial = listOf("5", "250", "40", "500", "500"),
                onOk = { v ->
                    dialog = null
                    editor.addStar(v[0].toInt(), v[1], v[2], v[3], v[4])
                },
                onCancel = { dialog = null },
            )
            "rect" -> NumberDialog(
                title = stringResource(R.string.dlg_rect),
                labels = listOf(stringResource(R.string.transform_width), stringResource(R.string.transform_height), stringResource(R.string.field_19), stringResource(R.string.field_12), stringResource(R.string.field_13)),
                initial = listOf("400", "250", "0", "500", "500"),
                onOk = { v ->
                    dialog = null
                    editor.addRectangle(v[0], v[1], v[2], v[3], v[4])
                },
                onCancel = { dialog = null },
            )
            "ellipse" -> NumberDialog(
                title = stringResource(R.string.dlg_ellipse),
                labels = listOf(stringResource(R.string.field_17), stringResource(R.string.field_18), stringResource(R.string.field_12), stringResource(R.string.field_13)),
                initial = listOf("250", "150", "500", "500"),
                onOk = { v ->
                    dialog = null
                    editor.addEllipse(v[0], v[1], v[2], v[3])
                },
                onCancel = { dialog = null },
            )
            "arc" -> NumberDialog(
                title = stringResource(R.string.dlg_arc),
                labels = listOf(
                    stringResource(R.string.field_06), stringResource(R.string.field_14),
                    stringResource(R.string.field_15), stringResource(R.string.field_16),
                    stringResource(R.string.field_12), stringResource(R.string.field_13),
                ),
                initial = listOf("250", "0", "-90", "120", "500", "500"),
                onOk = { v ->
                    dialog = null
                    editor.addSector(v[0], v[1], v[2], v[3], v[4], v[5])
                },
                onCancel = { dialog = null },
            )
            "spiral" -> NumberDialog(
                title = stringResource(R.string.dlg_spiral),
                labels = listOf(
                    stringResource(R.string.field_06), stringResource(R.string.field_07), stringResource(R.string.field_08),
                    stringResource(R.string.field_09), stringResource(R.string.field_10), stringResource(R.string.field_11),
                    stringResource(R.string.field_12), stringResource(R.string.field_13),
                ),
                initial = listOf("250", "3", "1", "0", "8", "1", "500", "500"),
                choices = mapOf(5 to listOf(NumberChoice(1f, R.string.choice_clockwise), NumberChoice(-1f, R.string.choice_counter))),
                onOk = { v ->
                    dialog = null
                    editor.addSpiral(v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7])
                },
                onCancel = { dialog = null },
            )
            "rotate" -> if (editor.selectedIds.isNotEmpty()) {
                NumberDialog(
                    title = stringResource(R.string.dlg_rotate),
                    labels = listOf(stringResource(R.string.field_05)),
                    initial = listOf("90"),
                    onOk = { v ->
                        dialog = null
                        editor.rotateSelected(v[0])
                    },
                    onCancel = { dialog = null },
                )
            }
            "mirror" -> if (b != null) {
                NumberDialog(
                    title = stringResource(R.string.dlg_mirror),
                    labels = listOf(stringResource(R.string.field_02), stringResource(R.string.field_03), stringResource(R.string.field_04)),
                    initial = listOf("90", fmt(b.right), fmt(b.centerY())),
                    onOk = { v ->
                        dialog = null
                        editor.mirrorRepeat(v[0], v[1], v[2])
                    },
                    onCancel = { dialog = null },
                )
            }
            "box" -> editor.single?.let { s ->
                val r = s.box
                val labels = when (s.kind) {
                    ShapeKind.Line -> listOf("X", "Y")
                    ShapeKind.Custom -> listOf("X", "Y", stringResource(R.string.transform_width), stringResource(R.string.transform_height))
                    else -> listOf("X", "Y", stringResource(R.string.field_01))
                }
                val initial = when (s.kind) {
                    ShapeKind.Line -> listOf(fmt(r.left), fmt(r.top))
                    ShapeKind.Custom -> listOf(fmt(r.left), fmt(r.top), fmt(r.width()), fmt(r.height()))
                    else -> listOf(fmt(r.left), fmt(r.top), fmt(r.width()))
                }
                NumberDialog(
                    title = stringResource(R.string.dlg_pos_size),
                    labels = labels,
                    initial = initial,
                    onOk = { v ->
                        dialog = null
                        editor.setBox(v)
                    },
                    onCancel = { dialog = null },
                )
            }
        }
    }
}

/** The text of the SVG at an https [link] (up to 5 MB), or null on any failure. Call off the main thread. */
private fun downloadSvg(link: String): String? = try {
    if (!link.startsWith("https://", ignoreCase = true)) {
        null
    } else {
        val c = java.net.URL(link).openConnection() as java.net.HttpURLConnection
        c.connectTimeout = 15_000
        c.readTimeout = 30_000
        c.instanceFollowRedirects = true
        c.setRequestProperty("User-Agent", "Marlin")
        try {
            if (c.responseCode != 200) {
                null
            } else {
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(65536)
                c.inputStream.use { input ->
                    while (out.size() <= 5_000_000) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                    }
                }
                if (out.size() > 5_000_000) null else String(out.toByteArray(), Charsets.UTF_8)
            }
        } finally {
            c.disconnect()
        }
    }
} catch (e: Exception) {
    null
}
