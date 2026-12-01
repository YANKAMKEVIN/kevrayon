package dev.kevin.kevrayon.domain

import dev.kevin.kevrayon.BIG
import dev.kevin.kevrayon.DEAD
import dev.kevin.kevrayon.ONE_MOVE
import dev.kevin.kevrayon.WITH_DEPTH
import dev.kevin.kevrayon.domain.model.Good
import dev.kevin.kevrayon.domain.model.MoveResult
import dev.kevin.kevrayon.domain.model.Status
import dev.kevin.kevrayon.domain.rules.Rules
import dev.kevin.kevrayon.domain.session.GameSession
import dev.kevin.kevrayon.domain.session.Hint
import dev.kevin.kevrayon.domain.session.HintReason
import dev.kevin.kevrayon.domain.session.SavedRun
import dev.kevin.kevrayon.level
import dev.kevin.kevrayon.mv
import dev.kevin.kevrayon.play
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

class SessionTest {
    @Test
    fun `jouer - annuler - recommencer - et l'aide compte pour les etoiles`() {
        val s = GameSession(level(WITH_DEPTH))
        assertFalse(s.canUndo)
        assertFalse(s.undo())
        assertIs<MoveResult.Moved>(s.play(mv(0, 0, 1, 2)))
        assertEquals(MoveResult.Ignored, s.play(mv(0, 0, 0, 1)))
        assertTrue(s.canUndo)
        assertEquals(1, s.moves.size)
        assertTrue(s.undo())
        assertEquals(Rules.initial(s.level), s.state)
        assertEquals(1, s.undos)
        assertEquals(2, s.stars())
        s.useHint()
        assertEquals(1, s.stars())
        s.restart()
        assertEquals(0, s.undos)
        assertEquals(0, s.hints)
        assertEquals(3, s.stars())
        s.play(mv(0, 0, 1, 2))
        s.play(mv(2, 0, 0, 2))
        assertEquals(Status.WON, s.state.status)
        assertFalse(s.canUndo)
    }

    @Test
    fun `une partie sauvegardee reprend la ou elle en etait - meme abimee`() {
        val first = mv(0, 0, 1, 2).encode()
        val saved = SavedRun(listOf(first), undos = 2, hints = 1)
        val s = GameSession(level(WITH_DEPTH), saved)
        assertEquals(1, s.moves.size)
        assertEquals(saved, s.snapshot())
        // Un geste impossible ou un code illisible arrête la relecture sans rien casser.
        val broken = GameSession(level(WITH_DEPTH), SavedRun(listOf(first, mv(0, 0, 0, 1).encode(), 7)))
        assertEquals(1, broken.moves.size)
        val garbage = GameSession(level(WITH_DEPTH), SavedRun(listOf(-5)))
        assertEquals(0, garbage.moves.size)
    }

    @Test
    fun `l'indice dit pourquoi ce geste`() {
        val hint = assertIs<Hint.Play>(GameSession.hintFor(Rules.initial(level(ONE_MOVE))))
        assertEquals(HintReason.COMPLETES, hint.reason)
        assertEquals(Good.MANGUE, hint.good)
        val depth = Rules.initial(level("V|c../aa.|c..|ca.|a.."))
        assertEquals(HintReason.REVEALS, GameSession.explain(depth, mv(0, 0, 1, 1)).reason)
        assertEquals(HintReason.PAIRS, GameSession.explain(depth, mv(2, 0, 1, 1)).reason)
        assertEquals(HintReason.MAKES_ROOM, GameSession.explain(depth, mv(3, 0, 1, 1)).reason)
    }

    @Test
    fun `l'indice conseille d'annuler dans une impasse et se tait sans conclusion`() {
        val won = Rules.initial(level(ONE_MOVE)).play(mv(1, 1, 0, 2))
        assertEquals(Hint.None, GameSession.hintFor(won))
        assertEquals(Hint.Undo, GameSession.hintFor(Rules.initial(level(DEAD))))
        assertEquals(Hint.None, GameSession.hintFor(Rules.initial(level(DEAD)), budget = 1))
        assertEquals(Hint.None, GameSession.hintFor(Rules.initial(level(BIG)), limit = (-1).milliseconds))
    }
}
