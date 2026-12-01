package dev.kevin.kevrayon.domain.solver

import dev.kevin.kevrayon.domain.model.GameState
import dev.kevin.kevrayon.domain.model.Move
import dev.kevin.kevrayon.domain.model.MoveResult
import dev.kevin.kevrayon.domain.model.Status
import dev.kevin.kevrayon.domain.rules.Rules
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

enum class Verdict { WINNABLE, DEAD, UNKNOWN }

/** Résultat d'une recherche : verdict, et la suite de gestes gagnante si la partie est gagnable. */
data class Solution(
    val verdict: Verdict,
    val moves: List<Move> = emptyList(),
    val nodes: Int = 0,
)

/**
 * Solveur : recherche en profondeur (sans récursion, la pile est explicite) sur les positions
 * ramenées à leur forme canonique (l'ordre des places d'une rangée ne change rien à l'issue), avec
 * mémoire des positions déjà vues. Il s'arrête au bout de [budget] positions ou du temps [limit] :
 * il répond alors « inconnu », jamais faux. Sert à vérifier les niveaux, à signaler une impasse
 * dès qu'elle se crée et à donner un indice qui s'explique.
 */
object Solver {
    const val DEFAULT_BUDGET = 150_000
    val DEFAULT_LIMIT: Duration = 3.seconds

    fun solve(
        state: GameState,
        budget: Int = DEFAULT_BUDGET,
        limit: Duration = DEFAULT_LIMIT,
    ): Solution {
        settled(state, limit)?.let { return Solution(it) }
        val start = TimeSource.Monotonic.markNow()
        val seen = HashSet<Key>()
        seen += keyOf(state)
        val stack = ArrayList<Frame>()
        stack += Frame(state, ordered(state))
        var nodes = 1
        while (stack.isNotEmpty()) {
            val top = stack.last()
            if (top.next >= top.moves.size) {
                stack.removeAt(stack.lastIndex)
                continue
            }
            val move = top.moves[top.next++]
            val next = (Rules.play(top.state, move) as? MoveResult.Moved)?.state ?: continue
            if (next.status == Status.WON) {
                return Solution(Verdict.WINNABLE, stack.map { it.moves[it.next - 1] }, nodes)
            }
            if (next.status == Status.LOST || !seen.add(keyOf(next))) continue
            if (++nodes > budget || (nodes % CLOCK_EVERY == 0 && start.elapsedNow() > limit)) {
                return Solution(Verdict.UNKNOWN, nodes = nodes)
            }
            stack += Frame(next, ordered(next))
        }
        return Solution(Verdict.DEAD, nodes = nodes)
    }

    /** Verdict sans chercher : partie déjà finie, ou pas de temps du tout. */
    private fun settled(
        state: GameState,
        limit: Duration,
    ): Verdict? =
        when {
            state.status == Status.WON -> Verdict.WINNABLE
            state.status == Status.LOST -> Verdict.DEAD
            limit <= Duration.ZERO -> Verdict.UNKNOWN
            else -> null
        }

    private class Frame(
        val state: GameState,
        val moves: List<Move>,
    ) {
        var next = 0
    }

    /** Les gestes prometteurs d'abord : finir un panier, découvrir une rangée, rapprocher deux pareilles. */
    fun ordered(state: GameState): List<Move> = Rules.moves(state).sortedByDescending { score(state, it) }

    fun score(
        state: GameState,
        move: Move,
    ): Int {
        val good = state.at(move.from) ?: return 0
        val source = state.fronts[move.from.shelf]
        val target = state.fronts[move.to.shelf]
        val same = target.count(good)
        var score = 0
        if (same == 2) score += COMPLETES
        if (source.slots.count { it != null } == 1 && state.behind(move.from.shelf) > 0) score += REVEALS
        if (same == 1) score += PAIRS
        if (source.count(good) > 1) score -= SPLITS
        if (target.isEmpty) score -= SPREADS
        return score
    }

    private class Key(
        val packed: LongArray,
    ) {
        private val hash = packed.contentHashCode()

        override fun hashCode(): Int = hash

        override fun equals(other: Any?): Boolean = other is Key && other.packed.contentEquals(packed)
    }

    /** Par étagère, 16 bits : la profondeur et les trois places triées (0 = vide). */
    private fun keyOf(state: GameState): Key {
        val packed = LongArray((state.fronts.size + PER_LONG - 1) / PER_LONG)
        state.fronts.forEachIndexed { s, f ->
            val codes = f.slots.map { (it?.ordinal ?: -1) + 1 }.sorted()
            var v = f.depth.toLong()
            codes.forEach { v = (v shl NIBBLE) or it.toLong() }
            packed[s / PER_LONG] = packed[s / PER_LONG] or (v shl (SHELF_BITS * (s % PER_LONG)))
        }
        return Key(packed)
    }

    private const val PER_LONG = 4
    private const val SHELF_BITS = 16
    private const val NIBBLE = 4
    private const val CLOCK_EVERY = 512
    private const val COMPLETES = 100
    private const val REVEALS = 40
    private const val PAIRS = 20
    private const val SPLITS = 15
    private const val SPREADS = 5
}
