package dev.kevin.kevrayon.ui.etal

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.kevin.kevrayon.ui.theme.EtalColors
import dev.kevin.kevrayon.ui.theme.RayonTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * L'étoile éclatée des promotions, rouge, bordée au marqueur, collée de travers : elle annonce le numéro
 * du niveau. Purement décorative pour le lecteur d'écran (le bouton qu'elle orne dit déjà le niveau).
 */
@Composable
fun Eclat(
    big: String,
    modifier: Modifier = Modifier,
    diameter: Dp = SIZE,
) {
    Box(
        modifier
            .size(diameter)
            .rotate(TILT)
            .clearAndSetSemantics {}
            .drawWithCache {
                val path = burst(size.width / 2, size.height / 2)
                val shadow = SHADOW.toPx()
                val stroke = Stroke(BORDER.toPx(), join = StrokeJoin.Round)
                onDrawBehind {
                    translate(shadow, shadow) { drawPath(path, EtalColors.Marker) }
                    drawPath(path, EtalColors.Promo)
                    drawPath(path, EtalColors.Marker, style = stroke)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            big,
            style = RayonTheme.type.button.copy(color = EtalColors.White, textAlign = TextAlign.Center),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(SMALL, BIG, 1.sp),
            modifier = Modifier.size(diameter * TEXT_BOX, diameter * TEXT_HEIGHT),
        )
    }
}

/** Le contour de l'étoile éclatée : des pointes qui alternent avec des creux, centrée sur (cx, cy). */
private fun burst(
    cx: Float,
    cy: Float,
): Path {
    val outer = minOf(cx, cy) * OUTER
    val inner = outer * INNER
    return Path().apply {
        for (i in 0 until POINTS * 2) {
            val r = if (i % 2 == 0) outer else inner
            val a = i * PI / POINTS - PI / 2
            val x = cx + (r * cos(a)).toFloat()
            val y = cy + (r * sin(a)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}

private const val POINTS = 14
private const val OUTER = 0.94f
private const val INNER = 0.78f
private const val TILT = -12f
private const val TEXT_BOX = 0.56f
private const val TEXT_HEIGHT = 0.46f
private val SIZE = 72.dp
private val SHADOW = 3.dp
private val BORDER = 2.dp
private val SMALL = 12.sp
private val BIG = 30.sp
