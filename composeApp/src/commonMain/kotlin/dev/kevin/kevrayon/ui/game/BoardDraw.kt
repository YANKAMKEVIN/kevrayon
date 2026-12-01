package dev.kevin.kevrayon.ui.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import dev.kevin.kevrayon.domain.model.GameState
import dev.kevin.kevrayon.domain.model.Good
import dev.kevin.kevrayon.domain.model.Level
import dev.kevin.kevrayon.domain.model.Place
import dev.kevin.kevrayon.scene.BoardGeometry
import dev.kevin.kevrayon.scene.BoardScene
import dev.kevin.kevrayon.ui.theme.RayonColors
import kotlin.math.PI
import kotlin.math.sin

/** Ce que le dessin d'une image doit savoir en plus de la scène. */
class Marks(
    /** Marchandise soulevée (toucher) ou tenue sous le doigt (glisser). */
    val held: Place?,
    /** Position du doigt pendant un glisser, ou `null`. */
    val finger: Offset?,
    /** Place visée pendant un glisser. */
    val target: Place?,
    /** Geste conseillé (indice) ou montré (tutoriel). */
    val advisedFrom: Place?,
    val advisedTo: Place?,
    /** Battement 0..1 des halos. */
    val beat: Float,
)

private val PI_F = PI.toFloat()

/** Une image du plateau : étagères, rangées du fond, marchandises, animations, puis ce qu'on tient. */
@Suppress("LongParameterList")
fun DrawScope.drawBoard(
    g: BoardGeometry,
    state: GameState,
    scene: BoardScene,
    t: Long,
    marks: Marks,
    measurer: TextMeasurer,
    lockStyle: TextStyle,
) {
    val level = state.level
    val sliding = scene.slides(t).map { it.shelf }.toSet()
    for (s in level.shelves.indices) {
        drawShelfFrame(g, s)
        val depth = scene.depth(s, t)
        val layers = level.shelves[s].layers
        drawDepthMarks(g, s, layers.size - 1 - depth)
        if (s !in sliding) drawBackRow(g, s, layers.getOrNull(depth + 1), level.hidden)
    }
    drawHalos(g, state, scene, t, marks)
    for (s in level.shelves.indices) {
        for (pos in 0 until Level.WIDTH) {
            val place = Place(s, pos)
            val good = scene.good(place, t) ?: continue
            if (place == marks.held) continue
            val bump = scene.bumping(place, t)
            val shake = if (bump >= 0f) sin(bump * PI_F * SHAKES) * (1f - bump) * g.slot * SHAKE else 0f
            val c = g.centerOf(place)
            drawGood(good, Offset(c.x + shake, c.y), g.slot * GOOD * scene.appearing(place, t))
        }
    }
    scene.slides(t).forEach { slide ->
        val p = BoardGeometry.easeOut(slide.progress)
        slide.row.forEachIndexed { pos, good ->
            if (good == null) return@forEachIndexed
            val from = g.backOf(Place(slide.shelf, pos))
            val to = g.centerOf(Place(slide.shelf, pos))
            val size = g.slot * (BACK + (GOOD - BACK) * p)
            drawGood(good, Offset(from.x, from.y + (to.y - from.y) * p), size, BACK_ALPHA + (1f - BACK_ALPHA) * p)
        }
        drawBackRow(
            g,
            slide.shelf,
            level.shelves[slide.shelf].layers.getOrNull(scene.depth(slide.shelf, t) + 1),
            level.hidden,
            slide.progress,
        )
    }
    for (s in level.shelves.indices) {
        if (scene.locked(s, t) || scene.unlocking(s, t) >= 0f) {
            drawLock(g, s, state.missing(s), scene.unlocking(s, t), measurer, lockStyle)
        }
    }
    drawMoving(g, scene, t)
    drawHeld(g, state, marks)
}

/** La rangée de derrière : en ombre si le fond est visible, en cagettes fermées sinon. */
private fun DrawScope.drawBackRow(
    g: BoardGeometry,
    shelf: Int,
    row: List<Good?>?,
    hidden: Boolean,
    fadeIn: Float = 1f,
) {
    if (row == null) return
    row.forEachIndexed { pos, good ->
        val c = g.backOf(Place(shelf, pos))
        when {
            hidden -> drawCrate(c, g.slot * BACK, fadeIn)
            good != null -> drawGood(good, c, g.slot * BACK, BACK_ALPHA * fadeIn)
        }
    }
}

/** Halos : l'indice (doré, il bat), la place visée et l'aperçu du panier qu'elle finirait. */
private fun DrawScope.drawHalos(
    g: BoardGeometry,
    state: GameState,
    scene: BoardScene,
    t: Long,
    marks: Marks,
) {
    val glow = HALO_MIN + (1f - HALO_MIN) * marks.beat
    marks.advisedFrom?.let { drawCellHalo(g, it, RayonColors.Sun, glow) }
    marks.advisedTo?.let { drawCellHalo(g, it, RayonColors.Sun, glow) }
    marks.held?.let { drawCellHalo(g, it, RayonColors.ActionLight, 1f) }
    val target = marks.target ?: return
    val held = marks.held ?: return
    val good = state.at(held) ?: return
    drawCellHalo(g, target, RayonColors.Action, 1f)
    // Aperçu avant de lâcher : les deux pareilles qui partiraient au panier s'allument.
    val shelf = state.fronts[target.shelf]
    if (shelf.count(good) == 2 && target.shelf != held.shelf) {
        for (pos in 0 until Level.WIDTH) {
            val p = Place(target.shelf, pos)
            if (scene.good(p, t) == good) drawCellHalo(g, p, RayonColors.Sun, 1f)
        }
    }
}

/** Marchandises en vol, trios qui partent au panier. */
private fun DrawScope.drawMoving(
    g: BoardGeometry,
    scene: BoardScene,
    t: Long,
) {
    scene.flights(t).forEach { f ->
        val a = g.centerOf(f.from)
        val b = g.centerOf(f.to)
        val p = BoardGeometry.easeOut(f.progress)
        val arc = sin(f.progress * PI_F) * g.slot * ARC
        drawGood(f.good, Offset(a.x + (b.x - a.x) * p, a.y + (b.y - a.y) * p - arc), g.slot * GOOD * (1f + LIFT * sin(f.progress * PI_F)))
    }
    scene.bursts(t).forEach { burst ->
        for (pos in 0 until Level.WIDTH) {
            val c = g.centerOf(Place(burst.shelf, pos))
            if (burst.progress < POP_SPLIT) {
                val grow = 1f + POP_GROW * sin(burst.progress / POP_SPLIT * PI_F / 2)
                drawGood(burst.good, c, g.slot * GOOD * grow)
            } else {
                val p = BoardGeometry.easeIn((burst.progress - POP_SPLIT) / (1f - POP_SPLIT))
                val to = Offset(g.basket.x, g.basket.y)
                val at = Offset(c.x + (to.x - c.x) * p, c.y + (to.y - c.y) * p)
                drawGood(burst.good, at, g.slot * GOOD * (1f + POP_GROW) * (1f - p * SHRINK), 1f - p * FADE)
            }
        }
    }
}

/** Ce qu'on tient : soulevé au-dessus de sa case, ou sous le doigt pendant un glisser. */
private fun DrawScope.drawHeld(
    g: BoardGeometry,
    state: GameState,
    marks: Marks,
) {
    val held = marks.held ?: return
    val good = state.at(held) ?: return
    val c = marks.finger ?: g.centerOf(held).let { Offset(it.x, it.y - g.slot * RAISE) }
    drawGood(good, c, g.slot * GOOD * HELD_GROW)
}

private const val GOOD = 0.8f
private const val BACK = 0.6f
private const val BACK_ALPHA = 0.5f
private const val SHAKES = 4f
private const val SHAKE = 0.08f
private const val HALO_MIN = 0.35f
private const val ARC = 0.45f
private const val LIFT = 0.12f
private const val POP_SPLIT = 0.3f
private const val POP_GROW = 0.2f
private const val SHRINK = 0.7f
private const val FADE = 0.6f
private const val RAISE = 0.14f
private const val HELD_GROW = 1.12f
