package dev.kevin.kevrayon.domain.model

/** La rangée de devant d'une étagère : ses trois places et le numéro de la rangée ([depth], 0 = la première). */
data class Front(
    val slots: List<Good?>,
    val depth: Int,
) {
    val isEmpty: Boolean get() = slots.all { it == null }

    val isFull: Boolean get() = slots.none { it == null }

    /** Les trois places portent la même marchandise. */
    val isTrio: Boolean get() = isFull && slots.distinct().size == 1

    fun count(good: Good): Int = slots.count { it == good }
}

enum class Status { PLAYING, WON, LOST }

/** Pourquoi la partie est perdue. */
enum class LossReason {
    /** Plus aucune place libre sur les étagères ouvertes. */
    FULL,

    /** Des places libres, mais plus rien à déplacer (le reste est sous clé). */
    STUCK,
}

/** État d'une partie : la rangée de devant de chaque étagère et les paniers déjà remplis ([trios]). */
data class GameState(
    val level: Level,
    val fronts: List<Front>,
    val trios: Int,
    val status: Status,
    val loss: LossReason? = null,
) {
    fun at(place: Place): Good? = fronts[place.shelf].slots[place.pos]

    fun isLocked(shelf: Int): Boolean = level.shelves[shelf].lock > trios

    /** Paniers qu'il manque pour ouvrir l'étagère [shelf]. */
    fun missing(shelf: Int): Int = (level.shelves[shelf].lock - trios).coerceAtLeast(0)

    /** Rangées encore derrière celle de devant. */
    fun behind(shelf: Int): Int = level.shelves[shelf].layers.size - 1 - fronts[shelf].depth

    /** La rangée juste derrière, ou `null`. */
    fun next(shelf: Int): List<Good?>? = level.shelves[shelf].layers.getOrNull(fronts[shelf].depth + 1)

    val remaining: Int get() = level.trios - trios

    /** Places libres sur les étagères ouvertes. */
    val freePlaces: Int
        get() = fronts.indices.filter { !isLocked(it) }.sumOf { s -> fronts[s].slots.count { it == null } }
}

/** Ce qui empêche un geste. */
sealed interface Blocker {
    /** L'étagère est sous clé : il manque [missing] paniers. */
    data class Locked(
        val shelf: Int,
        val missing: Int,
    ) : Blocker
}

/** Ce qui s'est passé pendant un geste, dans l'ordre (l'écran l'anime tel quel). */
sealed interface MoveEvent {
    data class Moved(
        val from: Place,
        val to: Place,
        val good: Good,
    ) : MoveEvent

    /** Trois pareilles sur l'étagère [shelf] partent au panier. */
    data class Cleared(
        val shelf: Int,
        val good: Good,
    ) : MoveEvent

    /** La rangée de devant de [shelf] est vide : celle de derrière avance (elle devient la rangée [depth]). */
    data class Advanced(
        val shelf: Int,
        val depth: Int,
    ) : MoveEvent

    data class Unlocked(
        val shelf: Int,
    ) : MoveEvent
}

/** Résultat d'un geste. */
sealed interface MoveResult {
    data class Moved(
        val state: GameState,
        val events: List<MoveEvent>,
    ) : MoveResult

    data class Blocked(
        val move: Move,
        val by: Blocker,
    ) : MoveResult

    /** Geste sans objet (place vide, place prise, même étagère, partie finie). */
    data object Ignored : MoveResult
}
