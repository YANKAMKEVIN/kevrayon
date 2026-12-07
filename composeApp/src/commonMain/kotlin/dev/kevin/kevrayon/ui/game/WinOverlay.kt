package dev.kevin.kevrayon.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.min
import dev.kevin.kevrayon.domain.campaign.Campaign
import dev.kevin.kevrayon.game.GameEvent
import dev.kevin.kevrayon.game.GameMode
import dev.kevin.kevrayon.game.Overlay
import dev.kevin.kevrayon.resources.Res
import dev.kevin.kevrayon.resources.chest_in
import dev.kevin.kevrayon.resources.game_level
import dev.kevin.kevrayon.resources.pause_home
import dev.kevin.kevrayon.resources.stars
import dev.kevin.kevrayon.resources.streak
import dev.kevin.kevrayon.resources.win_chest_open
import dev.kevin.kevrayon.resources.win_continue
import dev.kevin.kevrayon.resources.win_moves
import dev.kevin.kevrayon.resources.win_praise_1
import dev.kevin.kevrayon.resources.win_praise_2
import dev.kevin.kevrayon.resources.win_praise_3
import dev.kevin.kevrayon.resources.win_unlock
import dev.kevin.kevrayon.ui.components.AppButton
import dev.kevin.kevrayon.ui.components.ButtonStyle
import dev.kevin.kevrayon.ui.components.LocalAnimated
import dev.kevin.kevrayon.ui.components.MAX_STARS
import dev.kevin.kevrayon.ui.components.Mascot
import dev.kevin.kevrayon.ui.components.Mood
import dev.kevin.kevrayon.ui.components.ProgressPill
import dev.kevin.kevrayon.ui.components.RayonIcons
import dev.kevin.kevrayon.ui.components.isLowLandscape
import dev.kevin.kevrayon.ui.etal.Ticket
import dev.kevin.kevrayon.ui.etal.TicketRule
import dev.kevin.kevrayon.ui.text.label
import dev.kevin.kevrayon.ui.text.stageName
import dev.kevin.kevrayon.ui.text.victoryTitle
import dev.kevin.kevrayon.ui.theme.Dimens
import dev.kevin.kevrayon.ui.theme.EtalColors
import dev.kevin.kevrayon.ui.theme.RayonTheme
import dev.kevin.kevrayon.ui.theme.Spacing
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Victoire. Le bouton « niveau suivant » est là tout de suite, sous le pouce : la fête (titre, le commis,
 * étoiles qui tombent une à une, confettis) se joue autour sans jamais faire attendre. Le bilan sort
 * comme un ticket de caisse. Téléphone couché : la fête à gauche, le ticket et la suite à droite.
 */
@Composable
fun WinOverlay(
    overlay: Overlay.Won,
    mode: GameMode,
    onEvent: (GameEvent) -> Unit,
    onStar: (Int) -> Unit,
    onChest: () -> Unit,
) {
    val animated = LocalAnimated.current
    var shown by remember { mutableIntStateOf(if (animated) 0 else overlay.stars) }
    LaunchedEffect(Unit) {
        if (animated) {
            repeat(overlay.stars) { i ->
                delay(STAGGER_MS)
                shown = i + 1
                onStar(i)
            }
            delay(STAGGER_MS)
        }
        if (overlay.chest >= 0) onChest()
    }
    Scrim(Modifier.testTag("victoire")) {
        if (animated) Confetti(Modifier.fillMaxSize())
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val screen = maxHeight
            if (isLowLandscape(maxWidth, maxHeight)) {
                Row(
                    Modifier.fillMaxSize().padding(Spacing.l),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.l),
                ) {
                    Column(
                        Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.s),
                    ) {
                        Title(overlay)
                        Stars(overlay.stars, shown)
                        Mascot(WIN_MOODS[overlay.title % WIN_MOODS.size], Modifier.size(min(Dimens.mascot, screen * LANDSCAPE_MASCOT)))
                    }
                    Column(
                        Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.m),
                    ) {
                        Ticket(Modifier.widthIn(max = Dimens.menuMaxWidth).fillMaxWidth()) { Rewards(overlay) }
                        NextButtons(mode, onEvent)
                    }
                }
                return@BoxWithConstraints
            }
            val buttonTop = screen * BUTTON_AT
            Column(
                Modifier
                    .fillMaxWidth()
                    .height(buttonTop)
                    .padding(horizontal = Spacing.l)
                    .padding(top = Spacing.l),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.CenterVertically),
            ) {
                Title(overlay)
                Mascot(WIN_MOODS[overlay.title % WIN_MOODS.size], Modifier.size(min(Dimens.mascot, screen * MASCOT_SHARE)))
                Stars(overlay.stars, shown)
                Ticket(Modifier.widthIn(max = Dimens.menuMaxWidth).fillMaxWidth()) { Rewards(overlay) }
            }
            Column(Modifier.align(Alignment.TopCenter).offset(y = buttonTop)) { NextButtons(mode, onEvent) }
        }
    }
}

/** Le titre d'émotion, écrit en grand au marqueur jaune fluo sur le voile. */
@Composable
private fun Title(overlay: Overlay.Won) {
    Text(
        stringResource(victoryTitle(overlay.title)),
        style = RayonTheme.type.display.copy(color = EtalColors.Fluo),
        textAlign = TextAlign.Center,
        modifier = Modifier.semantics { heading() },
    )
}

/** Le niveau suivant, pancarte fluo sous le pouce, et le retour à l'accueil en mot souligné. */
@Composable
private fun NextButtons(
    mode: GameMode,
    onEvent: (GameEvent) -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        AppButton(
            when (mode) {
                is GameMode.Route -> stringResource(Res.string.game_level, mode.number + 1)
                is GameMode.Daily -> stringResource(Res.string.win_continue)
            },
            { onEvent(GameEvent.NextClicked) },
            Modifier.widthIn(min = Dimens.buttonMinWidth).testTag("suivant"),
            ButtonStyle.PRIMARY,
        )
        if (mode is GameMode.Route) {
            AppButton(
                stringResource(Res.string.pause_home),
                { onEvent(GameEvent.HomeClicked) },
                Modifier.testTag("victoire-accueil"),
                ButtonStyle.GHOST,
                small = true,
            )
        }
    }
}

/** Les étoiles gagnées tombent une à une, avec un rebond ; les autres restent creuses. */
@Composable
private fun Stars(
    earned: Int,
    shown: Int,
) {
    val label = pluralStringResource(Res.plurals.stars, earned, earned)
    Row(Modifier.semantics { contentDescription = label }, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        repeat(MAX_STARS) { i ->
            val lit = i < shown
            val scale = remember { Animatable(1f) }
            LaunchedEffect(lit) {
                if (lit) {
                    scale.snapTo(POP_FROM)
                    scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
                }
            }
            Icon(
                RayonIcons.Star,
                contentDescription = null,
                tint = if (lit) EtalColors.Fluo else EtalColors.White.copy(alpha = EMPTY_STAR),
                modifier =
                    Modifier.size(starSize(i)).graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    },
            )
        }
    }
}

private fun starSize(index: Int): Dp = if (index == 1) Dimens.starBig else Dimens.starBig * SIDE_STAR

/** Ce que la victoire rapporte : la phrase sur la performance, puis la prochaine récompense, toujours visible. */
@Composable
private fun Rewards(overlay: Overlay.Won) {
    Text(
        stringResource(
            when (overlay.stars) {
                MAX_STARS -> Res.string.win_praise_3
                2 -> Res.string.win_praise_2
                else -> Res.string.win_praise_1
            },
        ),
        style = RayonTheme.type.bodyStrong,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    if (overlay.moves > 0) {
        Text(
            pluralStringResource(Res.plurals.win_moves, overlay.moves, overlay.moves),
            style = RayonTheme.type.body,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    TicketRule()
    when {
        overlay.chest >= 0 ->
            Text(
                stringResource(Res.string.win_chest_open, stringResource(stageName(overlay.chest))),
                style = RayonTheme.type.body,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().testTag("coffre"),
            )
        overlay.toChest > 0 -> {
            ProgressPill((Campaign.STAGE - overlay.toChest) / Campaign.STAGE.toFloat(), Modifier.fillMaxWidth())
            Text(
                pluralStringResource(Res.plurals.chest_in, overlay.toChest, overlay.toChest),
                style = RayonTheme.type.label,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    overlay.unlocks?.let {
        Text(
            stringResource(Res.string.win_unlock, stringResource(it.label)),
            style = RayonTheme.type.body,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (overlay.streak > 0) {
        Text(
            pluralStringResource(Res.plurals.streak, overlay.streak, overlay.streak),
            style = RayonTheme.type.body,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private const val STAGGER_MS = 300L
private const val BUTTON_AT = 0.73f

/** Le commis change de pose d'une victoire à l'autre. */
private val WIN_MOODS = listOf(Mood.CHEER, Mood.WINK, Mood.HAPPY)
private const val MASCOT_SHARE = 0.2f
private const val LANDSCAPE_MASCOT = 0.3f
private const val POP_FROM = 0.2f
private const val EMPTY_STAR = 0.35f
private const val SIDE_STAR = 0.8f
