package dev.kevin.kevrayon.domain.generator

import dev.kevin.kevrayon.domain.model.Level
import dev.kevin.kevrayon.domain.model.MoveResult
import dev.kevin.kevrayon.domain.model.Status
import dev.kevin.kevrayon.domain.rules.Rules
import dev.kevin.kevrayon.domain.solver.Solver
import dev.kevin.kit.random.Mulberry32

/**
 * Mesure de difficulté : part des parties gagnées par un joueur pressé, qui finit un panier quand il
 * le peut et joue sinon un geste au hasard, sans jamais revenir en arrière.
 */
object Difficulty {
    fun hastyWinRate(
        level: Level,
        playouts: Int,
        seed: Long,
    ): Double {
        val rng = Mulberry32(seed)
        val cap = level.goods * STEPS_PER_GOOD
        var wins = 0
        repeat(playouts) {
            var state = Rules.initial(level)
            var steps = 0
            while (state.status == Status.PLAYING && steps++ < cap) {
                val moves = Solver.ordered(state)
                val best = Solver.score(state, moves[0])
                val top = moves.filter { Solver.score(state, it) == best }
                val pick = if (best >= COMPLETES) top[rng.nextInt(top.size)] else moves[rng.nextInt(moves.size)]
                state = (Rules.play(state, pick) as MoveResult.Moved).state
            }
            if (state.status == Status.WON) wins++
        }
        return wins.toDouble() / playouts
    }

    private const val STEPS_PER_GOOD = 3
    private const val COMPLETES = 100
}
