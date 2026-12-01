package dev.kevin.kevrayon

import dev.kevin.kevrayon.domain.campaign.LevelCodec
import dev.kevin.kevrayon.domain.model.GameState
import dev.kevin.kevrayon.domain.model.Level
import dev.kevin.kevrayon.domain.model.Move
import dev.kevin.kevrayon.domain.model.MoveResult
import dev.kevin.kevrayon.domain.model.Place
import dev.kevin.kevrayon.domain.model.Progress
import dev.kevin.kevrayon.domain.repository.ProgressRepository
import dev.kevin.kevrayon.domain.rules.Rules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Progression en mémoire pour les tests ; [fail] simule un stockage plein. */
class FakeProgressRepository(
    start: Progress = Progress(),
    var fail: Boolean = false,
) : ProgressRepository {
    private val state = MutableStateFlow(start)
    override val progress: StateFlow<Progress> = state

    override fun update(transform: (Progress) -> Progress): Boolean {
        state.value = transform(state.value).let { it.copy(writes = it.writes + 1) }
        return !fail
    }

    override fun reset() {
        state.value = Progress()
    }
}

fun level(text: String): Level = checkNotNull(LevelCodec.decode(text)) { "niveau de test abîmé : $text" }

/** Geste de l'étagère [fs] place [fp] vers l'étagère [ts] place [tp]. */
fun mv(
    fs: Int,
    fp: Int,
    ts: Int,
    tp: Int,
) = Move(Place(fs, fp), Place(ts, tp))

/** Un geste fait un panier et gagne. */
const val ONE_MOVE = "V|aa.|.a."

/** Un panier à faire, une rangée de mangues derrière les piments de l'étagère 0. */
const val WITH_DEPTH = "V|c../aa.|cc.|a.."

/** L'étagère 2 est sous clé jusqu'au premier panier. */
const val WITH_LOCK = "V|bb.|b..|1:aa.|a.."

/** Encore jouable mais sans issue : le troisième b n'avance qu'en vidant l'étagère 0, qui déborde (vérifié par le solveur). */
const val DEAD = "V|bb./ab.|aa."

/** Un niveau de la fin de la route : le solveur y a du travail. */
val BIG: String get() =
    dev.kevin.kevrayon.domain.campaign.LevelCodec
        .encode(
            dev.kevin.kevrayon.domain.campaign.Campaign
                .level(60),
        )

fun GameState.play(vararg moves: Move): GameState = moves.fold(this) { s, m -> (Rules.play(s, m) as MoveResult.Moved).state }
