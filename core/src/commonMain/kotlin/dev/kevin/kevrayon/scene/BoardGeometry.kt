package dev.kevin.kevrayon.scene

import dev.kevin.kevrayon.domain.model.Level
import dev.kevin.kevrayon.domain.model.Place
import kotlin.math.min

data class Pt(
    val x: Float,
    val y: Float,
)

/**
 * Géométrie du plateau pour une surface de [width] x [height] pixels : les étagères en une colonne
 * (trois au plus) ou deux, centrées, toujours au même endroit. Chaque étagère a trois cases carrées de
 * côté [slot] posées sur une planche ; la rangée de derrière se devine juste au-dessus.
 */
class BoardGeometry(
    val width: Float,
    val height: Float,
    level: Level,
) {
    val shelves: Int = level.shelves.size
    val columns: Int = if (shelves <= SINGLE_COLUMN) 1 else 2
    val rows: Int = (shelves + columns - 1) / columns
    private val margin = width * MARGIN

    /** Côté d'une case. */
    val slot: Float =
        min(
            min(
                (width - 2 * margin) / (columns * SHELF_SPAN + (columns - 1) * COLUMN_GAP),
                (height - 2 * margin) / (rows * ROW_SPAN),
            ),
            width * MAX_SLOT,
        )
    val shelfWidth: Float = slot * SHELF_SPAN
    val rowHeight: Float = slot * ROW_SPAN
    private val blockWidth = columns * shelfWidth + (columns - 1) * COLUMN_GAP * slot
    private val left = (width - blockWidth) / 2
    private val top = (height - rows * rowHeight) / 2

    fun column(shelf: Int): Int = shelf % columns

    fun row(shelf: Int): Int = shelf / columns

    /** Coin haut-gauche de l'étagère (planche et cases comprises). */
    fun shelfLeft(shelf: Int): Float = left + column(shelf) * (shelfWidth + COLUMN_GAP * slot)

    /** Haut des cases de la rangée de devant. */
    fun slotTop(shelf: Int): Float = top + row(shelf) * rowHeight + slot * BACK_PEEK

    /** Haut de la planche, sous les cases. */
    fun plankTop(shelf: Int): Float = slotTop(shelf) + slot

    /** Bord gauche de la case de [place]. */
    fun cellLeft(place: Place): Float = shelfLeft(place.shelf) + slot * (PAD + place.pos)

    fun center(place: Place): Pt = Pt(cellLeft(place) + slot * HALF, slotTop(place.shelf) + slot * HALF)

    /** Centre de la marchandise de derrière, qui dépasse au-dessus de celle de devant. */
    fun backCenter(place: Place): Pt = center(place).let { Pt(it.x, it.y - slot * BACK_PEEK) }

    /** La place sous le point ([x], [y]), ou `null`. */
    fun hit(
        x: Float,
        y: Float,
    ): Place? {
        for (s in 0 until shelves) {
            val sy = slotTop(s)
            if (y < sy - slot * BACK_PEEK || y > sy + slot * (1 + PLANK)) continue
            val pos = ((x - shelfLeft(s)) / slot - PAD).toInt()
            val inside = x >= shelfLeft(s) + slot * PAD && pos in 0 until Level.WIDTH
            if (inside) return Place(s, pos)
        }
        return null
    }

    /** Où volent les paniers remplis : en haut à droite, vers le compteur. */
    val basket: Pt = Pt(width - slot * HALF, -slot * HALF)

    companion object {
        private const val SINGLE_COLUMN = 3
        private const val MARGIN = 0.04f
        private const val SHELF_SPAN = 3.4f
        private const val PAD = 0.2f
        private const val COLUMN_GAP = 0.45f
        const val BACK_PEEK = 0.3f
        const val PLANK = 0.22f
        private const val ROW_SPAN = 1.72f
        private const val MAX_SLOT = 0.22f
        private const val HALF = 0.5f

        fun easeIn(t: Float): Float = t * t

        fun easeOut(t: Float): Float = 1f - (1f - t) * (1f - t)

        /** Rebond à l'arrivée : dépasse un peu 1 puis s'y pose. */
        fun backOut(t: Float): Float {
            val c = BACK_OVERSHOOT
            val u = t - 1f
            return 1f + (c + 1f) * u * u * u + c * u * u
        }

        private const val BACK_OVERSHOOT = 1.7f
    }
}
