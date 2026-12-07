package dev.kevin.kevrayon.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kevin.kevrayon.ui.theme.Dimens
import dev.kevin.kevrayon.ui.theme.EtalColors
import dev.kevin.kevrayon.ui.theme.RayonTheme
import dev.kevin.kevrayon.ui.theme.Spacing
import dev.kevin.kit.ui.skin.LocalGameSkin

/** Fond de tous les écrans : celui de l'habillage, contenu dans la zone sûre. */
@Composable
fun ScreenBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    LocalGameSkin.current.Backdrop(modifier, content)
}

/** Le support des textes hors du plateau : le panneau de l'habillage. */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    LocalGameSkin.current.Panel(modifier, content)
}

/**
 * Écran secondaire (réglages, carnet) : bouton retour, titre écrit en blanc au marqueur sur l'étal et
 * souligné d'un trait de surligneur fluo, puis le contenu centré, de largeur bornée.
 */
@Composable
fun MenuScaffold(
    title: String,
    backLabel: String,
    onBack: () -> Unit,
    tag: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    ScreenBackground(Modifier.testTag(tag)) {
        Column(Modifier.fillMaxSize().padding(horizontal = Spacing.l)) {
            Row(Modifier.fillMaxWidth().height(Dimens.topBar), verticalAlignment = Alignment.CenterVertically) {
                RoundIconButton(RayonIcons.Back, backLabel, onBack, Modifier.testTag("retour"))
                Text(
                    title,
                    style = RayonTheme.type.title.copy(color = EtalColors.White),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier =
                        Modifier
                            .padding(start = Spacing.l)
                            .drawBehind {
                                val h = UNDERLINE.toPx()
                                drawRect(EtalColors.Fluo, Offset(0f, size.height), Size(size.width, h))
                            }.semantics { heading() },
                )
            }
            Column(
                Modifier
                    .widthIn(max = Dimens.contentMaxWidth)
                    .fillMaxWidth()
                    .padding(top = Spacing.s)
                    .align(Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
                content = content,
            )
        }
    }
}

/** Rangée d'étoiles : [count] pleines sur [of]. La couleur n'est pas seule à parler : les vides sont creuses. */
@Composable
fun StarRow(
    count: Int,
    modifier: Modifier = Modifier,
    of: Int = MAX_STARS,
    size: Dp = Dimens.star,
) {
    Row(modifier.clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
        repeat(of) { i ->
            Icon(
                RayonIcons.Star,
                contentDescription = null,
                tint = if (i < count) EtalColors.Promo else EtalColors.Marker.copy(alpha = EMPTY_STAR),
                modifier = Modifier.size(size),
            )
        }
    }
}

/** Jauge de progression (vers le prochain coffre) : celle de l'habillage. */
@Composable
fun ProgressPill(
    fraction: Float,
    modifier: Modifier = Modifier,
) {
    LocalGameSkin.current.Gauge(fraction, modifier)
}

const val MAX_STARS = 3
private const val EMPTY_STAR = 0.3f
private val UNDERLINE = 5.dp
