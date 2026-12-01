package dev.kevin.kevrayon.scene

import dev.kevin.kevrayon.ONE_MOVE
import dev.kevin.kevrayon.domain.campaign.Campaign
import dev.kevin.kevrayon.domain.model.Level
import dev.kevin.kevrayon.domain.model.Place
import dev.kevin.kevrayon.level
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BoardGeometryTest {
    @Test
    fun `chaque place se retrouve sous son centre et derriere elle`() {
        for (n in listOf(1, 3, 12, 35, 60)) {
            val l = Campaign.level(n)
            val g = BoardGeometry(360f, 600f, l)
            for (s in l.shelves.indices) {
                for (p in 0 until Level.WIDTH) {
                    val place = Place(s, p)
                    val c = g.center(place)
                    assertEquals(place, g.hit(c.x, c.y), "niveau $n, $place")
                    val back = g.backCenter(place)
                    assertEquals(place, g.hit(back.x, back.y + 1f), "niveau $n, derrière $place")
                }
            }
        }
    }

    @Test
    fun `une ou deux colonnes - des cases d'au moins 44 dp sur un petit telephone`() {
        assertEquals(1, BoardGeometry(360f, 600f, level(ONE_MOVE)).columns)
        for (n in 1..Campaign.LEVELS) {
            val g = BoardGeometry(360f, 600f, Campaign.level(n))
            assertTrue(g.slot >= MIN_TARGET, "niveau $n : case de ${g.slot}")
            assertTrue(g.columns * g.shelfWidth <= 360f)
        }
    }

    @Test
    fun `hors des etageres rien n'est vise`() {
        val g = BoardGeometry(360f, 600f, level(ONE_MOVE))
        assertNull(g.hit(1f, 1f))
        assertNull(g.hit(359f, 599f))
        assertTrue(g.basket.y < 0f)
        assertTrue(g.plankTop(0) > g.slotTop(0))
        assertEquals(1, g.row(1))
        assertEquals(0, g.column(1))
    }

    @Test
    fun `les courbes d'animation partent de 0 et arrivent a 1`() {
        assertEquals(0f, BoardGeometry.easeIn(0f))
        assertEquals(1f, BoardGeometry.easeOut(1f))
        assertEquals(1f, BoardGeometry.backOut(1f), 1e-4f)
        assertTrue((1..9).any { BoardGeometry.backOut(it / 10f) > 1f })
    }

    private companion object {
        const val MIN_TARGET = 44f
    }
}
