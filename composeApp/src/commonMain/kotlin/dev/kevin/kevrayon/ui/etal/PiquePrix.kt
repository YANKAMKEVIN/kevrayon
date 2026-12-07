package dev.kevin.kevrayon.ui.etal

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.kevin.kevrayon.ui.theme.EtalColors
import dev.kevin.kevrayon.ui.theme.RayonTheme
import dev.kevin.kevrayon.ui.theme.Spacing

/**
 * Un outil de la partie (annuler, indice, recommencer) : une fiche de prix piquée sur une tige plantée
 * dans la cagette, l'icône et le nom écrits au marqueur (pâlis quand l'outil ne sert pas
 * encore). [urgent] la passe au jaune fluo et la fait
 * battre ([beat], lu au dessin). Sous le doigt, la fiche s'enfonce sur sa tige. [modifier] porte sur la fiche.
 */
@Composable
fun PiquePrix(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    urgent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    seed: Int = 0,
    beat: () -> Float = { 0f },
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val sink by animateFloatAsState(if (pressed) 1f else 0f, tween(PRESS_MS))
    val shape = remember(seed) { CutShape(seed, WOBBLE) }
    Column(
        Modifier
            .drawBehind {
                val w = STICK.toPx()
                drawRect(EtalColors.SlatGap, Offset(size.width / 2 - w / 2, size.height / 2), Size(w, size.height / 2))
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier
                .widthIn(min = CARD_WIDTH)
                .graphicsLayer {
                    translationY = sink * SINK.toPx()
                    val grow = 1f + beat() * URGENT_GROW
                    scaleX = grow
                    scaleY = grow
                }.clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
                .semantics { contentDescription = label }
                .carton(
                    shape,
                    if (urgent) EtalColors.Fluo else EtalColors.Ticket,
                    shadow = SHADOW,
                    ink = if (focused) EtalColors.Promo else EtalColors.Marker,
                    lift = { 1f - sink },
                ).padding(horizontal = Spacing.s, vertical = Spacing.xs),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
        ) {
            val ink = if (enabled) EtalColors.Marker else EtalColors.Marker.copy(alpha = DISABLED_ALPHA)
            Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(ICON))
            Text(
                label,
                style = RayonTheme.type.label.copy(color = ink),
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
        Spacer(Modifier.width(STICK).height(STICK_SHOWN))
    }
}

private const val PRESS_MS = 90
private const val DISABLED_ALPHA = 0.5f
private const val URGENT_GROW = 0.1f
private val CARD_WIDTH = 76.dp
private val ICON = 24.dp
private val STICK = 4.dp
private val STICK_SHOWN = 34.dp
private val SINK = 4.dp
private val SHADOW = 3.dp
private val WOBBLE = 2.dp
