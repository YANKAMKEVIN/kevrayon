package dev.kevin.kevrayon.ui.etal

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kevin.kevrayon.ui.theme.EtalColors

/**
 * La jauge : une bande de papier de ticket graduée au marqueur, que l'on remplit d'un trait de
 * surligneur jaune fluo ; un trait de marqueur dit où l'on en est. [fraction] entre 0 et 1.
 */
@Composable
fun Surligneur(
    fraction: Float,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier.height(HEIGHT).drawBehind {
            val rtl = layoutDirection == LayoutDirection.Rtl
            val border = BORDER.toPx()
            drawRect(EtalColors.Ticket)
            val filled = size.width * fraction.coerceIn(0f, 1f)
            val start = if (rtl) size.width - filled else 0f
            drawRect(EtalColors.Fluo, Offset(start, 0f), Size(filled, size.height))
            val tick = size.height * TICK
            for (i in 1 until TICKS) {
                val x = size.width * i / TICKS
                drawLine(EtalColors.Marker, Offset(x, size.height - tick), Offset(x, size.height), border / 2)
            }
            if (filled > 0f) {
                val x = if (rtl) start else filled
                drawLine(EtalColors.Marker, Offset(x, 0f), Offset(x, size.height), border)
            }
            drawRect(EtalColors.Marker, style = Stroke(border))
        },
    )
}

private const val TICKS = 10
private const val TICK = 0.4f
private val HEIGHT = 14.dp
private val BORDER = 2.dp
