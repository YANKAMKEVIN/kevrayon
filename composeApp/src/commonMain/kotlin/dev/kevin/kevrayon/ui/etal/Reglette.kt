package dev.kevin.kevrayon.ui.etal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.kevin.kevrayon.ui.theme.EtalColors
import dev.kevin.kevrayon.ui.theme.Spacing

/**
 * La réglette porte-étiquettes d'un rayon : une bande de plastique clair en travers de l'écran, avec sa
 * lèvre et son ombre, sur laquelle le HUD clipse ses étiquettes (pause, niveau, paniers).
 */
fun Modifier.reglette(): Modifier =
    drawBehind {
        val top = size.height * RAIL_TOP
        val height = size.height * RAIL_HEIGHT
        val lip = height * LIP
        drawRect(SHADE, Offset(0f, top + height), Size(size.width, SHADOW.toPx()))
        drawRect(EtalColors.Rail, Offset(0f, top), Size(size.width, height))
        drawRect(EtalColors.RailLip, Offset(0f, top + height - lip), Size(size.width, lip))
        drawRect(EtalColors.Marker, Offset(0f, top + height), Size(size.width, EDGE.toPx()))
    }

/** Une étiquette clipsée sur la réglette : un carton découpé (blanc ou fluo) qui porte un texte ou un compteur. */
@Composable
fun PorteEtiquette(
    modifier: Modifier = Modifier,
    face: Color = EtalColors.Ticket,
    seed: Int = 0,
    content: @Composable RowScope.() -> Unit,
) {
    val shape = remember(seed) { CutShape(seed, WOBBLE) }
    Row(
        modifier
            .carton(shape, face, shadow = SHADOW_TAG)
            .padding(horizontal = Spacing.m, vertical = Spacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs, Alignment.CenterHorizontally),
        content = content,
    )
}

private const val RAIL_TOP = 0.22f
private const val RAIL_HEIGHT = 0.6f
private const val LIP = 0.22f
private val SHADE = Color(0x55000000)
private val SHADOW = 4.dp
private val EDGE = 1.5.dp
private val SHADOW_TAG = 3.dp
private val WOBBLE = 2.dp
