package dev.kevin.kevrayon.domain.session

import dev.kevin.kevrayon.domain.model.GameState
import dev.kevin.kevrayon.domain.model.Good
import dev.kevin.kevrayon.domain.model.Level
import dev.kevin.kevrayon.domain.model.Move
import dev.kevin.kevrayon.domain.model.MoveResult
import dev.kevin.kevrayon.domain.model.Status
import dev.kevin.kevrayon.domain.rules.Rules
import dev.kevin.kevrayon.domain.solver.Solver
import dev.kevin.kevrayon.domain.solver.Verdict
import kotlin.time.Duration

/** Pourquoi l'indice propose ce geste. */
enum class HintReason {
    /** Il finit un panier. */
    COMPLETES,

    /** Il vide le devant d'une étagère : la rangée de derrière avance. */
    REVEALS,

    /** Il range la marchandise avec une pareille. */
    PAIRS,

    /** Il fait de la place pour la suite. */
    MAKES_ROOM,
}

/** Un indice qui s'explique. */
sealed interface Hint {
    data class Play(
        val move: Move,
        val reason: HintReason,
        /** La marchandise à déplacer. */
        val good: Good,
    ) : Hint

    /** La partie n'est plus gagnable : il faut revenir en arrière. */
    data object Undo : Hint

    /** Recherche trop longue : pas d'indice sûr. */
    data object None : Hint
}

/** Partie en cours, telle qu'on la sauvegarde : les gestes joués (codés) et l'aide utilisée. */
data class SavedRun(
    val moves: List<Int> = emptyList(),
    val undos: Int = 0,
    val hints: Int = 0,
)

/**
 * Une partie sur un niveau : état courant, historique pour annuler (gratuit et illimité, même après
 * un échec), indices et décompte de l'aide utilisée pour les étoiles.
 */
class GameSession(
    val level: Level,
    saved: SavedRun = SavedRun(),
) {
    private val history = ArrayList<GameState>()
    private val played = ArrayList<Move>()

    var state: GameState = Rules.initial(level)
        private set

    var undos: Int = saved.undos
        private set

    var hints: Int = saved.hints
        private set

    val moves: List<Move> get() = played.toList()

    val canUndo: Boolean get() = history.isNotEmpty() && state.status != Status.WON

    init {
        // Une sauvegarde abîmée s'arrête au premier geste impossible : la partie reste jouable.
        for (code in saved.moves) {
            val move = Move.decode(code) ?: break
            if (play(move) !is MoveResult.Moved) break
        }
    }

    fun play(move: Move): MoveResult {
        val result = Rules.play(state, move)
        if (result is MoveResult.Moved) {
            history += state
            played += move
            state = result.state
        }
        return result
    }

    fun undo(): Boolean {
        if (!canUndo) return false
        state = history.removeAt(history.lastIndex)
        played.removeAt(played.lastIndex)
        undos++
        return true
    }

    fun restart() {
        history.clear()
        played.clear()
        state = Rules.initial(level)
        undos = 0
        hints = 0
    }

    fun snapshot(): SavedRun = SavedRun(played.map { it.encode() }, undos, hints)

    /** Compte un indice demandé (il coûte une étoile). */
    fun useHint() {
        hints++
    }

    /** Étoiles d'une victoire : 3 sans aucune aide, 2 sans indice, 1 sinon. */
    fun stars(): Int =
        when {
            hints == 0 && undos == 0 -> 3
            hints == 0 -> 2
            else -> 1
        }

    companion object {
        /** Indice pour la position [state] : calcul pur, à lancer hors du fil principal. */
        fun hintFor(
            state: GameState,
            budget: Int = Solver.DEFAULT_BUDGET,
            limit: Duration = Solver.DEFAULT_LIMIT,
        ): Hint {
            if (state.status != Status.PLAYING) return Hint.None
            val solution = Solver.solve(state, budget, limit)
            return when (solution.verdict) {
                Verdict.DEAD -> Hint.Undo
                Verdict.UNKNOWN -> Hint.None
                Verdict.WINNABLE -> solution.moves.firstOrNull()?.let { explain(state, it) } ?: Hint.None
            }
        }

        /** Explique un geste : ce qu'il fait, pas seulement où toucher. */
        fun explain(
            state: GameState,
            move: Move,
        ): Hint.Play {
            val good = state.at(move.from)!!
            val target = state.fronts[move.to.shelf]
            val source = state.fronts[move.from.shelf]
            val reason =
                when {
                    target.count(good) == 2 -> HintReason.COMPLETES
                    source.slots.count { it != null } == 1 && state.behind(move.from.shelf) > 0 -> HintReason.REVEALS
                    target.count(good) == 1 -> HintReason.PAIRS
                    else -> HintReason.MAKES_ROOM
                }
            return Hint.Play(move, reason, good)
        }
    }
}
