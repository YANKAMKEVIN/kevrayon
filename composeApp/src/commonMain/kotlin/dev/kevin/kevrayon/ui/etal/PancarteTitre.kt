package dev.kevin.kevrayon.ui.etal

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kevin.kevrayon.ui.theme.EtalColors
import dev.kevin.kevrayon.ui.theme.RayonTheme
import dev.kevin.kevrayon.ui.theme.Spacing
import dev.kevin.kit.ui.skin.idlePhase
import kotlin.math.PI
import kotlin.math.cos

/**
 * La pancarte-titre : un carton jaune fluo suspendu par deux ficelles, le nom du jeu écrit au marqueur
 * (la seconde ligne en rouge promo). Au repos, elle se balance doucement autour de ses crochets ; elle
 * s'arrête quand les animations sont réduites. Le balancement est lu au dessin : rien n'est recomposé.
 */
@Composable
fun PancarteTitre(
    title: String,
    modifier: Modifier = Modifier,
    style: TextStyle = RayonTheme.type.display,
    hang: Dp = HANG,
) {
    val phase by idlePhase(SWING_MS, backAndForth = true, rest = REST)
    val shape = remember { CutShape(TITLE_SEED, WOBBLE) }
    val lines = title.split('\n')
    val text =
        remember(title) {
            buildAnnotatedString {
                lines.forEachIndexed { i, line ->
                    if (i > 0) append('\n')
                    if (i == lines.lastIndex && i > 0) withStyle(SpanStyle(color = EtalColors.PromoInk)) { append(line) } else append(line)
                }
            }
        }
    Box(
        modifier
            .graphicsLayer {
                transformOrigin = TransformOrigin(PIVOT_X, 0f)
                rotationZ = cos(phase * PI).toFloat() * SWING
            }.drawBehind {
                val string = STRING.toPx()
                val left = size.width * HOOK
                val right = size.width * (1 - HOOK)
                val y = hang.toPx()
                drawLine(EtalColors.Marker, Offset(size.width / 2, 0f), Offset(left, y + HOLE.toPx() * 3), string, StrokeCap.Round)
                drawLine(EtalColors.Marker, Offset(size.width / 2, 0f), Offset(right, y + HOLE.toPx() * 3), string, StrokeCap.Round)
                drawCircle(EtalColors.Marker, string * 2, Offset(size.width / 2, string))
            }.padding(top = hang)
            .semantics { heading() },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .carton(shape, EtalColors.Fluo, border = 3.dp, shadow = SHADOW)
                .drawBehind {
                    val r = HOLE.toPx()
                    drawCircle(EtalColors.Marker, r, Offset(size.width * HOOK, r * 3))
                    drawCircle(EtalColors.Marker, r, Offset(size.width * (1 - HOOK), r * 3))
                }.padding(horizontal = Spacing.xl, vertical = Spacing.m),
        ) {
            Text(text, style = style.copy(color = EtalColors.Marker), textAlign = TextAlign.Center)
        }
    }
}

private const val SWING_MS = 2_600
private const val SWING = 2.2f
private const val REST = 0.5f
private const val PIVOT_X = 0.5f
private const val HOOK = 0.18f
private const val TITLE_SEED = 21
private val HANG = 28.dp
private val STRING = 2.dp
private val HOLE = 3.dp
private val SHADOW = 6.dp
private val WOBBLE = 4.dp
