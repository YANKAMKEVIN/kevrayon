package dev.kevin.kevrayon.domain

import dev.kevin.kevrayon.BIG
import dev.kevin.kevrayon.DEAD
import dev.kevin.kevrayon.ONE_MOVE
import dev.kevin.kevrayon.WITH_DEPTH
import dev.kevin.kevrayon.WITH_LOCK
import dev.kevin.kevrayon.domain.generator.LevelGenerator
import dev.kevin.kevrayon.domain.rules.Rules
import dev.kevin.kevrayon.domain.solver.Solver
import dev.kevin.kevrayon.domain.solver.Verdict
import dev.kevin.kevrayon.level
import dev.kevin.kevrayon.mv
import dev.kevin.kevrayon.play
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

class SolverTest {
    @Test
    fun `le solveur trouve une solution qui rejoue avec les vraies regles`() {
        listOf(ONE_MOVE, WITH_DEPTH, WITH_LOCK, "V|aab|bb.|a..").forEach { text ->
            val l = level(text)
            val s = Solver.solve(Rules.initial(l))
            assertEquals(Verdict.WINNABLE, s.verdict, text)
            assertTrue(LevelGenerator.replays(l, s.moves), text)
        }
    }

    @Test
    fun `une partie finie se juge sans chercher`() {
        val won = Rules.initial(level(ONE_MOVE)).play(mv(1, 1, 0, 2))
        assertEquals(Verdict.WINNABLE, Solver.solve(won).verdict)
        val lost = Rules.initial(level("V|ab.|c../bca|abc")).play(mv(1, 0, 0, 2))
        assertEquals(Verdict.DEAD, Solver.solve(lost).verdict)
    }

    @Test
    fun `une impasse se reconnait - aucune suite ne gagne`() {
        val s = Rules.initial(level(DEAD))
        val solution = Solver.solve(s)
        assertEquals(Verdict.DEAD, solution.verdict)
        assertTrue(solution.nodes > 1)
    }

    @Test
    fun `sans assez de temps ou de budget le solveur dit qu'il ne sait pas`() {
        val big = Rules.initial(level(BIG))
        assertEquals(Verdict.UNKNOWN, Solver.solve(big, budget = 3).verdict)
        assertEquals(Verdict.UNKNOWN, Solver.solve(big, budget = Int.MAX_VALUE, limit = 0.milliseconds).verdict)
    }

    @Test
    fun `les gestes qui finissent un panier passent en premier`() {
        val s = Rules.initial(level("V|aab|bb.|a.."))
        val first = Solver.ordered(s).first()
        assertEquals(2, s.fronts[first.to.shelf].count(s.at(first.from)!!))
    }
}
