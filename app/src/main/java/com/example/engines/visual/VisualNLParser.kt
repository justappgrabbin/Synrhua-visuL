package com.example.engines.visual

import com.example.data.local.DiscoveryEdgeEntity
import com.example.data.local.DiscoveryNodeEntity
import com.example.engines.etymo.EtymoEngine
import com.example.engines.math.MathEngine
import com.example.engines.upstream.MorphicExpressionSpec
import java.util.UUID
import kotlin.math.cos
import kotlin.math.sin

/**
 * Structured Natural-Language & Cross-Engine Visual Generator:
 * Translates user descriptions, mathematical formulas, etymological decompositions,
 * pattern sequences, flowcharts, and knowledge graphs into editable VisualDocuments
 * with zero LLM calls.
 */
class VisualNLParser(
    private val mathEngine: MathEngine,
    private val etymoEngine: EtymoEngine
) {
    fun generateFromPrompt(
        rawPrompt: String,
        seed: Long = 42L,
        discoveryNodes: List<DiscoveryNodeEntity> = emptyList(),
        discoveryEdges: List<DiscoveryEdgeEntity> = emptyList()
    ): VisualDocument {
        val prompt = rawPrompt.trim().ifEmpty { "hexagonal prism geometry" }
        val lower = prompt.lowercase()
        val id = "vis-${UUID.randomUUID().toString().take(8)}"

        val primaryHex = extractColorHex(lower) ?: "#8B5CF6"
        val secondaryHex = if (primaryHex == "#38BDF8") "#C084FC" else "#38BDF8"
        val animated = "animat" in lower || "spin" in lower || "rotat" in lower || "orbit" in lower || "wave" in lower

        // 0. Blank Freehand / Sketch Canvas
        if ("freehand" in lower || "sketch" in lower || "blank" in lower) {
            return VisualDocument(
                id = id,
                title = "Freehand Sketch Canvas",
                category = "Freehand & Mirror",
                promptSource = prompt,
                seed = seed,
                layers = listOf(VisualLayer("layer-1", "Sketch Layer", primitives = emptyList())),
                animationEnabled = false
            )
        }

        // 0b. Sacred Mandala / Kaleidoscope / Flower of Life / Spiral
        if ("mandala" in lower || "kaleidoscope" in lower || "flower" in lower || "metatron" in lower || "spiral" in lower) {
            val rings = when {
                "8" in lower || "kaleidoscope" in lower -> 8
                "6" in lower || "flower" in lower || "metatron" in lower -> 6
                else -> 5
            }
            val prims = mutableListOf<VisualPrimitive>(
                VisualPrimitive.PolygonShape(
                    id = "sacred-outer",
                    radius = 0.38f,
                    sides = rings,
                    strokeHex = primaryHex,
                    fillHex = "#228B5CF6",
                    symmetryCopies = rings,
                    animateRotateSpeed = if (animated) 32f else 0f
                ),
                VisualPrimitive.LogoGlyph(
                    id = "sacred-core",
                    seed = seed + rings,
                    symmetryAxes = rings,
                    rings = 3,
                    primaryHex = secondaryHex,
                    secondaryHex = primaryHex
                )
            )
            if ("spiral" in lower || "kaleidoscope" in lower) {
                prims.add(
                    VisualPrimitive.ParticleField(
                        id = "sacred-particles",
                        count = 42,
                        seed = seed,
                        primaryHex = secondaryHex,
                        secondaryHex = primaryHex,
                        animateOrbit = animated
                    )
                )
            }
            return doc(id, "Sacred Geometry ($rings-Fold)", "Sacred & Cosmic", prompt, seed, animated, prims)
        }

        // 1. Flowchart / directed arrow pipeline: "a -> b -> c"
        if ("->" in prompt || "flowchart" in lower) {
            val steps = prompt.removePrefix("flowchart").split(Regex("->|=>|,"))
                .map { it.trim() }.filter { it.isNotEmpty() }
                .ifEmpty { listOf("Input", "Parse", "Verify", "Emit") }
            val nodes = steps.mapIndexed { idx, label ->
                val x = if (steps.size == 1) 0.5f else 0.14f + idx * (0.72f / (steps.size - 1))
                val y = if (idx % 2 == 0) 0.42f else 0.62f
                GraphNodeItem("n$idx", label.take(16), x, y, if (idx == steps.lastIndex) secondaryHex else primaryHex, if (idx == 0) "circle" else "pill")
            }
            val edges = (0 until nodes.size - 1).map { i -> GraphEdgeItem("n$i", "n${i + 1}", "next") }
            return doc(id, "Flowchart: ${steps.first()} -> ${steps.last()}", "Diagram", prompt, seed, animated,
                listOf(VisualPrimitive.DiagramGraph("flow-1", nodes, edges)))
        }

        // 2. Etymology / Morphology Tree: "etymology tree for philosophy"
        if ("etymo" in lower || "morpheme" in lower || "morpholog" in lower) {
            val targetWord = prompt.split(Regex("\\s+")).lastOrNull { it.length > 2 } ?: "philosophy"
            val entry = etymoEngine.analyzeWord(targetWord)
            val nodes = mutableListOf(
                GraphNodeItem("root", entry.word.uppercase(), 0.5f, 0.18f, primaryHex, "pill"),
                GraphNodeItem("origin", entry.sourceLanguage.take(20), 0.5f, 0.42f, secondaryHex, "box")
            )
            val edges = mutableListOf(GraphEdgeItem("root", "origin", "from"))
            entry.morphemes.forEachIndexed { idx, m ->
                val x = if (entry.morphemes.size == 1) 0.5f else 0.18f + idx * (0.64f / (entry.morphemes.size - 1))
                nodes.add(GraphNodeItem("m$idx", "${m.text} (${m.role})", x, 0.75f, "#A78BFA", "pill"))
                edges.add(GraphEdgeItem("origin", "m$idx", m.gloss.take(14)))
            }
            return doc(id, "Morphology Tree: ${entry.word}", "Linguistic Tree", prompt, seed, animated,
                listOf(VisualPrimitive.DiagramGraph("etymo-tree", nodes, edges)))
        }

        // 3. Knowledge / Discovery Graph
        if ("knowledge" in lower || "discovery" in lower || "graph" in lower && "plot" !in lower) {
            val nList = if (discoveryNodes.isNotEmpty()) discoveryNodes.take(7) else listOf(
                DiscoveryNodeEntity("k1", "concept", "Prism Syntax", "", "Linguistics", "verified", "AUTOLING"),
                DiscoveryNodeEntity("k2", "math", "Eigen Resonance", "", "Math", "verified", "MathEngine"),
                DiscoveryNodeEntity("k3", "etymo", "Morphē (Form)", "", "Etymology", "verified", "EtymoEngine"),
                DiscoveryNodeEntity("k4", "pattern", "Fibonacci 1.618", "", "Pattern", "provisional", "PatternEngine")
            )
            val nodes = nList.mapIndexed { idx, dn ->
                val angle = (idx.toFloat() / nList.size) * 2f * Math.PI.toFloat()
                val r = if (idx == 0) 0f else 0.30f
                GraphNodeItem(dn.id, dn.label.take(15), 0.5f + r * cos(angle), 0.5f + r * sin(angle),
                    if (idx % 2 == 0) primaryHex else secondaryHex, "circle")
            }
            val edges = if (discoveryEdges.isNotEmpty()) {
                discoveryEdges.filter { e -> nodes.any { it.id == e.fromId } && nodes.any { it.id == e.toId } }
                    .map { GraphEdgeItem(it.fromId, it.toId, it.relation) }
            } else {
                (1 until nodes.size).map { i -> GraphEdgeItem(nodes[0].id, nodes[i].id, "relates") }
            }
            return doc(id, "Knowledge Discovery Graph", "Knowledge Graph", prompt, seed, animated,
                listOf(VisualPrimitive.DiagramGraph("kg-1", nodes, edges)))
        }

        // 4. Math Plot: "plot sin(x) + cos(2x)"
        if ("plot" in lower || "sin(" in lower || "cos(" in lower || "x^" in lower) {
            val expr = prompt.replace(Regex("^(plot|graph|draw)\\s+", RegexOption.IGNORE_CASE), "").trim()
                .ifEmpty { "sin(x)" }
            val cleanExpr = expr.split(" ").firstOrNull { "x" in it } ?: "sin(x)"
            return doc(id, "Plot: $cleanExpr", "Math Plot", prompt, seed, animated,
                listOf(VisualPrimitive.MathPlotCurve("plot-1", cleanExpr, strokeHex = secondaryHex, showDerivative = true, derivativeHex = primaryHex, animatePhase = animated)))
        }

        // 5. Data Chart: "chart 12, 25, 19, 34"
        if ("chart" in lower || "bar" in lower || "data" in lower) {
            val nums = Regex("-?\\d+(?:\\.\\d+)?").findAll(prompt).map { it.value.toDouble() }.toList()
                .ifEmpty { listOf(14.0, 28.0, 19.0, 38.0, 24.0) }
            val labels = nums.indices.map { "X${it + 1}" }
            return doc(id, "Procedural Data Chart", "Data Visualization", prompt, seed, false,
                listOf(VisualPrimitive.DataChart("chart-1", if ("radial" in lower) "radial" else if ("line" in lower) "line" else "bar", labels, nums, primaryHex, secondaryHex)))
        }

        // 6. Fractals / L-Systems
        if ("fractal" in lower || "l-system" in lower || "sierpinski" in lower || "koch" in lower || "dragon" in lower || "tree" in lower || "fern" in lower) {
            val prim = when {
                "fern" in lower || "tree" in lower -> VisualPrimitive.LSystemFractal(
                    "lsys-fern", axiom = "X", rules = mapOf("X" to "F+[[X]-X]-F[-FX]+X", "F" to "FF"),
                    iterations = 4, angleDeg = 25f, stepLength = 0.018f, startX = 0.48f, startY = 0.90f, strokeHex = secondaryHex, animateWave = animated
                )
                "sierpinski" in lower -> VisualPrimitive.LSystemFractal(
                    "lsys-sierp", axiom = "F-G-G", rules = mapOf("F" to "F-G+F+G-F", "G" to "GG"),
                    iterations = 4, angleDeg = 120f, stepLength = 0.032f, startX = 0.25f, startY = 0.80f, strokeHex = secondaryHex, animateWave = animated
                )
                "dragon" in lower -> VisualPrimitive.LSystemFractal(
                    "lsys-dragon", axiom = "FX", rules = mapOf("X" to "X+YF+", "Y" to "-FX-Y"),
                    iterations = 9, angleDeg = 90f, stepLength = 0.025f, startX = 0.45f, startY = 0.55f, strokeHex = primaryHex, animateWave = animated
                )
                else -> VisualPrimitive.LSystemFractal(
                    "lsys-koch", axiom = "F", rules = mapOf("F" to "F+F-F-F+F"),
                    iterations = 3, angleDeg = 90f, stepLength = 0.024f, startX = 0.14f, startY = 0.72f, strokeHex = primaryHex, animateWave = animated
                )
            }
            return doc(id, "L-System Fractal", "Fractals", prompt, seed, animated, listOf(prim))
        }

        // 7. Cellular Automata
        if ("cellular" in lower || "automaton" in lower || "rule " in lower) {
            val ruleNum = Regex("rule\\s+(\\d+)", RegexOption.IGNORE_CASE).find(lower)?.groupValues?.get(1)?.toIntOrNull() ?: 90
            return doc(id, "Cellular Automaton (Rule $ruleNum)", "Cellular Automata", prompt, seed, animated,
                listOf(VisualPrimitive.CellularAutomatonGrid("ca-1", ruleNumber = ruleNum, aliveHex = secondaryHex, animateScroll = animated)))
        }

        // 8. Tessellations & Symmetry
        if ("tessell" in lower || "symmetry" in lower || "hex" in lower || "tile" in lower) {
            val kind = when {
                "tri" in lower -> "triangle"
                "star" in lower -> "diamond_star"
                else -> "hex"
            }
            return doc(id, "Symmetry Tessellation ($kind)", "Tessellations", prompt, seed, animated,
                listOf(VisualPrimitive.TessellationPattern("tess-1", kind = kind, primaryHex = primaryHex, secondaryHex = secondaryHex, animatePulse = animated)))
        }

        // 9. 3D Parametric Model
        if ("3d" in lower || "torus" in lower || "cube" in lower || "helix" in lower || "octahedron" in lower || "pyramid" in lower) {
            val kind = when {
                "cube" in lower -> "cube"
                "helix" in lower -> "helix"
                "octahedron" in lower -> "octahedron"
                "pyramid" in lower -> "pyramid"
                else -> "torus"
            }
            return doc(id, "3D Parametric $kind", "3D Models", prompt, seed, true,
                listOf(VisualPrimitive.Parametric3DMesh("mesh-1", kind = kind, wireHex = secondaryHex, accentHex = primaryHex, animateSpin = true)),
                forceAnimate = true)
        }

        // 10. Procedural Noise / Texture
        if ("noise" in lower || "texture" in lower || "terrain" in lower) {
            return doc(id, "Procedural Value-Noise Texture", "Procedural Texture", prompt, seed, false,
                listOf(VisualPrimitive.ProceduralNoiseField("noise-1", seed = seed.toInt(), colorBHex = primaryHex)))
        }

        // 11. Particle System
        if ("particle" in lower || "orbit" in lower || "swarm" in lower) {
            return doc(id, "Orbital Particle Field", "Particle System", prompt, seed, true,
                listOf(VisualPrimitive.ParticleField("part-1", seed = seed, primaryHex = secondaryHex, secondaryHex = primaryHex, animateOrbit = true)),
                forceAnimate = true)
        }

        // 12. Character / Environment Shape Grammar
        if ("character" in lower || "robot" in lower || "environment" in lower || "landscape" in lower || "mountain" in lower || "city" in lower) {
            val arch = when {
                "character" in lower || "robot" in lower -> "character"
                "city" in lower || "arch" in lower -> "architecture"
                else -> "environment"
            }
            return doc(id, "Shape Grammar: $arch", "Characters & Environments", prompt, seed, animated,
                listOf(VisualPrimitive.ShapeGrammarScene("sg-1", archetype = arch, seed = seed, primaryHex = primaryHex, secondaryHex = secondaryHex)))
        }

        // 13. Logo / Icon / Glyph
        if ("logo" in lower || "icon" in lower || "glyph" in lower || "emblem" in lower) {
            return doc(id, "Procedural Emblem Glyph", "Logos & Icons", prompt, seed, animated,
                listOf(VisualPrimitive.LogoGlyph("glyph-1", seed = seed, primaryHex = primaryHex, secondaryHex = secondaryHex)))
        }

        // Default: Geometric Construction + Symmetry Polygon
        val sides = Regex("(\\d+)").find(lower)?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(3, 12) ?: 6
        return doc(id, "Geometric Construction ($sides-gon)", "Geometry", prompt, seed, animated,
            listOf(
                VisualPrimitive.PolygonShape("poly-1", sides = sides, strokeHex = secondaryHex, fillHex = "#338B5CF6", symmetryCopies = 3, animateRotateSpeed = if (animated) 45f else 0f),
                VisualPrimitive.LogoGlyph("glyph-center", seed = seed, symmetryAxes = sides, rings = 2, primaryHex = primaryHex, secondaryHex = secondaryHex)
            ))
    }

    fun fromMorphicSpec(spec: MorphicExpressionSpec, title: String = "Synthia Morphic State"): VisualDocument {
        val primary = when (spec.mode) {
            "body" -> "#A855F7"
            "network" -> "#38BDF8"
            "habitat" -> "#2DD4BF"
            "symbol" -> "#C084FC"
            else -> "#8B5CF6"
        }
        val prims = listOf(
            VisualPrimitive.PolygonShape(
                id = "morphic-poly",
                radius = (0.18f + spec.openness.toFloat() * 0.2f),
                sides = (3 + (spec.activeGate % 6)),
                rotationDeg = spec.orientationDegrees.toFloat(),
                strokeHex = primary,
                symmetryCopies = (2 + (spec.density * 4).toInt()).coerceIn(2, 6),
                animateRotateSpeed = (spec.motion.toFloat() * 40f)
            ),
            VisualPrimitive.ParticleField(
                id = "morphic-particles",
                count = (24 + (spec.density * 48).toInt()),
                seed = spec.activeGate.toLong(),
                primaryHex = "#38BDF8",
                secondaryHex = primary,
                animateOrbit = true
            )
        )
        return doc("morphic-${spec.activeGate}", "$title (${spec.mode})", "Morphic Projection", "MorphicExpressionEngine gate ${spec.activeGate}", spec.activeGate.toLong(), true, prims, true)
    }

    private fun extractColorHex(lower: String): String? {
        Regex("#[0-9a-fA-F]{6}").find(lower)?.value?.let { return it.uppercase() }
        return when {
            "cyan" in lower || "blue" in lower -> "#38BDF8"
            "emerald" in lower || "venom" in lower || "green" in lower || "teal" in lower -> "#00E5C4"
            "amber" in lower || "gold" in lower || "orange" in lower -> "#F59E0B"
            "rose" in lower || "red" in lower || "pink" in lower || "siren" in lower -> "#FF1F8F"
            "mauve" in lower || "violet" in lower || "purple" in lower || "lavender" in lower -> "#9D7BFF"
            else -> null
        }
    }

    private fun doc(
        id: String,
        title: String,
        category: String,
        prompt: String,
        seed: Long,
        animated: Boolean,
        primitives: List<VisualPrimitive>,
        forceAnimate: Boolean = false
    ) = VisualDocument(
        id = id,
        title = title,
        category = category,
        promptSource = prompt,
        seed = seed,
        layers = listOf(VisualLayer("layer-1", "Procedural Base", primitives = primitives)),
        animationEnabled = animated || forceAnimate
    )
}
