package dev.kevin.kevrayon.ui.text

import androidx.compose.runtime.Composable
import dev.kevin.kevrayon.domain.campaign.Feature
import dev.kevin.kevrayon.domain.model.Good
import dev.kevin.kevrayon.resources.Res
import dev.kevin.kevrayon.resources.feature_deep
import dev.kevin.kevrayon.resources.feature_hidden
import dev.kevin.kevrayon.resources.feature_locks
import dev.kevin.kevrayon.resources.good_ananas
import dev.kevin.kevrayon.resources.good_avocat
import dev.kevin.kevrayon.resources.good_bissap
import dev.kevin.kevrayon.resources.good_calebasse
import dev.kevin.kevrayon.resources.good_coco
import dev.kevin.kevrayon.resources.good_mangue
import dev.kevin.kevrayon.resources.good_pagne
import dev.kevin.kevrayon.resources.good_piment
import dev.kevin.kevrayon.resources.good_poisson
import dev.kevin.kevrayon.resources.place_empty
import dev.kevin.kevrayon.resources.place_locked
import dev.kevin.kevrayon.resources.place_selected
import dev.kevin.kevrayon.resources.stage_0
import dev.kevin.kevrayon.resources.stage_1
import dev.kevin.kevrayon.resources.stage_2
import dev.kevin.kevrayon.resources.stage_3
import dev.kevin.kevrayon.resources.stage_4
import dev.kevin.kevrayon.resources.stage_5
import dev.kevin.kevrayon.resources.win_title_0
import dev.kevin.kevrayon.resources.win_title_1
import dev.kevin.kevrayon.resources.win_title_2
import dev.kevin.kevrayon.resources.win_title_3
import dev.kevin.kevrayon.resources.win_title_4
import dev.kevin.kevrayon.resources.win_title_5
import dev.kevin.kevrayon.resources.win_title_6
import dev.kevin.kevrayon.resources.win_title_7
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Nom d'une marchandise (la couleur n'est jamais seule : silhouette à l'écran, nom à l'oral). */
val Good.label: StringResource
    get() =
        when (this) {
            Good.MANGUE -> Res.string.good_mangue
            Good.ANANAS -> Res.string.good_ananas
            Good.PIMENT -> Res.string.good_piment
            Good.COCO -> Res.string.good_coco
            Good.BISSAP -> Res.string.good_bissap
            Good.PAGNE -> Res.string.good_pagne
            Good.CALEBASSE -> Res.string.good_calebasse
            Good.POISSON -> Res.string.good_poisson
            Good.AVOCAT -> Res.string.good_avocat
        }

/** « Mangue » ou « Place libre », pour les lecteurs d'écran. */
@Composable
fun placeLabel(good: Good?): String = stringResource(good?.label ?: Res.string.place_empty)

/** État d'une place annoncé par les lecteurs d'écran, ou `null`. */
@Composable
fun placeStatus(
    locked: Boolean,
    selected: Boolean,
): String? =
    when {
        locked -> stringResource(Res.string.place_locked)
        selected -> stringResource(Res.string.place_selected)
        else -> null
    }

/** Nom d'un marché de la route. */
fun stageName(stage: Int): StringResource =
    when (stage) {
        0 -> Res.string.stage_0
        1 -> Res.string.stage_1
        2 -> Res.string.stage_2
        3 -> Res.string.stage_3
        4 -> Res.string.stage_4
        else -> Res.string.stage_5
    }

/** Nom d'une nouveauté de la route. */
val Feature.label: StringResource
    get() =
        when (this) {
            Feature.LOCKS -> Res.string.feature_locks
            Feature.HIDDEN -> Res.string.feature_hidden
            Feature.DEEP -> Res.string.feature_deep
        }

/** Titres de victoire : ils tournent d'un niveau à l'autre. */
fun victoryTitle(index: Int): StringResource =
    when (index) {
        0 -> Res.string.win_title_0
        1 -> Res.string.win_title_1
        2 -> Res.string.win_title_2
        3 -> Res.string.win_title_3
        4 -> Res.string.win_title_4
        5 -> Res.string.win_title_5
        6 -> Res.string.win_title_6
        else -> Res.string.win_title_7
    }
