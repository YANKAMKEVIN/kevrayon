package dev.kevin.kevrayon.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import dev.kevin.kevrayon.ui.theme.RayonColors

/** Humeurs et poses de Kobo, le singe commis. */
enum class Mood { HAPPY, CHEER, WINK, SAD }

/**
 * Kobo, le singe commis de l'étal : calot en wax sur la tête, tablier indigo, grand sourire. Dessiné
 * en code, il reste net à toutes les tailles ; il lève les bras quand on gagne, cligne de l'œil, ou
 * baisse les oreilles quand tout est coincé.
 */
@Composable
fun Mascot(
    mood: Mood,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier.clearAndSetSemantics {}) { drawMascot(mood) }
}

private class Frame(
    val u: Float,
    val left: Float,
    val top: Float,
) {
    fun at(
        x: Float,
        y: Float,
    ) = Offset(left + x * u, top + y * u)

    fun size(
        w: Float,
        h: Float,
    ) = Size(w * u, h * u)
}

@Suppress("LongMethod")
private fun DrawScope.drawMascot(mood: Mood) {
    val u = size.minDimension / UNITS
    val f = Frame(u, (size.width - UNITS * u) / 2, (size.height - UNITS * u) / 2)
    drawOval(RayonColors.Shadow, f.at(22f, 93f), f.size(56f, 6f))
    // Le corps et le tablier.
    drawRoundRect(MascotColors.Fur, f.at(29f, 70f), f.size(42f, 26f), CornerRadius(14 * u))
    drawRoundRect(RayonColors.Action, f.at(34f, 76f), f.size(32f, 20f), CornerRadius(5 * u))
    drawRoundRect(RayonColors.ActionDeep, f.at(42f, 83f), f.size(16f, 8f), CornerRadius(2 * u))
    drawLine(RayonColors.ActionDeep, f.at(36f, 77f), f.at(31f, 71f), 2.2f * u, StrokeCap.Round)
    drawLine(RayonColors.ActionDeep, f.at(64f, 77f), f.at(69f, 71f), 2.2f * u, StrokeCap.Round)
    arms(f, mood)
    // Les oreilles (tombantes quand il est triste).
    val earY = if (mood == Mood.SAD) 52f else 44f
    for (x in listOf(19f, 81f)) {
        drawCircle(MascotColors.FurDark, 12 * u, f.at(x, earY))
        drawCircle(MascotColors.Face, 7 * u, f.at(x, earY))
    }
    // La tête et le masque clair du visage.
    drawCircle(MascotColors.FurDark, 30 * u, f.at(50f, 46f))
    drawCircle(MascotColors.Fur, 28.5f * u, f.at(50f, 46f))
    drawCircle(MascotColors.Face, 12.5f * u, f.at(40f, 42f))
    drawCircle(MascotColors.Face, 12.5f * u, f.at(60f, 42f))
    drawOval(MascotColors.Face, f.at(31f, 47f), f.size(38f, 24f))
    // Le calot en wax.
    drawRoundRect(RayonColors.Sun, f.at(32f, 13f), f.size(36f, 11f), CornerRadius(5 * u))
    drawArc(RayonColors.Sun, 180f, 180f, true, f.at(32f, 7f), f.size(36f, 14f))
    for (i in 0..3) drawCircle(RayonColors.Danger, 2.2f * u, f.at(37f + i * 8.5f, 17f))
    eyes(f, mood)
    // Le nez et la bouche.
    drawCircle(MascotColors.FurDark, 1.6f * u, f.at(47f, 55f))
    drawCircle(MascotColors.FurDark, 1.6f * u, f.at(53f, 55f))
    mouth(f, mood)
}

private fun DrawScope.arms(
    f: Frame,
    mood: Mood,
) {
    val up = mood == Mood.CHEER
    for (side in listOf(-1f, 1f)) {
        val shoulder = f.at(50f + side * 19f, 76f)
        val hand = if (up) f.at(50f + side * 38f, 50f) else f.at(50f + side * 24f, 92f)
        drawLine(MascotColors.FurDark, shoulder, hand, 7 * f.u, StrokeCap.Round)
        drawCircle(MascotColors.Face, 4.5f * f.u, hand)
    }
}

private fun DrawScope.eyes(
    f: Frame,
    mood: Mood,
) {
    val gaze =
        when (mood) {
            Mood.CHEER -> Offset(0f, -1.2f * f.u)
            Mood.SAD -> Offset(0f, 1.5f * f.u)
            Mood.HAPPY, Mood.WINK -> Offset.Zero
        }
    for (x in listOf(40f, 60f)) {
        if (mood == Mood.WINK && x > 50f) {
            drawArc(
                RayonColors.Ink,
                200f,
                140f,
                false,
                f.at(x - 5f, 39f),
                f.size(10f, 8f),
                style = Stroke(2.4f * f.u, cap = StrokeCap.Round),
            )
            continue
        }
        drawCircle(RayonColors.White, 6.2f * f.u, f.at(x, 43f))
        drawCircle(RayonColors.Ink, 3.4f * f.u, f.at(x, 43f) + gaze)
        drawCircle(RayonColors.White, 1.2f * f.u, f.at(x - 1.2f, 41.6f) + gaze)
    }
    if (mood == Mood.SAD) {
        drawLine(MascotColors.FurDark, f.at(33f, 34f), f.at(45f, 36.5f), 2.2f * f.u, StrokeCap.Round)
        drawLine(MascotColors.FurDark, f.at(67f, 34f), f.at(55f, 36.5f), 2.2f * f.u, StrokeCap.Round)
    }
}

private fun DrawScope.mouth(
    f: Frame,
    mood: Mood,
) {
    val path = Path()
    when (mood) {
        Mood.HAPPY, Mood.WINK -> {
            path.moveTo(f.at(42f, 60f).x, f.at(42f, 60f).y)
            path.quadraticTo(f.at(50f, 67f).x, f.at(50f, 67f).y, f.at(58f, 60f).x, f.at(58f, 60f).y)
            drawPath(path, RayonColors.Ink, style = Stroke(2.6f * f.u, cap = StrokeCap.Round))
        }
        Mood.CHEER -> {
            path.moveTo(f.at(41f, 59f).x, f.at(41f, 59f).y)
            path.quadraticTo(f.at(50f, 73f).x, f.at(50f, 73f).y, f.at(59f, 59f).x, f.at(59f, 59f).y)
            path.close()
            drawPath(path, RayonColors.Ink)
            drawOval(MascotColors.Tongue, f.at(46f, 63.5f), f.size(8f, 4f))
        }
        Mood.SAD -> {
            path.moveTo(f.at(43f, 65f).x, f.at(43f, 65f).y)
            path.quadraticTo(f.at(50f, 59f).x, f.at(50f, 59f).y, f.at(57f, 65f).x, f.at(57f, 65f).y)
            drawPath(path, RayonColors.Ink, style = Stroke(2.6f * f.u, cap = StrokeCap.Round))
        }
    }
}

private object MascotColors {
    val Fur = Color(0xFF8A5A33)
    val FurDark = Color(0xFF5E3A1E)
    val Face = Color(0xFFEBCB9F)
    val Tongue = Color(0xFFFF7A6B)
}

private const val UNITS = 100f
