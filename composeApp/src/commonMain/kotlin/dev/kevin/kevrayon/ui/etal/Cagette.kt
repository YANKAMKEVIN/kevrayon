package dev.kevin.kevrayon.ui.etal

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import dev.kevin.kevrayon.ui.theme.EtalColors

/**
 * Une cagette vue de face : deux montants sombres, des lattes de bois clair séparées par le jour, une
 * poignée découpée dans la latte du haut. [empty] la montre vide et passée (un marché encore fermé).
 * [shelf] pose dessous la planche de l'étagère.
 */
fun Modifier.cagette(
    empty: Boolean = false,
    shelf: Boolean = true,
): Modifier =
    drawBehind {
        val board = if (shelf) SHELF.toPx() else 0f
        drawCrate(Size(size.width, size.height - board), empty)
        if (shelf) {
            val overhang = SHELF_OVERHANG.toPx()
            val at = Offset(-overhang, size.height - board)
            drawRect(EtalColors.SlatGap, at, Size(size.width + overhang * 2, board))
            drawRect(EtalColors.SlatShade, at, Size(size.width + overhang * 2, board / 2))
        }
    }

/** Dessine la cagette dans [crate] (en haut à gauche de la zone de dessin). */
fun DrawScope.drawCrate(
    crate: Size,
    empty: Boolean = false,
) {
    val post = POST.toPx()
    val gap = GAP.toPx()
    val alpha = if (empty) EMPTY_ALPHA else 1f
    drawRect(EtalColors.SlatGap, Offset.Zero, crate)
    val slats = SLATS
    val slat = (crate.height - gap * (slats + 1)) / slats
    for (i in 0 until slats) {
        val y = gap + i * (slat + gap)
        drawRect(EtalColors.Slat, Offset(0f, y), Size(crate.width, slat), alpha = alpha)
        drawRect(EtalColors.SlatShade, Offset(0f, y + slat * SHADE_AT), Size(crate.width, slat * (1 - SHADE_AT)), alpha = alpha)
    }
    drawRect(EtalColors.SlatShade, Offset.Zero, Size(post, crate.height))
    drawRect(EtalColors.SlatShade, Offset(crate.width - post, 0f), Size(post, crate.height))
    val handle = Size(crate.width * HANDLE, slat * HANDLE_HEIGHT)
    drawRoundRect(
        EtalColors.SlatGap,
        Offset((crate.width - handle.width) / 2, gap + (slat - handle.height) / 2),
        handle,
        CornerRadius(handle.height / 2),
    )
}

private const val SLATS = 3
private const val SHADE_AT = 0.8f
private const val EMPTY_ALPHA = 0.55f
private const val HANDLE = 0.18f
private const val HANDLE_HEIGHT = 0.4f
private val POST = 6.dp
private val GAP = 4.dp
private val SHELF = 8.dp
private val SHELF_OVERHANG = 6.dp
