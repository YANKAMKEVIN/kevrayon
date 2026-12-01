package dev.kevin.kevrayon.ui.game

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import dev.kevin.kevrayon.domain.campaign.Campaign
import dev.kevin.kevrayon.domain.model.Status
import dev.kevin.kevrayon.game.GameEvent
import dev.kevin.kevrayon.game.GameMode
import dev.kevin.kevrayon.game.GameUiState
import dev.kevin.kevrayon.game.Overlay
import dev.kevin.kevrayon.resources.Res
import dev.kevin.kevrayon.resources.game_beyond
import dev.kevin.kevrayon.resources.game_daily
import dev.kevin.kevrayon.resources.game_hard
import dev.kevin.kevrayon.resources.game_level
import dev.kevin.kevrayon.resources.game_pause
import dev.kevin.kevrayon.resources.game_remaining
import dev.kevin.kevrayon.resources.tool_hint
import dev.kevin.kevrayon.resources.tool_restart
import dev.kevin.kevrayon.resources.tool_undo
import dev.kevin.kevrayon.ui.components.RayonIcons
import dev.kevin.kevrayon.ui.components.RoundIconButton
import dev.kevin.kevrayon.ui.components.pulse
import dev.kevin.kevrayon.ui.text.stageName
import dev.kevin.kevrayon.ui.theme.Dimens
import dev.kevin.kevrayon.ui.theme.RayonColors
import dev.kevin.kevrayon.ui.theme.RayonTheme
import dev.kevin.kevrayon.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Barre du haut : pause à gauche, niveau au centre, paniers à remplir à droite. Le compteur
 * [remaining] avance quand le trio y arrive en vol, et ses chiffres défilent.
 */
@Composable
fun GameTopBar(
    state: GameUiState,
    remaining: Int,
    onEvent: (GameEvent) -> Unit,
) {
    val remainingLabel = pluralStringResource(Res.plurals.game_remaining, remaining, remaining)
    Box(Modifier.fillMaxWidth().height(Dimens.topBar).padding(horizontal = Spacing.m)) {
        RoundIconButton(
            RayonIcons.Pause,
            stringResource(Res.string.game_pause),
            { onEvent(GameEvent.PauseClicked) },
            Modifier.align(Alignment.CenterStart).testTag("pause"),
        )
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            when (val mode = state.mode) {
                is GameMode.Route -> {
                    Text(
                        stringResource(Res.string.game_level, mode.number),
                        style = RayonTheme.type.heading,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        if (Campaign.isHard(mode.number)) {
                            stringResource(Res.string.game_hard)
                        } else if (mode.number > Campaign.LEVELS) {
                            stringResource(Res.string.game_beyond)
                        } else {
                            stringResource(stageName(Campaign.stage(mode.number)))
                        },
                        style = RayonTheme.type.label,
                    )
                }
                is GameMode.Daily ->
                    Text(
                        stringResource(Res.string.game_daily),
                        style = RayonTheme.type.heading,
                        modifier = Modifier.semantics { heading() },
                    )
            }
        }
        Row(
            Modifier
                .align(Alignment.CenterEnd)
                .clip(CircleShape)
                .background(RayonColors.Paper)
                .padding(horizontal = Spacing.m, vertical = Spacing.xs)
                .testTag("paniers")
                .clearAndSetSemantics { contentDescription = remainingLabel },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Icon(RayonIcons.Basket, contentDescription = null, tint = RayonColors.Ink, modifier = Modifier.size(Dimens.icon))
            AnimatedContent(
                targetState = remaining,
                transitionSpec = { (slideInVertically { -it } + fadeIn()) togetherWith (slideOutVertically { it } + fadeOut()) },
                label = "paniers",
            ) { n -> Text("$n", style = RayonTheme.type.number) }
        }
    }
}

/** Les trois outils, gratuits et sans limite : annuler, indice, recommencer. */
@Composable
fun GameToolBar(
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
) {
    val playing = state.game.status == Status.PLAYING && state.overlay == Overlay.None
    Row(
        Modifier.fillMaxWidth().height(Dimens.toolBar).padding(horizontal = Spacing.l),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tool(
            RayonIcons.Undo,
            stringResource(Res.string.tool_undo),
            "annuler",
            enabled = state.canUndo,
            urgent = state.deadEnd && state.canUndo,
        ) { onEvent(GameEvent.UndoClicked) }
        Tool(RayonIcons.Hint, stringResource(Res.string.tool_hint), "indice", enabled = playing) { onEvent(GameEvent.HintClicked) }
        Tool(RayonIcons.Restart, stringResource(Res.string.tool_restart), "recommencer", enabled = state.canUndo) {
            onEvent(GameEvent.RestartClicked)
        }
    }
}

/** Un outil : bouton rond et son nom dessous. [urgent] le fait battre en jaune (impasse : il faut annuler). */
@Composable
private fun Tool(
    icon: ImageVector,
    label: String,
    tag: String,
    enabled: Boolean,
    urgent: Boolean = false,
    onClick: () -> Unit,
) {
    val beat by pulse(urgent)
    Column(
        Modifier.widthIn(min = Dimens.toolWidth),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
    ) {
        RoundIconButton(
            icon = icon,
            contentDescription = label,
            onClick = onClick,
            enabled = enabled,
            size = Dimens.toolButton,
            background = if (urgent) RayonColors.Sun else RayonColors.Paper,
            modifier =
                Modifier.testTag(tag).graphicsLayer {
                    scaleX = 1f + beat * URGENT_GROW
                    scaleY = 1f + beat * URGENT_GROW
                },
        )
        Text(
            label,
            style = RayonTheme.type.label.copy(color = if (enabled) RayonColors.Ink else RayonColors.InkSoft),
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

private const val URGENT_GROW = 0.12f
