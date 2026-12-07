package dev.kevin.kevrayon.style

/**
 * La palette de l'habillage « Cagettes et prix fluo », en ARGB : le carton jaune fluo des pancartes,
 * le rouge des étiquettes de promo, le vert maraîcher des étals et le noir du marqueur. Autour : le
 * kraft des consignes, le bois clair des cagettes, la réglette de rayon et le papier du ticket de caisse.
 * L'interface en fait ses couleurs Compose ; les contrastes sont vérifiés par [EtalPaletteTest].
 */
object EtalPalette {
    /** Les quatre couleurs de la planche. */
    const val FLUO = 0xFFF9E547L
    const val PROMO = 0xFFE8452CL
    const val GREEN = 0xFF2B7A3DL
    const val MARKER = 0xFF1C1C1CL

    /** Le bas de l'étal, plus sombre, et les rayures de sa peinture. */
    const val GREEN_DEEP = 0xFF1D5A2BL
    const val GREEN_STRIPE = 0xFF276F38L

    /** Rouge promo assez sombre pour écrire petit sur du papier clair. */
    const val PROMO_INK = 0xFFB8321CL

    /** Carton kraft des consignes et des fenêtres, et sa tranche. */
    const val KRAFT = 0xFFD8B583L
    const val KRAFT_EDGE = 0xFFB08A55L

    /** Bois clair des lattes de cagette, son ombre et le jour entre deux lattes. */
    const val SLAT = 0xFFE2C28EL
    const val SLAT_SHADE = 0xFFB48A52L
    const val SLAT_GAP = 0xFF5E3F1EL

    /** Réglette porte-étiquettes du rayon (plastique gris clair) et sa lèvre. */
    const val RAIL = 0xFFECEAE2L
    const val RAIL_LIP = 0xFFBDB9ADL

    /** Papier du ticket de caisse et des étiquettes blanches. */
    const val TICKET = 0xFFFBF8EFL

    /** Textes posés directement sur le vert : blanc, et blanc passé pour les précisions. */
    const val WHITE = 0xFFFFFFFFL
    const val WHITE_SOFT = 0xFFF0F6EAL

    /** Ruban adhésif translucide qui tient les cartons. */
    const val TAPE = 0xB3F4EFD8L

    /** Voile vert très sombre sous les fenêtres. */
    const val SCRIM = 0xD90E2414L
}
