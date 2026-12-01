package dev.kevin.kevrayon.domain

import dev.kevin.kevrayon.domain.generator.Difficulty
import dev.kevin.kevrayon.domain.generator.GenParams
import dev.kevin.kevrayon.domain.generator.LevelGenerator
import dev.kevin.kevrayon.domain.model.Level
import dev.kevin.kevrayon.domain.rules.Rules
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

class GeneratorTest {
    private val params = GenParams(shelves = 6, kinds = 4, trios = 8, free = 3..3, maxLayers = 3, locks = 1, shuffle = 3)

    @Test
    fun `meme graine meme niveau - et la solution de construction gagne`() {
        val a = assertNotNull(LevelGenerator.generate(params, 42))
        val b = assertNotNull(LevelGenerator.generate(params, 42))
        assertEquals(a, b)
        assertNull(Rules.validate(a.level))
        assertTrue(LevelGenerator.replays(a.level, a.solution))
        assertEquals(params.trios, a.level.trios)
        assertEquals(params.shelves, a.level.shelves.size)
        assertTrue(a.level.shelves.all { it.layers.size <= params.maxLayers })
    }

    @Test
    fun `les places libres - les sortes - les cles et le fond cache suivent les parametres`() {
        for (seed in 1L..12L) {
            val g = assertNotNull(LevelGenerator.generate(params.copy(hidden = true), seed), "graine $seed")
            val start = Rules.initial(g.level)
            assertEquals(3, start.fronts.sumOf { f -> f.slots.count { it == null } }, "graine $seed")
            assertEquals(params.kinds, g.level.kinds.size)
            assertTrue(g.level.hidden)
            assertTrue(g.level.shelves.count { it.lock > 0 } <= params.locks)
            assertTrue(LevelGenerator.replays(g.level, g.solution))
        }
        val locked = (1L..12L).mapNotNull { LevelGenerator.generate(params, it) }.count { g -> g.level.shelves.any { it.lock > 0 } }
        assertTrue(locked > 0)
    }

    @Test
    fun `des graines differentes donnent des niveaux differents`() {
        val levels = (1L..6L).mapNotNull { LevelGenerator.generate(params, it)?.level }.toSet()
        assertTrue(levels.size >= 5)
    }

    @Test
    fun `des parametres absurdes sont refuses et le temps est borne`() {
        assertFailsWith<IllegalArgumentException> { LevelGenerator.generate(params.copy(shelves = 1), 1) }
        assertFailsWith<IllegalArgumentException> { LevelGenerator.generate(params.copy(shelves = Level.MAX_SHELVES + 1), 1) }
        assertFailsWith<IllegalArgumentException> { LevelGenerator.generate(params.copy(kinds = 12), 1) }
        assertNull(LevelGenerator.generate(params, 1, limit = (-1).milliseconds))
        // Trop de paniers pour la place disponible : aucune construction ne tient.
        assertNull(LevelGenerator.generate(GenParams(shelves = 2, kinds = 2, trios = 9, maxLayers = 2), 3))
    }

    @Test
    fun `la difficulte se mesure et reste dans 0 a 1`() {
        val g = assertNotNull(LevelGenerator.generate(params, 7))
        val rate = Difficulty.hastyWinRate(g.level, 40, 1)
        assertTrue(rate in 0.0..1.0)
        assertEquals(rate, Difficulty.hastyWinRate(g.level, 40, 1))
    }
}
