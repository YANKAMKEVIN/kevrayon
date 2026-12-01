package dev.kevin.kevrayon.game

import dev.kevin.kevrayon.domain.campaign.Campaign
import dev.kevin.kevrayon.domain.campaign.Feature
import dev.kevin.kevrayon.domain.campaign.Lesson
import dev.kevin.kevrayon.domain.model.Blocker
import dev.kevin.kevrayon.domain.model.Level
import dev.kevin.kevrayon.domain.model.LossReason
import dev.kevin.kevrayon.domain.model.Move
import dev.kevin.kevrayon.domain.model.MoveResult
import dev.kevin.kevrayon.domain.model.Place
import dev.kevin.kevrayon.domain.model.Status
import dev.kevin.kevrayon.domain.session.GameSession
import dev.kevin.kevrayon.domain.session.Hint
import dev.kevin.kevrayon.domain.session.SavedRun
import dev.kevin.kevrayon.domain.solver.Solver
import dev.kevin.kevrayon.domain.solver.Verdict
import dev.kevin.kevrayon.scene.BoardScene
import dev.kevin.kevrayon.scene.Cue
import dev.kevin.kevrayon.scene.CueKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

/**
 * Le déroulé d'une partie sur le niveau [level] (déjà chargé), en Kotlin pur : il applique les gestes
 * aux règles, programme la scène animée et les sons, sauvegarde à chaque geste, signale les impasses
 * et présente victoire ou échec une fois les animations finies. Le solveur tourne sur [GameDeps.solver].
 */
class GameController(
    val mode: GameMode,
    val level: Level,
    private val deps: GameDeps,
    private val scope: CoroutineScope,
) {
    private val session: GameSession
    val scene: BoardScene
    private val mutable: MutableStateFlow<GameUiState>
    private var blockedStamp = 0
    private var outcome: Job? = null
    private var analysis: Job? = null
    private val outcomes = Outcomes(mode, deps)

    val state: StateFlow<GameUiState>

    init {
        val progress = deps.observeProgress().value
        val saved: SavedRun? =
            when (mode) {
                is GameMode.Route -> progress.run.takeIf { mode.number == progress.level }
                is GameMode.Daily -> progress.daily.run.takeIf { progress.daily.runDay == mode.day }
            }
        session = GameSession(level, saved ?: SavedRun())
        scene = BoardScene(level, deps.timing).also { it.reset(session.state, deps.clock(), intro = true) }
        mutable = MutableStateFlow(snapshot(GameUiState(mode, session.state)))
        state = mutable.asStateFlow()
        if (session.state.status == Status.LOST) mutable.update { it.copy(overlay = lostOverlay()) }
        analyse()
    }

    fun onEvent(event: GameEvent) {
        when (event) {
            is GameEvent.PlaceTapped -> tapped(event.place)
            is GameEvent.Dropped -> if (state.value.overlay == Overlay.None) play(Move(event.from, event.to))
            GameEvent.UndoClicked -> undo()
            GameEvent.HintClicked -> hint()
            GameEvent.RestartClicked -> restart()
            GameEvent.PauseClicked -> if (state.value.overlay == Overlay.None) mutable.update { it.copy(overlay = Overlay.Pause) }
            GameEvent.ResumeClicked -> if (state.value.overlay == Overlay.Pause) mutable.update { it.copy(overlay = Overlay.None) }
            GameEvent.HintDismissed -> mutable.update { it.copy(hint = null) }
            GameEvent.NextClicked, GameEvent.HomeClicked -> Unit
        }
    }

    /** Toucher : soulever une marchandise, en changer, la reposer, ou la poser sur une place libre. */
    private fun tapped(place: Place) {
        val current = state.value
        if (current.overlay != Overlay.None || session.state.status != Status.PLAYING) return
        if (place.shelf !in session.state.fronts.indices || place.pos !in 0..2) return
        val held = current.selected
        val game = session.state
        val good = game.at(place)
        when {
            held == place -> mutable.update { it.copy(selected = null) }
            good != null && game.isLocked(place.shelf) -> refuse(place, Blocker.Locked(place.shelf, game.missing(place.shelf)))
            good != null -> {
                deps.feedback.pick()
                mutable.update { it.copy(selected = place, blocked = null) }
            }
            held == null -> Unit
            held.shelf == place.shelf -> mutable.update { it.copy(selected = null) }
            else -> play(Move(held, place))
        }
    }

    private fun play(move: Move) {
        when (val result = session.play(move)) {
            is MoveResult.Moved -> {
                cue(scene.apply(result.events, deps.clock()))
                save()
                mutable.update { snapshot(it).copy(hint = null, blocked = null, deadEnd = false, selected = null) }
                when (result.state.status) {
                    Status.WON -> won()
                    Status.LOST -> lost()
                    Status.PLAYING -> analyse()
                }
            }
            is MoveResult.Blocked -> {
                val shelf = (result.by as Blocker.Locked).shelf
                refuse(if (shelf == move.to.shelf) move.to else move.from, result.by)
            }
            MoveResult.Ignored -> mutable.update { it.copy(selected = null) }
        }
    }

    private fun refuse(
        place: Place,
        by: Blocker,
    ) {
        scene.bump(place, deps.clock())
        deps.feedback.blocked()
        mutable.update { it.copy(blocked = BlockedTap(place, by, ++blockedStamp), selected = null) }
    }

    private fun undo() {
        if (!session.undo()) return
        outcome?.cancel()
        scene.reset(session.state)
        deps.feedback.undo()
        save()
        mutable.update { snapshot(it).copy(overlay = Overlay.None, hint = null, blocked = null, deadEnd = false, selected = null) }
        analyse()
    }

    private fun restart() {
        outcome?.cancel()
        session.restart()
        scene.reset(session.state, deps.clock(), intro = true)
        save()
        mutable.update { snapshot(it).copy(overlay = Overlay.None, hint = null, blocked = null, deadEnd = false, selected = null) }
        analyse()
    }

    private fun hint() {
        if (state.value.overlay != Overlay.None || session.state.status != Status.PLAYING) return
        deps.feedback.hint()
        session.useHint()
        save()
        val current = session.state
        scope.launch {
            val hint = withContext(deps.solver) { GameSession.hintFor(current, Solver.DEFAULT_BUDGET, HINT_LIMIT) }
            if (session.state !== current) return@launch
            mutable.update { it.copy(hint = hint, deadEnd = it.deadEnd || hint == Hint.Undo, selected = null) }
        }
    }

    /** Cherche en arrière-plan si la position reste gagnable, et quel geste montrer pendant le tutoriel. */
    private fun analyse() {
        analysis?.cancel()
        if (session.state.status != Status.PLAYING) return
        val current = session.state
        val teaching = lesson() != null && lesson() != Lesson.UNDO
        analysis =
            scope.launch {
                val solution = withContext(deps.solver) { Solver.solve(current, ANALYSIS_BUDGET, ANALYSIS_LIMIT) }
                if (session.state !== current) return@launch
                mutable.update {
                    it.copy(
                        deadEnd = solution.verdict == Verdict.DEAD,
                        pointAt = if (teaching) solution.moves.firstOrNull() else null,
                    )
                }
            }
    }

    private fun won() = conclude(outcomes.won(session.stars(), session.moves.size)) { deps.feedback.win() }

    private fun lost() = conclude(lostOverlay()) { deps.feedback.lose() }

    private fun lostOverlay(): Overlay = Overlay.Lost(session.state.loss ?: LossReason.FULL)

    /** Présente l'issue une fois les animations du dernier geste terminées. */
    private fun conclude(
        overlay: Overlay,
        cue: () -> Unit,
    ) {
        outcome?.cancel()
        outcome =
            scope.launch {
                delay((scene.settleAt - deps.clock()).coerceAtLeast(0))
                cue()
                mutable.update { it.copy(overlay = overlay) }
            }
    }

    private fun cue(cues: List<Cue>) {
        if (cues.isEmpty()) return
        scope.launch {
            for (cue in cues) {
                delay((cue.at - deps.clock()).coerceAtLeast(0).coerceAtMost(MAX_CUE_DELAY))
                when (cue.kind) {
                    CueKind.PLACE -> deps.feedback.place()
                    CueKind.TRIO -> deps.feedback.trio(cue.step)
                    CueKind.ADVANCE -> deps.feedback.advance()
                    CueKind.UNLOCK -> deps.feedback.unlock()
                }
            }
        }
    }

    private fun save() {
        val run = session.snapshot().takeIf { session.state.status != Status.WON }
        when (mode) {
            is GameMode.Route -> deps.saveRun(run)
            is GameMode.Daily -> deps.saveDailyRun(mode.day, run)
        }
    }

    private fun lesson(): Lesson? = (mode as? GameMode.Route)?.let { Campaign.lesson(it.number) }

    private fun upcoming(): Feature? {
        val number = (mode as? GameMode.Route)?.number ?: return null
        return Feature.entries.firstOrNull { it.level > number }
    }

    private fun snapshot(previous: GameUiState): GameUiState =
        previous.copy(
            game = session.state,
            canUndo = session.canUndo,
            lesson = lesson(),
            upcoming = upcoming(),
            pointAt = null,
            moves = session.moves.size,
        )

    companion object {
        /** Nombre de titres de victoire différents. */
        const val VICTORY_TITLES = Outcomes.VICTORY_TITLES
        private const val ANALYSIS_BUDGET = 30_000
        private val ANALYSIS_LIMIT = 700.milliseconds
        private val HINT_LIMIT = 2_000.milliseconds
        private const val MAX_CUE_DELAY = 5_000L
    }
}
