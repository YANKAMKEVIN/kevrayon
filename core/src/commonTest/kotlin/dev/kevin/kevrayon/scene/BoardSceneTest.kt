package dev.kevin.kevrayon.scene

import dev.kevin.kevrayon.ONE_MOVE
import dev.kevin.kevrayon.WITH_DEPTH
import dev.kevin.kevrayon.WITH_LOCK
import dev.kevin.kevrayon.domain.model.Good
import dev.kevin.kevrayon.domain.model.MoveResult
import dev.kevin.kevrayon.domain.model.Place
import dev.kevin.kevrayon.domain.rules.Rules
import dev.kevin.kevrayon.level
import dev.kevin.kevrayon.mv
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BoardSceneTest {
    private val timing = Timing()

    @Test
    fun `un geste vole - se pose - puis le trio part au panier qui avance a l'arrivee`() {
        val l = level(ONE_MOVE)
        val scene = BoardScene(l, timing)
        val start = Rules.initial(l)
        scene.reset(start)
        assertFalse(scene.animating(0))
        val moved = Rules.play(start, mv(1, 1, 0, 2)) as MoveResult.Moved
        val cues = scene.apply(moved.events, 1_000)
        assertEquals(listOf(CueKind.PLACE, CueKind.TRIO), cues.map { it.kind })
        assertNull(scene.good(Place(1, 1), 1_000))
        assertNull(scene.good(Place(0, 2), 1_050))
        assertEquals(1, scene.flights(1_050).size)
        assertEquals(Good.MANGUE, scene.good(Place(0, 2), 1_000 + timing.moveMs))
        val clear = 1_000 + timing.moveMs + timing.clearDelayMs
        assertNull(scene.good(Place(0, 0), clear))
        assertEquals(1, scene.bursts(clear + 10).size)
        assertEquals(0, scene.baskets(clear + 10))
        assertEquals(1, scene.baskets(clear + timing.clearMs))
        assertTrue(scene.animating(clear))
        assertFalse(scene.animating(scene.settleAt))
        assertTrue(scene.flights(scene.settleAt).isEmpty())
    }

    @Test
    fun `une rangee qui avance glisse du fond et la profondeur change`() {
        val l = level(WITH_DEPTH)
        val scene = BoardScene(l, timing)
        val start = Rules.initial(l)
        scene.reset(start)
        val moved = Rules.play(start, mv(0, 0, 1, 2)) as MoveResult.Moved
        val cues = scene.apply(moved.events, 0)
        assertEquals(listOf(CueKind.PLACE, CueKind.TRIO, CueKind.ADVANCE), cues.map { it.kind })
        val slideAt = cues.last().at
        assertEquals(0, scene.depth(0, slideAt - 1))
        assertEquals(1, scene.depth(0, slideAt))
        assertEquals(1, scene.slides(slideAt + 10).size)
        assertEquals(Good.MANGUE, scene.good(Place(0, 0), slideAt + timing.advanceMs))
        scene.reset(moved.state)
        assertEquals(1, scene.depth(0, 0))
        assertTrue(scene.slides(0).isEmpty())
    }

    @Test
    fun `la cle saute quand le panier est rempli`() {
        val l = level(WITH_LOCK)
        val scene = BoardScene(l, timing)
        val start = Rules.initial(l)
        scene.reset(start)
        assertTrue(scene.locked(2, 0))
        assertEquals(-1f, scene.unlocking(2, 0))
        val moved = Rules.play(start, mv(1, 0, 0, 2)) as MoveResult.Moved
        val cue = scene.apply(moved.events, 0).last { it.kind == CueKind.UNLOCK }
        assertTrue(scene.unlocking(2, cue.at + 1) in 0f..1f)
        assertFalse(scene.locked(2, cue.at + timing.unlockMs))
    }

    @Test
    fun `une place qui refuse tremble - et les marchandises rebondissent a l'arrivee`() {
        val l = level(ONE_MOVE)
        val scene = BoardScene(l, timing)
        scene.reset(Rules.initial(l), 100, intro = true)
        assertEquals(0f, scene.appearing(Place(1, 2), 99))
        assertTrue(scene.appearing(Place(0, 0), 100 + timing.appearMs / 2) > 0.5f)
        assertEquals(1f, scene.appearing(Place(0, 0), 10_000))
        assertTrue(scene.animating(150))
        scene.bump(Place(0, 0), 2_000)
        assertTrue(scene.bumping(Place(0, 0), 2_100) in 0f..1f)
        assertEquals(-1f, scene.bumping(Place(0, 0), 2_000 + timing.bumpMs))
        assertEquals(-1f, scene.bumping(Place(0, 1), 2_100))
    }

    @Test
    fun `un geste joue pendant une animation a le dernier mot`() {
        val t = Timeline<Int>(0)
        t.set(100, 1)
        t.set(50, 2)
        assertEquals(2, t.at(200))
        assertEquals(0, t.at(10))
        assertEquals(2, t.last)
    }

    @Test
    fun `en mode rapide tout est instantane`() {
        val l = level(WITH_DEPTH)
        val scene = BoardScene(l, Timing.INSTANT)
        val start = Rules.initial(l)
        scene.reset(start, 0, intro = true)
        val moved = Rules.play(start, mv(0, 0, 1, 2)) as MoveResult.Moved
        scene.apply(moved.events, 5)
        assertFalse(scene.animating(5))
        assertEquals(Good.MANGUE, scene.good(Place(0, 1), 5))
        assertEquals(1, scene.baskets(5))
    }
}
