package dev.kevin.kevrayon.ui.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import dev.kevin.kevrayon.domain.model.Good
import dev.kevin.kevrayon.ui.theme.GoodColors
import dev.kevin.kevrayon.ui.theme.RayonColors
import dev.kevin.kevrayon.ui.theme.colors

/**
 * Une marchandise vue de face, dans un carré de côté [size] centré sur [center]. Chaque sorte a sa
 * silhouette (mangue, ananas, piment, noix de coco, bouteille de bissap, pagne roulé, calebasse,
 * poisson fumé, avocat) : on la reconnaît sans la couleur.
 */
fun DrawScope.drawGood(
    good: Good,
    center: Offset,
    size: Float,
    alpha: Float = 1f,
) {
    if (alpha <= 0f || size <= 0f) return
    val k = Kit(center, size / 2, good.colors, alpha)
    drawOval(RayonColors.Shadow.copy(alpha = RayonColors.Shadow.alpha * alpha), k.at(-0.7f, 0.78f), Size(k.h * 1.4f, k.h * 0.26f))
    when (good) {
        Good.MANGUE -> mango(k)
        Good.ANANAS -> pineapple(k)
        Good.PIMENT -> chili(k)
        Good.COCO -> coconut(k)
        Good.BISSAP -> bottle(k)
        Good.PAGNE -> fabric(k)
        Good.CALEBASSE -> gourd(k)
        Good.POISSON -> fish(k)
        Good.AVOCAT -> avocado(k)
    }
}

/** Repère d'une marchandise : demi-côté [h], couleurs déjà fondues à [alpha]. */
private class Kit(
    val c: Offset,
    val h: Float,
    colors: GoodColors,
    alpha: Float,
) {
    val main = colors.main.copy(alpha = alpha)
    val dark = colors.dark.copy(alpha = alpha)
    val accent = colors.accent.copy(alpha = alpha)
    val shine = RayonColors.White.copy(alpha = 0.45f * alpha)
    val outline = Stroke(width = h * 0.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)

    fun at(
        x: Float,
        y: Float,
    ) = Offset(c.x + x * h, c.y + y * h)

    fun move(
        p: Path,
        x: Float,
        y: Float,
    ) = p.moveTo(c.x + x * h, c.y + y * h)

    fun line(
        p: Path,
        x: Float,
        y: Float,
    ) = p.lineTo(c.x + x * h, c.y + y * h)

    @Suppress("LongParameterList")
    fun cubic(
        p: Path,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        x3: Float,
        y3: Float,
    ) = p.cubicTo(c.x + x1 * h, c.y + y1 * h, c.x + x2 * h, c.y + y2 * h, c.x + x3 * h, c.y + y3 * h)

    fun size(
        w: Float,
        hh: Float,
    ) = Size(w * h, hh * h)
}

private fun DrawScope.blob(
    k: Kit,
    path: Path,
    fill: Color = k.main,
) {
    drawPath(path, fill)
    drawPath(path, k.dark, style = k.outline)
}

private fun DrawScope.mango(k: Kit) {
    val body =
        Path().apply {
            k.move(this, -0.15f, -0.72f)
            k.cubic(this, 0.75f, -0.8f, 0.85f, 0.6f, 0.05f, 0.72f)
            k.cubic(this, -0.7f, 0.8f, -0.75f, -0.62f, -0.15f, -0.72f)
            close()
        }
    blob(k, body)
    drawOval(k.shine, k.at(-0.45f, -0.4f), k.size(0.22f, 0.5f))
    rotate(-35f, k.at(0.1f, -0.78f)) { drawOval(k.accent, k.at(0.1f, -0.92f), k.size(0.5f, 0.24f)) }
}

private fun DrawScope.pineapple(k: Kit) {
    for (i in -1..1) {
        val leaf =
            Path().apply {
                k.move(this, i * 0.18f - 0.1f, -0.3f)
                k.line(this, i * 0.38f, -0.98f)
                k.line(this, i * 0.18f + 0.1f, -0.3f)
                close()
            }
        drawPath(leaf, k.accent)
    }
    drawOval(k.main, k.at(-0.55f, -0.42f), k.size(1.1f, 1.2f))
    drawOval(k.dark, k.at(-0.55f, -0.42f), k.size(1.1f, 1.2f), style = k.outline)
    val grid = Stroke(width = k.h * 0.06f)
    for (i in -1..1) {
        drawLine(k.dark, k.at(-0.45f + i * 0.3f, -0.3f), k.at(0.15f + i * 0.3f, 0.7f), grid.width)
        drawLine(k.dark, k.at(0.45f + i * 0.3f, -0.3f), k.at(-0.15f + i * 0.3f, 0.7f), grid.width)
    }
}

private fun DrawScope.chili(k: Kit) {
    val body =
        Path().apply {
            k.move(this, -0.55f, -0.45f)
            k.cubic(this, -0.1f, -0.7f, 0.3f, -0.4f, 0.35f, 0.1f)
            k.cubic(this, 0.4f, 0.5f, 0.6f, 0.75f, 0.75f, 0.8f)
            k.cubic(this, 0.2f, 0.85f, -0.2f, 0.4f, -0.3f, 0.0f)
            k.cubic(this, -0.35f, -0.2f, -0.5f, -0.25f, -0.55f, -0.45f)
            close()
        }
    blob(k, body)
    drawLine(k.shine, k.at(-0.2f, -0.35f), k.at(0.1f, 0.2f), k.h * 0.1f, StrokeCap.Round)
    drawLine(k.accent, k.at(-0.55f, -0.45f), k.at(-0.75f, -0.8f), k.h * 0.16f, StrokeCap.Round)
    drawOval(k.accent, k.at(-0.72f, -0.62f), k.size(0.4f, 0.24f))
}

private fun DrawScope.coconut(k: Kit) {
    drawCircle(k.main, k.h * 0.78f, k.c)
    drawCircle(k.dark, k.h * 0.78f, k.c, style = k.outline)
    // Les fibres, puis les trois « yeux » de la noix.
    for (i in 0..3) drawLine(k.dark, k.at(-0.5f + i * 0.22f, 0.45f), k.at(-0.3f + i * 0.22f, 0.65f), k.h * 0.05f, StrokeCap.Round)
    drawCircle(k.accent, k.h * 0.12f, k.at(-0.22f, -0.2f))
    drawCircle(k.accent, k.h * 0.12f, k.at(0.22f, -0.2f))
    drawCircle(k.accent, k.h * 0.12f, k.at(0f, 0.12f))
}

private fun DrawScope.bottle(k: Kit) {
    val body =
        Path().apply {
            k.move(this, -0.16f, -0.62f)
            k.line(this, -0.16f, -0.35f)
            k.cubic(this, -0.5f, -0.2f, -0.45f, 0f, -0.45f, 0.2f)
            k.line(this, -0.45f, 0.72f)
            k.line(this, 0.45f, 0.72f)
            k.line(this, 0.45f, 0.2f)
            k.cubic(this, 0.45f, 0f, 0.5f, -0.2f, 0.16f, -0.35f)
            k.line(this, 0.16f, -0.62f)
            close()
        }
    blob(k, body)
    drawRoundRect(k.accent, k.at(-0.22f, -0.86f), k.size(0.44f, 0.26f), CornerRadius(k.h * 0.06f))
    drawRoundRect(RayonColors.Paper.copy(alpha = k.main.alpha), k.at(-0.32f, 0.18f), k.size(0.64f, 0.34f), CornerRadius(k.h * 0.05f))
    drawCircle(k.main, k.h * 0.09f, k.at(0f, 0.35f))
    drawLine(k.shine, k.at(-0.3f, -0.05f), k.at(-0.3f, 0.6f), k.h * 0.08f, StrokeCap.Round)
}

private fun DrawScope.fabric(k: Kit) {
    // Pagne roulé : un cylindre couché, motif wax de cercles, bout enroulé à droite.
    drawRoundRect(k.main, k.at(-0.85f, -0.45f), k.size(1.6f, 0.9f), CornerRadius(k.h * 0.18f))
    drawRoundRect(k.dark, k.at(-0.85f, -0.45f), k.size(1.6f, 0.9f), CornerRadius(k.h * 0.18f), style = k.outline)
    for (i in 0..2) drawCircle(k.accent, k.h * 0.13f, k.at(-0.55f + i * 0.45f, -0.08f + (i % 2) * 0.2f), style = Stroke(k.h * 0.07f))
    drawOval(k.main, k.at(0.5f, -0.45f), k.size(0.42f, 0.9f))
    drawOval(k.dark, k.at(0.5f, -0.45f), k.size(0.42f, 0.9f), style = k.outline)
    drawOval(k.dark, k.at(0.64f, -0.16f), k.size(0.14f, 0.32f), style = Stroke(k.h * 0.06f))
}

private fun DrawScope.gourd(k: Kit) {
    drawCircle(k.main, k.h * 0.3f, k.at(0f, -0.48f))
    drawCircle(k.dark, k.h * 0.3f, k.at(0f, -0.48f), style = k.outline)
    drawOval(k.main, k.at(-0.68f, -0.3f), k.size(1.36f, 1.08f))
    drawOval(k.dark, k.at(-0.68f, -0.3f), k.size(1.36f, 1.08f), style = k.outline)
    drawLine(k.accent, k.at(0f, -0.78f), k.at(0.12f, -0.95f), k.h * 0.12f, StrokeCap.Round)
    // Gravure en zigzag de la calebasse.
    val zig =
        Path().apply {
            k.move(this, -0.6f, 0.22f)
            for (i in 1..6) k.line(this, -0.6f + i * 0.2f, if (i % 2 == 1) 0.08f else 0.22f)
        }
    drawPath(zig, k.accent, style = Stroke(k.h * 0.07f, join = StrokeJoin.Round))
}

private fun DrawScope.fish(k: Kit) {
    val tail =
        Path().apply {
            k.move(this, 0.45f, 0f)
            k.line(this, 0.9f, -0.4f)
            k.line(this, 0.9f, 0.4f)
            close()
        }
    blob(k, tail)
    drawOval(k.main, k.at(-0.85f, -0.36f), k.size(1.45f, 0.72f))
    drawOval(k.dark, k.at(-0.85f, -0.36f), k.size(1.45f, 0.72f), style = k.outline)
    drawArc(k.dark, -60f, 120f, false, k.at(-0.55f, -0.3f), k.size(0.4f, 0.6f), style = Stroke(k.h * 0.07f))
    drawCircle(k.accent, k.h * 0.08f, k.at(-0.55f, -0.08f))
    for (i in 0..2) drawLine(k.dark, k.at(-0.05f + i * 0.18f, -0.18f), k.at(0.05f + i * 0.18f, 0.18f), k.h * 0.05f, StrokeCap.Round)
}

private fun DrawScope.avocado(k: Kit) {
    val body =
        Path().apply {
            k.move(this, 0f, -0.8f)
            k.cubic(this, 0.35f, -0.8f, 0.3f, -0.3f, 0.6f, 0.15f)
            k.cubic(this, 0.85f, 0.6f, 0.4f, 0.85f, 0f, 0.85f)
            k.cubic(this, -0.4f, 0.85f, -0.85f, 0.6f, -0.6f, 0.15f)
            k.cubic(this, -0.3f, -0.3f, -0.35f, -0.8f, 0f, -0.8f)
            close()
        }
    blob(k, body)
    // Coupé en deux : chair claire et gros noyau.
    drawOval(RayonColors.Paper.copy(alpha = k.main.alpha * 0.6f), k.at(-0.42f, -0.05f), k.size(0.84f, 0.8f))
    drawCircle(k.accent, k.h * 0.26f, k.at(0f, 0.36f))
}
