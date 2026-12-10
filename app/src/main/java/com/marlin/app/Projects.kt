package com.marlin.app

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
class ProjectInfo(val id: String, val name: String, val modified: Long, val started: Boolean)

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
            if (old.renameTo(file(ctx, LEGACY))) nameFile(ctx, LEGACY).writeText("مشروعي")
        }
    }

    fun list(ctx: Context): List<ProjectInfo> {
        val names = dir(ctx).listFiles { f -> f.isFile && f.extension == "name" } ?: return emptyList()
        return names.map { n ->
            val id = n.nameWithoutExtension
            val json = file(ctx, id)
            val name = try {
                n.readText().trim().ifEmpty { "بلا اسم" }
            } catch (e: Exception) {
                "بلا اسم"
            }
            ProjectInfo(id, name, if (json.exists()) json.lastModified() else n.lastModified(), json.exists())
        }.sortedByDescending { it.modified }
    }

    fun name(ctx: Context, id: String): String = try {
        nameFile(ctx, id).readText().trim().ifEmpty { "بلا اسم" }
    } catch (e: Exception) {
        "مشروع"
    }

    /** A name not used yet: «مشروع 1»، «مشروع 2»… */
    fun freshName(ctx: Context): String {
        val used = list(ctx).map { it.name }.toSet()
        var n = used.size + 1
        while ("مشروع $n" in used) n++
        return "مشروع $n"
    }

    fun create(ctx: Context, name: String): String {
        val id = "p" + System.currentTimeMillis().toString(36)
        nameFile(ctx, id).writeText(name.trim().ifEmpty { freshName(ctx) })
        return id
    }

    /** A new project holding a copy of [id]'s drawing and reference picture. Returns its id. */
    fun duplicate(ctx: Context, id: String): String {
        val copy = "p" + System.currentTimeMillis().toString(36)
        val json = file(ctx, id)
        if (json.exists()) json.copyTo(file(ctx, copy), overwrite = true)
        nameFile(ctx, copy).writeText(name(ctx, id) + " (نسخة)")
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
        thumbs.remove(id)
        deleteReference(ctx, id)
    }
}

private fun dateText(time: Long): String =
    SimpleDateFormat("d MMM yyyy، HH:mm", Locale("ar")).format(Date(time))

/** The first screen: every project, a button for a new one, tap to open, «⋯» to rename or delete. */
@Composable
fun ProjectsScreen(onOpen: (String) -> Unit) {
    val ctx = LocalContext.current.applicationContext
    var version by remember { mutableIntStateOf(0) }
    val projects = remember(version) {
        ProjectStore.migrate(ctx)
        ProjectStore.list(ctx)
    }
    var renaming by remember { mutableStateOf<ProjectInfo?>(null) }
    var deleting by remember { mutableStateOf<ProjectInfo?>(null) }
    var creating by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(Soft.cream)
            .systemBarsPadding()
            .padding(horizontal = Dimens.pad16),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.widthIn(max = Dimens.contentMax).fillMaxWidth().weight(1f)) {
            Spacer(Modifier.height(Dimens.pad16))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("مشاريعي", color = Soft.ink, fontSize = Dimens.textHead, modifier = Modifier.weight(1f))
                SoftButton(onClick = { creating = true }, primary = true) {
                    androidx.compose.material3.Icon(
                        androidx.compose.ui.res.painterResource(LucideR.drawable.lucide_ic_plus),
                        null,
                        modifier = Modifier.size(Dimens.iconInline),
                    )
                    Text("  مشروع جديد")
                }
            }
            Spacer(Modifier.height(Dimens.pad16))
            if (projects.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "لا توجد مشاريع بعد. اضغط «مشروع جديد» لتبدأ.",
                        color = Soft.ink.copy(alpha = 0.6f),
                        fontSize = Dimens.textBody,
                    )
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(Dimens.pad12), modifier = Modifier.fillMaxSize()) {
                    items(projects, key = { it.id }) { p ->
                        ProjectCard(
                            p,
                            onOpen = { onOpen(p.id) },
                            onRename = { renaming = p },
                            onDuplicate = {
                                ProjectStore.duplicate(ctx, p.id)
                                version++
                            },
                            onDelete = { deleting = p },
                        )
                    }
                    item { Spacer(Modifier.height(Dimens.pad24)) }
                }
            }
        }
    }

    if (creating) {
        RenameDialog(
            initial = remember { ProjectStore.freshName(ctx) },
            onOk = { text ->
                creating = false
                onOpen(ProjectStore.create(ctx, text))
            },
            onCancel = { creating = false },
            title = "مشروع جديد",
        )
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
            title = "اسم المشروع",
        )
    }
    deleting?.let { p ->
        SoftDialog(
            onDismissRequest = { deleting = null },
            title = { Text("حذف المشروع", fontSize = Dimens.textTitle) },
            text = { Text("سيُحذف «${p.name}» نهائيًا ولا يمكن استرجاعه.", color = Soft.ink, fontSize = Dimens.textBody) },
            confirmButton = {
                SoftButton(onClick = {
                    deleting = null
                    ProjectStore.delete(ctx, p.id)
                    version++
                }) { Text("حذف") }
            },
            dismissButton = { SoftButton(onClick = { deleting = null }) { Text("إلغاء") } },
        )
    }
}

@Composable
private fun ProjectCard(p: ProjectInfo, onOpen: () -> Unit, onRename: () -> Unit, onDuplicate: () -> Unit, onDelete: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val ctx = LocalContext.current.applicationContext
    val thumb by produceState<ImageBitmap?>(null, p.id, p.modified) {
        value = withContext(Dispatchers.Default) { ProjectStore.thumbnail(ctx, p.id, p.modified)?.asImageBitmap() }
    }
    val shape = RoundedCornerShape(Dimens.radiusCard)
    Row(
        Modifier
            .fillMaxWidth()
            .floating(shape, Dimens.pad8)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onOpen)
            .padding(start = Dimens.pad12, end = Dimens.pad8, top = Dimens.pad12, bottom = Dimens.pad12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(Dimens.thumbBig).clip(RoundedCornerShape(Dimens.radiusTile)).background(Color.White),
            contentAlignment = Alignment.Center,
        ) {
            val img = thumb
            if (img != null) {
                Image(img, null, Modifier.fillMaxSize().padding(Dimens.pad4), contentScale = ContentScale.Fit)
            } else {
                androidx.compose.material3.Icon(
                    androidx.compose.ui.res.painterResource(LucideR.drawable.lucide_ic_image),
                    null,
                    tint = Soft.ink.copy(alpha = 0.25f),
                    modifier = Modifier.size(Dimens.iconLarge),
                )
            }
        }
        Spacer(Modifier.width(Dimens.pad12))
        Column(Modifier.weight(1f)) {
            Text(p.name, color = Soft.ink, fontSize = Dimens.textTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(Dimens.pad4))
            Text(
                if (p.started) dateText(p.modified) else "فارغ · " + dateText(p.modified),
                color = Soft.ink.copy(alpha = 0.55f),
                fontSize = Dimens.textBody,
            )
        }
        Box {
            Box(
                Modifier
                    .size(Dimens.touchBig)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { menu = true },
                contentAlignment = Alignment.Center,
            ) {
                Text("⋯", color = Soft.ink, fontSize = Dimens.textHead)
            }
            MenuItems(
                menu,
                listOf(
                    MenuEntry("إعادة تسمية") { onRename() }.withIcon(LucideR.drawable.lucide_ic_pencil),
                    MenuEntry("نسخ المشروع") { onDuplicate() }.withIcon(LucideR.drawable.lucide_ic_copy),
                    MenuEntry("حذف") { onDelete() }.withIcon(LucideR.drawable.lucide_ic_trash_2),
                ),
            ) { menu = false }
        }
    }
}
