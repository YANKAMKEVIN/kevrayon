package dev.kevin.kevrayon.domain.campaign

import dev.kevin.kevrayon.domain.generator.GenParams
import dev.kevin.kevrayon.domain.model.Level

/** Une nouveauté de la route, annoncée à l'avance puis débloquée à son niveau. */
enum class Feature(
    val level: Int,
) {
    LOCKS(11),
    HIDDEN(21),
    DEEP(31),
}

/** Ce que le premier passage d'un niveau apprend au joueur (une règle à la fois, par l'action). */
enum class Lesson { TAP, SORT, DEPTH, UNDO }

/**
 * La route : 60 niveaux en 6 marchés de 10. Les trois premiers sont faits main (ils apprennent les
 * règles), les autres sont sortis du générateur puis figés dans [CampaignData] (outil `Figer`) :
 * ils ne bougent plus d'une version à l'autre et les tests les vérifient tous avec le solveur.
 * Après le niveau 60, la route continue sans fin avec des niveaux générés : pas de mur.
 */
object Campaign {
    const val LEVELS = 60
    const val STAGE = 10
    const val STAGES = LEVELS / STAGE

    /** Niveau de la route. Au-delà de [LEVELS], la génération est lourde : à appeler hors du fil principal. */
    fun level(number: Int): Level {
        require(number >= 1) { "Les niveaux commencent à 1" }
        if (number <= LEVELS) return frozen(number)
        return Levels.generated(params(number), seed(number))
    }

    /** Niveau figé de la route (1..60), immédiat. */
    fun frozen(number: Int): Level {
        val text = HANDMADE.getOrNull(number - 1) ?: CampaignData.LEVELS[number - 1 - HANDMADE.size]
        return checkNotNull(LevelCodec.decode(text)) { "Niveau $number abîmé" }
    }

    fun lesson(number: Int): Lesson? = Lesson.entries.getOrNull(number - 1)

    /** Marché (0..5) du niveau ; au-delà de la route, le dernier. */
    fun stage(number: Int): Int = ((number - 1) / STAGE).coerceIn(0, STAGES - 1)

    /** Niveaux corsés : le 5e et le 10e de chaque marché. */
    fun isHard(number: Int): Boolean = number > STAGE / 2 && number % (STAGE / 2) == 0

    /** Nouveauté qui apparaît exactement à ce niveau. */
    fun unlockedAt(number: Int): Feature? = Feature.entries.firstOrNull { it.level == number }

    /** Niveaux qu'il reste à gagner avant le prochain coffre, une fois [won] niveaux gagnés (1..10). */
    fun toNextChest(won: Int): Int = STAGE - won % STAGE

    /** Coffres ouverts après [won] niveaux gagnés. */
    fun chests(won: Int): Int = (won / STAGE).coerceAtMost(STAGES)

    fun seed(number: Int): Long = ENDLESS_SEED + number * SEED_STRIDE

    /** Paramètres du générateur : l'étal grandit de marché en marché, avec un répit après chaque niveau corsé. */
    fun params(number: Int): GenParams {
        val stage = stage(number)
        val step = if (number > LEVELS) STAGE - 1 else (number - 1) % STAGE
        val hard = isHard(number) || number > LEVELS
        val base = STAGE_PARAMS[stage]
        val extra = step / GROWTH + if (hard) 1 else 0
        val tight = if (hard) 1 else 0
        return base.copy(
            trios = base.trios + extra,
            free = (base.free.first - tight).coerceAtLeast(2)..(base.free.last - tight).coerceAtLeast(2),
        )
    }

    private const val GROWTH = 4
    private const val ENDLESS_SEED = 7_000L
    private const val SEED_STRIDE = 1_000L

    val STAGE_PARAMS: List<GenParams> =
        listOf(
            GenParams(shelves = 4, kinds = 3, trios = 4, free = 3..4, maxLayers = 3, shuffle = 2),
            GenParams(shelves = 6, kinds = 4, trios = 7, free = 3..4, maxLayers = 3, locks = 1, shuffle = 3),
            GenParams(shelves = 7, kinds = 5, trios = 9, free = 3..3, maxLayers = 3, locks = 1, hidden = true, shuffle = 3),
            GenParams(shelves = 8, kinds = 6, trios = 12, free = 3..3, maxLayers = 4, locks = 1, hidden = true, shuffle = 3),
            GenParams(shelves = 9, kinds = 7, trios = 14, free = 2..3, maxLayers = 4, locks = 2, hidden = true, shuffle = 4),
            GenParams(shelves = 10, kinds = 8, trios = 17, free = 2..3, maxLayers = 4, locks = 2, hidden = true, shuffle = 4),
        )

    /**
     * Niveaux faits main : un geste fait un panier ; ranger pour faire de la place ; vider le devant
     * fait avancer la rangée de derrière. a = mangue, b = ananas, c = piment.
     */
    private val HANDMADE: List<String> =
        listOf(
            "V|aa.|.a.",
            "V|aab|bb.|a..",
            "V|c../aa.|cc.|a..",
        )
}
