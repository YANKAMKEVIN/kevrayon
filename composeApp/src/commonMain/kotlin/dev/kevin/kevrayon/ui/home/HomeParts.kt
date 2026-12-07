package dev.kevin.kevrayon.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kevin.kevrayon.domain.campaign.Campaign
import dev.kevin.kevrayon.presentation.home.HomeEvent
import dev.kevin.kevrayon.presentation.home.HomeUiState
import dev.kevin.kevrayon.presentation.home.HomeViewModel
import dev.kevin.kevrayon.resources.Res
import dev.kevin.kevrayon.resources.chest_in
import dev.kevin.kevrayon.resources.game_beyond
import dev.kevin.kevrayon.resources.game_daily
import dev.kevin.kevrayon.resources.game_level
import dev.kevin.kevrayon.resources.home_daily_done
import dev.kevin.kevrayon.resources.home_daily_locked
import dev.kevin.kevrayon.resources.home_daily_pitch
import dev.kevin.kevrayon.resources.home_play
import dev.kevin.kevrayon.resources.home_resume
import dev.kevin.kevrayon.resources.streak
import dev.kevin.kevrayon.ui.components.AppButton
import dev.kevin.kevrayon.ui.components.ButtonStyle
import dev.kevin.kevrayon.ui.components.Mascot
import dev.kevin.kevrayon.ui.components.Mood
import dev.kevin.kevrayon.ui.components.Panel
import dev.kevin.kevrayon.ui.components.ProgressPill
import dev.kevin.kevrayon.ui.components.RayonIcons
import dev.kevin.kevrayon.ui.components.pulse
import dev.kevin.kevrayon.ui.etal.Eclat
import dev.kevin.kevrayon.ui.etal.drawCrate
import dev.kevin.kevrayon.ui.text.stageName
import dev.kevin.kevrayon.ui.theme.Dimens
import dev.kevin.kevrayon.ui.theme.EtalColors
import dev.kevin.kevrayon.ui.theme.RayonTheme
import dev.kevin.kevrayon.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Kobo debout derrière sa cagette, qui lui cache le bas du tablier. */
@Composable
internal fun MascotOnCrate(size: Dp) {
    Box(Modifier.width(size * CRATE_WIDTH).height(size * (1f + CRATE_BELOW)), contentAlignment = Alignment.TopCenter) {
        Mascot(Mood.HAPPY, Modifier.size(size))
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(size * CRATE_HEIGHT)
                .drawBehind { drawCrate(this.size) },
        )
    }
}

/** Où en est la route, sur un carton kraft : le marché en cours et le chemin jusqu'au prochain coffre. */
@Composable
internal fun Journey(state: HomeUiState) {
    val beyond = state.level > Campaign.LEVELS
    Panel(Modifier.widthIn(max = Dimens.menuMaxWidth).fillMaxWidth()) {
        Text(
            stringResource(if (beyond) Res.string.game_beyond else stageName(state.stage)),
            style = RayonTheme.type.heading,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        if (!beyond) {
            ProgressPill((Campaign.STAGE - state.toChest) / Campaign.STAGE.toFloat(), Modifier.fillMaxWidth())
            Text(
                pluralStringResource(Res.plurals.chest_in, state.toChest, state.toChest),
                style = RayonTheme.type.label,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * La pancarte « Ranger » : le verbe du jeu en gros, le niveau lancé dessous, et l'étoile de promo rouge
 * collée sur le coin avec son numéro. Au tout premier niveau, elle bat pour montrer où toucher.
 */
@Composable
internal fun PlayButton(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
) {
    val beat by pulse(active = state.level == 1 && !state.inProgress)
    Box {
        AppButton(
            stringResource(Res.string.home_play),
            { onEvent(HomeEvent.PlayClicked) },
            Modifier
                .padding(horizontal = BURST_ROOM)
                .widthIn(min = Dimens.buttonMinWidth)
                .testTag("jouer")
                .graphicsLayer {
                    scaleX = 1f + beat * PLAY_GROW
                    scaleY = 1f + beat * PLAY_GROW
                },
            ButtonStyle.PRIMARY,
            caption = stringResource(if (state.inProgress) Res.string.home_resume else Res.string.game_level, state.level),
        )
        Eclat("${state.level}", Modifier.align(Alignment.TopEnd).offset(x = BURST_OUT, y = -BURST_UP))
    }
}

/** Le départ du jour : un casse-tête par jour, qui fait grandir une série. Fermé tant que les règles s'apprennent. */
@Composable
internal fun Daily(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
) {
    val onGround = RayonTheme.type.label.copy(color = EtalColors.White, textAlign = TextAlign.Center)
    if (!state.dailyOpen) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Icon(RayonIcons.Lock, contentDescription = null, tint = EtalColors.White, modifier = Modifier.size(Dimens.star))
            Text(stringResource(Res.string.home_daily_locked, HomeViewModel.DAILY_FROM + 1), style = onGround)
        }
        return
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        AppButton(
            stringResource(if (state.dailyDone) Res.string.home_daily_done else Res.string.game_daily),
            { onEvent(HomeEvent.DailyClicked) },
            Modifier.widthIn(min = Dimens.buttonMinWidth).testTag("jour"),
            enabled = !state.dailyDone,
            small = true,
        )
        if (state.streak > 0) {
            Text(pluralStringResource(Res.plurals.streak, state.streak, state.streak), style = onGround)
        } else {
            Text(stringResource(Res.string.home_daily_pitch), style = onGround)
        }
    }
}

private const val PLAY_GROW = 0.05f
private const val CRATE_WIDTH = 1.25f
private const val CRATE_HEIGHT = 0.42f
private const val CRATE_BELOW = 0.12f
private val BURST_ROOM = 24.dp
private val BURST_OUT = 8.dp
private val BURST_UP = 26.dp
