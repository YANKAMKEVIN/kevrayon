package dev.kevin.kevrayon.ui.etal

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.kevin.kevrayon.ui.theme.Dimens
import dev.kevin.kevrayon.ui.theme.EtalColors
import dev.kevin.kit.ui.skin.IconSpec

/**
 * Le bouton à icône : une petite étiquette blanche découpée, l'icône tracée au marqueur, l'ombre dure
 * décalée. Sous le doigt elle s'écrase dans son ombre ; au clavier, son bord passe au rouge promo.
 */
@Composable
fun Etiquette(
    spec: IconSpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val lift by animateFloatAsState(if (pressed) 0f else 1f, tween(PRESS_MS))
    val shape = remember(spec.label) { CutShape(spec.label.hashCode(), WOBBLE) }
    Box(
        modifier
            .size(spec.size)
            .graphicsLayer {
                val sink = (1f - lift) * SHADOW.toPx()
                translationX = sink
                translationY = sink
                alpha = if (spec.enabled) 1f else DISABLED_ALPHA
            }.clickable(interactionSource = interaction, indication = null, enabled = spec.enabled, role = Role.Button, onClick = onClick)
            .carton(shape, EtalColors.Ticket, shadow = SHADOW, ink = if (focused) EtalColors.Promo else EtalColors.Marker, lift = { lift }),
        contentAlignment = Alignment.Center,
    ) {
        Icon(spec.icon, contentDescription = spec.label, tint = EtalColors.Marker, modifier = Modifier.size(Dimens.icon))
    }
}

private const val PRESS_MS = 90
private const val DISABLED_ALPHA = 0.45f
private val SHADOW = 3.dp
private val WOBBLE = 2.5.dp
