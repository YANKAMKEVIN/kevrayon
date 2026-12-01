package dev.kevin.kevrayon.domain.generator

import dev.kevin.kevrayon.domain.model.Good
import dev.kevin.kevrayon.domain.model.Level
import dev.kevin.kevrayon.domain.model.Move
import dev.kevin.kevrayon.domain.model.MoveResult
import dev.kevin.kevrayon.domain.model.Place
import dev.kevin.kevrayon.domain.model.Shelf
import dev.kevin.kevrayon.domain.model.Status
import dev.kevin.kevrayon.domain.rules.Rules
import dev.kevin.kit.random.Mulberry32
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/**
 * Paramètres d'un niveau généré : [shelves] étagères, [kinds] sortes, [trios] paniers à remplir,
 * [free] places libres au départ (moins il y en a, plus c'est serré), au plus [maxLayers] rangées par
 * étagère, [locks] étagères sous clé, rangées du fond cachées si [hidden], [shuffle] gestes de mélange
 * entre deux paniers.
 */
data class GenParams(
    val shelves: Int,
    val kinds: Int,
    val trios: Int,
    val free: IntRange = 3..4,
    val maxLayers: Int = 3,
    val locks: Int = 0,
    val hidden: Boolean = false,
    val shuffle: Int = 3,
)

/** Un niveau généré et la solution qui l'a construit. */
data class Generated(
    val level: Level,
    val solution: List<Move>,
)

/**
 * Générateur reproductible (même graine, même niveau) et gagnable par construction : il part de
 * l'étal vide et joue la partie à l'envers (un panier se défait en trois pareilles, un geste se
 * rejoue dans l'autre sens, une rangée recule au fond). La suite inverse est une vraie solution,
 * revérifiée avec les règles.
 */
object LevelGenerator {
    private const val TRIES = 400
    private const val BURY_CHANCE = 0.35
    private const val MIN_BURY = 2

    fun generate(
        params: GenParams,
        seed: Long,
        limit: Duration = 4.seconds,
    ): Generated? {
        require(params.shelves in 2..Level.MAX_SHELVES) { "Nombre d'étagères invalide" }
        require(params.kinds in 1..minOf(params.trios, Good.entries.size)) { "Nombre de sortes invalide" }
        val rng = Mulberry32(seed)
        val start = TimeSource.Monotonic.markNow()
        repeat(TRIES) {
            if (start.elapsedNow() > limit) return null
            val built = Backward(params, rng).build() ?: return@repeat
            val locked = lock(built, params, rng)
            if (Rules.validate(locked.level) == null && replays(locked.level, locked.solution)) return locked
        }
        return null
    }

    /** Vrai si la suite [moves] gagne le niveau avec les vraies règles. */
    fun replays(
        level: Level,
        moves: List<Move>,
    ): Boolean {
        var state = Rules.initial(level)
        for (m in moves) {
            state = (Rules.play(state, m) as? MoveResult.Moved)?.state ?: return false
        }
        return state.status == Status.WON
    }

    /** Met sous clé des étagères que la solution ne touche qu'après quelques paniers. */
    private fun lock(
        built: Generated,
        params: GenParams,
        rng: Mulberry32,
    ): Generated {
        if (params.locks == 0) return built
        val firstTouch = IntArray(params.shelves) { -1 }
        var state = Rules.initial(built.level)
        for (m in built.solution) {
            for (s in listOf(m.from.shelf, m.to.shelf)) if (firstTouch[s] < 0) firstTouch[s] = state.trios
            state = (Rules.play(state, m) as MoveResult.Moved).state
        }
        val candidates = firstTouch.indices.filter { firstTouch[it] >= 1 }.toMutableList()
        val keys = IntArray(params.shelves)
        repeat(minOf(params.locks, candidates.size)) {
            val s = candidates.removeAt(rng.nextInt(candidates.size))
            keys[s] = 1 + rng.nextInt(firstTouch[s])
        }
        val shelves = built.level.shelves.mapIndexed { s, shelf -> shelf.copy(lock = keys[s]) }
        return built.copy(level = built.level.copy(shelves = shelves))
    }

    /** La partie jouée à l'envers. */
    private class Backward(
        private val params: GenParams,
        private val rng: Mulberry32,
    ) {
        private val n = params.shelves
        private val fronts = Array(n) { arrayOfNulls<Good>(Level.WIDTH) }

        /** Rangées enterrées, de la plus proche (elle avancera la première) à la plus au fond. */
        private val buried = Array(n) { ArrayList<List<Good?>>() }
        private val moves = ArrayList<Move>()
        private val free = params.free.first + rng.nextInt(params.free.last - params.free.first + 1)

        fun build(): Generated? {
            val kinds = shuffled(Good.entries).take(params.kinds)
            val trios = shuffled(kinds + List(params.trios - params.kinds) { kinds[rng.nextInt(kinds.size)] })
            trios.forEachIndexed { i, good ->
                repeat(params.shuffle) { reverseMove(trios.size - i) }
                if (!unclear(good, trios.size - i)) return null
            }
            repeat(params.shuffle * 2) { reverseMove(0) }
            if (frontGoods() != n * Level.WIDTH - free) return null
            val shelves = (0 until n).map { s -> Shelf(listOf(fronts[s].toList()) + buried[s]) }
            return Generated(Level(shelves, params.hidden), moves.reversed())
        }

        private fun frontGoods(): Int = fronts.sumOf { f -> f.count { it != null } }

        /** Marchandises en trop sur les rangées de devant, à enterrer d'ici la fin pour garder [free] places libres. */
        private fun excess(remaining: Int): Int = frontGoods() + Level.TRIO * remaining - (n * Level.WIDTH - free)

        private fun isEmpty(s: Int) = fronts[s].all { it == null }

        private fun isTrio(s: Int) = fronts[s].all { it != null && it == fronts[s][0] }

        private fun canBury(s: Int) = fronts[s].count { it != null } >= MIN_BURY && !isTrio(s) && buried[s].size + 1 < params.maxLayers

        private fun bury(s: Int) {
            buried[s].add(0, fronts[s].toList())
            fronts[s].fill(null)
        }

        /** Une étagère à enterrer, de préférence pleine : les rangées du fond restent bien garnies. */
        private fun pickFullest(candidates: List<Int>): Int {
            val full = candidates.filter { s -> fronts[s].none { it == null } }
            val pool = full.ifEmpty { candidates }
            return pool[rng.nextInt(pool.size)]
        }

        /** Un panier se défait : trois [good] sur une rangée vide, puis l'une d'elles repart ailleurs. */
        private fun unclear(
            good: Good,
            remaining: Int,
        ): Boolean {
            val empties = (0 until n).filter { isEmpty(it) && buried[it].isEmpty() }
            val buriable = (0 until n).filter { canBury(it) }
            val mustBury = excess(remaining) > 0 || empties.isEmpty()
            val y =
                when {
                    mustBury && buriable.isNotEmpty() -> pickFullest(buriable).also { bury(it) }
                    empties.isNotEmpty() -> empties[rng.nextInt(empties.size)]
                    else -> return false
                }
            fronts[y].fill(good)
            val targets = (0 until n).filter { x -> x != y && fronts[x].any { it == null } && fronts[x].count { it == good } < 2 }
            if (targets.isEmpty()) return false
            val x = targets[rng.nextInt(targets.size)]
            val p = rng.nextInt(Level.WIDTH)
            fronts[y][p] = null
            return place(good, x, Place(y, p), remaining - 1)
        }

        /** Un geste rejoué à l'envers : une marchandise quitte une rangée pour une place libre d'une autre. */
        private fun reverseMove(remaining: Int) {
            val sources =
                (0 until n).filter { s ->
                    val count = fronts[s].count { it != null }
                    count > 0 && (count > 1 || buried[s].isEmpty())
                }
            if (sources.isEmpty()) return
            val y = sources[rng.nextInt(sources.size)]
            val positions = (0 until Level.WIDTH).filter { fronts[y][it] != null }
            val p = positions[rng.nextInt(positions.size)]
            val good = fronts[y][p]!!
            val targets = (0 until n).filter { x -> x != y && fronts[x].any { it == null } && fronts[x].count { it == good } < 2 }
            if (targets.isEmpty()) return
            fronts[y][p] = null
            place(good, targets[rng.nextInt(targets.size)], Place(y, p), remaining)
        }

        /** Pose [good] sur l'étagère [x] (en enterrant sa rangée si besoin ou par hasard) ; le geste avant va de [x] vers [to]. */
        private fun place(
            good: Good,
            x: Int,
            to: Place,
            remaining: Int,
        ): Boolean {
            val wantsBury = excess(remaining) > 0 && rng.next() < BURY_CHANCE
            if (canBury(x) && wantsBury && fronts[x].count { it == good } < Level.TRIO) bury(x)
            val q = (0 until Level.WIDTH).filter { fronts[x][it] == null }
            if (q.isEmpty()) return false
            val at = q[rng.nextInt(q.size)]
            fronts[x][at] = good
            if (isTrio(x)) return false
            moves += Move(Place(x, at), to)
            return true
        }

        private fun <T> shuffled(items: List<T>): List<T> {
            val list = items.toMutableList()
            for (i in list.lastIndex downTo 1) {
                val j = rng.nextInt(i + 1)
                val t = list[i]
                list[i] = list[j]
                list[j] = t
            }
            return list
        }
    }
}
