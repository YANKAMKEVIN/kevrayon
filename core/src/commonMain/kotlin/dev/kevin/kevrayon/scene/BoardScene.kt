package dev.kevin.kevrayon.scene

import dev.kevin.kevrayon.domain.model.GameState
import dev.kevin.kevrayon.domain.model.Good
import dev.kevin.kevrayon.domain.model.Level
import dev.kevin.kevrayon.domain.model.MoveEvent
import dev.kevin.kevrayon.domain.model.Place

/** Durées des animations, en millisecondes. Tout à zéro en mode rapide (parcours automatisés). */
data class Timing(
    val moveMs: Long = 190,
    val clearDelayMs: Long = 50,
    val clearMs: Long = 340,
    val advanceMs: Long = 260,
    val unlockMs: Long = 420,
    val bumpMs: Long = 300,
    val appearMs: Long = 340,
    val appearGapMs: Long = 22,
) {
    companion object {
        val INSTANT = Timing(0, 0, 0, 0, 0, 0, 0, 0)
    }
}

enum class CueKind { PLACE, TRIO, ADVANCE, UNLOCK }

/** Un son à jouer à l'instant [at] ; [step] monte d'un cran à chaque panier d'un même geste. */
data class Cue(
    val at: Long,
    val kind: CueKind,
    val step: Int = 0,
)

/** Une marchandise en vol d'une place à une autre ([progress] 0..1). */
data class Flight(
    val good: Good,
    val from: Place,
    val to: Place,
    val progress: Float,
)

/** Trois pareilles qui partent au panier depuis l'étagère [shelf]. */
data class Burst(
    val shelf: Int,
    val good: Good,
    val progress: Float,
)

/** Une rangée qui avance du fond vers le devant. */
data class Slide(
    val shelf: Int,
    val row: List<Good?>,
    val progress: Float,
)

/**
 * La scène animée du plateau, en Kotlin pur : elle transforme les événements des règles en une
 * chronologie (vol de la marchandise, trio qui part au panier, rangée qui avance, clé qui saute) que
 * l'écran lit à chaque image. On peut rejouer pendant une animation : le dernier geste a le dernier mot.
 */
class BoardScene(
    private val level: Level,
    private val timing: Timing = Timing(),
) {
    private val n = level.shelves.size
    private val slots = Array(n * Level.WIDTH) { Timeline<Good?>(null) }
    private val depths = Array(n) { Timeline(0) }
    private val locks = Array(n) { Timeline(false) }
    private val basketCount = Timeline(0)
    private val flights = ArrayList<Timed<Triple<Good, Place, Place>>>()
    private val bursts = ArrayList<Timed<Pair<Int, Good>>>()
    private val slides = ArrayList<Timed<Pair<Int, List<Good?>>>>()
    private val unlocks = ArrayList<Timed<Int>>()
    private val bumps = LongArray(n * Level.WIDTH) { NEVER }
    private val appear = LongArray(n * Level.WIDTH) { NEVER }

    private class Timed<T>(
        val start: Long,
        val duration: Long,
        val what: T,
    )

    /** Instant où toutes les animations lancées seront finies. */
    var settleAt: Long = Timeline.PAST
        private set

    private fun index(p: Place) = p.shelf * Level.WIDTH + p.pos

    /** Remet la scène dans l'état [state], sans animation ; avec [intro], les marchandises apparaissent en rebondissant. */
    fun reset(
        state: GameState,
        now: Long = 0,
        intro: Boolean = false,
    ) {
        flights.clear()
        bursts.clear()
        slides.clear()
        unlocks.clear()
        bumps.fill(NEVER)
        appear.fill(NEVER)
        settleAt = Timeline.PAST
        state.fronts.forEachIndexed { s, f ->
            depths[s].reset(f.depth)
            locks[s].reset(state.isLocked(s))
            f.slots.forEachIndexed { p, g ->
                slots[s * Level.WIDTH + p].reset(g)
                if (intro) appear[s * Level.WIDTH + p] = now + (s * Level.WIDTH + p) * timing.appearGapMs
            }
        }
        basketCount.reset(state.trios)
        if (intro) settle(now + slots.size * timing.appearGapMs + timing.appearMs)
    }

    /** Programme les animations d'un geste joué à l'instant [now] ; renvoie les sons à jouer, dans l'ordre. */
    fun apply(
        events: List<MoveEvent>,
        now: Long,
    ): List<Cue> {
        val cues = ArrayList<Cue>()
        var cursor = now
        var baskets = basketCount.last
        var combo = 0
        for (event in events) {
            when (event) {
                is MoveEvent.Moved -> {
                    slots[index(event.from)].set(now, null)
                    flights += Timed(now, timing.moveMs, Triple(event.good, event.from, event.to))
                    cursor = now + timing.moveMs
                    slots[index(event.to)].set(cursor, event.good)
                    cues += Cue(cursor, CueKind.PLACE)
                }
                is MoveEvent.Cleared -> {
                    val start = cursor + timing.clearDelayMs
                    for (p in 0 until Level.WIDTH) slots[event.shelf * Level.WIDTH + p].set(start, null)
                    bursts += Timed(start, timing.clearMs, event.shelf to event.good)
                    basketCount.set(start + timing.clearMs, ++baskets)
                    cues += Cue(start, CueKind.TRIO, combo++)
                    cursor = start + timing.clearMs / 2
                    settle(start + timing.clearMs)
                }
                is MoveEvent.Advanced -> {
                    val row = level.shelves[event.shelf].layers[event.depth]
                    depths[event.shelf].set(cursor, event.depth)
                    slides += Timed(cursor, timing.advanceMs, event.shelf to row)
                    row.forEachIndexed { p, g -> slots[event.shelf * Level.WIDTH + p].set(cursor + timing.advanceMs, g) }
                    cues += Cue(cursor, CueKind.ADVANCE)
                    cursor += timing.advanceMs
                }
                is MoveEvent.Unlocked -> {
                    val start = maxOf(cursor, now + timing.moveMs + timing.clearDelayMs + timing.clearMs)
                    unlocks += Timed(start, timing.unlockMs, event.shelf)
                    locks[event.shelf].set(start + timing.unlockMs / 2, false)
                    cues += Cue(start, CueKind.UNLOCK)
                    settle(start + timing.unlockMs)
                }
            }
            settle(cursor)
        }
        return cues
    }

    /** La place [place] refuse le geste à l'instant [now] : elle tremble. */
    fun bump(
        place: Place,
        now: Long,
    ) {
        bumps[index(place)] = now
        settle(now + timing.bumpMs)
    }

    private fun settle(at: Long) {
        if (at > settleAt) settleAt = at
    }

    fun animating(now: Long): Boolean = now < settleAt

    /** Ce que montre la place [place] à l'instant [now] (hors marchandises en vol). */
    fun good(
        place: Place,
        now: Long,
    ): Good? = slots[index(place)].at(now)

    fun depth(
        shelf: Int,
        now: Long,
    ): Int = depths[shelf].at(now)

    fun locked(
        shelf: Int,
        now: Long,
    ): Boolean = locks[shelf].at(now)

    /** Paniers affichés au compteur : il avance quand le trio y arrive. */
    fun baskets(now: Long): Int = basketCount.at(now)

    fun flights(now: Long): List<Flight> =
        running(flights, now).map { (t, p) -> Flight(t.what.first, t.what.second, t.what.third, p) }

    fun bursts(now: Long): List<Burst> = running(bursts, now).map { (t, p) -> Burst(t.what.first, t.what.second, p) }

    fun slides(now: Long): List<Slide> = running(slides, now).map { (t, p) -> Slide(t.what.first, t.what.second, p) }

    /** Avancement (0..1) du saut de la clé de l'étagère [shelf], ou -1. */
    fun unlocking(
        shelf: Int,
        now: Long,
    ): Float = running(unlocks, now).firstOrNull { it.first.what == shelf }?.second ?: -1f

    /** Avancement (0..1) du tremblement de la place [place], ou -1. */
    fun bumping(
        place: Place,
        now: Long,
    ): Float {
        val at = bumps[index(place)]
        return if (at != NEVER && now >= at && now < at + timing.bumpMs) ratio(now, at, timing.bumpMs) else -1f
    }

    /** Taille (0..1+) de la marchandise de [place] pendant son apparition ; 1 au repos. */
    fun appearing(
        place: Place,
        now: Long,
    ): Float {
        val at = appear[index(place)]
        if (at == NEVER) return 1f
        if (now < at) return 0f
        if (now >= at + timing.appearMs) return 1f
        return BoardGeometry.backOut(ratio(now, at, timing.appearMs))
    }

    private fun <T> running(
        list: MutableList<Timed<T>>,
        now: Long,
    ): List<Pair<Timed<T>, Float>> {
        list.removeAll { now >= it.start + it.duration + KEEP_MS }
        return list.filter { now >= it.start && now < it.start + it.duration }.map { it to ratio(now, it.start, it.duration) }
    }

    private fun ratio(
        now: Long,
        start: Long,
        duration: Long,
    ): Float = if (duration <= 0) 1f else ((now - start).toFloat() / duration).coerceIn(0f, 1f)

    private companion object {
        const val NEVER = Long.MAX_VALUE
        const val KEEP_MS = 5_000L
    }
}
