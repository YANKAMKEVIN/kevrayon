package dev.kevin.kevrayon.ui.etal

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kevin.kevrayon.ui.theme.EtalColors

/**
 * Un carton posé sur l'étal : son ombre dure, décalée en bas à droite (pas de flou), sa face, puis le
 * bord repassé au marqueur (deux passes, la seconde un peu à côté, comme à la main). [lift] dit, à
 * chaque image, quelle part de l'ombre reste visible (0 quand le doigt l'enfonce) : le lire au dessin
 * évite de recomposer. Le contour n'est calculé qu'au changement de taille.
 */
fun Modifier.carton(
    shape: Shape,
    face: Color,
    border: Dp = 2.5.dp,
    shadow: Dp = 4.dp,
    shadowColor: Color = EtalColors.Marker,
    ink: Color = EtalColors.Marker,
    lift: () -> Float = { 1f },
): Modifier =
    drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val shadowPx = shadow.toPx()
        val stroke = Stroke(border.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val second = Stroke(border.toPx() * SECOND_PASS, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val drift = border.toPx() * DRIFT
        onDrawBehind {
            val d = shadowPx * lift()
            if (d > 0f) translate(d, d) { drawOutline(outline, shadowColor) }
            drawOutline(outline, face)
            if (border > 0.dp) {
                drawOutline(outline, ink, style = stroke)
                translate(drift, -drift) { drawOutline(outline, ink.copy(alpha = SECOND_ALPHA), style = second) }
            }
        }
    }

private const val SECOND_PASS = 0.5f
private const val SECOND_ALPHA = 0.55f
private const val DRIFT = 0.45f
