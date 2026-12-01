package dev.kevin.kevrayon.domain.campaign

import dev.kevin.kevrayon.domain.generator.GenParams
import dev.kevin.kevrayon.domain.model.Level

/** L'étal du jour : un niveau par jour, le même pour tout le monde (la graine est le jour). */
object Daily {
    val PARAMS = GenParams(shelves = 8, kinds = 6, trios = 11, free = 3..3, maxLayers = 3, locks = 1, shuffle = 3)

    /** Calcul lourd : à appeler hors du fil principal (voir [Levels]). */
    fun level(day: Long): Level = Levels.generated(PARAMS, DAY_SEED + day)

    /** Série après une victoire le jour [day], sachant la dernière victoire [lastDay] et la série [streak]. */
    fun nextStreak(
        day: Long,
        lastDay: Long,
        streak: Int,
    ): Int =
        when (day) {
            lastDay -> streak
            lastDay + 1 -> streak + 1
            else -> 1
        }

    /** Série encore vivante le jour [day] (elle tombe si un jour entier a été sauté). */
    fun liveStreak(
        day: Long,
        lastDay: Long,
        streak: Int,
    ): Int = if (day - lastDay <= 1) streak else 0

    private const val DAY_SEED = 500_000L
}
