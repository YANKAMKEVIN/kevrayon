package dev.kevin.kevrayon.ui.etal

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.kevin.kevrayon.ui.theme.Dimens
import dev.kevin.kevrayon.ui.theme.EtalColors
import dev.kevin.kevrayon.ui.theme.RayonTheme
import dev.kevin.kevrayon.ui.theme.Spacing
import dev.kevin.kit.ui.skin.ButtonRank
import dev.kevin.kit.ui.skin.ButtonSpec

/**
 * Le bouton du jeu : une pancarte de prix découpée dans du carton, pointe à gauche percée d'un œillet,
 * écrite au marqueur. L'action est en carton jaune fluo ; les autres sont des étiquettes blanches.
 * L'ombre est dure et décalée : sous le doigt, la pancarte s'y écrase. Au clavier, un second trait de
 * marqueur rouge l'entoure. Le bouton discret n'est qu'un mot souligné, écrit en blanc sur l'étal.
 */
@Composable
fun Pancarte(
    spec: ButtonSpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val lift by animateFloatAsState(if (pressed) 0f else 1f, tween(PRESS_MS))
    val primary = spec.rank == ButtonRank.PRIMARY
    val shadow = if (primary) SHADOW_PRIMARY else SHADOW
    val base =
        modifier
            .graphicsLayer {
                val sink = (1f - lift) * shadow.toPx()
                translationX = sink
                translationY = sink
                alpha = if (spec.enabled) 1f else DISABLED_ALPHA
            }.clickable(interactionSource = interaction, indication = null, enabled = spec.enabled, role = Role.Button, onClick = onClick)
    if (spec.rank == ButtonRank.GHOST) {
        Box(base.defaultMinSize(minHeight = Dimens.buttonHeightSmall).padding(horizontal = Spacing.l), Alignment.Center) {
            Text(
                spec.text,
                style =
                    RayonTheme.type.heading.copy(
                        color = if (focused) EtalColors.Fluo else EtalColors.White,
                        textDecoration = TextDecoration.Underline,
                    ),
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
        return
    }
    val point = if (primary) POINT else POINT_SMALL
    val shape = remember(primary) { PriceTagShape(if (primary) PRIMARY_SEED else SECONDARY_SEED, point = point) }
    Box(
        base
            .carton(shape, if (primary) EtalColors.Fluo else EtalColors.Ticket, shadow = shadow, lift = { lift })
            .drawWithContent {
                drawContent()
                val rtl = layoutDirection == LayoutDirection.Rtl
                val hole = Offset(if (rtl) size.width - point.toPx() * EYELET_AT else point.toPx() * EYELET_AT, size.height / 2)
                drawCircle(EtalColors.Marker, EYELET.toPx() * RING, hole)
                drawCircle(EtalColors.GreenDeep, EYELET.toPx(), hole)
                if (focused) {
                    val ring = shape.createOutline(size, layoutDirection, this)
                    drawOutline(ring, EtalColors.Promo, style = Stroke(FOCUS.toPx()))
                }
            }.defaultMinSize(minHeight = if (primary) Dimens.buttonHeight else Dimens.buttonHeightSmall)
            .padding(start = point + Spacing.s, end = Spacing.l, top = Spacing.xs, bottom = Spacing.xs),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            val size = if (primary) RayonTheme.type.button.fontSize else SMALL_TEXT
            BasicText(
                spec.text,
                style = RayonTheme.type.button.copy(color = EtalColors.Marker, textAlign = TextAlign.Center, fontSize = size),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(MIN_TEXT, size, 1.sp),
            )
            spec.caption?.let {
                Text(it, style = RayonTheme.type.bodyStrong, textAlign = TextAlign.Center, maxLines = 1)
            }
        }
    }
}

private const val PRESS_MS = 90
private const val DISABLED_ALPHA = 0.5f
private const val PRIMARY_SEED = 11
private const val SECONDARY_SEED = 5
private const val EYELET_AT = 0.62f
private const val RING = 1.6f
private val SHADOW_PRIMARY = 6.dp
private val SHADOW = 4.dp
private val POINT = 26.dp
private val POINT_SMALL = 18.dp
private val EYELET = 4.dp
private val FOCUS = 3.dp
private val MIN_TEXT = 12.sp
private val SMALL_TEXT = 19.sp
