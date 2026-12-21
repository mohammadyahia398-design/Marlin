package com.marlin.app

import android.graphics.Matrix
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathIterator
import androidx.compose.ui.graphics.PathSegment
import androidx.compose.ui.graphics.asComposePath
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToLong
import android.graphics.Path as APath

private const val FORMAT = "marlin"
private const val VERSION = 1

/** B-65: how deep masks may nest inside masks when a project is read; deeper files are refused. */
const val MAX_MASK_DEPTH = 16

private fun r3(v: Float): Double = (v * 1000.0).roundToLong() / 1000.0

private fun JSONArray.points(f: FloatArray, from: Int, count: Int) {
    for (i in 0 until count * 2) put(r3(f[from + i]))
}

/** Path commands as [["M",x,y], ["L",x,y], ["Q",...], ["C",...], ["Z"]]. Conics become quadratics. */
private fun pathToJson(p: APath): JSONArray {
    val out = JSONArray()
    val iter = p.asComposePath().iterator(PathIterator.ConicEvaluation.AsQuadratics, 0.01f)
    while (iter.hasNext()) {
        val seg = iter.next()
        val f = seg.points
        val k = f.size
        val row = JSONArray()
        when (seg.type) {
            PathSegment.Type.Move -> { row.put("M"); row.points(f, k - 2, 1) }
            PathSegment.Type.Line -> { row.put("L"); row.points(f, k - 2, 1) }
            PathSegment.Type.Quadratic -> { row.put("Q"); row.points(f, k - 4, 2) }
            PathSegment.Type.Cubic -> { row.put("C"); row.points(f, k - 6, 3) }
            PathSegment.Type.Close -> row.put("Z")
            else -> continue
        }
        out.put(row)
    }
    return out
}

private fun pathFromJson(a: JSONArray, evenOdd: Boolean): APath {
    val p = APath()
    for (i in 0 until a.length()) {
        val row = a.getJSONArray(i)
        fun x(j: Int): Float = row.getDouble(j).toFloat()
        when (row.getString(0)) {
            "M" -> p.moveTo(x(1), x(2))
            "L" -> p.lineTo(x(1), x(2))
            "Q" -> p.quadTo(x(1), x(2), x(3), x(4))
            "C" -> p.cubicTo(x(1), x(2), x(3), x(4), x(5), x(6))
            "Z" -> p.close()
        }
    }
    if (evenOdd) p.fillType = APath.FillType.EVEN_ODD
    return p
}

/** One shape as JSON (the project file and a symbol's master both use it). */
private fun shapeToJson(s: Shape): JSONObject {
    val o = JSONObject()
    o.put("id", s.id)
    o.put("kind", s.kind.name)
    o.put("a", JSONArray().put(r3(s.a.x)).put(r3(s.a.y)))
    o.put("b", JSONArray().put(r3(s.b.x)).put(r3(s.b.y)))
    o.put("style", s.style.name)
    o.put("color", s.color)
    if (s.shadows.isNotEmpty()) o.put("shadows", shadowsToJson(s.shadows))
    s.blur?.let { o.put("blur", JSONObject().put("group", it.group).put("sigma", r3(it.sigma)).put("angle", r3(it.angle)).put("stretch", r3(it.stretch)).put("hard", it.hard)) }
    if (s.mix != MixMode.Normal) o.put("mix", s.mix.name)
    s.mask?.let { o.put("mask", JSONObject().put("art", shapeToJson(it.art)).put("clip", it.clip).put("invert", it.invert)) }
    if (s.corners.isNotEmpty()) {
        val c = JSONObject()
        for ((i, r) in s.corners) c.put(i.toString(), r3(r))
        o.put("corners", c)
    }
    if (s.cornerKind != CornerKind.Round) o.put("cornerKind", s.cornerKind.name)
    if (s.cornerKinds.isNotEmpty()) {
        val ck = JSONObject()
        for ((i, k) in s.cornerKinds) ck.put(i.toString(), k.name)
        o.put("cornerKinds", ck)
    }
    if (s.cornersOff.isNotEmpty()) o.put("cornersOff", JSONArray(s.cornersOff.toList()))
    if (s.name.isNotEmpty()) o.put("name", s.name)
    if (s.hidden) o.put("hidden", true)
    if (s.locked) o.put("locked", true)
    if (s.layer != LAYER_FIRST && s.layer != LAYER_UNSET) o.put("layer", s.layer)
    if (s.groups.isNotEmpty()) {
        val ga = JSONArray()
        for (g in s.groups) {
            val go = JSONObject().put("id", g.id).put("name", g.name)
            if (g.symbol != 0L) go.put("symbol", g.symbol)
            ga.put(go)
        }
        o.put("groups", ga)
    }
    s.gradient?.let { o.put("gradient", gradientJson(it)) }
    val ap = s.appearance
    if (ap != null) o.put("appearance", appearanceToJson(ap))
    val base = s.base
    if (base != null) {
        o.put("evenOdd", base.fillType == APath.FillType.EVEN_ODD)
        o.put("path", pathToJson(base))
    }
    return o
}

fun shapesToJsonArray(shapes: List<Shape>): JSONArray {
    val arr = JSONArray()
    for (s in shapes) arr.put(shapeToJson(s))
    return arr
}

/** The shape written by [shapeToJson]; throws when a field is missing or wrong. */
private fun shapeFromJson(o: JSONObject, depth: Int = 0): Shape {
    if (depth > MAX_MASK_DEPTH) throw IllegalStateException("masks nested too deep")
    val a = o.getJSONArray("a")
    val b = o.getJSONArray("b")
    val corners = HashMap<Int, Float>()
    val cj = o.optJSONObject("corners")
    if (cj != null) {
        for (key in cj.keys()) corners[key.toInt()] = cj.getDouble(key).toFloat()
    }
    val gradient = gradientFrom(o.optJSONObject("gradient"))
    val pj = o.optJSONArray("path")
    val appearance = o.optJSONObject("appearance")?.let { appearanceFromJson(it) }
    val base = if (pj != null) pathFromJson(pj, o.optBoolean("evenOdd", false)) else null
    val cornerKind = CornerKind.entries.firstOrNull { it.name == o.optString("cornerKind") } ?: CornerKind.Round
    val cornerKinds = HashMap<Int, CornerKind>()
    val ckj = o.optJSONObject("cornerKinds")
    if (ckj != null) {
        for (key in ckj.keys()) {
            val k = CornerKind.entries.firstOrNull { it.name == ckj.optString(key) } ?: continue
            cornerKinds[key.toInt()] = k
        }
    }
    val cornersOff = HashSet<Int>()
    val coj = o.optJSONArray("cornersOff")
    if (coj != null) {
        for (k in 0 until coj.length()) cornersOff.add(coj.getInt(k))
    }
    val groups = ArrayList<GroupRef>()
    val ga = o.optJSONArray("groups")
    if (ga != null) {
        for (k in 0 until ga.length()) {
            val g = ga.getJSONObject(k)
            groups.add(GroupRef(g.getLong("id"), g.optString("name", ""), g.optLong("symbol", 0L)))
        }
    }
    return Shape(
        id = o.getLong("id"),
        kind = ShapeKind.valueOf(o.getString("kind")),
        a = Offset(a.getDouble(0).toFloat(), a.getDouble(1).toFloat()),
        b = Offset(b.getDouble(0).toFloat(), b.getDouble(1).toFloat()),
        base = base,
        style = PaintStyle.valueOf(o.getString("style")),
        color = o.getLong("color"),
        corners = corners,
        gradient = gradient,
        name = o.optString("name", ""),
        hidden = o.optBoolean("hidden", false),
        locked = o.optBoolean("locked", false),
        appearance = appearance,
        cornerKind = cornerKind,
        cornerKinds = cornerKinds,
        cornersOff = cornersOff,
        shadows = shadowsFromJson(o.optJSONArray("shadows")),
        blur = o.optJSONObject("blur")?.let {
            ShapeBlur(it.optLong("group"), it.optDouble("sigma", 0.0).toFloat().coerceIn(0f, 100f), it.optDouble("angle", 0.0).toFloat(), it.optDouble("stretch", 0.0).toFloat().coerceIn(0f, 100f), it.optBoolean("hard"))
        },
        mix = MixMode.named(o.optString("mix", "")),
        mask = o.optJSONObject("mask")?.let {
            OpacityMask(shapeFromJson(it.getJSONObject("art"), depth + 1), it.optBoolean("clip", true), it.optBoolean("invert", false))
        },
        groups = groups,
        layer = o.optLong("layer", LAYER_FIRST),
    )
}

/** Null when any shape in the array is broken. */
fun shapesFromJsonArray(arr: JSONArray): List<Shape>? {
    return try {
        val out = ArrayList<Shape>()
        for (i in 0 until arr.length()) out.add(shapeFromJson(arr.getJSONObject(i)))
        out
    } catch (e: Exception) {
        null
    }
}

private fun layersToJson(list: List<Layer>): JSONArray {
    val a = JSONArray()
    for (l in list) {
        val o = JSONObject().put("id", l.id).put("name", l.name)
        if (l.hidden) o.put("hidden", true)
        if (l.locked) o.put("locked", true)
        if (l.parent != 0L) o.put("parent", l.parent)
        if (l.opacity < 1f) o.put("opacity", l.opacity.toDouble())
        if (l.mask != 0L) o.put("mask", l.mask)
        if (l.color != 0) o.put("color", l.color)
        a.put(o)
    }
    return a
}

/** The layers of a project text, bottom first; empty when it has none (older files). */
fun layersFromProject(text: String): List<Layer> {
    return try {
        val arr = JSONObject(text).optJSONArray("layers") ?: return emptyList()
        val out = ArrayList<Layer>()
        val seen = HashSet<Long>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val id = o.getLong("id")
            if (id <= 0L || !seen.add(id)) continue
            out.add(Layer(id, o.optString("name", "").ifEmpty { "طبقة ${out.size + 1}" }, o.optBoolean("hidden", false), o.optBoolean("locked", false), o.optLong("parent", 0L), o.optDouble("opacity", 1.0).toFloat().coerceIn(0f, 1f), o.optLong("mask", 0L), o.optInt("color", 0)))
        }
        out
    } catch (e: Exception) {
        emptyList()
    }
}

/** The whole drawing as JSON text (the project file). */
fun projectToJson(
    shapes: List<Shape>,
    boards: List<Artboard> = DEFAULT_BOARDS,
    symbols: List<SymbolDef> = emptyList(),
    guides: List<RulerGuide> = emptyList(),
    layers: List<Layer> = emptyList(),
    boxAngles: Map<Long, Float> = emptyMap(),
    viewAngle: Float = 0f,
    slices: List<SliceArea> = emptyList(),
): String {
    val root = JSONObject().put("format", FORMAT).put("version", VERSION).put("shapes", shapesToJsonArray(shapes))
    if (boards != DEFAULT_BOARDS) root.put("boards", boardsToJson(boards))
    if (symbols.isNotEmpty()) root.put("symbols", symbolsToJson(symbols))
    if (guides.isNotEmpty()) root.put("guides", guidesToJson(guides))
    if (layers.isNotEmpty() && layers != listOf(Layer(LAYER_FIRST, "طبقة 1"))) root.put("layers", layersToJson(layers))
    val ids = shapes.map { it.id }.toSet()
    val turned = boxAngles.filter { (id, deg) -> id in ids && deg.isFinite() && Math.abs(deg) >= 0.01f }
    if (turned.isNotEmpty()) {
        val o = JSONObject()
        for ((id, deg) in turned) o.put(id.toString(), r3(deg))
        root.put("boxAngles", o)
    }
    if (viewAngle.isFinite() && Math.abs(viewAngle) >= 0.01f) root.put("viewAngle", r3(viewAngle))
    if (slices.isNotEmpty()) {
        val a = JSONArray()
        for (sl in slices) a.put(JSONArray().put(r3(sl.left)).put(r3(sl.top)).put(r3(sl.right)).put(r3(sl.bottom)))
        root.put("slices", a)
    }
    return root.toString()
}

/** The turned selection boxes saved in a project text (shape id to degrees); empty when there are none or the text is unreadable. */
fun boxAnglesFromProject(text: String): Map<Long, Float> {
    try {
        val o = JSONObject(text).optJSONObject("boxAngles") ?: return emptyMap()
        val out = HashMap<Long, Float>()
        for (key in o.keys()) {
            val id = key.toLongOrNull() ?: continue
            val deg = o.optDouble(key, 0.0).toFloat()
            if (deg.isFinite() && Math.abs(deg) >= 0.01f) out[id] = deg
        }
        return out
    } catch (e: Exception) {
        return emptyMap()
    }
}

/** The slices saved in a project text; empty when there are none or the text is unreadable. */
fun slicesFromProject(text: String): List<SliceArea> {
    return try {
        val a = JSONObject(text).optJSONArray("slices") ?: return emptyList()
        val out = ArrayList<SliceArea>()
        for (i in 0 until a.length()) {
            val v = a.optJSONArray(i) ?: continue
            if (v.length() < 4) continue
            val l = v.optDouble(0).toFloat()
            val t = v.optDouble(1).toFloat()
            val r = v.optDouble(2).toFloat()
            val b = v.optDouble(3).toFloat()
            if (!l.isFinite() || !t.isFinite() || !r.isFinite() || !b.isFinite()) continue
            out.add(SliceArea(minOf(l, r), minOf(t, b), maxOf(l, r), maxOf(t, b)))
        }
        out
    } catch (e: Exception) {
        emptyList()
    }
}

/** The view angle saved in a project text, in degrees; zero when there is none. */
fun viewAngleFromProject(text: String): Float {
    return try {
        val deg = JSONObject(text).optDouble("viewAngle", 0.0).toFloat()
        if (deg.isFinite()) deg else 0f
    } catch (e: Exception) {
        0f
    }
}

/** Null when the text is not a Marlin project (or comes from a newer version). */
fun projectFromJson(text: String): List<Shape>? {
    try {
        val root = JSONObject(text)
        if (root.optString("format") != FORMAT) return null
        if (root.optInt("version", 0) > VERSION) return null
        val arr = root.getJSONArray("shapes")
        val out = ArrayList<Shape>()
        val seen = HashSet<Long>()
        for (i in 0 until arr.length()) {
            val s = shapeFromJson(arr.getJSONObject(i))
            if (!seen.add(s.id)) return null
            out.add(s)
        }
        return out
    } catch (e: Exception) {
        return null
    }
}

/**
 * Applies [m] (a rotation or a flip) to a shape and keeps its id. Circles and lines stay what
 * they are; a square stays a square only for flips; everything else becomes a free-form shape.
 */
fun transformInPlace(s: Shape, m: Matrix, keepSquare: Boolean): Shape {
    val keepsKind = when (s.kind) {
        ShapeKind.Circle, ShapeKind.Line -> true
        ShapeKind.Square -> keepSquare && s.corners.isEmpty()
        ShapeKind.Custom -> false
    }
    if (keepsKind) {
        val pts = floatArrayOf(s.a.x, s.a.y, s.b.x, s.b.y)
        m.mapPoints(pts)
        return s.copy(a = Offset(pts[0], pts[1]), b = Offset(pts[2], pts[3]), mask = s.mask?.transformed(m))
    }
    return transformedCopy(s.id, s, m)
}

/** The optional "mids" list is written only for gradients that have middle stops. */
private fun gradientJson(g: Gradient): JSONObject {
    val o = JSONObject().put("radial", g.radial).put("color2", g.color2).put("angle", r3(g.angle))
    if (g.mids.isNotEmpty()) {
        val arr = JSONArray()
        for (m in g.mids) arr.put(JSONObject().put("pos", r3(m.pos)).put("color", m.color))
        o.put("mids", arr)
    }
    return o
}

private fun gradientFrom(j: JSONObject?): Gradient? {
    if (j == null) return null
    val mids = ArrayList<GradStop>()
    val arr = j.optJSONArray("mids")
    if (arr != null) {
        for (i in 0 until minOf(arr.length(), GRAD_MIDS_MAX)) {
            val m = arr.getJSONObject(i)
            mids.add(GradStop(m.getDouble("pos").toFloat().coerceIn(0f, 1f), m.getLong("color")))
        }
    }
    return Gradient(j.getBoolean("radial"), j.getLong("color2"), j.getDouble("angle").toFloat(), mids)
}

private fun patternJson(p: PatternFill): JSONObject =
    JSONObject().put("kind", p.kind.name).put("bg", p.bg).put("size", r3(p.size))
        .put("mark", r3(p.mark)).put("angle", r3(p.angle))

private fun patternFrom(j: JSONObject?): PatternFill? {
    if (j == null) return null
    return PatternFill(
        PatternKind.entries.firstOrNull { it.name == j.optString("kind") } ?: PatternKind.Dots,
        j.optLong("bg", 0L),
        j.optDouble("size", 24.0).toFloat().coerceIn(PATTERN_SIZE_MIN, PATTERN_SIZE_MAX),
        j.optDouble("mark", 40.0).toFloat().coerceIn(PATTERN_MARK_MIN, PATTERN_MARK_MAX),
        j.optDouble("angle", 0.0).toFloat(),
    )
}

private fun appearanceToJson(ap: Appearance): JSONObject {
    val fills = JSONArray()
    for (f in ap.fills) {
        val o = JSONObject().put("color", f.color)
        f.gradient?.let { o.put("gradient", gradientJson(it)) }
        f.pattern?.let { o.put("pattern", patternJson(it)) }
        fills.put(o)
    }
    val borders = JSONArray()
    for (b in ap.borders) {
        val o = JSONObject().put("color", b.color).put("width", r3(b.width)).put("position", b.position.name)
        b.gradient?.let { o.put("gradient", gradientJson(it)) }
        // Cap, join and dash are written only when they differ from the plain solid border.
        if (b.cap != CapKind.Butt) o.put("cap", b.cap.name)
        if (b.join != JoinKind.Round) o.put("join", b.join.name)
        if (b.dashed) o.put("dash", r3(b.dash)).put("gap", r3(b.gap))
        borders.put(o)
    }
    return JSONObject().put("fills", fills).put("borders", borders)
}

private fun appearanceFromJson(o: JSONObject): Appearance {
    val fills = ArrayList<FillLayer>()
    val fa = o.optJSONArray("fills")
    if (fa != null) {
        for (i in 0 until minOf(fa.length(), APPEARANCE_MAX)) {
            val f = fa.getJSONObject(i)
            fills.add(
                FillLayer(
                    f.getLong("color"),
                    gradientFrom(f.optJSONObject("gradient")),
                    patternFrom(f.optJSONObject("pattern")),
                ),
            )
        }
    }
    val borders = ArrayList<BorderLayer>()
    val ba = o.optJSONArray("borders")
    if (ba != null) {
        for (i in 0 until minOf(ba.length(), APPEARANCE_MAX)) {
            val b = ba.getJSONObject(i)
            borders.add(
                BorderLayer(
                    b.getLong("color"),
                    b.getDouble("width").toFloat().coerceIn(0.5f, 200f),
                    PaintStyle.valueOf(b.getString("position")),
                    gradientFrom(b.optJSONObject("gradient")),
                    CapKind.entries.firstOrNull { it.name == b.optString("cap") } ?: CapKind.Butt,
                    JoinKind.entries.firstOrNull { it.name == b.optString("join") } ?: JoinKind.Round,
                    b.optDouble("dash", 0.0).toFloat().coerceIn(0f, 500f),
                    b.optDouble("gap", 0.0).toFloat().coerceIn(0f, 500f),
                ),
            )
        }
    }
    return Appearance(fills, borders)
}
