package com.hero3mk.playzo.games.ludo

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The concept C board, drawn from the design handoff (`docs/concept-c-build-handoff.md`).
 *
 * Every number here is the handoff's, scaled from its 23.2 dp cell to the cell the board actually
 * has, so the treatments hold at any width. The route, the corners and the home columns are the
 * rule layer's own data: this file draws what `LudoLogic` says is there and never decides anything.
 *
 * What is deliberately absent: the rail, any line along the route, and any marker at the end of a
 * home column. The path is carried by separate tiles over a continuous band instead.
 */
/** The board art, as one call from the drawing pass. */
internal fun DrawScope.conceptCBoard(cell: Float, active: Int, players: Int, rot: Int) =
    with(LudoArt) { board(cell, active, players, rot) }

internal object LudoArt {

    // ---- palette (handoff section 2) ----
    val slabTop = Color(0xFF100E1E)
    val slabBottom = Color(0xFF080612)
    // The band has to read as a path under the tiles, so it is lighter than the slab by a lot,
    // not by a shade: the 3.8 dp gaps between tiles are the only place it shows.
    val ribbon = Color(0xFF5C6396)
    val ribbonRim = Color(0x9E9AA2DA)
    val tileTop = Color(0xFF4E5285)
    val tileBottom = Color(0xFF383C66)
    val tileRim = Color(0x5CA8AEE4)
    val tileGloss = Color(0x8CD4DAFF)
    val safeTop = Color(0xFFF4F0FF)
    val safeBottom = Color(0xFFD5CEEE)
    val safeStar = Color(0xFF191536)
    val yardBase = Color(0xFF0C0A17)
    val socketFill = Color(0xBE06050C)
    val centreBase = Color(0xFF06050C)
    val centreDiamond = Color(0xFF0B0A18)
    val chromeViolet = Color(0xFFA855F7)
    val chromeCyan = Color(0xFF22D3EE)
    val white = Color.White
    val black = Color.Black

    /** The four player colours, in seat order: 0 red, 1 green, 2 yellow, 3 blue. */
    val seats = listOf(
        Color(0xFF3B76F6),   // seat 0, top left: blue
        Color(0xFF22CE72),   // seat 1, top right: green
        Color(0xFFFFC32E),   // seat 2, bottom right: yellow
        Color(0xFFFF4458)    // seat 3, bottom left: red
    )

    /**
     * The safe cells, read from the rules rather than written out here. `LudoLogic.SAFE` holds the
     * eight track indices that are safe; drawing only the four coordinates I had typed by hand
     * left the other four looking like ordinary tiles, which read as random placement.
     */
    private val safeCells: List<Pair<Int, Int>> =
        LudoLogic.SAFE.sorted().map { LudoLogic.TRACK_CELLS[it] }

    /** Home columns, five cells each, as the rule layer places them. */
    internal fun homeRun(seat: Int): List<Pair<Int, Int>> =
        LudoLogic.HOME_COLUMNS.getOrElse(seat) { emptyList() }

    /** The way a pawn leaves its start cell, in board space. */
    private val startDir = listOf(0f to -1f, 1f to 0f, 0f to 1f, -1f to 0f)

    private fun turned(c: Pair<Int, Int>, rot: Int): Pair<Int, Int> = LudoLogic.turned(c, rot)

    private fun mix(a: Color, b: Color, t: Float): Color = Color(
        red = a.red + (b.red - a.red) * t,
        green = a.green + (b.green - a.green) * t,
        blue = a.blue + (b.blue - a.blue) * t,
        alpha = a.alpha + (b.alpha - a.alpha) * t
    )

    /** Draws the whole static board. [active] is the seat to move, or -1. */
    fun DrawScope.board(cell: Float, active: Int, players: Int, rot: Int) {
        // Every cell goes through the same turn the pawns do. Without this the art stays in seat
        // zero's orientation while the pawns turn with the viewer, and a seat's pawns end up in
        // another seat's yard: four colour systems on one board.
        val s = cell / 23.2f            // the handoff's numbers are for a 23.2 dp cell
        val w = cell * 15f
        val x0 = 0f
        val y0 = 0f
        slab(x0, y0, w, s)
        ribbon(cell, rot)
        LudoLogic.TRACK_CELLS.forEachIndexed { i, c ->
            if (i in LudoLogic.SAFE) return@forEachIndexed    // drawn as a safe tile below
            if (i % 13 == 0) return@forEachIndexed            // start cells are drawn over their tile
            val t = turned(c, rot)
            tile(t.first * cell, t.second * cell, cell, s)
        }
        safeCells.forEach { (cx, cy) ->
            val t = turned(cx to cy, rot)
            safeTile(t.first * cell, t.second * cell, cell, s)
        }
        for (seat in 0 until 4) {
            val idx = LudoLogic.STARTS[seat]
            val at = turned(LudoLogic.TRACK_CELLS[idx], rot)
            val next = turned(LudoLogic.TRACK_CELLS[(idx + 1) % LudoLogic.TRACK_CELLS.size], rot)
            startTile(
                at.first * cell, at.second * cell, cell, s, seat,
                seat == active && seat < players,
                (next.first - at.first).toFloat() to (next.second - at.second).toFloat()
            )
        }
        for (seat in 0 until 4) homeColumn(seat, cell, s, seat == active && seat < players, rot)
        for (seat in 0 until 4) yard(seat, cell, s, seat == active && seat < players, rot)
        centre(cell, s)
    }

    private fun DrawScope.slab(x: Float, y: Float, w: Float, s: Float) {
        val r = CornerRadius(16f * s)
        // The glow and the shadow are flat approximations: no blur in this draw pass, so the glow
        // is a wider, fainter rounded rect and the shadow sits under the slab.
        drawRoundRect(
            color = chromeViolet.copy(alpha = 0.16f),
            topLeft = Offset(x - 3f * s, y - 2f * s),
            size = Size(w + 6f * s, w + 10f * s),
            cornerRadius = CornerRadius(20f * s)
        )
        drawRoundRect(
            color = black.copy(alpha = 0.55f),
            topLeft = Offset(x, y + 4f * s),
            size = Size(w, w),
            cornerRadius = r
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(slabTop, slabBottom), startY = y, endY = y + w),
            topLeft = Offset(x, y),
            size = Size(w, w),
            cornerRadius = r
        )
        drawRoundRect(
            color = chromeViolet.copy(alpha = 0.52f),
            topLeft = Offset(x, y),
            size = Size(w, w),
            cornerRadius = r,
            style = Stroke(width = 1f * s)
        )
    }

    /** The continuous band under the route: one pass that joins the tiles, one that is the band. */
    private fun DrawScope.ribbon(cell: Float, rot: Int) {
        val join = 26.4f * (cell / 23.2f)
        val inner = 23.2f * (cell / 23.2f)
        LudoLogic.TRACK_CELLS.forEach { c ->
            val t = turned(c, rot)
            drawRect(
                color = ribbonRim,
                topLeft = Offset(t.first * cell + (cell - join) / 2f, t.second * cell + (cell - join) / 2f),
                size = Size(join, join)
            )
        }
        LudoLogic.TRACK_CELLS.forEach { c ->
            val t = turned(c, rot)
            drawRect(
                color = ribbon,
                topLeft = Offset(t.first * cell + (cell - inner) / 2f, t.second * cell + (cell - inner) / 2f),
                size = Size(inner, inner)
            )
        }
    }

    private fun DrawScope.tile(x: Float, y: Float, cell: Float, s: Float) {
        val inset = 1.9f * s
        val side = cell - inset * 2f
        val r = CornerRadius(5f * s)
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(tileTop, tileBottom), startY = y + inset, endY = y + cell - inset),
            topLeft = Offset(x + inset, y + inset),
            size = Size(side, side),
            cornerRadius = r
        )
        drawRoundRect(
            color = tileRim,
            topLeft = Offset(x + inset, y + inset),
            size = Size(side, side),
            cornerRadius = r,
            style = Stroke(width = 0.7f * s)
        )
        // The gloss line, inset 4.6 from both ends and 1.1 from the top of the tile.
        drawLine(
            color = tileGloss,
            start = Offset(x + inset + 4.6f * s, y + inset + 1.6f * s),
            end = Offset(x + cell - inset - 4.6f * s, y + inset + 1.6f * s),
            strokeWidth = 1.1f * s
        )
    }

    private fun DrawScope.safeTile(x: Float, y: Float, cell: Float, s: Float) {
        val inset = 1.9f * s
        val side = cell - inset * 2f
        drawRoundRect(
            color = Color(0xFFE4DEFF).copy(alpha = 0.34f),
            topLeft = Offset(x - 1.2f * s, y - 1.2f * s),
            size = Size(cell + 2.4f * s, cell + 2.4f * s),
            cornerRadius = CornerRadius(7f * s)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(safeTop, safeBottom), startY = y + inset, endY = y + cell - inset),
            topLeft = Offset(x + inset, y + inset),
            size = Size(side, side),
            cornerRadius = CornerRadius(5f * s)
        )
        drawRoundRect(
            color = white.copy(alpha = 0.96f),
            topLeft = Offset(x + inset, y + inset),
            size = Size(side, side),
            cornerRadius = CornerRadius(5f * s),
            style = Stroke(width = 1f * s)
        )
        val cx = x + cell / 2f
        val cy = y + cell / 2f
        fourPointStar(Offset(cx, cy + 0.6f * s), 7.6f * s, safeStar.copy(alpha = 0.18f))
        fourPointStar(Offset(cx, cy), 7.6f * s, safeStar)
    }

    private fun DrawScope.fourPointStar(c: Offset, r: Float, colour: Color) {
        val inner = r * 0.30f
        val p = Path()
        for (k in 0 until 8) {
            val a = -PI / 2 + k * (PI / 4)
            val rr = if (k % 2 == 0) r else inner
            val x = c.x + (cos(a) * rr).toFloat()
            val y = c.y + (sin(a) * rr).toFloat()
            if (k == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close()
        drawPath(p, colour)
    }

    private fun DrawScope.startTile(
        x: Float,
        y: Float,
        cell: Float,
        s: Float,
        seat: Int,
        active: Boolean,
        dir: Pair<Float, Float>
    ) {
        val colour = seats[seat.coerceIn(0, 3)]
        drawRoundRect(
            color = colour.copy(alpha = if (active) 0.36f else 0.20f),
            topLeft = Offset(x - 2.8f * s, y - 2.8f * s),
            size = Size(cell + 5.6f * s, cell + 5.6f * s),
            cornerRadius = CornerRadius(9f * s)
        )
        // A start cell is the seat's own colour, filled, so it can never be mistaken for a safe
        // cell. The white 1.7 dp outline it used to carry turned it into a white tile with a
        // coloured badge, which is exactly what the safe cells look like.
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(mix(colour, white, 0.16f), mix(colour, black, 0.10f)),
                startY = y + 1.4f * s, endY = y + cell - 1.4f * s
            ),
            topLeft = Offset(x + 1.4f * s, y + 1.4f * s),
            size = Size(cell - 2.8f * s, cell - 2.8f * s),
            cornerRadius = CornerRadius(5.6f * s)
        )
        drawRoundRect(
            color = mix(colour, black, 0.30f).copy(alpha = 0.95f),
            topLeft = Offset(x + 1.6f * s, y + 1.6f * s),
            size = Size(cell - 3.2f * s, cell - 3.2f * s),
            cornerRadius = CornerRadius(5.4f * s),
            style = Stroke(width = 1.1f * s)
        )
        // One arrow, centred, pointing the way the pawn leaves the cell.
        val cx = x + cell / 2f
        val cy = y + cell / 2f
        // The way the pawn actually leaves the cell, read from the route itself, so the four
        // arrows cannot disagree with the board.
        val (dx, dy) = dir
        val apex = Offset(cx + dx * 5.4f * s, cy + dy * 5.4f * s)
        val back = Offset(cx - dx * 2.7f * s, cy - dy * 2.7f * s)
        val side = Offset(-dy * 3.9f * s, dx * 3.9f * s)
        val p = Path().apply {
            moveTo(apex.x, apex.y)
            lineTo(back.x + side.x, back.y + side.y)
            lineTo(back.x - side.x, back.y - side.y)
            close()
        }
        drawPath(p, white.copy(alpha = 0.96f))
    }

    /** Five cells as one bar with dividers, and no marker at the end of the run. */
    private fun DrawScope.homeColumn(seat: Int, cell: Float, s: Float, active: Boolean, rot: Int) {
        val run = homeRun(seat).map { turned(it, rot) }
        val colour = seats[seat.coerceIn(0, 3)]
        val first = run.first()
        val last = run.last()
        val horizontal = first.second == last.second
        val left = minOf(first.first, last.first) * cell
        val top = minOf(first.second, last.second) * cell
        val w = if (horizontal) cell * 5f else cell
        val h = if (horizontal) cell else cell * 5f
        if (active) {
            drawRoundRect(
                color = colour.copy(alpha = 0.38f),
                topLeft = Offset(left - 2.4f * s, top - 2.4f * s),
                size = Size(w + 4.8f * s, h + 4.8f * s),
                cornerRadius = CornerRadius(9f * s)
            )
        }
        val from = mix(colour, white, if (active) 0.18f else 0.04f)
        val to = mix(colour, Color(0xFF0B0A16), if (active) 0.18f else 0.34f)
        drawRoundRect(
            brush = if (horizontal) {
                Brush.horizontalGradient(listOf(from, to), startX = left, endX = left + w)
            } else {
                Brush.verticalGradient(listOf(from, to), startY = top, endY = top + h)
            },
            topLeft = Offset(left, top),
            size = Size(w, h),
            cornerRadius = CornerRadius(6.4f * s)
        )
        drawRoundRect(
            color = colour.copy(alpha = if (active) 0.90f else 0.67f),
            topLeft = Offset(left, top),
            size = Size(w, h),
            cornerRadius = CornerRadius(6.4f * s),
            style = Stroke(width = 1.1f * s)
        )
        for (k in 1..4) {
            if (horizontal) {
                val x = left + cell * k
                drawLine(
                    color = black.copy(alpha = 0.55f),
                    start = Offset(x, top + 2.6f * s),
                    end = Offset(x, top + h - 2.6f * s),
                    strokeWidth = 1f * s
                )
            } else {
                val y = top + cell * k
                drawLine(
                    color = black.copy(alpha = 0.55f),
                    start = Offset(left + 2.6f * s, y),
                    end = Offset(left + w - 2.6f * s, y),
                    strokeWidth = 1f * s
                )
            }
        }
    }

    private fun DrawScope.yard(seat: Int, cell: Float, s: Float, active: Boolean, rot: Int) {
        val cells = LudoLogic.yardCells(seat).map { turned(it, rot) }
        val ox = minOf(cells[0].first, cells[1].first, cells[2].first, cells[3].first) - 1
        val oy = minOf(cells[0].second, cells[1].second, cells[2].second, cells[3].second) - 1
        val left = ox * cell
        val top = oy * cell
        val size = cell * 6f
        val colour = seats[seat.coerceIn(0, 3)]
        // The sheet's yard: the corner colour mixed 0.24 into the floor when it is that seat's
        // turn and 0.19 when it is not. A heavier tint turned the corner into a flat block of
        // colour and lost the sockets in it.
        // A yard has to be unmistakably its seat colour at a glance. At the sheet's 0.24 mix the
        // yellow corner came out brown and the whole board read as four dark blocks, so the fill
        // is a real tint of the colour and the plate inside it carries the depth.
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(
                    mix(colour, Color(0xFF0B0A16), if (active) 0.20f else 0.30f),
                    mix(colour, Color(0xFF0B0A16), if (active) 0.38f else 0.48f)
                ),
                startY = top, endY = top + size
            ),
            topLeft = Offset(left + 1.1f * s, top + 1.1f * s),
            size = Size(size - 2.2f * s, size - 2.2f * s),
            cornerRadius = CornerRadius(7f * s)
        )
        // The inner plate: a slightly darker floor inside the yard's rim, so the corner reads as a
        // place with a floor rather than one flat block of colour.
        val plate = 0.42f * cell
        drawRoundRect(
            color = mix(colour, Color(0xFF07060F), if (active) 0.62f else 0.72f),
            topLeft = Offset(left + plate, top + plate),
            size = Size(size - plate * 2f, size - plate * 2f),
            cornerRadius = CornerRadius(10f * s)
        )
        drawRoundRect(
            color = mix(colour, white, 0.30f).copy(alpha = if (active) 0.55f else 0.34f),
            topLeft = Offset(left + plate, top + plate),
            size = Size(size - plate * 2f, size - plate * 2f),
            cornerRadius = CornerRadius(10f * s),
            style = Stroke(width = 0.9f * s)
        )
        drawRoundRect(
            color = colour.copy(alpha = if (active) 175f / 255f else 118f / 255f),
            topLeft = Offset(left + 1.1f * s, top + 1.1f * s),
            size = Size(size - 2.2f * s, size - 2.2f * s),
            cornerRadius = CornerRadius(7f * s),
            style = Stroke(width = 1.2f * s)
        )
        // Four sockets, a 2 x 2 cluster centred in the yard.
        val socketR = 15.4f * s
        val gap = 9f * s
        val step = socketR * 2f + gap
        val cx = left + size / 2f
        val cy = top + size / 2f
        for (sx in listOf(-1f, 1f)) for (sy in listOf(-1f, 1f)) {
            val c = Offset(cx + sx * step / 2f, cy + sy * step / 2f)
            // A socket is a recess in this yard's colour: a dark seat tint, a lighter inner shade
            // so it reads as a hollow, and a bright rim. Pure black read as four holes.
            drawCircle(mix(colour, Color(0xFF07060F), 0.80f), socketR, c)
            drawCircle(mix(colour, Color(0xFF07060F), 0.66f), socketR * 0.74f, c)
            drawCircle(
                color = mix(colour, white, 0.12f).copy(alpha = if (active) 0.86f else 0.62f),
                radius = socketR,
                center = c,
                style = Stroke(width = 1.1f * s)
            )
        }
    }

    private fun DrawScope.centre(cell: Float, s: Float) {
        val left = cell * 6f
        val top = cell * 6f
        val size = cell * 3f
        val r = CornerRadius(5f * s)
        drawRoundRect(
            color = centreBase,
            topLeft = Offset(left, top, ),
            size = Size(size, size),
            cornerRadius = r
        )
        // Four wedges, each from one edge of the box to its centre.
        val c = Offset(left + size / 2f, top + size / 2f)
        val edges = listOf(
            1 to listOf(Offset(left, top), Offset(left + size, top)),                // green, top
            2 to listOf(Offset(left + size, top), Offset(left + size, top + size)),  // yellow, right
            3 to listOf(Offset(left + size, top + size), Offset(left, top + size)),  // red, bottom
            0 to listOf(Offset(left, top + size), Offset(left, top))                 // blue, left
        )
        for ((seat, pts) in edges) {
            val colour = seats[seat]
            val p = Path().apply {
                moveTo(c.x, c.y)
                lineTo(pts[0].x, pts[0].y)
                lineTo(pts[1].x, pts[1].y)
                close()
            }
            drawPath(p, mix(colour, Color(0xFF0B0A16), 0.10f))
            drawPath(p, mix(colour, white, 0.55f).copy(alpha = 0.95f), style = Stroke(width = 1.2f * s))
        }
        drawRoundRect(
            color = chromeViolet.copy(alpha = 0.39f),
            topLeft = Offset(left, top),
            size = Size(size, size),
            cornerRadius = r,
            style = Stroke(width = 1f * s)
        )
        // A dark plate under the middle, so the four wedges read as four shapes meeting on a
        // plate instead of a pinwheel of flat triangles.
        drawCircle(centreBase, 13.2f * s, c)
        drawCircle(
            color = chromeViolet.copy(alpha = 0.30f),
            radius = 13.2f * s,
            center = c,
            style = Stroke(width = 1f * s)
        )
        // The rhombus and the dot: the only place the chrome's cyan appears on the board.
        val d = 10.4f * s
        val rh = Path().apply {
            moveTo(c.x, c.y - d)
            lineTo(c.x + d, c.y)
            lineTo(c.x, c.y + d)
            lineTo(c.x - d, c.y)
            close()
        }
        drawPath(rh, centreDiamond)
        drawPath(rh, chromeCyan.copy(alpha = 0.82f), style = Stroke(width = 1.2f * s))
        drawCircle(chromeCyan.copy(alpha = 0.96f), 2.2f * s, c)
    }
}
