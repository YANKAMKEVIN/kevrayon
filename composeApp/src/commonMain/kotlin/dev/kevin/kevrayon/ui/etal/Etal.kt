package dev.kevin.kevrayon.ui.etal

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import dev.kevin.kevrayon.ui.theme.EtalColors

/**
 * Le fond de tous les écrans : la façade de l'étal, en planches peintes en vert maraîcher (plus sombre
 * vers le bas), posée sur le bord d'une cagette dont on voit les lattes. Tout est calculé une fois par
 * taille ; le contenu reste dans la zone sûre.
 */
@Composable
fun Etal(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier
            .fillMaxSize()
            .drawWithCache {
                val paint = Brush.verticalGradient(listOf(EtalColors.Green, EtalColors.GreenDeep))
                onDrawBehind {
                    drawRect(paint)
                    drawPlanks()
                    drawCrateEdge(size.height - crateHeight())
                }
            }.safeDrawingPadding(),
        content = content,
    )
}

/** La hauteur du bord de cagette au pied de l'écran : bornée, pour ne jamais manger l'écran couché. */
private fun DrawScope.crateHeight(): Float = (size.height * CRATE_SHARE).coerceAtMost(CRATE_MAX.toPx())

/** Les joints verticaux des planches de la façade, et le reflet clair à côté de chacun. */
private fun DrawScope.drawPlanks() {
    val step = PLANK.toPx()
    val joint = JOINT.toPx()
    var x = step * PLANK_START
    while (x < size.width) {
        drawRect(EtalColors.GreenDeep, Offset(x, 0f), Size(joint, size.height))
        drawRect(EtalColors.GreenStripe, Offset(x + joint, 0f), Size(joint * 2, size.height))
        x += step
    }
}

/** Le bord de cagette : deux lattes de bois clair, le jour sombre entre elles, et l'ombre de chaque latte. */
fun DrawScope.drawCrateEdge(top: Float) {
    val height = size.height - top
    if (height <= 0f) return
    drawRect(EtalColors.SlatGap, Offset(0f, top), Size(size.width, height))
    val gap = height * SLAT_GAP
    val slat = (height - gap * 2) / 2
    for (i in 0 until 2) {
        val y = top + gap + i * (slat + gap)
        drawRect(EtalColors.Slat, Offset(0f, y), Size(size.width, slat))
        drawRect(EtalColors.SlatShade, Offset(0f, y + slat * SLAT_SHADE), Size(size.width, slat * (1 - SLAT_SHADE)))
    }
    val nail = height * NAIL
    var x = PLANK.toPx() * PLANK_START
    while (x < size.width) {
        drawCircle(EtalColors.SlatGap, nail, Offset(x, top + gap + slat / 2))
        drawCircle(EtalColors.SlatGap, nail, Offset(x, top + gap * 2 + slat * 1.5f))
        x += PLANK.toPx() * 2
    }
}

private const val CRATE_SHARE = 0.045f
private const val PLANK_START = 0.6f
private const val SLAT_GAP = 0.12f
private const val SLAT_SHADE = 0.78f
private const val NAIL = 0.05f
private val CRATE_MAX = 24.dp
private val PLANK = 64.dp
private val JOINT = 1.5.dp
