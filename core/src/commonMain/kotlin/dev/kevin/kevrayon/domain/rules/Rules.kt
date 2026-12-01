package dev.kevin.kevrayon.domain.rules

import dev.kevin.kevrayon.domain.model.Blocker
import dev.kevin.kevrayon.domain.model.Front
import dev.kevin.kevrayon.domain.model.GameState
import dev.kevin.kevrayon.domain.model.Level
import dev.kevin.kevrayon.domain.model.LossReason
import dev.kevin.kevrayon.domain.model.Move
import dev.kevin.kevrayon.domain.model.MoveEvent
import dev.kevin.kevrayon.domain.model.MoveResult
import dev.kevin.kevrayon.domain.model.Place
import dev.kevin.kevrayon.domain.model.Status

/**
 * Règles de l'étal.
 *  - Un geste porte une marchandise de la rangée de devant vers une place libre d'une autre étagère.
 *  - Trois pareilles sur la rangée de devant partent au panier.
 *  - Une rangée de devant vide laisse avancer la rangée de derrière.
 *  - Une étagère sous clé s'ouvre quand assez de paniers sont remplis ; d'ici là, on n'y touche pas.
 *  - Gagné quand tous les paniers sont remplis ; perdu quand plus aucun geste n'est possible.
 */
object Rules {
    fun initial(level: Level): GameState {
        val fronts =
            level.shelves.map { shelf -> Front(shelf.layers.firstOrNull() ?: List(Level.WIDTH) { null }, 0) }
        return conclude(GameState(level, fronts, 0, Status.PLAYING))
    }

    /** Ce qui empêche le geste [move] pour une raison de clé, ou `null`. */
    fun blocker(
        state: GameState,
        move: Move,
    ): Blocker? {
        val locked = listOf(move.from.shelf, move.to.shelf).firstOrNull { state.isLocked(it) } ?: return null
        return Blocker.Locked(locked, state.missing(locked))
    }

    private fun inside(
        state: GameState,
        p: Place,
    ): Boolean = p.shelf in state.fronts.indices && p.pos in 0 until Level.WIDTH

    /** Vrai si le geste [move] est permis maintenant. */
    fun isLegal(
        state: GameState,
        move: Move,
    ): Boolean =
        state.status == Status.PLAYING &&
            inside(state, move.from) &&
            inside(state, move.to) &&
            move.from.shelf != move.to.shelf &&
            state.at(move.from) != null &&
            state.at(move.to) == null &&
            blocker(state, move) == null

    fun play(
        state: GameState,
        move: Move,
    ): MoveResult {
        val shaped =
            state.status == Status.PLAYING && inside(state, move.from) && inside(state, move.to) &&
                move.from.shelf != move.to.shelf
        if (!shaped) return MoveResult.Ignored
        val good = state.at(move.from) ?: return MoveResult.Ignored
        if (state.at(move.to) != null) return MoveResult.Ignored
        blocker(state, move)?.let { return MoveResult.Blocked(move, it) }
        val fronts = state.fronts.toMutableList()
        fronts[move.from.shelf] = fronts[move.from.shelf].let { f -> f.copy(slots = f.slots.replace(move.from.pos, null)) }
        fronts[move.to.shelf] = fronts[move.to.shelf].let { f -> f.copy(slots = f.slots.replace(move.to.pos, good)) }
        val events = ArrayList<MoveEvent>()
        events += MoveEvent.Moved(move.from, move.to, good)
        val trios = settle(state.level, fronts, state.trios, listOf(move.to.shelf, move.from.shelf), events)
        state.level.shelves.forEachIndexed { s, shelf ->
            if (shelf.lock > state.trios && shelf.lock <= trios) events += MoveEvent.Unlocked(s)
        }
        return MoveResult.Moved(conclude(GameState(state.level, fronts, trios, Status.PLAYING)), events)
    }

    /** Vide les trios et fait avancer les rangées, jusqu'au repos. Renvoie le nouveau nombre de paniers. */
    private fun settle(
        level: Level,
        fronts: MutableList<Front>,
        from: Int,
        touched: List<Int>,
        events: MutableList<MoveEvent>,
    ): Int {
        var trios = from
        val queue = ArrayDeque(touched)
        while (queue.isNotEmpty()) {
            val s = queue.removeFirst()
            val f = fronts[s]
            val layers = level.shelves[s].layers
            when {
                f.isTrio -> {
                    events += MoveEvent.Cleared(s, f.slots[0]!!)
                    fronts[s] = f.copy(slots = List(Level.WIDTH) { null })
                    trios++
                    queue.addFirst(s)
                }
                f.isEmpty && f.depth < layers.lastIndex -> {
                    fronts[s] = Front(layers[f.depth + 1], f.depth + 1)
                    events += MoveEvent.Advanced(s, f.depth + 1)
                    queue.addFirst(s)
                }
            }
        }
        return trios
    }

    private fun conclude(state: GameState): GameState =
        when {
            state.trios >= state.level.trios -> state.copy(status = Status.WON)
            state.freePlaces == 0 -> state.copy(status = Status.LOST, loss = LossReason.FULL)
            !hasMove(state) -> state.copy(status = Status.LOST, loss = LossReason.STUCK)
            else -> state
        }

    private fun hasMove(state: GameState): Boolean {
        val open = state.fronts.indices.filter { !state.isLocked(it) }
        val withGoods = open.filter { !state.fronts[it].isEmpty }
        val withRoom = open.filter { !state.fronts[it].isFull }
        return withGoods.any { a -> withRoom.any { b -> a != b } }
    }

    /**
     * Les gestes utiles, sans doublon : pour chaque étagère ouverte, une marchandise de chaque sorte,
     * vers la première place libre de chaque autre étagère ouverte.
     */
    fun moves(state: GameState): List<Move> {
        if (state.status != Status.PLAYING) return emptyList()
        val result = ArrayList<Move>()
        val open = state.fronts.indices.filter { !state.isLocked(it) }
        for (a in open) {
            val slots = state.fronts[a].slots
            val seen = HashSet<Int>()
            slots.forEachIndexed { i, g ->
                if (g != null && seen.add(g.ordinal)) {
                    for (b in open) {
                        val free = state.fronts[b].slots.indexOf(null)
                        if (b != a && free >= 0) result += Move(Place(a, i), Place(b, free))
                    }
                }
            }
        }
        return result
    }

    /** Un niveau est cohérent si chaque sorte se compte par trois et qu'aucune rangée n'est absurde. */
    fun validate(level: Level): String? {
        val counts =
            level.shelves
                .flatMap { s -> s.layers.flatMap { it.filterNotNull() } }
                .groupingBy { it }
                .eachCount()
        return when {
            level.shelves.isEmpty() || level.shelves.size > Level.MAX_SHELVES -> "Nombre d'étagères invalide"
            level.shelves.any { s -> s.layers.isEmpty() || s.layers.size > Level.MAX_LAYERS } -> "Étagère sans rangée ou trop profonde"
            level.shelves.any { s -> s.layers.any { it.size != Level.WIDTH } } -> "Rangée qui n'a pas trois places"
            level.shelves.any { s -> s.layers.drop(1).any { l -> l.all { it == null } } } -> "Rangée vide derrière une autre"
            level.shelves.any { s -> s.layers.size > 1 && s.layers[0].all { it == null } } -> "Rangée de devant vide"
            level.shelves.any { s -> s.layers.any { l -> l.none { it == null } && l.distinct().size == 1 } } -> "Trio tout fait"
            counts.values.any { it % Level.TRIO != 0 } -> "Une sorte ne se compte pas par trois"
            level.shelves.any { it.lock < 0 || it.lock >= maxOf(1, level.trios) } -> "Clé impossible"
            else -> null
        }
    }

    private fun <T> List<T>.replace(
        index: Int,
        value: T,
    ): List<T> = toMutableList().also { it[index] = value }
}
