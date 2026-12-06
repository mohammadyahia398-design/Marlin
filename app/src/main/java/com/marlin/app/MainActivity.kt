package com.marlin.app

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.IOException
import kotlin.concurrent.thread

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                MarlinScreen()
            }
        }
        Prediction.attach(window.decorView)
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        Prediction.feed(ev)
        return super.dispatchTouchEvent(ev)
    }
}

@Composable
fun MarlinScreen() {
    val editor = remember { Editor() }
    val reference = remember { Reference() }
    var dialog by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val main = remember { Handler(Looper.getMainLooper()) }
    fun flash(msg: String) {
        note = msg
        main.postDelayed({ if (note == msg) note = null }, 6000)
    }
    val saveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            val bytes = projectToJson(editor.shapes).toByteArray(Charsets.UTF_8)
            val resolver = context.contentResolver
            thread {
                val msg = try {
                    val out = resolver.openOutputStream(uri, "wt") ?: throw IOException("no stream")
                    out.use { it.write(bytes) }
                    "تم حفظ المشروع"
                } catch (e: Exception) {
                    "تعذّر حفظ المشروع"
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
            note = "جارٍ الفتح…"
            thread {
                val loaded = try {
                    val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                    if (bytes != null && bytes.size <= 20_000_000) {
                        projectFromJson(String(bytes, Charsets.UTF_8))
                    } else {
                        null
                    }
                } catch (e: Exception) {
                    null
                }
                main.post {
                    if (loaded == null) {
                        flash("ملف غير صالح: اختر ملف مشروع Marlin")
                    } else {
                        editor.loadProject(loaded)
                        flash("تم فتح المشروع (يمكنك التراجع)")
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
            note = "جارٍ فتح الصورة…"
            thread {
                val bitmap = importReference(app, uri)
                main.post {
                    if (bitmap == null) {
                        flash("تعذّر فتح الصورة (الحد 30 ميجابايت)")
                    } else {
                        reference.show(bitmap)
                        reference.place(app, 100f, ARTBOARD / 2f, ARTBOARD / 2f, 40f)
                        flash("الصورة خلف الرسم، ولا تظهر في التصدير")
                    }
                }
            }
        }
    }
    Autosave(editor, reference)

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.White)
            .systemBarsPadding(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(
                painterResource(R.drawable.logo),
                contentDescription = null,
                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)),
            )
            Text("Marlin", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        ActionRow {
            ActionButton("ملاءمة", enabled = true) { editor.fit() }
            ActionButton(
                if (editor.guidesOn) "✓ محاذاة" else "محاذاة",
                enabled = true,
            ) { editor.toggleGuides() }
            ActionButton(
                if (editor.guideGridOn) "✓ شبكة" else "شبكة",
                enabled = true,
            ) { editor.toggleGuideGrid() }
            if (editor.guideGridOn) {
                ActionButton("مسافة الشبكة: ${fmt(editor.guideStep)}", enabled = true) { dialog = "guideGrid" }
            }
            ActionButton(editor.golden.label, enabled = true) { editor.cycleGolden() }
            ActionButton("تراجع", enabled = editor.canUndo) { editor.undo() }
            ActionButton("إعادة", enabled = editor.canRedo) { editor.redo() }
            ActionButton(
                if (editor.multiSelect) "✓ تحديد متعدد" else "تحديد متعدد",
                enabled = true,
            ) { editor.toggleMultiSelect() }
            ActionButton("تكرار", enabled = editor.selectedIds.isNotEmpty()) { editor.duplicateSelected() }
            ActionButton("حذف", enabled = editor.selectedIds.isNotEmpty()) { editor.deleteSelected() }
            ActionButton("طبقات", enabled = true) {
                editor.selectTool(Tool.Select)
                dialog = "layers"
            }
            ActionButton("حفظ", enabled = editor.shapes.isNotEmpty()) { saveLauncher.launch("Marlin-project.json") }
            ActionButton("فتح", enabled = true) { openLauncher.launch(arrayOf("*/*")) }
            ActionButton("تصدير", enabled = editor.visibleShapes.isNotEmpty()) { dialog = "export" }
            ActionButton("معاينة", enabled = editor.visibleShapes.isNotEmpty()) { dialog = "preview" }
            ActionButton("صورة مرجعية", enabled = true) { imageLauncher.launch(arrayOf("image/*")) }
            if (reference.image != null) {
                ActionButton("ضبط الصورة", enabled = true) { dialog = "image" }
                ActionButton("إزالة الصورة", enabled = true) { reference.remove(context) }
            }
        }
        if (editor.tool == Tool.Corner) {
            ActionRow {
                ActionButton(
                    if (editor.allCorners) "✓ كل الزوايا" else "كل الزوايا",
                    enabled = true,
                ) { editor.toggleAllCorners() }
                ActionButton("زوايا حادة", enabled = editor.single?.corners?.isNotEmpty() == true) {
                    editor.sharpenCorners()
                }
            }
        } else if (editor.tool == Tool.Point) {
            val a = editor.activeAnchorData
            ActionRow {
                ActionButton(
                    if (editor.pointMulti) "✓ عدة نقاط" else "عدة نقاط",
                    enabled = true,
                ) { editor.togglePointMulti() }
                if (editor.pointMulti) {
                    val count = editor.chosenPoints.size
                    ActionButton("كل النقاط", enabled = editor.single != null) { editor.chooseAllPoints() }
                    ActionButton("إلغاء التحديد", enabled = count > 0) { editor.clearPoints() }
                    ActionButton("حذف النقاط ($count)", enabled = count > 0) { editor.deleteChosenPoints() }
                }
                ActionButton(
                    if (a?.smooth == true) "نقطة حادة" else "نقطة ناعمة",
                    enabled = a != null,
                ) { editor.toggleSmooth() }
                ActionButton("مقابض مستقلة", enabled = a?.smooth == true) { editor.breakHandles() }
                ActionButton("حذف نقطة", enabled = a != null) { editor.deleteSelectedPoint() }
            }
        } else if (editor.tool == Tool.Builder) {
            ActionRow {
                for (m in BuildMode.entries) {
                    ActionButton(if (editor.buildMode == m) "✓ ${m.label}" else m.label, enabled = true) {
                        editor.chooseBuildMode(m)
                    }
                }
                ActionButton("تم", enabled = true) { editor.finishBuild() }
                ActionButton("إلغاء", enabled = true) { editor.cancelBuild() }
            }
            ActionRow { BuilderSwatches(editor) }
        } else if (editor.tool == Tool.Squares) {
            val any = editor.filled.isNotEmpty()
            ActionRow {
                ActionButton("الشبكة: ${editor.squares.cols} × ${editor.squares.rows}", enabled = !any) {
                    dialog = "squares"
                }
                ActionButton(if (editor.erasing) "✓ ممحاة" else "ممحاة", enabled = true) { editor.toggleErasing() }
                ActionButton("مسح", enabled = any) { editor.clearSquares() }
                ActionButton("تم", enabled = true) { editor.finishSquares() }
                ActionButton("إلغاء", enabled = true) { editor.cancelSquares() }
            }
        } else if (editor.tool == Tool.Pen) {
            val n = editor.penAnchors.size
            ActionRow {
                ActionButton("إنهاء", enabled = n >= 2) { editor.finishPen(false) }
                ActionButton("إغلاق", enabled = n >= 3) { editor.finishPen(true) }
                ActionButton("إلغاء", enabled = n >= 1) { editor.cancelPen() }
            }
        } else if (editor.tool == Tool.Board) {
            val n = editor.boardPoints.size
            ActionRow {
                ActionButton("إنهاء", enabled = n >= 2) { editor.finishBoard(false) }
                ActionButton("إغلاق", enabled = n >= 3) { editor.finishBoard(true) }
                ActionButton("إلغاء", enabled = n >= 1) { editor.cancelBoard() }
                ActionButton("المسافة: ${fmt(editor.gridStep)}", enabled = n == 0) { dialog = "grid" }
            }
        } else {
            val many = editor.selectedIds.size >= 2
            ActionRow {
                ActionButton("لون", enabled = editor.selectedIds.isNotEmpty()) { dialog = "color" }
                val three = editor.selectedIds.size >= 3
                ActionButton("توزيع أفقي", enabled = three) { editor.distributeSelected(true) }
                ActionButton("توزيع عمودي", enabled = three) { editor.distributeSelected(false) }
                ActionButton("دمج", enabled = many) { editor.combine(BoolOp.Union) }
                ActionButton("طرح", enabled = many) { editor.combine(BoolOp.Difference) }
                ActionButton("تقاطع", enabled = many) { editor.combine(BoolOp.Intersect) }
                ActionButton("تقسيم", enabled = many) { editor.combine(BoolOp.Split) }
                val styled = editor.selectedShapes.firstOrNull { it.kind != ShapeKind.Line }
                ActionButton(styled?.style?.label ?: "تعبئة", enabled = styled != null) { editor.cycleStyle() }
                ActionButton("تكرار دائري", enabled = editor.selectedIds.isNotEmpty()) { dialog = "radial" }
                ActionButton("تناظر", enabled = editor.selectedIds.isNotEmpty()) { dialog = "mirror" }
                ActionButton("قيم", enabled = editor.single != null) { dialog = "box" }
                val any = editor.selectedIds.isNotEmpty()
                ActionButton("تدوير", enabled = any) { dialog = "rotate" }
                ActionButton("قلب أفقي", enabled = any) { editor.flipSelected(true) }
                ActionButton("قلب عمودي", enabled = any) { editor.flipSelected(false) }
            }
            if (editor.selectedIds.isNotEmpty()) {
                ActionRow {
                    for (edge in Edge.entries) {
                        ActionButton(edge.label, enabled = true) { editor.alignSelected(edge) }
                    }
                    ActionButton("قناع القص", enabled = many) { editor.clipSelected() }
                }
            }
            ActionRow {
                val sel = editor.selectedShapes
                val anySel = sel.isNotEmpty()
                val lines = sel.count { it.kind == ShapeKind.Line }
                ActionButton("استبعاد", enabled = many) { editor.combine(BoolOp.Xor) }
                ActionButton("طرح الخلف", enabled = many) { editor.combine(BoolOp.MinusBack) }
                ActionButton("قص بخط", enabled = lines == 1 && sel.size >= 2) { editor.cutByLine() }
                ActionButton("توسيع", enabled = anySel) { dialog = "grow" }
                ActionButton("تضييق", enabled = anySel) { dialog = "shrink" }
                ActionButton(
                    "تحويل الحد",
                    enabled = sel.any { it.kind != ShapeKind.Line && it.style != PaintStyle.Fill },
                ) { editor.outlineSelected() }
                ActionButton("تبسيط", enabled = anySel) { dialog = "simplify" }
                ActionButton("للأمام", enabled = anySel) { editor.bringToFront() }
                ActionButton("للخلف", enabled = anySel) { editor.sendToBack() }
                ActionButton("مضلع", enabled = true) { dialog = "polygon" }
                ActionButton("نجمة", enabled = true) { dialog = "star" }
            }
        }
        Text(
            note ?: editor.message ?: when {
                editor.tool == Tool.Corner -> when {
                    editor.single == null -> "المس شكلًا لإظهار زواياه"
                    editor.single?.cornerList.isNullOrEmpty() -> "هذا الشكل لا يحتوي زوايا"
                    else -> "اسحب نقطة الزاوية نحو الداخل لتدويرها"
                }
                editor.tool == Tool.Squares -> "المس أو اسحب لتعبئة المربعات، ثم «تم». إصبعان للتكبير"
                editor.tool == Tool.Builder -> when (editor.buildMode) {
                    BuildMode.Merge -> "اسحب فوق الأجزاء لدمجها، أو المس جزءًا لفصله. ثم «تم»"
                    BuildMode.Delete -> "المس أو اسحب فوق الأجزاء لحذفها"
                    BuildMode.Paint -> "اختر لونًا ثم المس الأجزاء"
                }
                editor.tool == Tool.Point && editor.pointMulti && editor.single != null ->
                    "المس النقاط لتحديدها، واسحب إحداها لتحريكها معًا"
                editor.tool == Tool.Point -> when {
                    editor.single == null -> "المس شكلًا لإظهار نقاطه"
                    editor.activeAnchor == null -> "اسحب نقطة، أو المس مقطعًا لإضافة نقطة"
                    else -> "اسحب النقطة أو مقبضها. المس مقطعًا لإضافة نقطة"
                }
                editor.tool == Tool.Pen -> "المس لوضع نقطة، واسحب لعمل منحنى. المس النقطة الأولى للإغلاق"
                editor.tool == Tool.Board -> "المس النقاط بالتتابع. ضغطة مطوّلة على خط = قوس (اسحب لتغييره)"
                editor.multiSelect -> "المس الأشكال لتحديدها، والأول (البرتقالي) هو الأساس في الطرح"
                editor.tool != Tool.Select -> "اسحب على اللوحة للرسم"
                else -> "للدمج أو القص: فعّل «تحديد متعدد»"
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            fontSize = 12.sp,
        )

        CanvasArea(editor, reference, Modifier.weight(1f).fillMaxWidth())

        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ToolButton("تحديد", editor.tool == Tool.Select) { editor.selectTool(Tool.Select) }
            ToolButton("دائرة", editor.tool == Tool.Circle) { editor.selectTool(Tool.Circle) }
            ToolButton("مربع", editor.tool == Tool.Square) { editor.selectTool(Tool.Square) }
            ToolButton("خط", editor.tool == Tool.Line) { editor.selectTool(Tool.Line) }
            ToolButton("زوايا", editor.tool == Tool.Corner) { editor.useCornerTool() }
            ToolButton("نقاط", editor.tool == Tool.Point) { editor.selectTool(Tool.Point) }
            ToolButton("قلم", editor.tool == Tool.Pen) { editor.selectTool(Tool.Pen) }
            ToolButton("بورد", editor.tool == Tool.Board) { editor.selectTool(Tool.Board) }
            ToolButton("بنّاء", editor.tool == Tool.Builder) { editor.useBuilder() }
            ToolButton("مربعات", editor.tool == Tool.Squares) { editor.useSquares() }
            ToolButton("نص", false) { dialog = "text" }
        }
    }

    val b = editor.selectionBounds()
    when (dialog) {
        "export" -> ExportDialog(
            onOk = { o ->
                dialog = null
                note = "جارٍ التصدير…"
                val shapes = editor.visibleShapes
                val app = context.applicationContext
                thread {
                    val msg = exportAll(app, shapes, o)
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
                title = "تكرار دائري",
                labels = listOf("عدد النسخ", "نصف القطر", "زاوية البداية", "زاوية النهاية", "مركز X", "مركز Y"),
                initial = listOf("6", fmt(r), "0", "360", fmt(b.centerX()), fmt(b.centerY() + r)),
                onOk = { v ->
                    dialog = null
                    editor.radialRepeat(v[0].toInt(), v[1], v[2], v[3], v[4], v[5])
                },
                onCancel = { dialog = null },
            )
        }
        "grow", "shrink" -> if (editor.selectedIds.isNotEmpty()) {
            val grow = dialog == "grow"
            NumberDialog(
                title = if (grow) "توسيع" else "تضييق",
                labels = listOf("المسافة", "الزوايا (0 = مدوّرة، 1 = حادة)"),
                initial = listOf("10", "0"),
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
                title = "تبسيط",
                labels = listOf("التسامح (الأكبر = نقاط أقل)"),
                initial = listOf("2"),
                onOk = { v ->
                    dialog = null
                    editor.simplifySelected(v[0].coerceIn(0.2f, 50f))
                },
                onCancel = { dialog = null },
            )
        }
        "text" -> TextDialog(
            onOk = { text, size, face, letters ->
                dialog = null
                editor.addText(text, size, face, letters)
            },
            onCancel = { dialog = null },
        )
        "grid" -> NumberDialog(
            title = "شبكة النقاط",
            labels = listOf("المسافة بين النقاط (20 – 250)"),
            initial = listOf(fmt(editor.gridStep)),
            onOk = { v ->
                dialog = null
                editor.changeGridStep(v[0])
            },
            onCancel = { dialog = null },
        )
        "color" -> editor.selectedShapes.firstOrNull()?.let { first ->
            ColorDialog(
                first = first,
                onOk = { color, gradient ->
                    dialog = null
                    editor.paintSelected(color, gradient)
                },
                onCancel = { dialog = null },
            )
        }
        "preview" -> PreviewDialog(editor.visibleShapes) { dialog = null }
        "layers" -> LayersDialog(editor) { dialog = null }
        "squares" -> NumberDialog(
            title = "شبكة المربعات",
            labels = listOf("عدد الأعمدة (2 – 60)", "عدد الصفوف (2 – 60)"),
            initial = listOf("${editor.squares.cols}", "${editor.squares.rows}"),
            onOk = { v ->
                dialog = null
                editor.resizeSquares(v[0].toInt(), v[1].toInt())
            },
            onCancel = { dialog = null },
        )
        "guideGrid" -> NumberDialog(
            title = "شبكة الإنشاء",
            labels = listOf("المسافة بين الخطوط (10 – 500)"),
            initial = listOf(fmt(editor.guideStep)),
            onOk = { v ->
                dialog = null
                editor.changeGuideStep(v[0])
            },
            onCancel = { dialog = null },
        )
        "image" -> NumberDialog(
            title = "ضبط الصورة",
            labels = listOf("الحجم %", "مركز X", "مركز Y", "الوضوح % (0 = إخفاء)"),
            initial = listOf(fmt(reference.size), fmt(reference.x), fmt(reference.y), fmt(reference.opacity)),
            onOk = { v ->
                dialog = null
                reference.place(context, v[0], v[1], v[2], v[3])
            },
            onCancel = { dialog = null },
        )
        "polygon" -> NumberDialog(
            title = "مضلع",
            labels = listOf("عدد الأضلاع", "نصف القطر", "المركز X", "المركز Y"),
            initial = listOf("6", "200", "500", "500"),
            onOk = { v ->
                dialog = null
                editor.addPolygon(v[0].toInt(), v[1], v[2], v[3])
            },
            onCancel = { dialog = null },
        )
        "star" -> NumberDialog(
            title = "نجمة",
            labels = listOf("عدد الرؤوس", "نصف القطر الخارجي", "النسبة الداخلية %", "المركز X", "المركز Y"),
            initial = listOf("5", "250", "40", "500", "500"),
            onOk = { v ->
                dialog = null
                editor.addStar(v[0].toInt(), v[1], v[2], v[3], v[4])
            },
            onCancel = { dialog = null },
        )
        "rotate" -> if (editor.selectedIds.isNotEmpty()) {
            NumberDialog(
                title = "تدوير",
                labels = listOf("الزاوية بالدرجات (موجب = مع عقارب الساعة)"),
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
                title = "تناظر",
                labels = listOf("زاوية المحور (90 = عمودي)", "مركز X", "مركز Y"),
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
                ShapeKind.Custom -> listOf("X", "Y", "العرض", "الارتفاع")
                else -> listOf("X", "Y", "الحجم")
            }
            val initial = when (s.kind) {
                ShapeKind.Line -> listOf(fmt(r.left), fmt(r.top))
                ShapeKind.Custom -> listOf(fmt(r.left), fmt(r.top), fmt(r.width()), fmt(r.height()))
                else -> listOf(fmt(r.left), fmt(r.top), fmt(r.width()))
            }
            NumberDialog(
                title = "الموضع والحجم",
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

@Composable
private fun RowScope.ToolButton(label: String, selected: Boolean, onClick: () -> Unit) {
    val m = Modifier.widthIn(min = 64.dp)
    val pad = PaddingValues(horizontal = 12.dp)
    if (selected) {
        Button(onClick = onClick, modifier = m, contentPadding = pad) {
            Text(label, fontSize = 14.sp, maxLines = 1)
        }
    } else {
        OutlinedButton(onClick = onClick, modifier = m, contentPadding = pad) {
            Text(label, fontSize = 14.sp, maxLines = 1)
        }
    }
}

@Composable
private fun ActionRow(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        content = content,
    )
}

@Composable
private fun ActionButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 12.dp),
    ) {
        Text(label, fontSize = 14.sp, maxLines = 1)
    }
}
