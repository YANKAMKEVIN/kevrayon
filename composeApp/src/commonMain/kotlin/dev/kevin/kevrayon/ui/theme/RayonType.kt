package dev.kevin.kevrayon.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.kevin.kevrayon.resources.Res
import dev.kevin.kevrayon.resources.nunito_bold
import dev.kevin.kevrayon.resources.nunito_extrabold
import dev.kevin.kevrayon.resources.nunito_regular
import dev.kevin.kevrayon.resources.permanent_marker
import dev.kevin.kit.ui.i18n.scriptAware
import org.jetbrains.compose.resources.Font

/**
 * Typographie : Permanent Marker, le lettrage au marqueur des pancartes de prix, pour les titres, les
 * boutons et les chiffres ; Nunito pour le texte. Hors écriture latine, la police du système prend le
 * relais (`scriptAware`). Le marqueur n'a qu'une graisse : jamais de gras simulé. Encre noire par défaut,
 * celle des cartons ; un texte posé sur le vert de l'étal prend [EtalColors.White].
 */
@Immutable
data class RayonTypography(
    /** Titres d'émotion (victoire, logo) : le marqueur en grand. */
    val display: TextStyle,
    val title: TextStyle,
    val heading: TextStyle,
    val button: TextStyle,
    val number: TextStyle,
    val body: TextStyle,
    val bodyStrong: TextStyle,
    val label: TextStyle,
    val caption: TextStyle,
)

@Composable
fun rayonTypography(): RayonTypography {
    val markerLatin = FontFamily(Font(Res.font.permanent_marker, FontWeight.Normal))
    val sansLatin =
        FontFamily(
            Font(Res.font.nunito_regular, FontWeight.Normal),
            Font(Res.font.nunito_bold, FontWeight.Bold),
            Font(Res.font.nunito_extrabold, FontWeight.ExtraBold),
        )
    val marker = scriptAware(markerLatin)
    val sans = scriptAware(sansLatin)
    return RayonTypography(
        display = TextStyle(fontFamily = marker, fontSize = 40.sp, lineHeight = 46.sp, color = EtalColors.Marker),
        title = TextStyle(fontFamily = marker, fontSize = 28.sp, lineHeight = 34.sp, color = EtalColors.Marker),
        heading = TextStyle(fontFamily = marker, fontSize = 20.sp, lineHeight = 26.sp, color = EtalColors.Marker),
        button = TextStyle(fontFamily = marker, fontSize = 24.sp, lineHeight = 28.sp, color = EtalColors.Marker),
        number = TextStyle(fontFamily = marker, fontSize = 20.sp, lineHeight = 24.sp, color = EtalColors.Marker),
        body =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                color = EtalColors.Marker,
            ),
        bodyStrong =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                color = EtalColors.Marker,
            ),
        label =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                color = EtalColors.Marker,
            ),
        caption =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                color = EtalColors.Marker,
            ),
    )
}

val LocalRayonTypography = staticCompositionLocalOf<RayonTypography> { error("RayonTheme absent") }
