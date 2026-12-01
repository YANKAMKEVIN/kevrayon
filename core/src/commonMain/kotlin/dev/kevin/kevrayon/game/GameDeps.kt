package dev.kevin.kevrayon.game

import dev.kevin.kevrayon.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevrayon.domain.usecase.RecordDailyWinUseCase
import dev.kevin.kevrayon.domain.usecase.RecordWinUseCase
import dev.kevin.kevrayon.domain.usecase.SaveDailyRunUseCase
import dev.kevin.kevrayon.domain.usecase.SaveRunUseCase
import dev.kevin.kevrayon.scene.Timing
import kotlinx.coroutines.CoroutineDispatcher

/** Ce dont une partie a besoin, fourni par l'appli. */
class GameDeps(
    val observeProgress: ObserveProgressUseCase,
    val saveRun: SaveRunUseCase,
    val saveDailyRun: SaveDailyRunUseCase,
    val recordWin: RecordWinUseCase,
    val recordDailyWin: RecordDailyWinUseCase,
    val feedback: BoardFeedback,
    val timing: Timing,
    /** Horloge monotone en millisecondes, partagée avec l'écran qui dessine la scène. */
    val clock: () -> Long,
    /** Fil de calcul du solveur et du générateur (Dispatchers.Default dans l'appli). */
    val solver: CoroutineDispatcher,
)
