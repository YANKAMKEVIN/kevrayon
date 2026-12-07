package dev.kevin.kevrayon.ui.game

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import dev.kevin.kevrayon.domain.campaign.Lesson
import dev.kevin.kevrayon.domain.model.Blocker
import dev.kevin.kevrayon.domain.session.Hint
import dev.kevin.kevrayon.domain.session.HintReason
import dev.kevin.kevrayon.game.GameUiState
import dev.kevin.kevrayon.resources.Res
import dev.kevin.kevrayon.resources.blocked_locked
import dev.kevin.kevrayon.resources.dead_end
import dev.kevin.kevrayon.resources.hint_completes
import dev.kevin.kevrayon.resources.hint_none
import dev.kevin.kevrayon.resources.hint_pairs
import dev.kevin.kevrayon.resources.hint_reveals
import dev.kevin.kevrayon.resources.hint_room
import dev.kevin.kevrayon.resources.lesson_depth
import dev.kevin.kevrayon.resources.lesson_sort
import dev.kevin.kevrayon.resources.lesson_tap
import dev.kevin.kevrayon.resources.lesson_undo
import dev.kevin.kevrayon.resources.room_last
import dev.kevin.kevrayon.resources.upcoming
import dev.kevin.kevrayon.ui.components.RayonIcons
import dev.kevin.kevrayon.ui.text.label
import dev.kevin.kevrayon.ui.theme.Dimens
import dev.kevin.kevrayon.ui.theme.Spacing
import dev.kevin.kit.ui.skin.LocalGameSkin
import dev.kevin.kit.ui.skin.NoticeTone
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private class Message(
    val text: String,
    val tone: NoticeTone,
    val icon: ImageVector?,
)

/**
 * Bandeau de conseil, de hauteur fixe : une seule phrase à la fois, la plus utile sur le moment
 * (pourquoi c'est bloqué, l'indice demandé, l'impasse, la leçon du niveau, la nouveauté qui approche).
 */
@Composable
fun MessageStrip(
    state: GameUiState,
    modifier: Modifier = Modifier,
) {
    val message = messageFor(state)
    Box(
        modifier.fillMaxWidth().height(Dimens.messageStrip).padding(horizontal = Spacing.m, vertical = Spacing.xxs),
        contentAlignment = Alignment.Center,
    ) {
        if (message != null) {
            LocalGameSkin.current.Notice(
                message.text,
                message.tone,
                message.icon,
                Modifier.testTag("conseil").semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

@Composable
private fun messageFor(state: GameUiState): Message? {
    val blocked = state.blocked
    val hint = state.hint
    val lesson = state.lesson
    val upcoming = state.upcoming
    return when {
        blocked != null -> {
            val missing = (blocked.by as Blocker.Locked).missing
            Message(pluralStringResource(Res.plurals.blocked_locked, missing, missing), NoticeTone.WARNING, RayonIcons.Lock)
        }
        hint is Hint.Play -> Message(hintText(hint), NoticeTone.ADVICE, RayonIcons.Hint)
        hint == Hint.Undo || state.deadEnd -> Message(stringResource(Res.string.dead_end), NoticeTone.WARNING, RayonIcons.Undo)
        hint == Hint.None -> Message(stringResource(Res.string.hint_none), NoticeTone.ADVICE, RayonIcons.Hint)
        lesson != null -> Message(stringResource(lesson.text), NoticeTone.ADVICE, null)
        state.game.freePlaces == 1 -> Message(stringResource(Res.string.room_last), NoticeTone.WARNING, null)
        upcoming != null ->
            Message(stringResource(Res.string.upcoming, upcoming.level, stringResource(upcoming.label)), NoticeTone.INFO, RayonIcons.Lock)
        else -> null
    }
}

/** L'indice dit pourquoi ce geste : c'est ce qui apprend à jouer. */
@Composable
private fun hintText(hint: Hint.Play): String {
    val good = stringResource(hint.good.label)
    return when (hint.reason) {
        HintReason.COMPLETES -> stringResource(Res.string.hint_completes, good)
        HintReason.REVEALS -> stringResource(Res.string.hint_reveals, good)
        HintReason.PAIRS -> stringResource(Res.string.hint_pairs, good)
        HintReason.MAKES_ROOM -> stringResource(Res.string.hint_room, good)
    }
}

private val Lesson.text: StringResource
    get() =
        when (this) {
            Lesson.TAP -> Res.string.lesson_tap
            Lesson.SORT -> Res.string.lesson_sort
            Lesson.DEPTH -> Res.string.lesson_depth
            Lesson.UNDO -> Res.string.lesson_undo
        }
