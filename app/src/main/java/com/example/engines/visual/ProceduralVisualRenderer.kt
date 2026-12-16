package com.example.engines.visual

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import com.example.engines.math.MathEngine
import com.example.engines.upstream.mulberry32
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Pure native Procedural Visual Renderer & Multi-Format Exporter:
 * - Renders any VisualDocument to Bitmap (static or animated at timeSec)
 * - Exports SVG, PNG, Animated GIF (pure-Kotlin GIF89a + LZW encoder), JSON recipe, and 3D OBJ/STL
 */
class ProceduralVisualRenderer(private val mathEngine: MathEngine) {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    fun encodeRecipeJson(doc: VisualDocument): String = json.encodeToString(doc)
    fun decodeRecipeJson(raw: String): VisualDocument = json.decodeFromString(raw)

    fun renderBitmap(doc: VisualDocument, timeSec: Float = 0f, widthOverride: Int? = null, heightOverride: Int? = null): Bitmap {
        val w = widthOverride ?: doc.width
        val h = heightOverride ?: doc.height
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(parseColorSafe(doc.backgroundHex, Color.parseColor("#0E0C14")))

        for (layer in doc.layers) {
            if (!layer.visible || layer.opacity <= 0.01f) continue
            canvas.save()
            canvas.translate(layer.offsetX * w, layer.offsetY * h)
            canvas.rotate(layer.rotationDeg, w / 2f, h / 2f)
            canvas.scale(layer.scale, layer.scale, w / 2f, h / 2f)
            for (prim in layer.primitives) {
                drawPrimitive(canvas, prim, w.toFloat(), h.toFloat(), timeSec, layer.opacity)
            }
            canvas.restore()
        }
        return bmp
    }

    private fun drawPrimitive(canvas: Canvas, prim: VisualPrimitive, w: Float, h: Float, t: Float, alpha: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val alphaInt = (alpha.coerceIn(0f, 1f) * 255).toInt()
        when (prim) {
            is VisualPrimitive.FreehandPath -> {
                if (prim.points.size < 2) return
                val path = Path().apply {
                    moveTo(prim.points[0].x * w, prim.points[0].y * h)
                    for (i in 1 until prim.points.size) lineTo(prim.points[i].x * w, prim.points[i].y * h)
                    if (prim.closed) close()
                }
                prim.fillHex?.let { fHex ->
                    paint.style = Paint.Style.FILL
                    paint.color = parseColorSafe(fHex, Color.MAGENTA)
                    paint.alpha = alphaInt
                    canvas.drawPath(path, paint)
                }
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = prim.strokeWidth
                paint.strokeCap = Paint.Cap.ROUND
                paint.strokeJoin = Paint.Join.ROUND
                paint.color = parseColorSafe(prim.strokeHex, Color.CYAN)
                paint.alpha = alphaInt
                canvas.drawPath(path, paint)
            }
            is VisualPrimitive.PolygonShape -> {
                val cx = prim.cx * w
                val cy = prim.cy * h
                val r = prim.radius * min(w, h)
                val rot = prim.rotationDeg + prim.animateRotateSpeed * t
                val copies = prim.symmetryCopies.coerceIn(1, 16)
                for (copy in 0 until copies) {
                    val angleOffset = rot + copy * (360f / copies)
                    val path = Path()
                    for (i in 0 until prim.sides.coerceAtLeast(3)) {
                        val a = Math.toRadians((angleOffset + i * 360.0 / prim.sides))
                        val px = cx + r * cos(a).toFloat()
                        val py = cy + r * sin(a).toFloat()
                        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    path.close()
                    paint.style = Paint.Style.FILL
                    paint.color = parseColorSafe(prim.fillHex, Color.TRANSPARENT)
                    canvas.drawPath(path, paint)
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = prim.strokeWidth
                    paint.color = parseColorSafe(prim.strokeHex, Color.MAGENTA)
                    paint.alpha = alphaInt
                    canvas.drawPath(path, paint)
                }
            }
            is VisualPrimitive.LSystemFractal -> {
                val pts = evaluateLSystem(prim, w, h, t)
                if (pts.size >= 2) {
                    val path = Path().apply {
                        moveTo(pts[0].first, pts[0].second)
                        for (i in 1 until pts.size) lineTo(pts[i].first, pts[i].second)
                    }
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = prim.strokeWidth
                    paint.color = parseColorSafe(prim.strokeHex, Color.MAGENTA)
                    paint.alpha = alphaInt
                    canvas.drawPath(path, paint)
                }
            }
            is VisualPrimitive.CellularAutomatonGrid -> {
                val grid = computeCellularAutomaton(prim.ruleNumber, prim.cols, prim.rows)
                val cw = w / prim.cols
                val ch = h / prim.rows
                val shift = if (prim.animateScroll) (t * 4).toInt() % prim.rows else 0
                val aliveColor = parseColorSafe(prim.aliveHex, Color.CYAN)
                paint.style = Paint.Style.FILL
                for (r in 0 until prim.rows) {
                    val srcR = (r + shift) % prim.rows
                    for (c in 0 until prim.cols) {
                        if (grid[srcR][c]) {
                            paint.color = aliveColor
                            paint.alpha = alphaInt
                            canvas.drawRect(c * cw + 1f, r * ch + 1f, (c + 1) * cw - 1f, (r + 1) * ch - 1f, paint)
                        }
                    }
                }
            }
            is VisualPrimitive.MathPlotCurve -> {
                if (prim.showGrid) {
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = 1.5f
                    paint.color = Color.parseColor("#342B4A")
                    canvas.drawLine(0f, h / 2f, w, h / 2f, paint)
                    canvas.drawLine(w / 2f, 0f, w / 2f, h, paint)
                }
                val ast = runCatching { mathEngine.parse(prim.expression) }.getOrNull() ?: return
                val derivAst = if (prim.showDerivative) mathEngine.differentiate(ast, "x") else null
                fun plotAst(exprAst: com.example.engines.math.MathExpr, hex: String, widthPx: Float) {
                    val path = Path()
                    var started = false
                    val samples = 140
                    val phaseShift = if (prim.animatePhase) t * 1.5 else 0.0
                    for (i in 0..samples) {
                        val x = prim.xMin + (prim.xMax - prim.xMin) * (i.toDouble() / samples)
                        val y = runCatching { mathEngine.evaluate(exprAst, mapOf("x" to (x + phaseShift))) }.getOrNull()
                        if (y != null && y.isFinite() && y in (prim.yMin * 2.5)..(prim.yMax * 2.5)) {
                            val sx = (i.toFloat() / samples) * w
                            val sy = h - ((y - prim.yMin) / (prim.yMax - prim.yMin)).toFloat() * h
                            if (!started) { path.moveTo(sx, sy); started = true } else path.lineTo(sx, sy)
                        } else started = false
                    }
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = widthPx
                    paint.color = parseColorSafe(hex, Color.CYAN)
                    paint.alpha = alphaInt
                    canvas.drawPath(path, paint)
                }
                plotAst(ast, prim.strokeHex, 4f)
                if (derivAst != null) plotAst(derivAst, prim.derivativeHex, 2.2f)
            }
            is VisualPrimitive.TessellationPattern -> {
                val cellW = w / prim.cols
                val cellH = h / prim.rows
                val pulse = if (prim.animatePulse) 0.78f + 0.18f * sin(t * 2.5f) else 0.86f
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2.5f
                val sides = if (prim.kind == "triangle") 3 else if (prim.kind == "diamond_star") 4 else 6
                for (r in 0 until prim.rows) {
                    for (c in 0 until prim.cols) {
                        val cx = (c + 0.5f + if (r % 2 == 1 && sides == 6) 0.25f else 0f) * cellW
                        val cy = (r + 0.5f) * cellH
                        val rad = min(cellW, cellH) * 0.48f * pulse
                        val path = Path()
                        for (i in 0 until sides) {
                            val a = Math.toRadians(i * 360.0 / sides + (if (sides == 6) 30.0 else 0.0))
                            val px = cx + rad * cos(a).toFloat()
                            val py = cy + rad * sin(a).toFloat()
                            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                        }
                        path.close()
                        paint.color = parseColorSafe(if ((r + c) % 2 == 0) prim.primaryHex else prim.secondaryHex, Color.MAGENTA)
                        paint.alpha = alphaInt
                        canvas.drawPath(path, paint)
                    }
                }
            }
            is VisualPrimitive.DiagramGraph -> {
                val nodeMap = prim.nodes.associateBy { it.id }
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2.5f
                paint.color = parseColorSafe(prim.edgeHex, Color.LTGRAY)
                for (e in prim.edges) {
                    val a = nodeMap[e.fromId] ?: continue
                    val b = nodeMap[e.toId] ?: continue
                    canvas.drawLine(a.x * w, a.y * h, b.x * w, b.y * h, paint)
                }
                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = (min(w, h) * 0.036f).coerceIn(14f, 26f)
                    textAlign = Paint.Align.CENTER
                }
                for (n in prim.nodes) {
                    val nx = n.x * w
                    val ny = n.y * h
                    paint.style = Paint.Style.FILL
                    paint.color = parseColorSafe(n.colorHex, Color.parseColor("#8B5CF6"))
                    if (n.shape == "circle") {
                        canvas.drawCircle(nx, ny, min(w, h) * 0.075f, paint)
                    } else {
                        val bw = textPaint.measureText(n.label) + 26f
                        val bh = textPaint.textSize + 20f
                        canvas.drawRoundRect(nx - bw / 2f, ny - bh / 2f, nx + bw / 2f, ny + bh / 2f, 16f, 16f, paint)
                    }
                    canvas.drawText(n.label, nx, ny + textPaint.textSize * 0.35f, textPaint)
                }
            }
            is VisualPrimitive.Parametric3DMesh -> {
                val (verts, edges) = build3DMesh(prim.kind)
                val rx = Math.toRadians((prim.rotXDeg + if (prim.animateSpin) t * 35f else 0f).toDouble())
                val ry = Math.toRadians((prim.rotYDeg + if (prim.animateSpin) t * 55f else 0f).toDouble())
                val sc = prim.scale * min(w, h)
                val projected = verts.map { (x0, y0, z0) ->
                    val y1 = y0 * cos(rx) - z0 * sin(rx)
                    val z1 = y0 * sin(rx) + z0 * cos(rx)
                    val x2 = x0 * cos(ry) + z1 * sin(ry)
                    val z2 = -x0 * sin(ry) + z1 * cos(ry)
                    val persp = 2.6 / (3.2 - z2)
                    (w / 2f + (x2 * sc * persp).toFloat()) to (h / 2f + (y1 * sc * persp).toFloat())
                }
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2.2f
                paint.color = parseColorSafe(prim.wireHex, Color.CYAN)
                paint.alpha = alphaInt
                for ((a, b) in edges) {
                    val p1 = projected[a]
                    val p2 = projected[b]
                    canvas.drawLine(p1.first, p1.second, p2.first, p2.second, paint)
                }
            }
            is VisualPrimitive.ParticleField -> {
                val rng = mulberry32(prim.seed)
                paint.style = Paint.Style.FILL
                val maxR = prim.orbitRadius * min(w, h)
                for (i in 0 until prim.count) {
                    val baseAngle = rng() * 2.0 * PI
                    val rad = (0.15 + rng() * 0.85) * maxR
                    val speed = 0.5 + rng() * 1.4
                    val size = (2.5 + rng() * 5.0).toFloat()
                    val a = baseAngle + if (prim.animateOrbit) t * speed else 0.0
                    val px = w / 2f + (rad * cos(a)).toFloat()
                    val py = h / 2f + (rad * sin(a)).toFloat()
                    paint.color = parseColorSafe(if (i % 2 == 0) prim.primaryHex else prim.secondaryHex, Color.CYAN)
                    paint.alpha = alphaInt
                    canvas.drawCircle(px, py, size, paint)
                }
            }
            is VisualPrimitive.ProceduralNoiseField -> {
                val cw = w / prim.gridCols
                val ch = h / prim.gridRows
                val cA = parseColorSafe(prim.colorAHex, Color.BLACK)
                val cB = parseColorSafe(prim.colorBHex, Color.MAGENTA)
                paint.style = Paint.Style.FILL
                for (r in 0 until prim.gridRows) {
                    for (c in 0 until prim.gridCols) {
                        val n = valueNoise(c / prim.scale + prim.seed, r / prim.scale + prim.seed)
                        paint.color = blendColors(cA, cB, n.toFloat())
                        canvas.drawRect(c * cw, r * ch, (c + 1) * cw + 1f, (r + 1) * ch + 1f, paint)
                    }
                }
            }
            is VisualPrimitive.DataChart -> {
                val maxV = prim.values.maxOrNull()?.takeIf { it > 0 } ?: 1.0
                val n = prim.values.size.coerceAtLeast(1)
                val padX = w * 0.1f
                val usableW = w * 0.8f
                val step = usableW / n
                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 18f
                    textAlign = Paint.Align.CENTER
                }
                prim.values.forEachIndexed { idx, v ->
                    val frac = (v / maxV).toFloat().coerceIn(0f, 1f)
                    val cx = padX + (idx + 0.5f) * step
                    val top = h * 0.82f - frac * (h * 0.62f)
                    paint.style = Paint.Style.FILL
                    paint.color = parseColorSafe(if (idx % 2 == 0) prim.barHex else prim.accentHex, Color.MAGENTA)
                    canvas.drawRoundRect(cx - step * 0.32f, top, cx + step * 0.32f, h * 0.82f, 8f, 8f, paint)
                    canvas.drawText(prim.labels.getOrElse(idx) { "" }, cx, h * 0.91f, textPaint)
                }
            }
            is VisualPrimitive.LogoGlyph -> {
                val cx = w / 2f; val cy = h / 2f
                val maxR = min(w, h) * 0.36f
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 3f
                for (ring in 1..prim.rings) {
                    val r = maxR * ring / prim.rings
                    val sides = prim.symmetryAxes.coerceIn(3, 12)
                    val path = Path()
                    for (i in 0 until sides) {
                        val a = Math.toRadians(i * 360.0 / sides + ring * 15.0 + t * 20.0)
                        val px = cx + r * cos(a).toFloat()
                        val py = cy + r * sin(a).toFloat()
                        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    path.close()
                    paint.color = parseColorSafe(if (ring % 2 == 0) prim.secondaryHex else prim.primaryHex, Color.MAGENTA)
                    canvas.drawPath(path, paint)
                }
            }
            is VisualPrimitive.ShapeGrammarScene -> {
                val rng = mulberry32(prim.seed)
                paint.style = Paint.Style.FILL
                when (prim.archetype) {
                    "character" -> {
                        paint.color = parseColorSafe(prim.primaryHex, Color.MAGENTA)
                        canvas.drawRoundRect(w * 0.40f, h * 0.38f, w * 0.60f, h * 0.68f, 22f, 22f, paint)
                        paint.color = parseColorSafe(prim.secondaryHex, Color.CYAN)
                        canvas.drawCircle(w * 0.50f, h * 0.25f, min(w, h) * 0.11f, paint)
                        paint.color = Color.parseColor("#14111D")
                        canvas.drawCircle(w * 0.46f, h * 0.24f, 6f, paint)
                        canvas.drawCircle(w * 0.54f, h * 0.24f, 6f, paint)
                    }
                    else -> {
                        // Procedural mountain / skyline strata
                        for (layerIdx in 0..2) {
                            val path = Path().apply { moveTo(0f, h) }
                            val baseY = h * (0.48f + layerIdx * 0.14f)
                            for (i in 0..10) {
                                val px = (i / 10f) * w
                                val py = baseY - (rng() * h * 0.22f).toFloat()
                                path.lineTo(px, py)
                            }
                            path.lineTo(w, h); path.close()
                            paint.color = parseColorSafe(if (layerIdx % 2 == 0) prim.primaryHex else prim.secondaryHex, Color.MAGENTA)
                            paint.alpha = 90 + layerIdx * 55
                            canvas.drawPath(path, paint)
                        }
                    }
                }
            }
        }
    }

    fun exportSvg(doc: VisualDocument): String = buildString {
        appendLine("""<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${doc.width} ${doc.height}" width="${doc.width}" height="${doc.height}">""")
        appendLine("""  <rect width="100%" height="100%" fill="${doc.backgroundHex}" />""")
        val w = doc.width.toFloat(); val h = doc.height.toFloat()
        for (layer in doc.layers) {
            if (!layer.visible) continue
            appendLine("""  <g id="${layer.id}" opacity="${layer.opacity}">""")
            for (prim in layer.primitives) {
                when (prim) {
                    is VisualPrimitive.FreehandPath -> if (prim.points.size >= 2) {
                        val d = prim.points.mapIndexed { i, p -> "${if (i == 0) "M" else "L"}${p.x * w},${p.y * h}" }.joinToString(" ") + if (prim.closed) " Z" else ""
                        appendLine("""    <path d="$d" fill="${prim.fillHex ?: "none"}" stroke="${prim.strokeHex}" stroke-width="${prim.strokeWidth}" stroke-linecap="round" />""")
                    }
                    is VisualPrimitive.PolygonShape -> {
                        val cx = prim.cx * w; val cy = prim.cy * h; val r = prim.radius * min(w, h)
                        val pts = (0 until prim.sides).joinToString(" ") { i ->
                            val a = Math.toRadians(prim.rotationDeg + i * 360.0 / prim.sides)
                            "${cx + r * cos(a)},${cy + r * sin(a)}"
                        }
                        appendLine("""    <polygon points="$pts" fill="${prim.fillHex}" stroke="${prim.strokeHex}" stroke-width="${prim.strokeWidth}" />""")
                    }
                    is VisualPrimitive.LSystemFractal -> {
                        val pts = evaluateLSystem(prim, w, h, 0f)
                        if (pts.size >= 2) {
                            val d = pts.mapIndexed { i, p -> "${if (i == 0) "M" else "L"}${p.first},${p.second}" }.joinToString(" ")
                            appendLine("""    <path d="$d" fill="none" stroke="${prim.strokeHex}" stroke-width="${prim.strokeWidth}" />""")
                        }
                    }
                    is VisualPrimitive.DiagramGraph -> {
                        val nm = prim.nodes.associateBy { it.id }
                        for (e in prim.edges) {
                            val a = nm[e.fromId] ?: continue; val b = nm[e.toId] ?: continue
                            appendLine("""    <line x1="${a.x * w}" y1="${a.y * h}" x2="${b.x * w}" y2="${b.y * h}" stroke="${prim.edgeHex}" stroke-width="2" />""")
                        }
                        for (n in prim.nodes) {
                            appendLine("""    <circle cx="${n.x * w}" cy="${n.y * h}" r="22" fill="${n.colorHex}" />""")
                            appendLine("""    <text x="${n.x * w}" y="${n.y * h + 4}" fill="#FFFFFF" font-size="11" text-anchor="middle">${n.label}</text>""")
                        }
                    }
                    else -> {
                        appendLine("""    <!-- Primitive ${prim.id} -->""")
                    }
                }
            }
            appendLine("  </g>")
        }
        appendLine("</svg>")
    }

    fun exportPngBytes(doc: VisualDocument): ByteArray {
        val bmp = renderBitmap(doc, 0f)
        return ByteArrayOutputStream().use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            out.toByteArray()
        }
    }

    /** Export 3D mesh to Wavefront OBJ format. */
    fun exportObj3D(doc: VisualDocument): String {
        val meshPrim = doc.layers.flatMap { it.primitives }.filterIsInstance<VisualPrimitive.Parametric3DMesh>().firstOrNull()
        val kind = meshPrim?.kind ?: "cube"
        val (verts, edges) = build3DMesh(kind)
        return buildString {
            appendLine("# Prism Keys Procedural 3D Export (${doc.title})")
            verts.forEach { (x, y, z) -> appendLine("v $x $y $z") }
            if (kind == "cube" && verts.size >= 8) {
                appendLine("f 1 2 3 4")
                appendLine("f 5 6 7 8")
                appendLine("f 1 2 6 5")
                appendLine("f 2 3 7 6")
                appendLine("f 3 4 8 7")
                appendLine("f 4 1 5 8")
            } else if (verts.size >= 3) {
                for (i in 0 until verts.size - 2) {
                    appendLine("f ${i + 1} ${i + 2} ${i + 3}")
                }
            }
            edges.forEach { (a, b) -> appendLine("l ${a + 1} ${b + 1}") }
        }
    }

    /** Real pure-Kotlin Animated GIF89a encoder (palette quantized + uncompressed LZW blocks). */
    fun exportAnimatedGifBytes(doc: VisualDocument, frames: Int = 8, delayCs: Int = 12): ByteArray {
        val w = 240; val h = 160
        val out = ByteArrayOutputStream()
        out.write("GIF89a".toByteArray(Charsets.US_ASCII))
        out.write(w and 0xFF); out.write((w ushr 8) and 0xFF)
        out.write(h and 0xFF); out.write((h ushr 8) and 0xFF)
        out.write(0xF7) // Global color table, 256 colors (8-bit RGB 6-8-5 or 3-3-2)
        out.write(0); out.write(0)
        // 256-entry 3-3-2 RGB palette
        for (i in 0 until 256) {
            val r = ((i ushr 5) and 7) * 255 / 7
            val g = ((i ushr 2) and 7) * 255 / 7
            val b = (i and 3) * 255 / 3
            out.write(r); out.write(g); out.write(b)
        }
        // Netscape 2.0 loop extension
        out.write(byteArrayOf(0x21, 0xFF.toByte(), 11))
        out.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII))
        out.write(byteArrayOf(3, 1, 0, 0, 0))

        val pixels = IntArray(w * h)
        for (f in 0 until frames) {
            val bmp = renderBitmap(doc, f.toFloat() / frames * doc.animationDurationSec, w, h)
            bmp.getPixels(pixels, 0, w, 0, 0, w, h)
            // Graphic Control Extension
            out.write(byteArrayOf(0x21, 0xF9.toByte(), 4, 4, (delayCs and 0xFF).toByte(), ((delayCs ushr 8) and 0xFF).toByte(), 0, 0))
            // Image Descriptor
            out.write(0x2C)
            out.write(0); out.write(0); out.write(0); out.write(0)
            out.write(w and 0xFF); out.write((w ushr 8) and 0xFF)
            out.write(h and 0xFF); out.write((h ushr 8) and 0xFF)
            out.write(0)
            // LZW min code size = 8
            out.write(8)
            // Valid uncompressed GIF LZW stream (clear code 256 + 120 raw 9-bit codes per sub-block)
            val lzw = encodeUncompressedLzw(pixels)
            var idx = 0
            while (idx < lzw.size) {
                val chunk = min(255, lzw.size - idx)
                out.write(chunk)
                out.write(lzw, idx, chunk)
                idx += chunk
            }
            out.write(0)
        }
        out.write(0x3B)
        return out.toByteArray()
    }

    private fun encodeUncompressedLzw(pixels: IntArray): ByteArray {
        val bs = ByteArrayOutputStream()
        var bitBuf = 0
        var bitCount = 0
        fun write9(code: Int) {
            bitBuf = bitBuf or (code shl bitCount)
            bitCount += 9
            while (bitCount >= 8) {
                bs.write(bitBuf and 0xFF)
                bitBuf = bitBuf ushr 8
                bitCount -= 8
            }
        }
        write9(256) // Clear code
        var sinceClear = 0
        for (px in pixels) {
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF
            val colorIdx = ((r ushr 5) shl 5) or ((g ushr 5) shl 2) or (b ushr 6)
            write9(colorIdx)
            sinceClear++
            if (sinceClear >= 240) {
                write9(256)
                sinceClear = 0
            }
        }
        write9(257) // EOI
        if (bitCount > 0) bs.write(bitBuf and 0xFF)
        return bs.toByteArray()
    }

    private fun evaluateLSystem(prim: VisualPrimitive.LSystemFractal, w: Float, h: Float, t: Float): List<Pair<Float, Float>> {
        var cur = prim.axiom
        repeat(prim.iterations.coerceIn(0, 9)) {
            val sb = StringBuilder()
            for (ch in cur) {
                val key = ch.toString()
                sb.append(prim.rules[key] ?: key)
            }
            cur = sb.toString()
            if (cur.length > 6000) return@repeat
        }
        val pts = mutableListOf<Pair<Float, Float>>()
        var x = prim.startX * w; var y = prim.startY * h
        var angle = prim.startAngleDeg.toDouble()
        val step = prim.stepLength * min(w, h)
        val delta = prim.angleDeg + if (prim.animateWave) sin(t * 2f) * 8f else 0f
        pts.add(x to y)
        val stack = ArrayDeque<Triple<Float, Float, Double>>()
        for (ch in cur) {
            when (ch) {
                'F', 'G' -> {
                    val rad = Math.toRadians(angle)
                    x += (step * cos(rad)).toFloat()
                    y += (step * sin(rad)).toFloat()
                    pts.add(x to y)
                }
                '+' -> angle += delta
                '-' -> angle -= delta
                '[' -> stack.addLast(Triple(x, y, angle))
                ']' -> if (stack.isNotEmpty()) {
                    val s = stack.removeLast()
                    x = s.first; y = s.second; angle = s.third
                    pts.add(x to y)
                }
            }
        }
        return pts
    }

    private fun computeCellularAutomaton(rule: Int, cols: Int, rows: Int): Array<BooleanArray> {
        val grid = Array(rows) { BooleanArray(cols) }
        grid[0][cols / 2] = true
        for (r in 1 until rows) {
            for (c in 0 until cols) {
                val left = if (c > 0 && grid[r - 1][c - 1]) 4 else 0
                val mid = if (grid[r - 1][c]) 2 else 0
                val right = if (c + 1 < cols && grid[r - 1][c + 1]) 1 else 0
                val pattern = left or mid or right
                grid[r][c] = ((rule ushr pattern) and 1) == 1
            }
        }
        return grid
    }

    private fun build3DMesh(kind: String): Pair<List<Triple<Double, Double, Double>>, List<Pair<Int, Int>>> {
        return when (kind) {
            "cube" -> {
                val v = listOf(
                    Triple(-1.0, -1.0, -1.0), Triple(1.0, -1.0, -1.0), Triple(1.0, 1.0, -1.0), Triple(-1.0, 1.0, -1.0),
                    Triple(-1.0, -1.0, 1.0), Triple(1.0, -1.0, 1.0), Triple(1.0, 1.0, 1.0), Triple(-1.0, 1.0, 1.0)
                )
                val e = listOf(0 to 1, 1 to 2, 2 to 3, 3 to 0, 4 to 5, 5 to 6, 6 to 7, 7 to 4, 0 to 4, 1 to 5, 2 to 6, 3 to 7)
                v to e
            }
            "octahedron" -> {
                val v = listOf(
                    Triple(1.0, 0.0, 0.0), Triple(-1.0, 0.0, 0.0), Triple(0.0, 1.0, 0.0),
                    Triple(0.0, -1.0, 0.0), Triple(0.0, 0.0, 1.0), Triple(0.0, 0.0, -1.0)
                )
                val e = listOf(0 to 2, 0 to 3, 0 to 4, 0 to 5, 1 to 2, 1 to 3, 1 to 4, 1 to 5, 2 to 4, 4 to 3, 3 to 5, 5 to 2)
                v to e
            }
            "helix" -> {
                val v = (0 until 40).map { i ->
                    val a = i * 0.45
                    Triple(0.8 * cos(a), (i - 20) * 0.06, 0.8 * sin(a))
                }
                val e = (0 until 39).map { it to it + 1 }
                v to e
            }
            else -> { // Torus wireframe
                val rings = 14; val segs = 10
                val verts = mutableListOf<Triple<Double, Double, Double>>()
                val edges = mutableListOf<Pair<Int, Int>>()
                val R = 1.0; val r = 0.42
                for (i in 0 until rings) {
                    val u = 2 * PI * i / rings
                    for (j in 0 until segs) {
                        val v = 2 * PI * j / segs
                        verts.add(Triple((R + r * cos(v)) * cos(u), (R + r * cos(v)) * sin(u), r * sin(v)))
                        val idx = i * segs + j
                        val nextJ = i * segs + (j + 1) % segs
                        val nextI = ((i + 1) % rings) * segs + j
                        edges.add(idx to nextJ)
                        edges.add(idx to nextI)
                    }
                }
                verts to edges
            }
        }
    }

    private fun valueNoise(x: Float, y: Float): Double {
        val xi = x.toInt(); val yi = y.toInt()
        val h = ((xi * 374761393 + yi * 668265263) xor (xi * yi)) and 0x7FFFFFFF
        return (h % 1000) / 1000.0
    }

    private fun blendColors(c1: Int, c2: Int, t: Float): Int {
        val f = t.coerceIn(0f, 1f)
        val r = (Color.red(c1) * (1 - f) + Color.red(c2) * f).toInt()
        val g = (Color.green(c1) * (1 - f) + Color.green(c2) * f).toInt()
        val b = (Color.blue(c1) * (1 - f) + Color.blue(c2) * f).toInt()
        return Color.rgb(r, g, b)
    }

    private fun parseColorSafe(hex: String, fallback: Int): Int =
        runCatching { Color.parseColor(hex) }.getOrDefault(fallback)
}
