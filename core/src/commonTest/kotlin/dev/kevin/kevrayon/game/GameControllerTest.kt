package dev.kevin.kevrayon.game

import dev.kevin.kevrayon.DEAD
import dev.kevin.kevrayon.FakeProgressRepository
import dev.kevin.kevrayon.WITH_LOCK
import dev.kevin.kevrayon.domain.campaign.Campaign
import dev.kevin.kevrayon.domain.campaign.Daily
import dev.kevin.kevrayon.domain.campaign.Feature
import dev.kevin.kevrayon.domain.campaign.Lesson
import dev.kevin.kevrayon.domain.campaign.Levels
import dev.kevin.kevrayon.domain.model.Blocker
import dev.kevin.kevrayon.domain.model.DailyProgress
import dev.kevin.kevrayon.domain.model.Level
import dev.kevin.kevrayon.domain.model.LossReason
import dev.kevin.kevrayon.domain.model.Place
import dev.kevin.kevrayon.domain.model.Progress
import dev.kevin.kevrayon.domain.model.Status
import dev.kevin.kevrayon.domain.rules.Rules
import dev.kevin.kevrayon.domain.session.Hint
import dev.kevin.kevrayon.domain.session.SavedRun
import dev.kevin.kevrayon.domain.solver.Solver
import dev.kevin.kevrayon.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevrayon.domain.usecase.RecordDailyWinUseCase
import dev.kevin.kevrayon.domain.usecase.RecordWinUseCase
import dev.kevin.kevrayon.domain.usecase.SaveDailyRunUseCase
import dev.kevin.kevrayon.domain.usecase.SaveRunUseCase
import dev.kevin.kevrayon.level
import dev.kevin.kevrayon.mv
import dev.kevin.kevrayon.scene.Timing
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Enregistre les sons demandés, dans l'ordre. */
private class RecordingFeedback : BoardFeedback {
    val log = ArrayList<String>()

    override fun pick() = log.add("pick").let { }

    override fun place() = log.add("place").let { }

    override fun trio(step: Int) = log.add("trio$step").let { }

    override fun advance() = log.add("advance").let { }

    override fun unlock() = log.add("unlock").let { }

    override fun blocked() = log.add("blocked").let { }

    override fun undo() = log.add("undo").let { }

    override fun hint() = log.add("hint").let { }

    override fun win() = log.add("win").let { }

    override fun lose() = log.add("lose").let { }
}

@OptIn(ExperimentalCoroutinesApi::class)
class GameControllerTest {
    private val feedback = RecordingFeedback()

    private fun TestScope.controller(
        mode: GameMode,
        repo: FakeProgressRepository = FakeProgressRepository(),
        lvl: Level = Levels.forMode(mode),
        timing: Timing = Timing.INSTANT,
    ): GameController {
        val deps =
            GameDeps(
                ObserveProgressUseCase(repo),
                SaveRunUseCase(repo),
                SaveDailyRunUseCase(repo),
                RecordWinUseCase(repo),
                RecordDailyWinUseCase(repo),
                feedback,
                timing,
                clock = { currentTime },
                solver = StandardTestDispatcher(testScheduler),
            )
        return GameController(mode, lvl, deps, backgroundScope).also { settle() }
    }

    /** Laisse passer assez de temps pour toutes les animations et recherches (y compris en tâche de fond). */
    private fun TestScope.settle() {
        advanceTimeBy(60_000)
        runCurrent()
    }

    private fun TestScope.tap(
        c: GameController,
        vararg places: Place,
    ) {
        places.forEach { c.onEvent(GameEvent.PlaceTapped(it)) }
        settle()
    }

    @Test
    fun `le premier niveau montre le geste a faire et se gagne en un glisser`() =
        runTest {
            val repo = FakeProgressRepository()
            val c = controller(GameMode.Route(1), repo)
            assertEquals(Lesson.TAP, c.state.value.lesson)
            assertEquals(mv(1, 1, 0, 2), c.state.value.pointAt)
            assertEquals(Feature.LOCKS, c.state.value.upcoming)
            c.onEvent(GameEvent.Dropped(Place(1, 1), Place(0, 2)))
            settle()
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(3, won.stars)
            assertEquals(9, won.toChest)
            assertEquals(-1, won.chest)
            assertEquals(1, won.moves)
            assertEquals(2, repo.progress.value.level)
            assertNull(repo.progress.value.run)
            assertEquals(listOf("place", "trio0", "win"), feedback.log)
        }

    @Test
    fun `toucher souleve - toucher ailleurs pose - et se reprendre est possible`() =
        runTest {
            val c = controller(GameMode.Route(1))
            tap(c, Place(0, 2))
            assertNull(c.state.value.selected)
            tap(c, Place(1, 1))
            assertEquals(Place(1, 1), c.state.value.selected)
            tap(c, Place(1, 1))
            assertNull(c.state.value.selected)
            tap(c, Place(0, 0))
            assertEquals(Place(0, 0), c.state.value.selected)
            tap(c, Place(1, 1))
            assertEquals(Place(1, 1), c.state.value.selected)
            tap(c, Place(1, 0))
            assertNull(c.state.value.selected)
            assertEquals(Status.PLAYING, c.state.value.game.status)
            tap(c, Place(1, 1), Place(0, 2))
            assertIs<Overlay.Won>(c.state.value.overlay)
            tap(c, Place(0, 0))
            assertNull(c.state.value.selected)
            assertEquals(listOf("pick", "pick", "pick", "pick", "place", "trio0", "win"), feedback.log)
        }

    @Test
    fun `une etagere sous cle refuse et dit combien de paniers il manque`() =
        runTest {
            val c = controller(GameMode.Daily(3), lvl = level(WITH_LOCK))
            tap(c, Place(2, 0))
            assertEquals(BlockedTap(Place(2, 0), Blocker.Locked(2, 1), 1), c.state.value.blocked)
            tap(c, Place(3, 0), Place(2, 2))
            assertEquals(
                Place(2, 2),
                c.state.value.blocked
                    ?.place,
            )
            assertEquals(
                2,
                c.state.value.blocked
                    ?.stamp,
            )
            c.onEvent(GameEvent.Dropped(Place(2, 0), Place(3, 1)))
            settle()
            assertEquals(
                Place(2, 0),
                c.state.value.blocked
                    ?.place,
            )
            tap(c, Place(1, 0), Place(0, 2))
            assertNull(c.state.value.blocked)
            assertTrue("unlock" in feedback.log)
            c.onEvent(GameEvent.Dropped(Place(9, 0), Place(0, 0)))
            tap(c, Place(9, 0))
            tap(c, Place(3, 0), Place(2, 2))
            assertIs<Overlay.Won>(c.state.value.overlay)
        }

    @Test
    fun `un echec s'explique - s'annule d'un toucher - puis on recommence`() =
        runTest {
            val repo = FakeProgressRepository()
            val c = controller(GameMode.Daily(4), repo, level("V|ab.|c../bca|abc"))
            tap(c, Place(1, 0), Place(0, 2))
            assertEquals(Overlay.Lost(LossReason.FULL), c.state.value.overlay)
            assertTrue(c.state.value.canUndo)
            assertEquals("lose", feedback.log.last())
            c.onEvent(GameEvent.UndoClicked)
            settle()
            assertEquals(Overlay.None, c.state.value.overlay)
            assertEquals(Status.PLAYING, c.state.value.game.status)
            c.onEvent(GameEvent.UndoClicked)
            tap(c, Place(1, 0), Place(0, 2))
            c.onEvent(GameEvent.RestartClicked)
            settle()
            assertEquals(Rules.initial(c.level), c.state.value.game)
            assertFalse(c.state.value.canUndo)
        }

    @Test
    fun `une partie perdue a la reprise affiche l'echec tout de suite`() =
        runTest {
            val repo = FakeProgressRepository(Progress(daily = DailyProgress(runDay = 4, run = SavedRun(listOf(mv(1, 0, 0, 2).encode())))))
            val c = controller(GameMode.Daily(4), repo, level("V|ab.|c../bca|abc"))
            assertIs<Overlay.Lost>(c.state.value.overlay)
        }

    @Test
    fun `l'indice explique un geste - l'impasse fait battre Annuler`() =
        runTest {
            val c = controller(GameMode.Route(6))
            c.onEvent(GameEvent.HintClicked)
            settle()
            val hint = assertIs<Hint.Play>(c.state.value.hint)
            assertTrue(Rules.isLegal(c.state.value.game, hint.move))
            assertEquals("hint", feedback.log.last())
            c.onEvent(GameEvent.HintDismissed)
            assertNull(c.state.value.hint)
            val dead = controller(GameMode.Daily(9), lvl = level(DEAD))
            assertTrue(dead.state.value.deadEnd)
            dead.onEvent(GameEvent.HintClicked)
            settle()
            assertEquals(Hint.Undo, dead.state.value.hint)
        }

    @Test
    fun `la pause s'ouvre et se referme - et bloque les gestes`() =
        runTest {
            val c = controller(GameMode.Route(1))
            c.onEvent(GameEvent.ResumeClicked)
            c.onEvent(GameEvent.PauseClicked)
            assertEquals(Overlay.Pause, c.state.value.overlay)
            tap(c, Place(1, 1))
            assertNull(c.state.value.selected)
            c.onEvent(GameEvent.HintClicked)
            c.onEvent(GameEvent.Dropped(Place(1, 1), Place(0, 2)))
            settle()
            assertEquals(Status.PLAYING, c.state.value.game.status)
            c.onEvent(GameEvent.ResumeClicked)
            c.onEvent(GameEvent.NextClicked)
            c.onEvent(GameEvent.HomeClicked)
            assertEquals(Overlay.None, c.state.value.overlay)
        }

    @Test
    fun `chaque geste est sauvegarde et une partie reprend la ou elle en etait`() =
        runTest {
            val repo = FakeProgressRepository(Progress(level = 6))
            val c = controller(GameMode.Route(6), repo)
            val first = Solver.solve(Rules.initial(c.level)).moves.first()
            c.onEvent(GameEvent.Dropped(first.from, first.to))
            settle()
            assertEquals(
                listOf(first.encode()),
                repo.progress.value.run
                    ?.moves,
            )
            val again = controller(GameMode.Route(6), repo)
            assertEquals(1, again.state.value.moves)
            assertTrue(again.state.value.canUndo)
        }

    @Test
    fun `le dixieme niveau ouvre le coffre et annonce la nouveaute`() =
        runTest {
            val repo = FakeProgressRepository(Progress(level = 10, stars = List(9) { 3 }))
            val c = controller(GameMode.Route(10), repo)
            Solver.solve(Rules.initial(c.level)).moves.forEach { c.onEvent(GameEvent.Dropped(it.from, it.to)) }
            settle()
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(0, won.chest)
            assertEquals(Feature.LOCKS, won.unlocks)
            assertEquals(0, won.toChest)
        }

    @Test
    fun `l'etal du jour gagne fait grandir la serie et les animations retardent l'issue`() =
        runTest {
            val repo = FakeProgressRepository(Progress(level = 9, daily = DailyProgress(lastWin = 99, streak = 2)))
            val c = controller(GameMode.Daily(100), repo, timing = Timing())
            assertEquals(Daily.level(100), c.level)
            val moves = Solver.solve(Rules.initial(c.level)).moves
            moves.forEach { c.onEvent(GameEvent.Dropped(it.from, it.to)) }
            runCurrent()
            assertEquals(Overlay.None, c.state.value.overlay)
            settle()
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(3, won.streak)
            assertEquals(3, repo.progress.value.daily.streak)
            assertNotNull(c.scene)
            assertTrue(feedback.log.count { it.startsWith("trio") } == c.level.trios)
        }

    @Test
    fun `au-dela de la route pas de coffre`() =
        runTest {
            val repo = FakeProgressRepository(Progress(level = Campaign.LEVELS + 1))
            val c = controller(GameMode.Route(Campaign.LEVELS + 1), repo)
            assertNull(c.state.value.upcoming)
            Solver.solve(Rules.initial(c.level)).moves.forEach { c.onEvent(GameEvent.Dropped(it.from, it.to)) }
            settle()
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(-1, won.chest)
            assertEquals(0, won.toChest)
            assertEquals(GameController.VICTORY_TITLES, 8)
        }
}
