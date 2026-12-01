package dev.kevin.kevrayon.domain

import dev.kevin.kevrayon.domain.campaign.Campaign
import dev.kevin.kevrayon.domain.campaign.Daily
import dev.kevin.kevrayon.domain.campaign.Feature
import dev.kevin.kevrayon.domain.campaign.Lesson
import dev.kevin.kevrayon.domain.campaign.LevelCodec
import dev.kevin.kevrayon.domain.campaign.Levels
import dev.kevin.kevrayon.domain.model.Status
import dev.kevin.kevrayon.domain.rules.Rules
import dev.kevin.kevrayon.domain.solver.Solver
import dev.kevin.kevrayon.domain.solver.Verdict
import dev.kevin.kevrayon.game.GameMode
import dev.kevin.kevrayon.level
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class CampaignTest {
    @Test
    fun `les 60 niveaux de la route sont coherents et gagnables selon le solveur`() {
        for (n in 1..Campaign.LEVELS) {
            val l = Campaign.level(n)
            assertNull(Rules.validate(l), "niveau $n : ${Rules.validate(l)}")
            val start = Rules.initial(l)
            assertEquals(Status.PLAYING, start.status, "niveau $n")
            val s = Solver.solve(start, budget = 400_000, limit = 20.seconds)
            assertEquals(Verdict.WINNABLE, s.verdict, "niveau $n")
        }
    }

    @Test
    fun `la route grandit - plus d'etageres et de paniers de marche en marche`() {
        val trios = (0 until Campaign.STAGES).map { st -> Campaign.level(st * Campaign.STAGE + 2).trios }
        assertTrue(trios.zipWithNext().all { (a, b) -> b >= a }, "$trios")
        assertEquals(2, Campaign.level(1).shelves.size)
        assertTrue(Campaign.level(Campaign.LEVELS).shelves.size >= Campaign.level(Campaign.STAGE).shelves.size)
        assertTrue((Feature.HIDDEN.level..Campaign.LEVELS).all { Campaign.level(it).hidden })
        assertTrue((1 until Feature.HIDDEN.level).none { Campaign.level(it).hidden })
        assertTrue((1 until Feature.LOCKS.level).none { n -> Campaign.level(n).shelves.any { it.lock > 0 } })
        assertTrue((Feature.LOCKS.level..Campaign.LEVELS).any { n -> Campaign.level(n).shelves.any { it.lock > 0 } })
    }

    @Test
    fun `les premiers niveaux apprennent une regle a la fois`() {
        assertEquals(listOf(Lesson.TAP, Lesson.SORT, Lesson.DEPTH, Lesson.UNDO), (1..4).map { Campaign.lesson(it) })
        assertNull(Campaign.lesson(5))
        assertEquals(1, Solver.solve(Rules.initial(Campaign.level(1))).moves.size)
        assertTrue(Campaign.level(3).shelves.any { it.layers.size > 1 })
        assertTrue(Campaign.level(2).shelves.all { it.layers.size == 1 })
    }

    @Test
    fun `marches - niveaux corses - nouveautes et coffres`() {
        assertEquals(0, Campaign.stage(1))
        assertEquals(5, Campaign.stage(60))
        assertEquals(5, Campaign.stage(500))
        assertTrue(Campaign.isHard(10) && Campaign.isHard(15) && !Campaign.isHard(5) && !Campaign.isHard(11))
        assertEquals(Feature.LOCKS, Campaign.unlockedAt(11))
        assertNull(Campaign.unlockedAt(12))
        assertEquals(10, Campaign.toNextChest(0))
        assertEquals(1, Campaign.toNextChest(9))
        assertEquals(0, Campaign.chests(9))
        assertEquals(Campaign.STAGES, Campaign.chests(999))
        assertFailsWith<IllegalArgumentException> { Campaign.level(0) }
        assertTrue(Campaign.params(15).free.last <= Campaign.params(14).free.last)
        assertEquals(Campaign.params(70).trios, Campaign.params(61).trios)
        assertTrue(Campaign.seed(61) != Campaign.seed(62))
    }

    @Test
    fun `apres la route les niveaux sans fin se generent et restent gagnables`() {
        for (n in listOf(61, 62)) {
            val l = Campaign.level(n)
            assertNull(Rules.validate(l))
            assertEquals(Verdict.WINNABLE, Solver.solve(Rules.initial(l), budget = 400_000, limit = 20.seconds).verdict)
            assertEquals(l, Levels.forMode(GameMode.Route(n)))
        }
    }

    @Test
    fun `si le generateur depasse son temps un niveau fige est repris - sortes echangees`() {
        val fallback = Levels.generated(Campaign.params(61), 5, limit = (-1).milliseconds)
        assertEquals(Levels.remix(5), fallback)
        assertNull(Rules.validate(fallback))
        assertEquals(Verdict.WINNABLE, Solver.solve(Rules.initial(fallback), budget = 400_000, limit = 20.seconds).verdict)
    }

    @Test
    fun `l'etal du jour est le meme pour tous et change chaque jour`() {
        val day = Daily.level(20_000)
        assertEquals(day, Daily.level(20_000))
        assertFalse(day == Daily.level(20_001))
        assertEquals(day, Levels.forMode(GameMode.Daily(20_000)))
        assertEquals(Verdict.WINNABLE, Solver.solve(Rules.initial(day), budget = 400_000, limit = 20.seconds).verdict)
    }

    @Test
    fun `la serie avance d'un jour a l'autre et tombe apres un jour saute`() {
        assertEquals(1, Daily.nextStreak(10, -1, 0))
        assertEquals(4, Daily.nextStreak(10, 9, 3))
        assertEquals(3, Daily.nextStreak(10, 10, 3))
        assertEquals(1, Daily.nextStreak(10, 7, 3))
        assertEquals(3, Daily.liveStreak(10, 9, 3))
        assertEquals(0, Daily.liveStreak(10, 8, 3))
    }

    @Test
    fun `un niveau s'ecrit en une ligne et se relit - un texte abime est refuse`() {
        listOf("V|aa.|.a.", "C|2:abc/a../.b.|cc.|...").forEach { assertEquals(it, LevelCodec.encode(level(it))) }
        for (n in 1..Campaign.LEVELS) assertEquals(Campaign.level(n), LevelCodec.decode(LevelCodec.encode(Campaign.level(n))))
        listOf("", "X|aa.", "V", "V|aa", "V|a.z", "V|x:aa.").forEach { assertNull(LevelCodec.decode(it), it) }
    }
}
