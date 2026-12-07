package dev.kevin.kevrayon.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.min
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevrayon.presentation.home.HomeEvent
import dev.kevin.kevrayon.presentation.home.HomeUiState
import dev.kevin.kevrayon.presentation.home.HomeViewModel
import dev.kevin.kevrayon.resources.Res
import dev.kevin.kevrayon.resources.album_title
import dev.kevin.kevrayon.resources.app_title
import dev.kevin.kevrayon.resources.settings_title
import dev.kevin.kevrayon.resources.stars
import dev.kevin.kevrayon.ui.components.RayonIcons
import dev.kevin.kevrayon.ui.components.RoundIconButton
import dev.kevin.kevrayon.ui.components.ScreenBackground
import dev.kevin.kevrayon.ui.components.isLowLandscape
import dev.kevin.kevrayon.ui.etal.PancarteTitre
import dev.kevin.kevrayon.ui.etal.PorteEtiquette
import dev.kevin.kevrayon.ui.theme.Dimens
import dev.kevin.kevrayon.ui.theme.EtalColors
import dev.kevin.kevrayon.ui.theme.RayonTheme
import dev.kevin.kevrayon.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeScreen(viewModel: HomeViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeScreenContent(state, viewModel::onEvent)
}

/**
 * L'accueil, devant l'étal : la pancarte-titre suspendue qui se balance, Kobo debout derrière sa
 * cagette, le marché en cours sur un carton kraft, puis une seule grosse pancarte de prix « Ranger »,
 * sous le pouce, avec l'étoile de promo du niveau. L'étal du jour vient en second. Téléphone couché :
 * la pancarte-titre et Kobo à gauche, de quoi jouer à droite.
 */
@Composable
fun HomeScreenContent(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
) {
    ScreenBackground(Modifier.testTag("ecran-accueil")) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            if (isLowLandscape(maxWidth, maxHeight)) {
                val screen = maxHeight
                Column(Modifier.fillMaxSize()) {
                    TopRow(state, onEvent)
                    Row(Modifier.weight(1f).fillMaxWidth().padding(horizontal = Spacing.l)) {
                        Column(
                            Modifier.weight(1f).fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.CenterVertically),
                        ) {
                            PancarteTitre(stringResource(Res.string.app_title), style = RayonTheme.type.title, hang = Spacing.m)
                            MascotOnCrate(min(Dimens.mascotBig, screen * LANDSCAPE_MASCOT))
                        }
                        Column(
                            Modifier.weight(1f).fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.CenterVertically),
                        ) {
                            Journey(state)
                            PlayButton(state, onEvent)
                            Daily(state, onEvent)
                        }
                    }
                }
                return@BoxWithConstraints
            }
            val screen = maxHeight
            val buttonTop = screen * BUTTON_AT
            Column(Modifier.fillMaxWidth().height(buttonTop), horizontalAlignment = Alignment.CenterHorizontally) {
                TopRow(state, onEvent)
                Column(
                    Modifier.weight(1f).fillMaxWidth().padding(horizontal = Spacing.l),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.CenterVertically),
                ) {
                    PancarteTitre(stringResource(Res.string.app_title))
                    MascotOnCrate(min(Dimens.mascotBig, screen * MASCOT_SHARE))
                    Journey(state)
                }
            }
            Column(
                Modifier.align(Alignment.TopCenter).offset(y = buttonTop).padding(horizontal = Spacing.l),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                PlayButton(state, onEvent)
                Daily(state, onEvent)
            }
        }
    }
}

/** Étoiles gagnées sur une étiquette à gauche ; carnet et réglages, deux étiquettes blanches, à droite. */
@Composable
private fun TopRow(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
) {
    val starsLabel = pluralStringResource(Res.plurals.stars, state.stars, state.stars)
    Row(
        Modifier.fillMaxWidth().height(Dimens.topBar).padding(horizontal = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        PorteEtiquette(Modifier.clearAndSetSemantics { contentDescription = starsLabel }, seed = STARS_SEED) {
            Icon(RayonIcons.Star, contentDescription = null, tint = EtalColors.Promo, modifier = Modifier.size(Dimens.star))
            Text("${state.stars}", style = RayonTheme.type.number)
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.End)) {
            RoundIconButton(
                RayonIcons.Album,
                stringResource(Res.string.album_title),
                { onEvent(HomeEvent.AlbumClicked) },
                Modifier.testTag("carnet"),
            )
            RoundIconButton(
                RayonIcons.Settings,
                stringResource(Res.string.settings_title),
                { onEvent(HomeEvent.SettingsClicked) },
                Modifier.testTag("reglages"),
            )
        }
    }
}

private const val BUTTON_AT = 0.73f
private const val MASCOT_SHARE = 0.2f
private const val LANDSCAPE_MASCOT = 0.34f
private const val STARS_SEED = 9
