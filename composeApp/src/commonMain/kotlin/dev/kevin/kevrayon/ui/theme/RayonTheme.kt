package dev.kevin.kevrayon.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import dev.kevin.kevrayon.ui.etal.EtalSkin
import dev.kevin.kit.ui.skin.LocalGameSkin

/**
 * Thème du jeu : l'habillage « Cagettes et prix fluo » (étal vert maraîcher, cartons fluo et kraft,
 * marqueur noir, étiquettes de promo rouges) fourni au gabarit commun, la typographie, et Material 3
 * accordé pour les composants système (curseurs, interrupteur, choix de langue).
 */
@Composable
fun RayonTheme(content: @Composable () -> Unit) {
    val scheme =
        lightColorScheme(
            primary = EtalColors.Green,
            onPrimary = EtalColors.White,
            secondary = EtalColors.Fluo,
            onSecondary = EtalColors.Marker,
            background = EtalColors.Green,
            onBackground = EtalColors.White,
            surface = EtalColors.Kraft,
            onSurface = EtalColors.Marker,
            surfaceVariant = EtalColors.Slat,
            onSurfaceVariant = EtalColors.Marker,
            outline = EtalColors.Marker,
            error = EtalColors.PromoInk,
            onError = EtalColors.White,
        )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(
            LocalRayonTypography provides rayonTypography(),
            LocalGameSkin provides EtalSkin,
            content = content,
        )
    }
}

/** Accès court aux styles du jeu : `RayonTheme.type.title`. */
object RayonTheme {
    val type: RayonTypography
        @Composable @ReadOnlyComposable
        get() = LocalRayonTypography.current
}
