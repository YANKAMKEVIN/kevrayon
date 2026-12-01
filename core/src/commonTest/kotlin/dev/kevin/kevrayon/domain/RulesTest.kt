package dev.kevin.kevrayon.domain

import dev.kevin.kevrayon.ONE_MOVE
import dev.kevin.kevrayon.WITH_DEPTH
import dev.kevin.kevrayon.WITH_LOCK
import dev.kevin.kevrayon.domain.model.Blocker
import dev.kevin.kevrayon.domain.model.Good
import dev.kevin.kevrayon.domain.model.Level
import dev.kevin.kevrayon.domain.model.LossReason
import dev.kevin.kevrayon.domain.model.Move
import dev.kevin.kevrayon.domain.model.MoveEvent
import dev.kevin.kevrayon.domain.model.MoveResult
import dev.kevin.kevrayon.domain.model.Place
import dev.kevin.kevrayon.domain.model.Shelf
import dev.kevin.kevrayon.domain.model.Status
import dev.kevin.kevrayon.domain.rules.Rules
import dev.kevin.kevrayon.level
import dev.kevin.kevrayon.mv
import dev.kevin.kevrayon.play
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RulesTest {
    @Test
    fun `un geste fait trois pareilles - elles partent au panier et c'est gagne`() {
        val start = Rules.initial(level(ONE_MOVE))
        assertEquals(Status.PLAYING, start.status)
        assertEquals(1, start.remaining)
        assertEquals(3, start.freePlaces)
        val moved = assertIs<MoveResult.Moved>(Rules.play(start, mv(1, 1, 0, 2)))
        assertEquals(
            listOf(MoveEvent.Moved(Place(1, 1), Place(0, 2), Good.MANGUE), MoveEvent.Cleared(0, Good.MANGUE)),
            moved.events,
        )
        assertEquals(Status.WON, moved.state.status)
        assertEquals(1, moved.state.trios)
        assertTrue(moved.state.fronts.all { it.isEmpty })
    }

    @Test
    fun `les gestes sans objet sont ignores`() {
        val s = Rules.initial(level(ONE_MOVE))
        listOf(
            mv(0, 0, 0, 2),
            mv(1, 0, 0, 2),
            mv(1, 1, 0, 0),
            mv(5, 0, 0, 2),
            mv(1, 1, 0, 3),
        ).forEach { assertEquals(MoveResult.Ignored, Rules.play(s, it), "$it") }
        val won = s.play(mv(1, 1, 0, 2))
        assertEquals(MoveResult.Ignored, Rules.play(won, mv(0, 0, 1, 0)))
        assertFalse(Rules.isLegal(won, mv(0, 0, 1, 0)))
        assertTrue(Rules.moves(won).isEmpty())
    }

    @Test
    fun `vider le devant fait avancer la rangee de derriere`() {
        val start = Rules.initial(level(WITH_DEPTH))
        assertEquals(1, start.behind(0))
        assertEquals(listOf(Good.MANGUE, Good.MANGUE, null), start.next(0))
        val moved = assertIs<MoveResult.Moved>(Rules.play(start, mv(0, 0, 1, 2)))
        assertEquals(
            listOf(
                MoveEvent.Moved(Place(0, 0), Place(1, 2), Good.PIMENT),
                MoveEvent.Cleared(1, Good.PIMENT),
                MoveEvent.Advanced(0, 1),
            ),
            moved.events,
        )
        val s = moved.state
        assertEquals(1, s.fronts[0].depth)
        assertEquals(0, s.behind(0))
        assertNull(s.next(0))
        assertEquals(Status.WON, s.play(mv(2, 0, 0, 2)).status)
    }

    @Test
    fun `une etagere sous cle refuse les gestes puis s'ouvre au premier panier`() {
        val start = Rules.initial(level(WITH_LOCK))
        assertTrue(start.isLocked(2))
        assertEquals(1, start.missing(2))
        val into = assertIs<MoveResult.Blocked>(Rules.play(start, mv(3, 0, 2, 2)))
        assertEquals(Blocker.Locked(2, 1), into.by)
        assertEquals(Blocker.Locked(2, 1), Rules.blocker(start, mv(2, 0, 3, 1)))
        assertTrue(Rules.moves(start).none { it.from.shelf == 2 || it.to.shelf == 2 })
        val moved = assertIs<MoveResult.Moved>(Rules.play(start, mv(1, 0, 0, 2)))
        assertTrue(MoveEvent.Unlocked(2) in moved.events)
        assertFalse(moved.state.isLocked(2))
        assertEquals(0, moved.state.missing(2))
        assertEquals(Status.WON, moved.state.play(mv(3, 0, 2, 2)).status)
    }

    @Test
    fun `plus aucune place libre - c'est perdu`() {
        val s = Rules.initial(level("V|ab.|c../bca|abc")).play(mv(1, 0, 0, 2))
        assertEquals(Status.LOST, s.status)
        assertEquals(LossReason.FULL, s.loss)
        assertEquals(0, s.freePlaces)
    }

    @Test
    fun `tout est sous cle - rien ne bouge et c'est perdu`() {
        val s = Rules.initial(level("V|ab.|1:abb/a.."))
        assertEquals(Status.LOST, s.status)
        assertEquals(LossReason.STUCK, s.loss)
    }

    @Test
    fun `les gestes possibles n'ont pas de doublon`() {
        val s = Rules.initial(level("V|aa.|b..|..."))
        // Deux mangues pareilles sur l'étagère 0 : un seul geste par étagère d'arrivée.
        assertEquals(
            setOf(mv(0, 0, 1, 1), mv(0, 0, 2, 0), mv(1, 0, 0, 2), mv(1, 0, 2, 0)),
            Rules.moves(s).toSet(),
        )
        Rules.moves(s).forEach { assertTrue(Rules.isLegal(s, it)) }
    }

    @Test
    fun `un niveau incoherent est refuse avec sa raison`() {
        val row = listOf(Good.MANGUE, null, null)
        val cases =
            mapOf(
                "vide" to Level(emptyList()),
                "trop" to Level(List(Level.MAX_SHELVES + 1) { Shelf(listOf(row)) }),
                "sans rangée" to Level(listOf(Shelf(emptyList()))),
                "rangée courte" to Level(listOf(Shelf(listOf(listOf(Good.MANGUE))))),
                "rangée vide au fond" to Level(listOf(Shelf(listOf(row, listOf(null, null, null))))),
                "devant vide" to Level(listOf(Shelf(listOf(listOf(null, null, null), row)))),
                "trio tout fait" to Level(listOf(Shelf(listOf(List(3) { Good.ANANAS })))),
                "pas par trois" to level("V|aa.|..."),
                "clé" to level("V|aa.|9:a.."),
            )
        cases.forEach { (name, lvl) -> assertNotNull(Rules.validate(lvl), name) }
        listOf(ONE_MOVE, WITH_DEPTH, WITH_LOCK).forEach { assertNull(Rules.validate(level(it)), it) }
    }

    @Test
    fun `un geste se code en un entier et se relit`() {
        val m = Move(Place(11, 2), Place(3, 1))
        assertEquals(m, Move.decode(m.encode()))
        assertNull(Move.decode(-1))
        assertNull(Move.decode(64 * 64))
        assertEquals(Good.PAGNE, Good.of('f'))
        assertNull(Good.of('z'))
    }

    @Test
    fun `le niveau compte ses marchandises - ses paniers et ses sortes`() {
        val l = level(WITH_DEPTH)
        assertEquals(6, l.goods)
        assertEquals(2, l.trios)
        assertEquals(listOf(Good.MANGUE, Good.PIMENT), l.kinds)
    }
}
