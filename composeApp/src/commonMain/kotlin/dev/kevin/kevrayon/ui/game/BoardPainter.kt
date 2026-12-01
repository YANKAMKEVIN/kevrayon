package dev.kevin.kevrayon.ui.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import dev.kevin.kevrayon.domain.model.Level
import dev.kevin.kevrayon.domain.model.Place
import dev.kevin.kevrayon.scene.BoardGeometry
import dev.kevin.kevrayon.scene.Pt
import dev.kevin.kevrayon.ui.theme.RayonColors

private fun Pt.offset() = Offset(x, y)

/** Coin haut-gauche de la case [place]. */
fun BoardGeometry.cellTopLeft(place: Place): Offset = Offset(cellLeft(place), slotTop(place.shelf))

fun BoardGeometry.centerOf(place: Place): Offset = center(place).offset()

fun BoardGeometry.backOf(place: Place): Offset = backCenter(place).offset()

/** Le meuble d'une étagère : panneau du fond, trois cases et la planche. */
fun DrawScope.drawShelfFrame(
    g: BoardGeometry,
    shelf: Int,
) {
    val s = g.slot
    val top = g.slotTop(shelf) - s * (BoardGeometry.BACK_PEEK + FRAME_LIP)
    val left = g.shelfLeft(shelf)
    val height = g.plankTop(shelf) + s * BoardGeometry.PLANK - top
    drawRoundRect(RayonColors.Shadow, Offset(left, top + s * SHADOW_DROP), Size(g.shelfWidth, height), CornerRadius(s * CORNER))
    drawRoundRect(RayonColors.WoodDeep, Offset(left, top), Size(g.shelfWidth, height), CornerRadius(s * CORNER))
    for (pos in 0 until Level.WIDTH) {
        val cell = g.cellTopLeft(Place(shelf, pos))
        drawRoundRect(
            RayonColors.Cubby,
            Offset(cell.x + s * INSET, top + s * INSET),
            Size(s - 2 * s * INSET, g.plankTop(shelf) - top - s * INSET),
            CornerRadius(s * CUBBY_CORNER),
        )
    }
    val plank = Offset(left - s * PLANK_OVERHANG, g.plankTop(shelf))
    val plankSize = Size(g.shelfWidth + 2 * s * PLANK_OVERHANG, s * BoardGeometry.PLANK)
    drawRoundRect(RayonColors.Wood, plank, plankSize, CornerRadius(s * PLANK_CORNER))
    drawRect(RayonColors.WoodLight, plank, Size(plankSize.width, s * PLANK_EDGE))
}

/** Les rangées qui restent derrière : une encoche par rangée sur la planche. */
fun DrawScope.drawDepthMarks(
    g: BoardGeometry,
    shelf: Int,
    behind: Int,
) {
    if (behind <= 0) return
    val s = g.slot
    val y = g.plankTop(shelf) + s * BoardGeometry.PLANK * HALF + s * PLANK_EDGE * HALF
    val step = s * MARK_STEP
    val start = g.shelfLeft(shelf) + g.shelfWidth / 2 - (behind - 1) * step / 2
    repeat(behind) { i ->
        drawRoundRect(
            RayonColors.Paper,
            Offset(start + i * step - s * MARK * HALF, y - s * MARK * HALF),
            Size(s * MARK, s * MARK),
            CornerRadius(s * MARK * QUARTER),
        )
    }
}

/** Cagette fermée : une rangée cachée du fond, dont on ne voit pas le contenu. */
fun DrawScope.drawCrate(
    center: Offset,
    size: Float,
    alpha: Float = 1f,
) {
    val half = size / 2
    val topLeft = Offset(center.x - half, center.y - half * CRATE_FLAT)
    val crate = Size(size, size * CRATE_FLAT)
    drawRoundRect(RayonColors.Crate.copy(alpha = alpha), topLeft, crate, CornerRadius(size * CUBBY_CORNER))
    for (i in 1..2) {
        val y = topLeft.y + crate.height * i / (CRATE_SLATS + 1)
        drawLine(RayonColors.WoodDeep.copy(alpha = alpha), Offset(topLeft.x, y), Offset(topLeft.x + size, y), size * SLAT)
    }
    drawRoundRect(RayonColors.WoodDeep.copy(alpha = alpha), topLeft, crate, CornerRadius(size * CUBBY_CORNER), style = Stroke(size * SLAT))
}

/** Claie tressée et cadenas sur une étagère sous clé ; [missing] paniers à remplir avant qu'elle s'ouvre. */
@Suppress("LongParameterList")
fun DrawScope.drawLock(
    g: BoardGeometry,
    shelf: Int,
    missing: Int,
    opening: Float,
    measurer: TextMeasurer,
    style: TextStyle,
) {
    val s = g.slot
    val alpha = if (opening < 0f) 1f else (1f - opening).coerceIn(0f, 1f)
    val top = g.slotTop(shelf) - s * BoardGeometry.BACK_PEEK
    val left = g.shelfLeft(shelf)
    val area = Size(g.shelfWidth, g.plankTop(shelf) - top)
    drawRoundRect(RayonColors.Weave.copy(alpha = WEAVE_ALPHA * alpha), Offset(left, top), area, CornerRadius(s * CORNER))
    clipRect(left, top, left + area.width, top + area.height) {
        var x = -area.height
        while (x < area.width) {
            drawLine(
                RayonColors.WoodDeep.copy(alpha = alpha),
                Offset(left + x, top),
                Offset(left + x + area.height, top + area.height),
                s * SLAT,
            )
            drawLine(
                RayonColors.WoodDeep.copy(alpha = alpha),
                Offset(left + x + area.height, top),
                Offset(left + x, top + area.height),
                s * SLAT,
            )
            x += s * WEAVE_STEP
        }
    }
    val pop = if (opening < 0f) 1f else 1f + opening * LOCK_POP
    val c = Offset(left + area.width / 2, top + area.height / 2)
    val r = s * LOCK_SIZE * pop
    drawArc(
        RayonColors.Ink.copy(alpha = alpha),
        HALF_TURN,
        HALF_TURN,
        false,
        Offset(c.x - r * SHACKLE, c.y - r * (1 + SHACKLE) - opening.coerceAtLeast(0f) * r),
        Size(2 * r * SHACKLE, 2 * r * SHACKLE),
        style = Stroke(r * SHACKLE_WIDTH),
    )
    drawRoundRect(
        RayonColors.Sun.copy(alpha = alpha),
        Offset(c.x - r, c.y - r * HALF),
        Size(2 * r, r * LOCK_BODY),
        CornerRadius(r * QUARTER),
    )
    drawRoundRect(
        RayonColors.Ink.copy(alpha = alpha),
        Offset(c.x - r, c.y - r * HALF),
        Size(2 * r, r * LOCK_BODY),
        CornerRadius(r * QUARTER),
        style =
            Stroke(r * SLAT_LOCK),
    )
    if (missing > 0 && alpha > 0f) {
        val text = measurer.measure("$missing", style)
        drawText(text, topLeft = Offset(c.x - text.size.width / 2, c.y + r * LOCK_TEXT - text.size.height / 2), alpha = alpha)
    }
}

/** Halo rond derrière une case (sélection, indice, aperçu). */
fun DrawScope.drawCellHalo(
    g: BoardGeometry,
    place: Place,
    color: Color,
    strength: Float,
) {
    if (strength <= 0f) return
    val tl = g.cellTopLeft(place)
    drawRoundRect(
        color.copy(alpha = color.alpha * strength),
        Offset(tl.x - g.slot * HALO_GROW, tl.y - g.slot * HALO_GROW),
        Size(g.slot * (1 + 2 * HALO_GROW), g.slot * (1 + 2 * HALO_GROW)),
        CornerRadius(g.slot * CORNER),
        style = Stroke(g.slot * HALO_WIDTH),
    )
}

private const val FRAME_LIP = 0.08f
private const val SHADOW_DROP = 0.08f
private const val CORNER = 0.18f
private const val INSET = 0.05f
private const val CUBBY_CORNER = 0.12f
private const val PLANK_OVERHANG = 0.08f
private const val PLANK_CORNER = 0.06f
private const val PLANK_EDGE = 0.05f
private const val HALF = 0.5f
private const val QUARTER = 0.25f
private const val MARK = 0.1f
private const val MARK_STEP = 0.17f
private const val CRATE_FLAT = 0.8f
private const val CRATE_SLATS = 2
private const val SLAT = 0.05f
private const val WEAVE_ALPHA = 0.55f
private const val WEAVE_STEP = 0.32f
private const val LOCK_POP = 0.5f
private const val LOCK_SIZE = 0.3f
private const val SHACKLE = 0.62f
private const val SHACKLE_WIDTH = 0.3f
private const val LOCK_BODY = 1.6f
private const val SLAT_LOCK = 0.14f
private const val LOCK_TEXT = 0.32f
private const val HALF_TURN = 180f
private const val HALO_GROW = 0.04f
private const val HALO_WIDTH = 0.1f
