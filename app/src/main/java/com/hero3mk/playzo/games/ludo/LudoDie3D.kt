package com.hero3mk.playzo.games.ludo

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * A die drawn as a real cube, not a picture of one.
 *
 * Eight corners, six faces, rotated on three axes and projected with perspective, so a tumble
 * shows the faces it should show instead of a flat shape being spun. The look follows the
 * reference he sent: rounded corners, a pale lavender body, soft purple shading down the sides
 * and deep purple pips.
 *
 * Nothing here decides anything: it draws the angles it is given.
 */
internal object Die3D {
    // Corner order: index = (i + 1) * 4 + (j + 1) * 2 + (k + 1) for i, j, k in -1..1.
    private val CORNERS = arrayOf(
        floatArrayOf(-1f, -1f, -1f), // 0
        floatArrayOf(1f, -1f, -1f),  // 1
        floatArrayOf(1f, 1f, -1f),   // 2
        floatArrayOf(-1f, 1f, -1f),  // 3
        floatArrayOf(-1f, -1f, 1f),  // 4
        floatArrayOf(1f, -1f, 1f),   // 5
        floatArrayOf(1f, 1f, 1f),    // 6
        floatArrayOf(-1f, 1f, 1f)    // 7
    )

    /** Each face: its four corners in order, its normal, and which pip face it carries. */
    private class Face(
        val a: Int, val b: Int, val c: Int, val d: Int,
        val nx: Float, val ny: Float, val nz: Float,
        val pips: Int
    )

    private val FACES = arrayOf(
        Face(4, 5, 6, 7, 0f, 0f, 1f, 5),    // front
        Face(1, 0, 3, 2, 0f, 0f, -1f, 2),   // back
        Face(5, 1, 2, 6, 1f, 0f, 0f, 3),    // right
        Face(0, 4, 7, 3, -1f, 0f, 0f, 4),   // left
        Face(7, 6, 2, 3, 0f, 1f, 0f, 6),    // top
        Face(0, 1, 5, 4, 0f, -1f, 0f, 1)    // bottom
    )

    private const val CAMERA = 12f

    private fun rotate(x: Float, y: Float, z: Float, rx: Float, ry: Float, rz: Float): FloatArray {
        val y1 = y * cos(rx) - z * sin(rx)
        val z1 = y * sin(rx) + z * cos(rx)
        val x2 = x * cos(ry) + z1 * sin(ry)
        val z2 = -x * sin(ry) + z1 * cos(ry)
        val x3 = x2 * cos(rz) - y1 * sin(rz)
        val y3 = x2 * sin(rz) + y1 * cos(rz)
        return floatArrayOf(x3, y3, z2)
    }

    private fun project(v: FloatArray, cx: Float, cy: Float, half: Float): Offset {
        val k = CAMERA / (CAMERA - v[2])
        return Offset(cx + v[0] * half * k, cy + v[1] * half * k)
    }

    /** Rounded corner for a quad: cuts the corner at [r] of the shorter side. */
    private fun roundedQuad(pts: List<Offset>, r: Float): Path {
        val path = Path()
        for (i in pts.indices) {
            val p = pts[i]
            val prev = pts[(i + pts.size - 1) % pts.size]
            val next = pts[(i + 1) % pts.size]
            fun towards(a: Offset, b: Offset): Offset {
                val dx = b.x - a.x
                val dy = b.y - a.y
                val len = sqrt(dx * dx + dy * dy).coerceAtLeast(0.001f)
                val t = (r / len).coerceAtMost(0.45f)
                return Offset(a.x + dx * t, a.y + dy * t)
            }
            val p1 = towards(p, prev)
            val p2 = towards(p, next)
            if (i == 0) path.moveTo(p1.x, p1.y) else path.lineTo(p1.x, p1.y)
            path.quadraticBezierTo(p.x, p.y, p2.x, p2.y)
        }
        path.close()
        return path
    }

    private fun pipGrid(n: Int): List<Pair<Float, Float>> = when (n) {
        1 -> listOf(0f to 0f)
        2 -> listOf(-1f to -1f, 1f to 1f)
        3 -> listOf(-1f to -1f, 0f to 0f, 1f to 1f)
        4 -> listOf(-1f to -1f, 1f to -1f, -1f to 1f, 1f to 1f)
        5 -> listOf(-1f to -1f, 1f to -1f, 0f to 0f, -1f to 1f, 1f to 1f)
        else -> listOf(-1f to -1f, -1f to 0f, -1f to 1f, 1f to -1f, 1f to 0f, 1f to 1f)
    }

    /**
     * Draws the die: [centre] is the middle of the cube, [size] its edge, and the three angles
     * are in radians. Faces are drawn far to near, so the cube is solid from every angle.
     */
    fun DrawScope.die(
        centre: Offset,
        size: Float,
        rx: Float,
        ry: Float,
        rz: Float,
        body: Color = Color(0xFFF2EDFD),
        pip: Color = Color(0xFF3A1D78),
        rim: Color = Color(0xFF7C63C4)
    ) {
        val half = size / 2f
        val rotated = CORNERS.map { rotate(it[0], it[1], it[2], rx, ry, rz) }
        val projected = rotated.map { project(it, centre.x, centre.y, half) }
        // Light from the upper left and slightly in front.
        val lx = -0.38f
        val ly = 0.62f
        val lz = 0.68f

        val visible = FACES.mapNotNull { f ->
            val n = rotate(f.nx, f.ny, f.nz, rx, ry, rz)
            if (n[2] <= 0.02f) return@mapNotNull null
            val zAvg = (rotated[f.a][2] + rotated[f.b][2] + rotated[f.c][2] + rotated[f.d][2]) / 4f
            Triple(f, n, zAvg)
        }.sortedBy { it.third }

        visible.forEach { (f, n, _) ->
            val pts = listOf(projected[f.a], projected[f.b], projected[f.c], projected[f.d])
            val lit = max(0f, n[0] * lx + n[1] * ly + n[2] * lz)
            val shade = 0.52f + 0.48f * lit
            val faceColor = Color(
                red = body.red * shade + rim.red * (1f - shade) * 0.30f,
                green = body.green * shade + rim.green * (1f - shade) * 0.30f,
                blue = body.blue * shade + rim.blue * (1f - shade) * 0.30f,
                alpha = 1f
            )
            val path = roundedQuad(pts, size * 0.13f)
            drawPath(path, faceColor)
            // A soft gradient down the face, so the sides fall into shadow like the reference.
            drawPath(
                path,
                brush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.10f + 0.22f * lit), Color.Transparent),
                    start = pts[0],
                    end = pts[2]
                )
            )
            drawPath(path, rim.copy(alpha = 0.55f), style = Stroke(width = size * 0.022f))

            // Pips, projected onto the face and clipped to it, so a turned face never shows a
            // pip hanging over its own edge.
            val cu = Offset(
                (pts[0].x + pts[1].x + pts[2].x + pts[3].x) / 4f,
                (pts[0].y + pts[1].y + pts[2].y + pts[3].y) / 4f
            )
            val ex = Offset((pts[1].x - pts[0].x) / 2f, (pts[1].y - pts[0].y) / 2f)
            val ey = Offset((pts[3].x - pts[0].x) / 2f, (pts[3].y - pts[0].y) / 2f)
            clipPath(path) {
                pipGrid(f.pips).forEach { (u, v) ->
                    val at = Offset(
                        cu.x + ex.x * u * 0.44f + ey.x * v * 0.44f,
                        cu.y + ex.y * u * 0.44f + ey.y * v * 0.44f
                    )
                    val r = size * 0.058f * (0.62f + 0.38f * n[2])
                    drawCircle(pip, r, at)
                    drawCircle(Color(0xFF2A1359).copy(alpha = 0.55f), r * 0.92f, Offset(at.x, at.y - r * 0.14f))
                    drawCircle(pip, r * 0.80f, Offset(at.x, at.y - r * 0.05f))
                }
            }
        }
        // A glint on the top edge: the reference is glossy, and one white stroke sells it.
        val topGlint = visible.filter { it.second[1] > 0.5f }.maxByOrNull { it.second[1] }
        if (topGlint != null) {
            val f = topGlint.first
            val a = projected[f.a]
            val b = projected[f.b]
            drawLine(
                color = Color.White.copy(alpha = 0.75f),
                start = Offset(a.x + (b.x - a.x) * 0.18f, a.y + (b.y - a.y) * 0.18f),
                end = Offset(a.x + (b.x - a.x) * 0.82f, a.y + (b.y - a.y) * 0.82f),
                strokeWidth = size * 0.030f
            )
        }
    }

    /** The soft shadow the cube casts on the board, drawn under it. */
    fun DrawScope.dieShadow(centre: Offset, size: Float, lift: Float) {
        drawOval(
            color = Color.Black.copy(alpha = 0.42f - 0.20f * lift),
            topLeft = Offset(centre.x - size * (0.46f + 0.10f * lift), centre.y + size * 0.34f),
            size = Size(size * (0.92f + 0.20f * lift), size * 0.20f)
        )
    }
}
