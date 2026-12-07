package dev.kevin.kevrayon.ui.album

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevrayon.domain.campaign.Campaign
import dev.kevin.kevrayon.domain.model.Good
import dev.kevin.kevrayon.presentation.album.AlbumUiState
import dev.kevin.kevrayon.presentation.album.AlbumViewModel
import dev.kevin.kevrayon.presentation.album.StageCard
import dev.kevin.kevrayon.resources.Res
import dev.kevin.kevrayon.resources.album_best_streak
import dev.kevin.kevrayon.resources.album_beyond
import dev.kevin.kevrayon.resources.album_locked
import dev.kevin.kevrayon.resources.album_progress
import dev.kevin.kevrayon.resources.album_stamp_done
import dev.kevin.kevrayon.resources.album_stamp_todo
import dev.kevin.kevrayon.resources.album_title
import dev.kevin.kevrayon.resources.back
import dev.kevin.kevrayon.resources.stars
import dev.kevin.kevrayon.ui.components.MenuScaffold
import dev.kevin.kevrayon.ui.components.ProgressPill
import dev.kevin.kevrayon.ui.components.RayonIcons
import dev.kevin.kevrayon.ui.etal.Kraft
import dev.kevin.kevrayon.ui.etal.cagette
import dev.kevin.kevrayon.ui.game.drawGood
import dev.kevin.kevrayon.ui.text.stageName
import dev.kevin.kevrayon.ui.theme.Dimens
import dev.kevin.kevrayon.ui.theme.EtalColors
import dev.kevin.kevrayon.ui.theme.RayonTheme
import dev.kevin.kevrayon.ui.theme.Spacing
import dev.kevin.kevrayon.ui.theme.colors
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AlbumScreen(viewModel: AlbumViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AlbumScreenContent(state, viewModel::onBack)
}

/** Le carnet du marché : une cagette par marché, rangée sur son étagère, tamponnée quand ses dix niveaux sont gagnés. */
@Composable
fun AlbumScreenContent(
    state: AlbumUiState,
    onBack: () -> Unit,
) {
    MenuScaffold(stringResource(Res.string.album_title), stringResource(Res.string.back), onBack, "ecran-carnet") {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Text(
                pluralStringResource(Res.plurals.stars, state.stars, state.stars) + " · " +
                    pluralStringResource(Res.plurals.album_best_streak, state.bestStreak, state.bestStreak),
                style = RayonTheme.type.bodyStrong.copy(color = EtalColors.White),
            )
            state.stages.forEach { Stage(it) }
            if (state.beyond > 0) {
                Text(
                    pluralStringResource(Res.plurals.album_beyond, state.beyond, state.beyond),
                    style = RayonTheme.type.body.copy(color = EtalColors.White),
                )
            }
        }
    }
}

/**
 * Un marché : une cagette posée sur son étagère, son étiquette blanche agrafée dessus (nom, avancée,
 * étoiles). Le marché en cours a une étiquette fluo ; un marché encore fermé est une cagette vide.
 */
@Composable
private fun Stage(card: StageCard) {
    val reached = card.won > 0 || card.current
    Row(
        Modifier
            .fillMaxWidth()
            .cagette(empty = !reached)
            .padding(start = Spacing.m, end = Spacing.m, top = Spacing.m, bottom = Spacing.m + SHELF)
            .testTag("marche-${card.index}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Stamp(card)
        Kraft(Modifier.weight(1f), seed = card.index, face = if (card.current) EtalColors.Fluo else EtalColors.Ticket) {
            Text(stringResource(stageName(card.index)), style = RayonTheme.type.heading)
            if (reached) {
                ProgressPill(card.won / Campaign.STAGE.toFloat(), Modifier.fillMaxWidth())
                Text(
                    stringResource(Res.string.album_progress, card.won, Campaign.STAGE) + " · " +
                        pluralStringResource(Res.plurals.stars, card.stars, card.stars),
                    style = RayonTheme.type.label,
                )
            } else {
                Text(stringResource(Res.string.album_locked, card.index * Campaign.STAGE + 1), style = RayonTheme.type.label)
            }
        }
    }
}

/** Le tampon du marché : à l'encre de sa couleur une fois gagné, en creux sinon. */
@Composable
private fun Stamp(card: StageCard) {
    val good = Good.entries[card.index % Good.entries.size]
    val label = stringResource(if (card.stamped) Res.string.album_stamp_done else Res.string.album_stamp_todo)
    Box(
        Modifier
            .size(Dimens.stamp)
            .background(EtalColors.Ticket, CircleShape)
            .border(Dimens.border, EtalColors.Marker, CircleShape)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        if (card.stamped) {
            Canvas(Modifier.size(Dimens.stamp).rotate(STAMP_TILT).clearAndSetSemantics {}) {
                val r = size.minDimension / 2
                val c = Offset(size.width / 2, size.height / 2)
                drawCircle(good.colors.dark, r * OUTER, c, style = Stroke(r * RING))
                drawCircle(good.colors.dark, r * INNER, c, style = Stroke(r * THIN))
                drawGood(good, c, r * GOOD_SIZE)
            }
        } else {
            Icon(RayonIcons.Lock, contentDescription = null, tint = EtalColors.Marker, modifier = Modifier.size(Dimens.icon))
        }
    }
}

private const val STAMP_TILT = -12f
private val SHELF = 8.dp
private const val OUTER = 0.9f
private const val INNER = 0.72f
private const val RING = 0.1f
private const val THIN = 0.04f
private const val GOOD_SIZE = 1.1f
