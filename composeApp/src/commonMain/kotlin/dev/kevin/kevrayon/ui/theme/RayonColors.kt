package dev.kevin.kevrayon.ui.theme

import androidx.compose.ui.graphics.Color
import dev.kevin.kevrayon.domain.model.Good

/**
 * Palette du marché : fond crème, bois chaud des étals, encre brune. Tout ce qui se joue (les
 * marchandises) est saturé ; le reste est pâle. Une seule couleur d'action, le bleu indigo des
 * pagnes teints, qu'aucune marchandise n'utilise. Les neuf marchandises restent distinctes pour les
 * trois daltonismes (vérifié par les tests) et ont chacune leur silhouette.
 */
object RayonColors {
    val Cream = Color(0xFFF6E9D3)
    val CreamDeep = Color(0xFFEAD6B4)
    val Line = Color(0xFFD5B88A)
    val Paper = Color(0xFFFFF8EC)
    val Ink = Color(0xFF4A2B1A)
    val InkSoft = Color(0xFF6B4E3A)
    val InkFaint = Color(0x666B4E3A)
    val Action = Color(0xFF1F7FC4)
    val ActionLight = Color(0xFF4FA8E8)
    val ActionDeep = Color(0xFF145C93)
    val Sun = Color(0xFFFFC53D)
    val SunDeep = Color(0xFFD98A0B)
    val Danger = Color(0xFFC8372D)
    val Wood = Color(0xFFB9783F)
    val WoodLight = Color(0xFFD69A5B)
    val WoodDeep = Color(0xFF7E4A22)
    val Cubby = Color(0xFF8F5A2E)
    val Crate = Color(0xFFC9A46E)
    val Weave = Color(0xFFE0B870)
    val White = Color(0xFFFFFFFF)
    val Shadow = Color(0x33301808)
    val Scrim = Color(0xB82A1608)
}

/** Couleur d'une marchandise et sa nuance sombre (contour, détails). */
data class GoodColors(
    val main: Color,
    val dark: Color,
    /** Feuille, tige, bouchon : la touche qui complète la silhouette. */
    val accent: Color,
)

val Good.colors: GoodColors
    get() =
        when (this) {
            Good.MANGUE -> GoodColors(Color(0xFFFF8003), Color(0xFFA64F00), Color(0xFF3E8B2C))
            Good.ANANAS -> GoodColors(Color(0xFFFFDB5C), Color(0xFF9C7A0E), Color(0xFF2F7A2A))
            Good.PIMENT -> GoodColors(Color(0xFFD60E16), Color(0xFF7E070C), Color(0xFF2F7A2A))
            Good.COCO -> GoodColors(Color(0xFF6E3424), Color(0xFF3A1A10), Color(0xFFE9D6B8))
            Good.BISSAP -> GoodColors(Color(0xFF6E166B), Color(0xFF3B0A39), Color(0xFFFFC53D))
            Good.PAGNE -> GoodColors(Color(0xFF3249E7), Color(0xFF1A2789), Color(0xFFFFC53D))
            Good.CALEBASSE -> GoodColors(Color(0xFFC9CC9A), Color(0xFF6E6F43), Color(0xFF8C5A2B))
            Good.POISSON -> GoodColors(Color(0xFFB3A19C), Color(0xFF5E4E49), Color(0xFF4A2B1A))
            Good.AVOCAT -> GoodColors(Color(0xFF5B8937), Color(0xFF2E4A19), Color(0xFF8C5A2B))
        }
