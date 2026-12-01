package dev.kevin.kevrayon.presentation.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevrayon.domain.campaign.Levels
import dev.kevin.kevrayon.game.GameController
import dev.kevin.kevrayon.game.GameDeps
import dev.kevin.kevrayon.game.GameEvent
import dev.kevin.kevrayon.game.GameMode
import dev.kevin.kevrayon.game.GameUiState
import dev.kevin.kevrayon.game.Overlay
import dev.kevin.kevrayon.presentation.GameClock
import dev.kevin.kevrayon.presentation.feedback.GameFeedback
import dev.kevin.kevrayon.presentation.navigation.AppNavigator
import dev.kevin.kevrayon.presentation.navigation.Route
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Une partie à l'écran. Le niveau se charge hors du fil principal ([GameDeps.solver] :
 * la génération sans fin et l'étal du jour peuvent prendre un instant), puis le déroulé vit dans
 * [GameController] (Kotlin pur) ; ici, la navigation.
 */
class GameViewModel(
    private val mode: GameMode,
    deps: GameDeps,
    private val navigator: AppNavigator,
    private val feedback: GameFeedback,
    private val clock: GameClock,
) : ViewModel() {
    private val ready = MutableStateFlow<GameController?>(null)

    /** Le déroulé de la partie, `null` tant que le niveau se prépare. */
    val controller: StateFlow<GameController?> = ready.asStateFlow()

    /** L'état de la partie, `null` tant que le niveau se prépare. */
    val state: GameUiState? get() = ready.value?.state?.value

    init {
        viewModelScope.launch {
            val level = withContext(deps.solver) { Levels.forMode(mode) }
            ready.value = GameController(mode, level, deps, viewModelScope)
        }
    }

    fun now(): Long = clock.now()

    fun onEvent(event: GameEvent) {
        when (event) {
            GameEvent.NextClicked -> next()
            GameEvent.HomeClicked -> navigator.home()
            else -> ready.value?.onEvent(event)
        }
    }

    /** Retour système : ouvre la pause, ou la referme. */
    fun onBack() {
        val controller = ready.value
        if (controller == null) {
            navigator.home()
            return
        }
        when (controller.state.value.overlay) {
            Overlay.None -> controller.onEvent(GameEvent.PauseClicked)
            Overlay.Pause -> controller.onEvent(GameEvent.ResumeClicked)
            else -> navigator.home()
        }
    }

    fun starShown(index: Int) = feedback.star(index)

    fun chestShown() = feedback.chest()

    private fun next() {
        if (mode is GameMode.Route && state?.overlay is Overlay.Won) {
            navigator.replace(Route.Game(GameMode.Route(mode.number + 1)))
        } else {
            navigator.home()
        }
    }
}
