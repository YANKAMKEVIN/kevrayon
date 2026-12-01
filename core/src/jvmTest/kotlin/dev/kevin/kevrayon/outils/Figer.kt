package dev.kevin.kevrayon.outils

import dev.kevin.kevrayon.domain.campaign.Campaign
import dev.kevin.kevrayon.domain.campaign.LevelCodec
import dev.kevin.kevrayon.domain.generator.Difficulty
import dev.kevin.kevrayon.domain.generator.GenParams
import dev.kevin.kevrayon.domain.generator.LevelGenerator
import dev.kevin.kevrayon.domain.model.Level
import dev.kevin.kevrayon.domain.rules.Rules
import dev.kevin.kevrayon.domain.solver.Solver
import dev.kevin.kevrayon.domain.solver.Verdict
import java.io.File
import kotlin.math.abs
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds

/**
 * Outil de conception : génère les niveaux 4 à 60 de la route, garde pour chacun la graine dont la
 * difficulté (taux de réussite d'un joueur pressé) colle le mieux à la courbe voulue, vérifie avec le
 * solveur, puis écrit `CampaignData.kt`. À lancer avec `KEV_FIGER=<fichier de sortie>` ; les niveaux restent ensuite figés.
 */
class Figer {
    @Test
    fun `fige les niveaux de la route`() {
        if (System.getenv("KEV_FIGER") == null) return
        val lines = ArrayList<String>()
        for (number in FIRST..Campaign.LEVELS) {
            val target = target(number)
            var best: Pair<String, Double>? = null
            for (k in 0 until CANDIDATES) {
                val seed = number * SPAN + k
                val built = LevelGenerator.generate(variant(Campaign.params(number), k), seed, LIMIT) ?: continue
                val verdict = Solver.solve(Rules.initial(built.level), Solver.DEFAULT_BUDGET, LIMIT).verdict
                if (verdict != Verdict.WINNABLE) continue
                val rate = Difficulty.hastyWinRate(built.level, PLAYOUTS, RATE_SEED)
                if (best == null || abs(rate - target) < abs(best.second - target)) best = LevelCodec.encode(built.level) to rate
            }
            val chosen = checkNotNull(best) { "Aucun niveau pour $number" }
            println("niveau $number : réussite ${(chosen.second * PERCENT).toInt()} % (cible ${(target * PERCENT).toInt()} %)")
            lines += "            " + chosen.first.chunked(CHUNK).joinToString(" +\n                ") { "\"$it\"" } + ","
        }
        val out = File(System.getenv("KEV_FIGER"))
        out.writeText(
            "package dev.kevin.kevrayon.domain.campaign\n\n" +
                "/** Niveaux 4 à 60, sortis du générateur puis figés par l'outil `Figer` (core/src/jvmTest). */\n" +
                "internal object CampaignData {\n    val LEVELS: List<String> =\n        listOf(\n" +
                lines.joinToString("\n") + "\n        )\n}\n",
        )
    }

    private companion object {
        const val FIRST = 4
        const val SPAN = 1000L
        const val CANDIDATES = 40
        const val HARD_FACTOR = 0.8
        const val TIGHTEN_STEPS = 3
        const val PLAYOUTS = 200
        const val RATE_SEED = 7L
        const val PERCENT = 100
        const val CHUNK = 96
        val LIMIT = 5.seconds

        /**
         * Taux de réussite visé du joueur pressé : il baisse de marché en marché, chute sur les niveaux
         * corsés, remonte juste après. Ce joueur finit tout panier qu'il voit, ce qui suffit souvent :
         * dans ce genre, la marge se joue sur une bande étroite (de 97 % à 35 % environ).
         */
        val STAGE_RATES = listOf(0.97 to 0.85, 0.93 to 0.78, 0.89 to 0.7, 0.85 to 0.62, 0.8 to 0.55, 0.75 to 0.45)

        /**
         * Variantes essayées pour un même niveau : moins de places libres (jusqu'à une) et un étal plus
         * profond. La courbe choisit ensuite la variante dont la difficulté tombe juste.
         */
        fun variant(
            params: GenParams,
            k: Int,
        ): GenParams {
            val tighten = k % TIGHTEN_STEPS
            val first = (params.free.first - tighten).coerceAtLeast(1)
            val last = (params.free.last - tighten).coerceAtLeast(first)
            val deeper = (k / TIGHTEN_STEPS) % 2
            return params.copy(free = first..last, maxLayers = minOf(params.maxLayers + deeper, Level.MAX_LAYERS))
        }

        fun target(number: Int): Double {
            val (high, low) = STAGE_RATES[Campaign.stage(number)]
            val step = (number - 1) % Campaign.STAGE
            return when {
                Campaign.isHard(number) -> low * HARD_FACTOR
                step == Campaign.STAGE / 2 -> high
                else -> high + (low - high) * step / (Campaign.STAGE - 1)
            }
        }
    }
}
