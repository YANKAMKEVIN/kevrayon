package dev.kevin.kevrayon.game

import dev.kevin.kevrayon.domain.campaign.Feature
import dev.kevin.kevrayon.domain.campaign.Lesson
import dev.kevin.kevrayon.domain.model.Blocker
import dev.kevin.kevrayon.domain.model.GameState
import dev.kevin.kevrayon.domain.model.LossReason
import dev.kevin.kevrayon.domain.model.Move
import dev.kevin.kevrayon.domain.model.Place
import dev.kevin.kevrayon.domain.session.Hint

/** Ce qu'on joue : un niveau de la route, ou l'étal du jour. */
sealed interface GameMode {
    data class Route(
        val number: Int,
    ) : GameMode

    data class Daily(
        val day: Long,
    ) : GameMode
}

/** Fenêtre affichée par-dessus le plateau (le plateau ne bouge jamais). */
sealed interface Overlay {
    data object None : Overlay

    data object Pause : Overlay

    data class Won(
        val stars: Int,
        /** Numéro du titre de victoire (ils changent à chaque fois). */
        val title: Int,
        /** Niveaux restants avant le prochain coffre (route seulement). */
        val toChest: Int,
        /** Marché dont le coffre vient de s'ouvrir, ou -1. */
        val chest: Int,
        /** Nouveauté qui arrive au niveau suivant. */
        val unlocks: Feature?,
        /** Série de jours après l'étal du jour, ou 0 sur la route. */
        val streak: Int,
        /** Gestes joués pour gagner. */
        val moves: Int = 0,
    ) : Overlay

    data class Lost(
        val reason: LossReason,
    ) : Overlay
}

/** Un geste refusé : l'écran montre pourquoi. */
data class BlockedTap(
    val place: Place,
    val by: Blocker,
    /** Change à chaque refus, pour rejouer l'effet. */
    val stamp: Int,
)

data class GameUiState(
    val mode: GameMode,
    val game: GameState,
    val canUndo: Boolean = false,
    /** La position ne peut plus être gagnée : le bouton Annuler se signale. */
    val deadEnd: Boolean = false,
    val hint: Hint? = null,
    val blocked: BlockedTap? = null,
    /** Marchandise soulevée, qui attend sa place. */
    val selected: Place? = null,
    val lesson: Lesson? = null,
    /** Geste montré par la main du tutoriel. */
    val pointAt: Move? = null,
    val overlay: Overlay = Overlay.None,
    /** Prochaine nouveauté de la route, annoncée sous le plateau. */
    val upcoming: Feature? = null,
    /** Gestes joués depuis le début de la partie. */
    val moves: Int = 0,
)

sealed interface GameEvent {
    /** Toucher une place : soulever une marchandise, ou poser celle qu'on tient. */
    data class PlaceTapped(
        val place: Place,
    ) : GameEvent

    /** Glisser une marchandise d'une place à une autre, en un geste. */
    data class Dropped(
        val from: Place,
        val to: Place,
    ) : GameEvent

    data object UndoClicked : GameEvent

    data object HintClicked : GameEvent

    data object RestartClicked : GameEvent

    data object PauseClicked : GameEvent

    data object ResumeClicked : GameEvent

    data object HintDismissed : GameEvent

    /** Gérés par l'écran (navigation) : niveau suivant et retour à l'accueil. */
    data object NextClicked : GameEvent

    data object HomeClicked : GameEvent
}

/** Sons et vibrations du plateau (fournis par l'appli, muets en test). */
interface BoardFeedback {
    /** Une marchandise est soulevée. */
    fun pick()

    /** Elle se pose sur sa place. */
    fun place()

    /** Trois pareilles partent au panier ; [step] monte à chaque panier d'un même geste. */
    fun trio(step: Int)

    /** Une rangée avance du fond. */
    fun advance()

    fun unlock()

    fun blocked()

    fun undo()

    fun hint()

    fun win()

    fun lose()

    object Silent : BoardFeedback {
        override fun pick() = Unit

        override fun place() = Unit

        override fun trio(step: Int) = Unit

        override fun advance() = Unit

        override fun unlock() = Unit

        override fun blocked() = Unit

        override fun undo() = Unit

        override fun hint() = Unit

        override fun win() = Unit

        override fun lose() = Unit
    }
}
