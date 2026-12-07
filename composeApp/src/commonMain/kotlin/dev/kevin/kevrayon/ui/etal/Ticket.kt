package dev.kevin.kevrayon.ui.etal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import dev.kevin.kevrayon.ui.theme.EtalColors
import dev.kevin.kevrayon.ui.theme.Spacing

/**
 * Le ticket de caisse de la victoire : une bande de papier blanc aux bords haut et bas déchirés en dents,
 * avec son ombre dure. Les lignes s'y impriment au marqueur fin ; [TicketRule] trace les pointillés.
 */
@Composable
fun Ticket(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .drawWithCache {
                val tooth = TOOTH.toPx()
                val path = torn(size.width, size.height, tooth)
                val shadow = SHADOW.toPx()
                onDrawBehind {
                    translate(shadow, shadow) { drawPath(path, EtalColors.Marker) }
                    drawPath(path, EtalColors.Ticket)
                }
            }.padding(horizontal = Spacing.l, vertical = Spacing.l + TOOTH),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        content = content,
    )
}

/** Le contour du ticket : bords droits sur les côtés, dents de scie en haut et en bas. */
private fun torn(
    w: Float,
    h: Float,
    tooth: Float,
): Path {
    val count = (w / (tooth * 2)).toInt().coerceAtLeast(1)
    val step = w / count
    return Path().apply {
        moveTo(0f, tooth)
        for (i in 0 until count) {
            lineTo(i * step + step / 2, 0f)
            lineTo((i + 1) * step, tooth)
        }
        lineTo(w, h - tooth)
        for (i in count downTo 1) {
            lineTo(i * step - step / 2, h)
            lineTo((i - 1) * step, h - tooth)
        }
        close()
    }
}

/** Une ligne de pointillés imprimés, entre deux parties du ticket. */
@Composable
fun TicketRule(modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxWidth().height(RULE).drawBehind {
            val y = size.height / 2
            drawLine(EtalColors.Marker, Offset(0f, y), Offset(size.width, y), RULE.toPx() / 2, pathEffect = DASHES)
        },
    )
}

private val DASHES = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
private val TOOTH = 7.dp
private val SHADOW = 5.dp
private val RULE = 4.dp
