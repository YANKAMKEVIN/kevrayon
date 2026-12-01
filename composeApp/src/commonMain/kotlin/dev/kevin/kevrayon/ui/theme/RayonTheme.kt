package dev.kevin.kevrayon.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

/** Thème du jeu : crème, encre brune, bleu indigo pour agir ; Material 3 pour les composants système. */
@Composable
fun RayonTheme(content: @Composable () -> Unit) {
    val scheme =
        lightColorScheme(
            primary = RayonColors.Action,
            onPrimary = RayonColors.White,
            secondary = RayonColors.Sun,
            onSecondary = RayonColors.Ink,
            background = RayonColors.Cream,
            onBackground = RayonColors.Ink,
            surface = RayonColors.Paper,
            onSurface = RayonColors.Ink,
            surfaceVariant = RayonColors.CreamDeep,
            onSurfaceVariant = RayonColors.InkSoft,
            outline = RayonColors.Line,
            error = RayonColors.Danger,
        )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalRayonTypography provides rayonTypography(), content = content)
    }
}

/** Accès court aux styles du jeu : `RayonTheme.type.title`. */
object RayonTheme {
    val type: RayonTypography
        @Composable @ReadOnlyComposable
        get() = LocalRayonTypography.current
}
