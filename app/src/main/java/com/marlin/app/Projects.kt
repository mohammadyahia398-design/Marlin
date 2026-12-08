package com.marlin.app

import android.content.Context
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.composables.icons.lucide.R as LucideR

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

    fun rename(ctx: Context, id: String, name: String) {
        val clean = name.trim()
        if (clean.isNotEmpty()) nameFile(ctx, id).writeText(clean)
    }

    fun delete(ctx: Context, id: String) {
        file(ctx, id).delete()
        File(dir(ctx), "$id.json.tmp").delete()
        File(dir(ctx), "$id.json.bad").delete()
        nameFile(ctx, id).delete()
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
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.widthIn(max = 640.dp).fillMaxWidth().weight(1f)) {
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("مشاريعي", color = Soft.ink, fontSize = 28.sp, modifier = Modifier.weight(1f))
                SoftButton(onClick = { creating = true }, primary = true) {
                    androidx.compose.material3.Icon(
                        androidx.compose.ui.res.painterResource(LucideR.drawable.lucide_ic_plus),
                        null,
                        modifier = Modifier.size(18.dp),
                    )
                    Text("  مشروع جديد")
                }
            }
            Spacer(Modifier.height(16.dp))
            if (projects.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "لا توجد مشاريع بعد. اضغط «مشروع جديد» لتبدأ.",
                        color = Soft.ink.copy(alpha = 0.6f),
                        fontSize = 15.sp,
                    )
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
                    items(projects, key = { it.id }) { p ->
                        ProjectCard(
                            p,
                            onOpen = { onOpen(p.id) },
                            onRename = { renaming = p },
                            onDelete = { deleting = p },
                        )
                    }
                    item { Spacer(Modifier.height(24.dp)) }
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
            title = { Text("حذف المشروع", fontSize = 18.sp) },
            text = { Text("سيُحذف «${p.name}» نهائيًا ولا يمكن استرجاعه.", color = Soft.ink, fontSize = 15.sp) },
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
private fun ProjectCard(p: ProjectInfo, onOpen: () -> Unit, onRename: () -> Unit, onDelete: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(22.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .floating(shape, 8.dp)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onOpen)
            .padding(start = 18.dp, end = 6.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(p.name, color = Soft.ink, fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Text(
                if (p.started) dateText(p.modified) else "فارغ · " + dateText(p.modified),
                color = Soft.ink.copy(alpha = 0.55f),
                fontSize = 13.sp,
            )
        }
        Box {
            Box(
                Modifier
                    .size(44.dp)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { menu = true },
                contentAlignment = Alignment.Center,
            ) {
                Text("⋯", color = Soft.ink, fontSize = 24.sp)
            }
            MenuItems(
                menu,
                listOf(
                    MenuEntry("إعادة تسمية") { onRename() }.withIcon(LucideR.drawable.lucide_ic_pencil),
                    MenuEntry("حذف") { onDelete() }.withIcon(LucideR.drawable.lucide_ic_trash_2),
                ),
            ) { menu = false }
        }
    }
}
