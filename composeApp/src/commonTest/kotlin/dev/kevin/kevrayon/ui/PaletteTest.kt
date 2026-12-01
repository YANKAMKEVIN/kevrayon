package dev.kevin.kevrayon.ui

import androidx.compose.ui.graphics.Color
import dev.kevin.kevrayon.domain.model.Good
import dev.kevin.kevrayon.ui.theme.RayonColors
import dev.kevin.kevrayon.ui.theme.colors
import kotlin.math.cbrt
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * La palette est vérifiée, pas supposée : contraste des textes (WCAG), marchandises qui se détachent
 * du fond de leur case, et qui restent distinctes pour les trois daltonismes (simulation de Machado, 2009).
 * La couleur n'est jamais seule : chaque marchandise a aussi sa silhouette.
 */
class PaletteTest {
    private fun linear(c: Float): Double = if (c <= 0.04045f) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)

    private fun rgb(c: Color) = doubleArrayOf(linear(c.red), linear(c.green), linear(c.blue))

    private fun luminance(c: Color): Double = rgb(c).let { 0.2126 * it[0] + 0.7152 * it[1] + 0.0722 * it[2] }

    private fun contrast(
        a: Color,
        b: Color,
    ): Double {
        val (hi, lo) = listOf(luminance(a), luminance(b)).sortedDescending()
        return (hi + 0.05) / (lo + 0.05)
    }

    private fun simulate(
        c: Color,
        m: Array<DoubleArray>,
    ): DoubleArray {
        val v = rgb(c)
        return DoubleArray(3) { r -> (m[r][0] * v[0] + m[r][1] * v[1] + m[r][2] * v[2]).coerceIn(0.0, 1.0) }
    }

    private fun lab(v: DoubleArray): DoubleArray {
        fun f(t: Double) = if (t > 0.008856) cbrt(t) else 7.787 * t + 16.0 / 116
        val fx = f((0.4124 * v[0] + 0.3576 * v[1] + 0.1805 * v[2]) / 0.95047)
        val fy = f(0.2126 * v[0] + 0.7152 * v[1] + 0.0722 * v[2])
        val fz = f((0.0193 * v[0] + 0.1192 * v[1] + 0.9505 * v[2]) / 1.08883)
        return doubleArrayOf(116 * fy - 16, 500 * (fx - fy), 200 * (fy - fz))
    }

    private fun distance(
        a: DoubleArray,
        b: DoubleArray,
    ): Double = sqrt((0..2).sumOf { (a[it] - b[it]).pow(2) })

    @Test
    fun `les textes ont un contraste suffisant sur leurs fonds`() {
        val pairs =
            listOf(
                "encre sur papier" to (RayonColors.Ink to RayonColors.Paper),
                "encre sur creme" to (RayonColors.Ink to RayonColors.Cream),
                "encre sur creme fonce" to (RayonColors.Ink to RayonColors.CreamDeep),
                "encre sur jaune" to (RayonColors.Ink to RayonColors.Sun),
                "encre douce sur papier" to (RayonColors.InkSoft to RayonColors.Paper),
                "encre douce sur creme" to (RayonColors.InkSoft to RayonColors.Cream),
                "encre douce sur creme fonce" to (RayonColors.InkSoft to RayonColors.CreamDeep),
                "blanc sur son contour de bouton" to (RayonColors.White to RayonColors.ActionDeep),
                "blanc sur le voile" to (RayonColors.White to RayonColors.Scrim.copy(alpha = 1f)),
            )
        pairs.forEach { (name, colors) ->
            val ratio = contrast(colors.first, colors.second)
            assertTrue(ratio >= TEXT_CONTRAST, "$name : $ratio")
        }
    }

    @Test
    fun `chaque marchandise se detache du fond de sa case`() {
        Good.entries.forEach { good ->
            val d = distance(lab(rgb(good.colors.main)), lab(rgb(RayonColors.Cubby)))
            assertTrue(d >= MIN_DISTANCE, "$good se perd dans sa case ($d)")
        }
    }

    @Test
    fun `chaque marchandise a un contour plus sombre que son corps`() {
        Good.entries.forEach { good ->
            val ratio = contrast(good.colors.main, good.colors.dark)
            assertTrue(ratio >= OUTLINE_CONTRAST, "$good : contour trop proche du corps ($ratio)")
        }
    }

    @Test
    fun `les marchandises restent distinctes pour les trois daltonismes`() {
        val views = mapOf("vision courante" to NORMAL, "protanopie" to PROTAN, "deuteranopie" to DEUTAN, "tritanopie" to TRITAN)
        views.forEach { (view, matrix) ->
            val seen = Good.entries.associateWith { lab(simulate(it.colors.main, matrix)) }
            for (a in Good.entries) {
                for (b in Good.entries) {
                    if (a.ordinal < b.ordinal) {
                        val d = distance(seen.getValue(a), seen.getValue(b))
                        assertTrue(d >= MIN_DISTANCE, "$view : $a et $b trop proches ($d)")
                    }
                }
            }
        }
    }

    @Test
    fun `aucune marchandise ne ressemble a la couleur d'action`() {
        Good.entries.forEach { good ->
            val d = distance(lab(rgb(good.colors.main)), lab(rgb(RayonColors.Action)))
            assertTrue(d >= MIN_DISTANCE, "$good trop proche du bleu d'action ($d)")
        }
    }

    private companion object {
        const val TEXT_CONTRAST = 4.5
        const val OUTLINE_CONTRAST = 1.5

        /** Écart de couleur (ΔE 1976) en dessous duquel deux teintes se confondent d'un coup d'œil. */
        const val MIN_DISTANCE = 12.0
        val NORMAL = arrayOf(doubleArrayOf(1.0, 0.0, 0.0), doubleArrayOf(0.0, 1.0, 0.0), doubleArrayOf(0.0, 0.0, 1.0))
        val PROTAN =
            arrayOf(
                doubleArrayOf(0.152286, 1.052583, -0.204868),
                doubleArrayOf(0.114503, 0.786281, 0.099216),
                doubleArrayOf(-0.003882, -0.048116, 1.051998),
            )
        val DEUTAN =
            arrayOf(
                doubleArrayOf(0.367322, 0.860646, -0.227968),
                doubleArrayOf(0.280085, 0.672501, 0.047413),
                doubleArrayOf(-0.011820, 0.042940, 0.968881),
            )
        val TRITAN =
            arrayOf(
                doubleArrayOf(1.255528, -0.076749, -0.178779),
                doubleArrayOf(-0.078411, 0.930809, 0.147602),
                doubleArrayOf(0.004733, 0.691367, 0.303900),
            )
    }
}
