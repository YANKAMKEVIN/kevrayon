package dev.kevin.kevrayon.game

import dev.kevin.kevrayon.domain.campaign.Campaign

/** Ce que rapporte une victoire : étoiles enregistrées, titre, coffre, nouveauté, série. */
internal class Outcomes(
    private val mode: GameMode,
    private val deps: GameDeps,
) {
    fun won(
        stars: Int,
        moves: Int,
    ): Overlay.Won =
        when (mode) {
            is GameMode.Route -> {
                deps.recordWin(mode.number, stars)
                val onRoute = mode.number <= Campaign.LEVELS
                Overlay.Won(
                    stars = stars,
                    title = (mode.number * TITLE_STEP + stars) % VICTORY_TITLES,
                    toChest = if (onRoute) Campaign.toNextChest(mode.number) % Campaign.STAGE else 0,
                    chest = if (onRoute && mode.number % Campaign.STAGE == 0) mode.number / Campaign.STAGE - 1 else -1,
                    unlocks = Campaign.unlockedAt(mode.number + 1),
                    streak = 0,
                    moves = moves,
                )
            }
            is GameMode.Daily -> {
                deps.recordDailyWin(mode.day)
                val streak =
                    deps
                        .observeProgress()
                        .value.daily.streak
                Overlay.Won(stars, ((mode.day % VICTORY_TITLES).toInt() + stars) % VICTORY_TITLES, 0, -1, null, streak, moves)
            }
        }

    companion object {
        const val VICTORY_TITLES = 8
        private const val TITLE_STEP = 3
    }
}
