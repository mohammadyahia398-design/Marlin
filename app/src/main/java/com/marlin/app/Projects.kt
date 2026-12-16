package com.marlin.app

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.runtime.CompositionLocalProvider
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import kotlin.concurrent.thread
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.composables.icons.lucide.R as LucideR

/** The longer side of a project's thumbnail, in px. */
private const val THUMB_SIDE = 200

/** One project in the list. */
class ProjectInfo(val id: String, val name: String, val modified: Long, val started: Boolean, val catalog: String? = null)

/** A catalog: a named folder that groups projects. */
class CatalogInfo(val id: String, val name: String)

/** The longer side of a shared picture, in px. */
private const val PROJECT_SHARE_SIDE = 2048

/**
 * The projects kept inside the app: `projects/<id>.json` holds the drawing (what autosave writes) and
 * `projects/<id>.name` its name. A project exists as long as its name file does.
 */
object ProjectStore {
    /** The drawing from before projects existed becomes this one; it keeps the old reference-picture names. */
    const val LEGACY = "m0"

    private fun dir(ctx: Context): File = File(ctx.filesDir, "projects").also { it.mkdirs() }

    fun file(ctx: Context, id: String): File = File(dir(ctx), "$id.json")

    private fun nameFile(ctx: Context, id: String): File = File(dir(ctx), "$id.name")

    /** `<id>.in` holds the id of the catalog a project sits in; no file means no catalog. */
    private fun inFile(ctx: Context, id: String): File = File(dir(ctx), "$id.in")

    private fun catFile(ctx: Context, cid: String): File = File(dir(ctx), "$cid.cat")

    fun catalogs(ctx: Context): List<CatalogInfo> {
        val files = dir(ctx).listFiles { f -> f.isFile && f.extension == "cat" } ?: return emptyList()
        val fallback = ctx.getString(R.string.projects_catalog_default)
        return files.sortedBy { it.lastModified() }.map { f ->
            val name = try {
                f.readText().trim().ifEmpty { fallback }
            } catch (e: Exception) {
                fallback
            }
            CatalogInfo(f.nameWithoutExtension, name)
        }
    }

    fun createCatalog(ctx: Context, name: String): String {
        val cid = "c" + System.currentTimeMillis().toString(36)
        catFile(ctx, cid).writeText(name.trim().ifEmpty { ctx.getString(R.string.projects_catalog_default) })
        return cid
    }

    fun renameCatalog(ctx: Context, cid: String, name: String) {
        val clean = name.trim()
        if (clean.isNotEmpty()) catFile(ctx, cid).writeText(clean)
    }

    /** Deletes the catalog only; its projects stay, with no catalog. */
    fun deleteCatalog(ctx: Context, cid: String) {
        catFile(ctx, cid).delete()
        dir(ctx).listFiles { f -> f.isFile && f.extension == "in" }?.forEach { f ->
            val same = try {
                f.readText().trim() == cid
            } catch (e: Exception) {
                false
            }
            if (same) f.delete()
        }
    }

    fun setCatalog(ctx: Context, id: String, cid: String?) {
        if (cid == null) inFile(ctx, id).delete() else inFile(ctx, id).writeText(cid)
    }

    /** Thumbnails kept while the app runs; a project saved again (newer [modified]) is drawn again. */
    private val thumbs = java.util.concurrent.ConcurrentHashMap<String, Pair<Long, Bitmap>>()

    /** The project's drawing as a small picture on white, or null when it is empty or unreadable. */
    fun thumbnail(ctx: Context, id: String, modified: Long): Bitmap? {
        thumbs[id]?.let { if (it.first == modified) return it.second }
        val json = file(ctx, id)
        if (!json.exists()) return null
        val bmp: Bitmap? = try {
            val shapes = projectFromJson(json.readText())?.filter { !it.hidden }
            val r = if (shapes.isNullOrEmpty()) null else exportRect(shapes, true)
            if (shapes == null || r == null) {
                null
            } else {
                val width = (THUMB_SIDE * minOf(1f, r.width() / r.height())).roundToInt().coerceAtLeast(1)
                renderPng(shapes, width, crop = true, transparent = false)
            }
        } catch (e: Throwable) {
            null
        }
        if (bmp == null) return null
        thumbs[id] = modified to bmp
        return bmp
    }

    /** Moves the single old autosave into the list, once. */
    fun migrate(ctx: Context) {
        val old = File(ctx.filesDir, "autosave.json")
        if (old.exists() && !nameFile(ctx, LEGACY).exists()) {
            if (old.renameTo(file(ctx, LEGACY))) nameFile(ctx, LEGACY).writeText(ctx.getString(R.string.projects_legacy_name))
        }
    }

    fun list(ctx: Context): List<ProjectInfo> {
        val names = dir(ctx).listFiles { f -> f.isFile && f.extension == "name" } ?: return emptyList()
        val cats = catalogs(ctx).map { it.id }.toSet()
        val unnamed = ctx.getString(R.string.projects_unnamed)
        return names.map { n ->
            val id = n.nameWithoutExtension
            val json = file(ctx, id)
            val name = try {
                n.readText().trim().ifEmpty { unnamed }
            } catch (e: Exception) {
                unnamed
            }
            val cid = try {
                inFile(ctx, id).takeIf { it.exists() }?.readText()?.trim()?.takeIf { it in cats }
            } catch (e: Exception) {
                null
            }
            ProjectInfo(id, name, if (json.exists()) json.lastModified() else n.lastModified(), json.exists(), cid)
        }.sortedByDescending { it.modified }
    }

    fun name(ctx: Context, id: String): String = try {
        nameFile(ctx, id).readText().trim().ifEmpty { ctx.getString(R.string.projects_unnamed) }
    } catch (e: Exception) {
        ctx.getString(R.string.projects_default_name)
    }

    /** A name not used yet: «مشروع 1»، «مشروع 2»… */
    fun freshName(ctx: Context): String {
        val used = list(ctx).map { it.name }.toSet()
        var n = used.size + 1
        while (ctx.getString(R.string.projects_fresh_name, n) in used) n++
        return ctx.getString(R.string.projects_fresh_name, n)
    }

    /** A new project whose first board is [w] by [h]; it goes into [catalog] when given. */
    fun create(ctx: Context, name: String, w: Float = ARTBOARD, h: Float = ARTBOARD, catalog: String? = null): String {
        val id = "p" + System.currentTimeMillis().toString(36)
        nameFile(ctx, id).writeText(name.trim().ifEmpty { freshName(ctx) })
        if (w != ARTBOARD || h != ARTBOARD) {
            val board = listOf(Artboard(0f, 0f, w, h, ctx.getString(R.string.projects_board_default)))
            file(ctx, id).writeText(projectToJson(emptyList(), board))
        }
        if (catalog != null) setCatalog(ctx, id, catalog)
        return id
    }

    /** A new project holding a copy of [id]'s drawing and reference picture. Returns its id. */
    fun duplicate(ctx: Context, id: String): String {
        val copy = "p" + System.currentTimeMillis().toString(36)
        val json = file(ctx, id)
        if (json.exists()) json.copyTo(file(ctx, copy), overwrite = true)
        nameFile(ctx, copy).writeText(ctx.getString(R.string.projects_copy_name, name(ctx, id)))
        val into = inFile(ctx, id)
        if (into.exists()) into.copyTo(inFile(ctx, copy), overwrite = true)
        copyReference(ctx, id, copy)
        return copy
    }

    fun rename(ctx: Context, id: String, name: String) {
        val clean = name.trim()
        if (clean.isNotEmpty()) nameFile(ctx, id).writeText(clean)
    }

    fun delete(ctx: Context, id: String) {
        file(ctx, id).delete()
        File(dir(ctx), "$id.json.tmp").delete()
        File(dir(ctx), "$id.json.bad").delete()
        nameFile(ctx, id).delete()
        inFile(ctx, id).delete()
        thumbs.remove(id)
        deleteReference(ctx, id)
    }
}

private fun dateText(time: Long): String =
    SimpleDateFormat("d MMM yyyy", Locale("ar")).format(Date(time))

/** Sends the project's drawing as a PNG on white; an empty project says so. */
private fun shareProject(ctx: Context, id: String) {
    val main = Handler(Looper.getMainLooper())
    thread {
        try {
            val shapes = projectFromJson(ProjectStore.file(ctx, id).readText())?.filter { !it.hidden }
            val r = if (shapes.isNullOrEmpty()) null else exportRect(shapes, true)
            if (shapes == null || r == null) {
                main.post { Toast.makeText(ctx, ctx.getString(R.string.projects_board_empty), Toast.LENGTH_SHORT).show() }
                return@thread
            }
            val width = (PROJECT_SHARE_SIDE * minOf(1f, r.width() / r.height())).roundToInt().coerceAtLeast(1)
            val bmp = renderPng(shapes, width, crop = true, transparent = false) ?: return@thread
            val f = File(File(ctx.cacheDir, "share").apply { mkdirs() }, "Marlin.png")
            f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bmp.recycle()
            val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.share", f)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = ClipData.newRawUri(null, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(send, ctx.getString(R.string.projects_share)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            main.post { ctx.startActivity(chooser) }
        } catch (e: Throwable) {
            main.post { Toast.makeText(ctx, ctx.getString(R.string.projects_share_failed), Toast.LENGTH_SHORT).show() }
        }
    }
}

/** The sizes offered for a new board, in drawing units. */
private val BOARD_SIZES = listOf(
    Triple(R.string.projects_size_square, 1000f, 1000f),
    Triple(R.string.projects_size_portrait, 707f, 1000f),
    Triple(R.string.projects_size_landscape, 1000f, 707f),
    Triple(R.string.projects_size_screen, 1000f, 563f),
)

/** Picks the first board's size for a new project: a ready size, or typed numbers. */
@Composable
private fun NewBoardDialog(onPick: (Float, Float) -> Unit, onCancel: () -> Unit) {
    var custom by remember { mutableStateOf(false) }
    if (custom) {
        NumberDialog(
            title = stringResource(R.string.projects_custom_size_title),
            labels = listOf(stringResource(R.string.transform_width), stringResource(R.string.transform_height)),
            initial = listOf(fmt(ARTBOARD), fmt(ARTBOARD)),
            onOk = { v -> onPick(v[0].coerceIn(BOARD_MIN, BOARD_MAX), v[1].coerceIn(BOARD_MIN, BOARD_MAX)) },
            onCancel = { custom = false },
            okLabel = stringResource(R.string.projects_create),
        )
        return
    }
    SoftDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.projects_board_size_title), fontSize = Dimens.textTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.pad8)) {
                for ((labelRes, w, h) in BOARD_SIZES) {
                    val label = stringResource(labelRes)
                    SoftButton(onClick = { onPick(w, h) }, modifier = Modifier.fillMaxWidth()) { Text("$label  ${fmt(w)}×${fmt(h)}") }
                }
                SoftButton(onClick = { custom = true }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.projects_custom)) }
            }
        },
        confirmButton = { SoftButton(onClick = onCancel) { Text(stringResource(R.string.common_cancel)) } },
    )
}

/** One catalog tab (or «الكل»); a long press on a real catalog opens its menu. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CatalogChip(label: String, selected: Boolean, onClick: () -> Unit, onLongClick: (() -> Unit)? = null) {
    val shape = RoundedCornerShape(Dimens.radius)
    Box(
        Modifier
            .clip(shape)
            .then(if (selected) Modifier.background(Soft.accent, shape) else Modifier.background(Soft.tint, shape))
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = Dimens.pad16, vertical = Dimens.pad8),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (selected) Palette.white else Soft.accentA, fontSize = Dimens.textBody, maxLines = 1)
    }
}

/** The first screen: catalogs on top, the boards in a grid, a button at the bottom for a new board. */
@Composable
fun ProjectsScreen(onOpen: (String) -> Unit) {
    val ctx = LocalContext.current.applicationContext
    var version by remember { mutableIntStateOf(0) }
    val projects = remember(version) {
        ProjectStore.migrate(ctx)
        ProjectStore.list(ctx)
    }
    val catalogs = remember(version) { ProjectStore.catalogs(ctx) }
    var selected by remember { mutableStateOf<String?>(null) }
    val current = selected?.takeIf { id -> catalogs.any { it.id == id } }
    val shown = if (current == null) projects else projects.filter { it.catalog == current }
    var renaming by remember { mutableStateOf<ProjectInfo?>(null) }
    var deleting by remember { mutableStateOf<ProjectInfo?>(null) }
    var moving by remember { mutableStateOf<ProjectInfo?>(null) }
    var settings by remember { mutableStateOf(false) }
    var sizing by remember { mutableStateOf(false) }
    var newCatalog by remember { mutableStateOf(false) }
    var renamingCatalog by remember { mutableStateOf<CatalogInfo?>(null) }
    var deletingCatalog by remember { mutableStateOf<CatalogInfo?>(null) }
    var catalogMenu by remember { mutableStateOf<String?>(null) }
    // What the Settings glass blurs: this screen as last drawn.
    val backLayer = rememberGraphicsLayer()
    val backdrop = remember(backLayer) { Backdrop(backLayer) { version } }

    var headerPx by remember { mutableIntStateOf(0) }
    val headerHeight = with(LocalDensity.current) { headerPx.toDp() }

    CompositionLocalProvider(LocalBackdrop provides backdrop) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Soft.cream)
                .systemBarsPadding(),
        ) {
            // The boards are what the header's glass blurs: they scroll under it. No glass may sit inside this box.
            Box(Modifier.fillMaxSize().backdropSource(backdrop, Soft.cream).padding(horizontal = Dimens.pad16), contentAlignment = Alignment.TopCenter) {
                Box(Modifier.widthIn(max = Dimens.contentMax).fillMaxSize()) {
                if (shown.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            if (current == null) stringResource(R.string.projects_empty_all) else stringResource(R.string.projects_empty_catalog),
                            color = Soft.ink.copy(alpha = 0.7f),
                            fontSize = Dimens.textBody,
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(Dimens.cardMin),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.pad8),
                        verticalArrangement = Arrangement.spacedBy(Dimens.pad16),
                        contentPadding = PaddingValues(top = headerHeight + Dimens.pad8, bottom = Dimens.pad16),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(shown, key = { it.id }) { p ->
                            ProjectCard(
                                p,
                                onOpen = { onOpen(p.id) },
                                onRename = { renaming = p },
                                onMove = { moving = p },
                                onShare = { shareProject(ctx, p.id) },
                                onDuplicate = {
                                    ProjectStore.duplicate(ctx, p.id)
                                    version++
                                },
                                onDelete = { deleting = p },
                            )
                        }
                    }
                }
                }
            }
            Column(
                Modifier
                    .align(Alignment.TopCenter)
                    .onSizeChanged { headerPx = it.height }
                    .padding(horizontal = Dimens.pad8)
                    .widthIn(max = Dimens.contentMax)
                    .fillMaxWidth()
                    .glass(RoundedCornerShape(Dimens.radiusPanel), tint = Palette.white80)
                    .padding(horizontal = Dimens.pad8, vertical = Dimens.pad8),
            ) {
                val withText = LocalConfiguration.current.screenWidthDp >= 600
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Marlin", color = Soft.ink, fontSize = Dimens.textHead, modifier = Modifier.weight(1f))
                    // Select and Import wait for their code: shown, dimmed, doing nothing.
                    GalleryAction(LucideR.drawable.lucide_ic_list_checks, stringResource(R.string.projects_select), withText, enabled = false)
                    GalleryAction(LucideR.drawable.lucide_ic_file_input, stringResource(R.string.projects_import), withText, enabled = false)
                    GalleryAction(LucideR.drawable.lucide_ic_plus, stringResource(R.string.projects_new_board), false) { sizing = true }
                    GalleryAction(LucideR.drawable.lucide_ic_sliders_horizontal, stringResource(R.string.projects_settings_title), false) { settings = true }
                }
                Spacer(Modifier.height(Dimens.pad8))
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.pad8),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CatalogChip(stringResource(R.string.projects_all), current == null, { selected = null })
                    for (c in catalogs) {
                        Box {
                            CatalogChip(c.name, current == c.id, { selected = c.id }, { catalogMenu = c.id })
                            PopMenu(
                                catalogMenu == c.id,
                                listOf(
                                    MenuEntry(stringResource(R.string.projects_rename)) { renamingCatalog = c }.withIcon(LucideR.drawable.lucide_ic_pencil),
                                    MenuEntry(stringResource(R.string.common_delete)) { deletingCatalog = c }.withIcon(LucideR.drawable.lucide_ic_trash_2),
                                ),
                            ) { catalogMenu = null }
                        }
                    }
                    CatalogChip(stringResource(R.string.projects_add_catalog), false, { newCatalog = true })
                }
            }
        }
    }

    if (sizing) {
        NewBoardDialog(
            onPick = { w, h ->
                sizing = false
                onOpen(ProjectStore.create(ctx, ProjectStore.freshName(ctx), w, h, current))
            },
            onCancel = { sizing = false },
        )
    }
    if (newCatalog) {
        RenameDialog(
            initial = stringResource(R.string.projects_catalog_n, catalogs.size + 1),
            onOk = { text ->
                newCatalog = false
                selected = ProjectStore.createCatalog(ctx, text)
                version++
            },
            onCancel = { newCatalog = false },
            title = stringResource(R.string.projects_catalog_new_title),
        )
    }
    renamingCatalog?.let { c ->
        RenameDialog(
            initial = c.name,
            onOk = { text ->
                renamingCatalog = null
                ProjectStore.renameCatalog(ctx, c.id, text)
                version++
            },
            onCancel = { renamingCatalog = null },
            title = stringResource(R.string.projects_catalog_name_title),
        )
    }
    deletingCatalog?.let { c ->
        SoftDialog(
            onDismissRequest = { deletingCatalog = null },
            title = { Text(stringResource(R.string.projects_catalog_delete_title), fontSize = Dimens.textTitle) },
            text = { Text(stringResource(R.string.projects_catalog_delete_msg, c.name), color = Soft.inkNow, fontSize = Dimens.textBody) },
            confirmButton = {
                SoftButton(onClick = {
                    deletingCatalog = null
                    if (selected == c.id) selected = null
                    ProjectStore.deleteCatalog(ctx, c.id)
                    version++
                }) { Text(stringResource(R.string.common_delete)) }
            },
            dismissButton = { SoftButton(onClick = { deletingCatalog = null }) { Text(stringResource(R.string.common_cancel)) } },
        )
    }
    moving?.let { p ->
        SoftDialog(
            onDismissRequest = { moving = null },
            title = { Text(stringResource(R.string.projects_move_title), fontSize = Dimens.textTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.pad8)) {
                    SoftButton(
                        onClick = {
                            moving = null
                            ProjectStore.setCatalog(ctx, p.id, null)
                            version++
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.projects_no_catalog)) }
                    for (c in catalogs) {
                        SoftButton(
                            onClick = {
                                moving = null
                                ProjectStore.setCatalog(ctx, p.id, c.id)
                                version++
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(c.name) }
                    }
                    if (catalogs.isEmpty()) {
                        Text(stringResource(R.string.projects_move_hint), color = Soft.inkNow.copy(alpha = 0.6f), fontSize = Dimens.textBody)
                    }
                }
            },
            confirmButton = { SoftButton(onClick = { moving = null }) { Text(stringResource(R.string.common_close)) } },
        )
    }
    if (settings) {
        val versionName = remember { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName.orEmpty() }
        var motionMode by remember { mutableIntStateOf(MotionPrefs.mode) }
        CompositionLocalProvider(LocalBackdrop provides backdrop) {
            SoftDialog(
                onDismissRequest = { settings = false },
                blur = true,
                title = { Text(stringResource(R.string.projects_settings_title), fontSize = Dimens.textTitle) },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        SettingsSection(stringResource(R.string.settings_section_display))
                        Text(
                            stringResource(R.string.settings_motion),
                            fontSize = Dimens.textBody,
                            modifier = Modifier.padding(top = Dimens.pad8),
                        )
                        Row(
                            Modifier.fillMaxWidth().padding(top = Dimens.pad8).selectableGroup(),
                            horizontalArrangement = Arrangement.spacedBy(Dimens.pad8),
                        ) {
                            listOf(
                                MotionPrefs.AUTO to R.string.settings_motion_auto,
                                MotionPrefs.ON to R.string.settings_motion_on,
                                MotionPrefs.OFF to R.string.settings_motion_off,
                            ).forEach { (mode, label) ->
                                SoftChip(
                                    selected = motionMode == mode,
                                    onClick = {
                                        motionMode = mode
                                        MotionPrefs.setMode(ctx, mode)
                                    },
                                    label = {
                                        Box(
                                            Modifier.fillMaxWidth().heightIn(min = Dimens.touch - Dimens.pad8 * 2),
                                            contentAlignment = Alignment.Center,
                                        ) { Text(stringResource(label), fontSize = Dimens.textBody) }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        Text(
                            stringResource(R.string.settings_motion_hint),
                            color = Palette.white80,
                            fontSize = Dimens.textRead,
                            modifier = Modifier.padding(top = Dimens.pad8),
                        )
                        SettingsSection(stringResource(R.string.settings_section_about), Modifier.padding(top = Dimens.pad16))
                        Text(
                            stringResource(R.string.projects_version, versionName),
                            fontSize = Dimens.textBody,
                            modifier = Modifier.padding(top = Dimens.pad8),
                        )
                    }
                },
                confirmButton = { SoftButton(onClick = { settings = false }) { Text(stringResource(R.string.common_close)) } },
            )
        }
    }
    renaming?.let { p ->
        RenameDialog(
            initial = p.name,
            onOk = { text ->
                renaming = null
                ProjectStore.rename(ctx, p.id, text)
                version++
            },
            onCancel = { renaming = null },
            title = stringResource(R.string.projects_name_title),
        )
    }
    deleting?.let { p ->
        SoftDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.projects_delete_title), fontSize = Dimens.textTitle) },
            text = { Text(stringResource(R.string.projects_delete_msg, p.name), color = Soft.inkNow, fontSize = Dimens.textBody) },
            confirmButton = {
                SoftButton(onClick = {
                    deleting = null
                    ProjectStore.delete(ctx, p.id)
                    version++
                }) { Text(stringResource(R.string.common_delete)) }
            },
            dismissButton = { SoftButton(onClick = { deleting = null }) { Text(stringResource(R.string.common_cancel)) } },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ProjectCard(
    p: ProjectInfo,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onMove: () -> Unit,
    onShare: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    val ctx = LocalContext.current.applicationContext
    val thumb by produceState<ImageBitmap?>(null, p.id, p.modified) {
        value = withContext(Dispatchers.Default) { ProjectStore.thumbnail(ctx, p.id, p.modified)?.asImageBitmap() }
    }
    Box {
        Column(
            Modifier
                .fillMaxWidth()
                .combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onOpen,
                    onLongClick = { menu = true },
                ),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.8f)
                    .floating(RoundedCornerShape(Dimens.radius), Dimens.pad4)
                    .clip(RoundedCornerShape(Dimens.radius))
                    .background(Palette.white),
                contentAlignment = Alignment.Center,
            ) {
                val img = thumb
                if (img != null) {
                    Image(img, null, Modifier.fillMaxSize().padding(Dimens.pad4), contentScale = ContentScale.Fit)
                } else {
                    Icon(
                        androidx.compose.ui.res.painterResource(LucideR.drawable.lucide_ic_image),
                        null,
                        tint = Soft.ink.copy(alpha = 0.25f),
                        modifier = Modifier.size(Dimens.iconLarge),
                    )
                }
            }
            Spacer(Modifier.height(Dimens.pad4))
            Text(p.name, color = Soft.ink, fontSize = Dimens.textBody, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(dateText(p.modified), color = Soft.ink.copy(alpha = 0.7f), fontSize = Dimens.textRead, maxLines = 1)
        }
        // The same menu as the long press, in sight.
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .size(Dimens.touch)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClickLabel = stringResource(R.string.topbar_more),
                    role = Role.Button,
                ) { menu = true },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                androidx.compose.ui.res.painterResource(R.drawable.ic_marlin_more),
                stringResource(R.string.topbar_more),
                tint = Soft.ink,
                modifier = Modifier.background(Palette.white.copy(alpha = 0.8f), CircleShape).padding(Dimens.pad4).size(Dimens.icon),
            )
        }
        // One row of icons, as Procreate's gallery menu: the names are spoken and show on a long press; delete wears the coral.
        PopMenu(menu, { menu = false }) {
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.pad4)) {
                IconTap(LucideR.drawable.lucide_ic_pencil, stringResource(R.string.projects_rename), onClick = { menu = false; onRename() })
                IconTap(LucideR.drawable.lucide_ic_folder, stringResource(R.string.projects_move_title), onClick = { menu = false; onMove() })
                IconTap(LucideR.drawable.lucide_ic_share_2, stringResource(R.string.projects_share), onClick = { menu = false; onShare() })
                IconTap(LucideR.drawable.lucide_ic_copy, stringResource(R.string.projects_duplicate), onClick = { menu = false; onDuplicate() })
                IconTap(LucideR.drawable.lucide_ic_trash_2, stringResource(R.string.common_delete), onClick = { menu = false; onDelete() }, tint = Palette.coral)
            }
        }
    }
}

/** A group title in the Settings sheet: a hairline above a heading the screen reader can jump to. */
/** One action of the gallery header: its icon on a phone, icon and word on a tablet; [enabled] false shows it dimmed and inert. */
@Composable
private fun GalleryAction(icon: Int, name: String, withText: Boolean, enabled: Boolean = true, onClick: () -> Unit = {}) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.86f else 1f, pressSpring(), label = "galleryPress")
    val ink = if (enabled) Soft.ink else Soft.ink.copy(alpha = 0.4f)
    Row(
        Modifier
            .defaultMinSize(minWidth = Dimens.touch, minHeight = Dimens.touch)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                enabled = enabled,
                interactionSource = source,
                indication = null,
                onClickLabel = name,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = Dimens.pad8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            androidx.compose.ui.res.painterResource(icon),
            if (withText) null else name,
            tint = ink,
            modifier = Modifier.size(Dimens.iconLarge),
        )
        if (withText) {
            Spacer(Modifier.width(Dimens.pad4))
            Text(name, color = ink, fontSize = Dimens.textBody, maxLines = 1)
        }
    }
}

@Composable
private fun SettingsSection(title: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(Dimens.hairline).background(Palette.white20))
        Text(
            title,
            fontSize = Dimens.textBody,
            color = Palette.white80,
            modifier = Modifier.padding(top = Dimens.pad8).semantics { heading() },
        )
    }
}
