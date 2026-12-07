package dev.kevin.kevrayon.ui.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevrayon.game.GameController
import dev.kevin.kevrayon.game.GameEvent
import dev.kevin.kevrayon.game.GameMode
import dev.kevin.kevrayon.game.GameUiState
import dev.kevin.kevrayon.game.Overlay
import dev.kevin.kevrayon.presentation.game.GameViewModel
import dev.kevin.kevrayon.resources.Res
import dev.kevin.kevrayon.resources.loading
import dev.kevin.kevrayon.scene.BoardScene
import dev.kevin.kevrayon.ui.components.Mascot
import dev.kevin.kevrayon.ui.components.Mood
import dev.kevin.kevrayon.ui.components.ScreenBackground
import dev.kevin.kevrayon.ui.theme.Dimens
import dev.kevin.kevrayon.ui.theme.EtalColors
import dev.kevin.kevrayon.ui.theme.RayonTheme
import dev.kevin.kevrayon.ui.theme.Spacing
import dev.kevin.kit.ui.KeepScreenOn
import dev.kevin.kit.ui.PlatformBackHandler
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun GameScreen(
    mode: GameMode,
    viewModel: GameViewModel = koinViewModel { parametersOf(mode) },
) {
    val controller by viewModel.controller.collectAsStateWithLifecycle()
    KeepScreenOn()
    PlatformBackHandler(enabled = true) { viewModel.onBack() }
    val ready = controller
    if (ready == null) {
        Loading()
    } else {
        Ready(ready, viewModel)
    }
}

@Composable
private fun Ready(
    controller: GameController,
    viewModel: GameViewModel,
) {
    val state by controller.state.collectAsStateWithLifecycle()
    GameScreenContent(state, controller.scene, viewModel::now, viewModel::onEvent, viewModel::starShown, viewModel::chestShown)
}

/** Le temps de générer un niveau sans fin ou l'étal du jour (hors du fil principal) : le commis range. */
@Composable
private fun Loading() {
    ScreenBackground(Modifier.testTag("chargement")) {
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.CenterVertically),
        ) {
            Mascot(Mood.HAPPY, Modifier.size(Dimens.mascot))
            Text(stringResource(Res.string.loading), style = RayonTheme.type.bodyStrong.copy(color = EtalColors.White))
        }
    }
}

/**
 * L'écran de jeu. De haut en bas, toujours au même endroit : la barre du niveau, le bandeau de
 * conseil (hauteur fixe : le plateau ne bouge jamais), le plateau, puis les trois outils sous le pouce.
 */
@Composable
fun GameScreenContent(
    state: GameUiState,
    scene: BoardScene,
    now: () -> Long,
    onEvent: (GameEvent) -> Unit,
    onStar: (Int) -> Unit = {},
    onChest: () -> Unit = {},
) {
    // Le compteur de paniers avance quand le trio arrive en vol, pas avant.
    var shown by remember { mutableIntStateOf(state.game.remaining) }
    LaunchedEffect(state.game.remaining) {
        delay((scene.settleAt - now()).coerceIn(0L, MAX_COUNTER_DELAY))
        shown = state.game.remaining
    }
    ScreenBackground(Modifier.testTag("ecran-partie")) {
        Column(Modifier.fillMaxSize()) {
            GameTopBar(state, shown, onEvent)
            MessageStrip(state)
            BoardView(
                state = state,
                scene = scene,
                now = now,
                onEvent = onEvent,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
            GameToolBar(state, onEvent)
        }
        when (val overlay = state.overlay) {
            Overlay.None -> Unit
            Overlay.Pause -> PauseSheet(onEvent)
            is Overlay.Won -> WinOverlay(overlay, state.mode, onEvent, onStar, onChest)
            is Overlay.Lost -> LostOverlay(overlay, state.canUndo, onEvent)
        }
    }
}

private const val MAX_COUNTER_DELAY = 1_500L
