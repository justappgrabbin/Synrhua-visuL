package com.example.engines.visual

import kotlinx.serialization.Serializable

/**
 * Editable Procedural Visual Scene Graph (zero LLM, pure mathematical/geometric/symbolic rules).
 * Every visual creation is stored as an inspectable, modifiable, exportable JSON recipe.
 */

@Serializable
data class Point2D(val x: Float, val y: Float)

@Serializable
data class GraphNodeItem(
    val id: String,
    val label: String,
    val x: Float,
    val y: Float,
    val colorHex: String = "#8B5CF6",
    val shape: String = "pill" // pill, circle, diamond, box
)

@Serializable
data class GraphEdgeItem(
    val fromId: String,
    val toId: String,
    val label: String = "",
    val directed: Boolean = true
)

@Serializable
sealed class VisualPrimitive {
    abstract val id: String

    @Serializable
    data class FreehandPath(
        override val id: String,
        val points: List<Point2D>,
        val strokeHex: String = "#38BDF8",
        val strokeWidth: Float = 4f,
        val closed: Boolean = false,
        val fillHex: String? = null
    ) : VisualPrimitive()

    @Serializable
    data class PolygonShape(
        override val id: String,
        val cx: Float = 0.5f,
        val cy: Float = 0.5f,
        val radius: Float = 0.25f,
        val sides: Int = 6,
        val rotationDeg: Float = 0f,
        val strokeHex: String = "#C084FC",
        val fillHex: String = "#338B5CF6",
        val strokeWidth: Float = 3f,
        val symmetryCopies: Int = 1,
        val animateRotateSpeed: Float = 0f
    ) : VisualPrimitive()

    @Serializable
    data class LSystemFractal(
        override val id: String,
        val axiom: String = "F",
        val rules: Map<String, String> = mapOf("F" to "F+F-F-F+F"),
        val iterations: Int = 3,
        val angleDeg: Float = 90f,
        val stepLength: Float = 0.018f,
        val startX: Float = 0.15f,
        val startY: Float = 0.78f,
        val startAngleDeg: Float = 0f,
        val strokeHex: String = "#A78BFA",
        val strokeWidth: Float = 2.5f,
        val animateWave: Boolean = false
    ) : VisualPrimitive()

    @Serializable
    data class CellularAutomatonGrid(
        override val id: String,
        val ruleNumber: Int = 90,
        val cols: Int = 41,
        val rows: Int = 28,
        val aliveHex: String = "#38BDF8",
        val deadHex: String = "#14111D",
        val animateScroll: Boolean = false
    ) : VisualPrimitive()

    @Serializable
    data class MathPlotCurve(
        override val id: String,
        val expression: String = "sin(x)",
        val xMin: Double = -6.28,
        val xMax: Double = 6.28,
        val yMin: Double = -2.0,
        val yMax: Double = 2.0,
        val strokeHex: String = "#38BDF8",
        val showDerivative: Boolean = false,
        val derivativeHex: String = "#C084FC",
        val showGrid: Boolean = true,
        val animatePhase: Boolean = false
    ) : VisualPrimitive()

    @Serializable
    data class TessellationPattern(
        override val id: String,
        val kind: String = "hex", // hex, triangle, diamond_star
        val cols: Int = 7,
        val rows: Int = 5,
        val primaryHex: String = "#8B5CF6",
        val secondaryHex: String = "#38BDF8",
        val animatePulse: Boolean = false
    ) : VisualPrimitive()

    @Serializable
    data class DiagramGraph(
        override val id: String,
        val nodes: List<GraphNodeItem>,
        val edges: List<GraphEdgeItem>,
        val edgeHex: String = "#9E7B9B"
    ) : VisualPrimitive()

    @Serializable
    data class Parametric3DMesh(
        override val id: String,
        val kind: String = "torus", // torus, cube, octahedron, helix, pyramid
        val scale: Float = 0.28f,
        val rotXDeg: Float = 28f,
        val rotYDeg: Float = 36f,
        val rotZDeg: Float = 10f,
        val wireHex: String = "#38BDF8",
        val accentHex: String = "#A855F7",
        val animateSpin: Boolean = true
    ) : VisualPrimitive()

    @Serializable
    data class ParticleField(
        override val id: String,
        val count: Int = 64,
        val seed: Long = 42L,
        val primaryHex: String = "#38BDF8",
        val secondaryHex: String = "#C084FC",
        val orbitRadius: Float = 0.36f,
        val animateOrbit: Boolean = true
    ) : VisualPrimitive()

    @Serializable
    data class ProceduralNoiseField(
        override val id: String,
        val seed: Int = 17,
        val scale: Float = 6.5f,
        val gridCols: Int = 28,
        val gridRows: Int = 18,
        val colorAHex: String = "#1C1728",
        val colorBHex: String = "#8B5CF6"
    ) : VisualPrimitive()

    @Serializable
    data class DataChart(
        override val id: String,
        val chartKind: String = "bar", // bar, line, radial
        val labels: List<String>,
        val values: List<Double>,
        val barHex: String = "#8B5CF6",
        val accentHex: String = "#38BDF8"
    ) : VisualPrimitive()

    @Serializable
    data class LogoGlyph(
        override val id: String,
        val seed: Long = 7L,
        val symmetryAxes: Int = 6,
        val rings: Int = 3,
        val primaryHex: String = "#A855F7",
        val secondaryHex: String = "#38BDF8"
    ) : VisualPrimitive()

    @Serializable
    data class ShapeGrammarScene(
        override val id: String,
        val archetype: String = "environment", // environment, character, architecture
        val seed: Long = 101L,
        val primaryHex: String = "#8B5CF6",
        val secondaryHex: String = "#38BDF8"
    ) : VisualPrimitive()
}

@Serializable
data class VisualLayer(
    val id: String,
    val name: String,
    val visible: Boolean = true,
    val opacity: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f,
    val primitives: List<VisualPrimitive> = emptyList()
)

@Serializable
data class VisualDocument(
    val id: String,
    val title: String,
    val category: String,
    val promptSource: String,
    val width: Int = 640,
    val height: Int = 420,
    val seed: Long = 42L,
    val backgroundHex: String = "#0E0C14",
    val layers: List<VisualLayer>,
    val animationEnabled: Boolean = false,
    val animationDurationSec: Float = 3.0f
)
