package dev.kevin.kevrayon.domain.model

/**
 * Les marchandises de l'étal. Chacune a sa silhouette ET sa couleur : la règle ne repose jamais sur
 * la couleur seule. [code] sert à écrire les niveaux figés en une ligne de texte.
 */
enum class Good(
    val code: Char,
) {
    MANGUE('a'),
    ANANAS('b'),
    PIMENT('c'),
    COCO('d'),
    BISSAP('e'),
    PAGNE('f'),
    CALEBASSE('g'),
    POISSON('h'),
    AVOCAT('i'),
    ;

    companion object {
        fun of(code: Char): Good? = entries.firstOrNull { it.code == code }
    }
}

/** Une place de la rangée de devant : l'étagère [shelf] et la position [pos] (0..2, de gauche à droite). */
data class Place(
    val shelf: Int,
    val pos: Int,
)

/** Un geste : la marchandise de [from] va sur la place libre [to]. */
data class Move(
    val from: Place,
    val to: Place,
) {
    /** Code entier pour la sauvegarde. */
    fun encode(): Int = index(from) * SLOT_CODES + index(to)

    companion object {
        private const val SLOT_CODES = 64

        private fun index(p: Place) = p.shelf * Level.WIDTH + p.pos

        private fun place(i: Int) = Place(i / Level.WIDTH, i % Level.WIDTH)

        fun decode(code: Int): Move? {
            if (code < 0 || code >= SLOT_CODES * SLOT_CODES) return null
            return Move(place(code / SLOT_CODES), place(code % SLOT_CODES))
        }
    }
}

/**
 * Une étagère : ses rangées de marchandises, de l'avant ([layers] premier) vers le fond. Une place
 * vide vaut `null`. [lock] est le nombre de paniers à remplir avant qu'elle s'ouvre (0 : ouverte).
 */
data class Shelf(
    val layers: List<List<Good?>>,
    val lock: Int = 0,
)

/**
 * Un niveau : des étagères à trois places. Si [hidden], les rangées du fond restent cachées
 * (seul leur nombre se voit) ; sinon la rangée juste derrière se devine en ombre.
 */
data class Level(
    val shelves: List<Shelf>,
    val hidden: Boolean = false,
) {
    /** Nombre total de marchandises. */
    val goods: Int get() = shelves.sumOf { s -> s.layers.sumOf { l -> l.count { it != null } } }

    /** Paniers à remplir pour vider les étals. */
    val trios: Int get() = goods / TRIO

    val kinds: List<Good>
        get() =
            shelves
                .flatMap { s -> s.layers.flatMap { it.filterNotNull() } }
                .distinct()
                .sortedBy { it.ordinal }

    companion object {
        /** Places par rangée. */
        const val WIDTH = 3

        /** Trois pareilles partent au panier. */
        const val TRIO = 3

        /** Au plus douze étagères : deux colonnes de six, des cibles d'au moins 44 dp. */
        const val MAX_SHELVES = 12

        /** Au plus quinze rangées par étagère. */
        const val MAX_LAYERS = 15
    }
}
