package dev.kevin.kevrayon.style

import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** L'habillage « Cagettes et prix fluo » est vérifié, pas supposé : chaque texte se lit sur ce qui le porte. */
class EtalPaletteTest {
    private fun channel(argb: Long, shift: Int): Double {
        val c = ((argb shr shift) and 0xFF) / 255.0
        return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }

    private fun luminance(argb: Long) = 0.2126 * channel(argb, 16) + 0.7152 * channel(argb, 8) + 0.0722 * channel(argb, 0)

    private fun contrast(a: Long, b: Long): Double {
        val (hi, lo) = listOf(luminance(a), luminance(b)).sortedDescending()
        return (hi + 0.05) / (lo + 0.05)
    }

    private fun assertContrast(name: String, fg: Long, bg: Long, min: Double = TEXT) {
        val c = contrast(fg, bg)
        assertTrue(c >= min, "$name : $c")
    }

    @Test
    fun `le marqueur noir se lit sur le fluo le kraft les lattes la reglette et le ticket`() {
        listOf(
            "fluo" to EtalPalette.FLUO,
            "kraft" to EtalPalette.KRAFT,
            "latte" to EtalPalette.SLAT,
            "réglette" to EtalPalette.RAIL,
            "ticket" to EtalPalette.TICKET,
        ).forEach { (name, bg) -> assertContrast("marqueur sur $name", EtalPalette.MARKER, bg) }
    }

    @Test
    fun `le blanc se lit sur le vert maraicher en haut comme en bas de l etal`() {
        for (bg in listOf(EtalPalette.GREEN, EtalPalette.GREEN_DEEP, EtalPalette.GREEN_STRIPE)) {
            assertContrast("blanc sur ${bg.toString(16)}", EtalPalette.WHITE, bg)
            assertContrast("blanc passé sur ${bg.toString(16)}", EtalPalette.WHITE_SOFT, bg)
        }
        assertContrast("blanc sur le voile", EtalPalette.WHITE, EtalPalette.SCRIM or OPAQUE)
    }

    @Test
    fun `le rouge promo sert aux grands chiffres et sa version encre aux petits textes`() {
        assertContrast("blanc sur l'étoile rouge (grand texte)", EtalPalette.WHITE, EtalPalette.PROMO, LARGE)
        assertContrast("rouge encre sur le ticket", EtalPalette.PROMO_INK, EtalPalette.TICKET)
        assertContrast("blanc sur le rouge encre", EtalPalette.WHITE, EtalPalette.PROMO_INK)
    }

    @Test
    fun `le fluo des grands titres se lit sur le vert`() {
        assertContrast("fluo sur le vert", EtalPalette.FLUO, EtalPalette.GREEN, LARGE)
        assertContrast("fluo sur le bas de l'étal", EtalPalette.FLUO, EtalPalette.GREEN_DEEP)
    }

    @Test
    fun `les quatre couleurs de la planche sont celles de la direction artistique`() {
        assertEquals(0xFFF9E547L, EtalPalette.FLUO)
        assertEquals(0xFFE8452CL, EtalPalette.PROMO)
        assertEquals(0xFF2B7A3DL, EtalPalette.GREEN)
        assertEquals(0xFF1C1C1CL, EtalPalette.MARKER)
    }

    private companion object {
        const val TEXT = 4.5

        /** Seuil WCAG des grands textes (24 px, ou 19 px gras) : titres au marqueur, chiffres des étoiles. */
        const val LARGE = 3.0
        const val OPAQUE = 0xFF000000L
    }
}
