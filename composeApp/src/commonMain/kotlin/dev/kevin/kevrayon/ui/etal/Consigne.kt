package dev.kevin.kevrayon.ui.etal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.kevin.kevrayon.ui.theme.EtalColors
import dev.kevin.kevrayon.ui.theme.RayonTheme
import dev.kevin.kevrayon.ui.theme.Spacing
import dev.kevin.kit.ui.skin.NoticeTone

/**
 * La consigne : un carton kraft scotché sur l'étal, écrit au marqueur. Son ton se lit à l'icône et à la
 * bande de couleur du bord (blanc pour l'info, fluo pour le conseil, rouge promo pour l'alerte).
 */
@Composable
fun Consigne(
    text: String,
    tone: NoticeTone,
    icon: ImageVector?,
    modifier: Modifier = Modifier,
) {
    val shape = remember { CutShape(CONSIGNE_SEED, WOBBLE) }
    val band = tone.band
    Row(
        modifier
            .carton(shape, EtalColors.Kraft, shadow = SHADOW)
            .drawWithContent {
                val w = BAND.toPx()
                val inset = BAND_INSET.toPx()
                drawRect(band, Offset(inset, inset), Size(w, size.height - inset * 2))
                drawContent()
                drawTape(Offset(size.width - TAPE_FROM_END.toPx(), 0f), tilt = TAPE_TILT)
            }.padding(start = BAND + Spacing.m, end = Spacing.m, top = Spacing.xs, bottom = Spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = EtalColors.Marker, modifier = Modifier.size(ICON))
        }
        Text(text, style = RayonTheme.type.bodyStrong, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

private val NoticeTone.band: Color
    get() =
        when (this) {
            NoticeTone.INFO -> EtalColors.Ticket
            NoticeTone.ADVICE -> EtalColors.Fluo
            NoticeTone.WARNING -> EtalColors.Promo
        }

private const val CONSIGNE_SEED = 3
private const val TAPE_TILT = 8f
private val WOBBLE = 2.dp
private val SHADOW = 3.dp
private val BAND = 8.dp
private val BAND_INSET = 3.dp
private val ICON = 22.dp
private val TAPE_FROM_END = 40.dp
