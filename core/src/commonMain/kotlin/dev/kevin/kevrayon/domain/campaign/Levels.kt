package dev.kevin.kevrayon.domain.campaign

import dev.kevin.kevrayon.domain.generator.GenParams
import dev.kevin.kevrayon.domain.generator.LevelGenerator
import dev.kevin.kevrayon.domain.model.Good
import dev.kevin.kevrayon.domain.model.Level
import dev.kevin.kevrayon.game.GameMode
import dev.kevin.kit.random.Mulberry32
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * D'où vient le niveau d'une partie. La génération est lourde : l'appli appelle [forMode] hors du fil
 * principal (Dispatchers.Default). Si le générateur échoue ou dépasse [limit], un niveau figé de la
 * fin de la route est repris avec ses marchandises échangées : toujours gagnable, jamais d'attente.
 */
object Levels {
    val LIMIT: Duration = 3.seconds

    fun forMode(mode: GameMode): Level =
        when (mode) {
            is GameMode.Route -> Campaign.level(mode.number)
            is GameMode.Daily -> Daily.level(mode.day)
        }

    fun generated(
        params: GenParams,
        seed: Long,
        limit: Duration = LIMIT,
    ): Level = LevelGenerator.generate(params, seed, limit)?.level ?: remix(seed)

    /** Un niveau figé des deux derniers marchés, sortes échangées selon [seed]. */
    fun remix(seed: Long): Level {
        val rng = Mulberry32(seed)
        val number = Campaign.LEVELS - REMIX_SPAN + 1 + rng.nextInt(REMIX_SPAN)
        val level = Campaign.frozen(number)
        val swap = Good.entries.shuffled(rng)
        val shelves = level.shelves.map { s -> s.copy(layers = s.layers.map { row -> row.map { g -> g?.let { swap[it.ordinal] } } }) }
        return level.copy(shelves = shelves)
    }

    private fun <T> List<T>.shuffled(rng: Mulberry32): List<T> {
        val list = toMutableList()
        for (i in list.lastIndex downTo 1) {
            val j = rng.nextInt(i + 1)
            val t = list[i]
            list[i] = list[j]
            list[j] = t
        }
        return list
    }

    private const val REMIX_SPAN = 20
}
