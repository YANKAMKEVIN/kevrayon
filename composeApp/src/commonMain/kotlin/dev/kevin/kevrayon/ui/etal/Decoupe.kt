package dev.kevin.kevrayon.ui.etal

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Hasard figé du découpage aux ciseaux : la même [seed] donne toujours le même carton, d'une image à
 * l'autre et d'un lancement à l'autre (rien ne tremble). Rend un nombre entre 0 et 1.
 */
fun cut(
    seed: Int,
    index: Int,
): Float {
    var h = seed * HASH_A + index * HASH_B
    h = h xor (h ushr HASH_SHIFT)
    h *= HASH_C
    h = h xor (h ushr HASH_SHIFT)
    return (h and HASH_MASK) / HASH_MASK.toFloat()
}

/**
 * Carton découpé à la main : un rectangle dont chaque coin rentre un peu, au hasard de [seed]. Le tracé
 * reste dans ses bornes, et ne se recalcule qu'au changement de taille.
 */
class CutShape(
    private val seed: Int,
    private val wobble: Dp = 3.dp,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val w = with(density) { wobble.toPx() }
        val path =
            Path().apply {
                moveTo(cut(seed, 0) * w, cut(seed, 1) * w)
                lineTo(size.width - cut(seed, 2) * w, cut(seed, 3) * w)
                lineTo(size.width - cut(seed, 4) * w, size.height - cut(seed, 5) * w)
                lineTo(cut(seed, 6) * w, size.height - cut(seed, 7) * w)
                close()
            }
        return Outline.Generic(path)
    }
}

/**
 * L'étiquette de prix : un carton dont le bout de départ est taillé en pointe, percé d'un œillet
 * (dessiné par [priceTag]). La pointe suit le sens de lecture.
 */
class PriceTagShape(
    private val seed: Int,
    private val point: Dp = 20.dp,
    private val wobble: Dp = 2.dp,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val w = with(density) { wobble.toPx() }
        val p = with(density) { point.toPx() }.coerceAtMost(size.height * MAX_POINT)
        val rtl = layoutDirection == LayoutDirection.Rtl

        fun x(v: Float) = if (rtl) size.width - v else v

        val path =
            Path().apply {
                moveTo(x(p), cut(seed, 0) * w)
                lineTo(x(size.width - cut(seed, 1) * w), cut(seed, 2) * w)
                lineTo(x(size.width - cut(seed, 3) * w), size.height - cut(seed, 4) * w)
                lineTo(x(p), size.height - cut(seed, 5) * w)
                lineTo(x(cut(seed, 6) * w), size.height / 2)
                close()
            }
        return Outline.Generic(path)
    }

    private companion object {
        const val MAX_POINT = 0.45f
    }
}

private const val HASH_A = 0x27D4EB2D
private const val HASH_B = 0x165667B1
private const val HASH_C = 0x2C1B3C6D
private const val HASH_SHIFT = 15
private const val HASH_MASK = 0xFFFF
