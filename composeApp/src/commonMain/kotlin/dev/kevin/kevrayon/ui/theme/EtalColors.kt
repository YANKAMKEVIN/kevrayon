package dev.kevin.kevrayon.ui.theme

import androidx.compose.ui.graphics.Color
import dev.kevin.kevrayon.style.EtalPalette
import dev.kevin.kit.ui.skin.SkinPalette

/**
 * Les couleurs de l'habillage « Cagettes et prix fluo », tirées de [EtalPalette] (contrastes vérifiés
 * par les tests du moteur) : carton jaune fluo, rouge promo, vert maraîcher, noir du marqueur.
 * [RayonColors] reste la palette des illustrations (plateau, marchandises, Kobo).
 */
object EtalColors {
    val Fluo = Color(EtalPalette.FLUO)
    val Promo = Color(EtalPalette.PROMO)
    val PromoInk = Color(EtalPalette.PROMO_INK)
    val Green = Color(EtalPalette.GREEN)
    val GreenDeep = Color(EtalPalette.GREEN_DEEP)
    val GreenStripe = Color(EtalPalette.GREEN_STRIPE)
    val Marker = Color(EtalPalette.MARKER)
    val Kraft = Color(EtalPalette.KRAFT)
    val KraftEdge = Color(EtalPalette.KRAFT_EDGE)
    val Slat = Color(EtalPalette.SLAT)
    val SlatShade = Color(EtalPalette.SLAT_SHADE)
    val SlatGap = Color(EtalPalette.SLAT_GAP)
    val Rail = Color(EtalPalette.RAIL)
    val RailLip = Color(EtalPalette.RAIL_LIP)
    val Ticket = Color(EtalPalette.TICKET)
    val White = Color(EtalPalette.WHITE)
    val WhiteSoft = Color(EtalPalette.WHITE_SOFT)
    val Tape = Color(EtalPalette.TAPE)
    val Scrim = Color(EtalPalette.SCRIM)

    /** Les mêmes couleurs, rangées par rôle pour le gabarit commun. */
    val Roles =
        SkinPalette(
            ground = Green,
            onGround = White,
            onGroundSoft = WhiteSoft,
            panel = Kraft,
            onPanel = Marker,
            onPanelSoft = Marker,
            accent = Fluo,
            onAccent = Marker,
            highlight = Promo,
            onHighlight = White,
            danger = PromoInk,
            onDanger = White,
            scrim = Scrim,
        )
}
