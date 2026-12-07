package dev.kevin.kevrayon.ui.etal

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import dev.kevin.kevrayon.ui.theme.EtalColors
import dev.kevin.kit.ui.skin.ButtonSpec
import dev.kevin.kit.ui.skin.GameSkin
import dev.kevin.kit.ui.skin.IconSpec
import dev.kevin.kit.ui.skin.NoticeTone
import dev.kevin.kit.ui.skin.SkinPalette

/**
 * L'habillage « Cagettes et prix fluo » d'Étals en pagaille, pièce par pièce pour le gabarit commun :
 *  - la matière : le carton (fluo, kraft, blanc) découpé aux ciseaux et écrit au marqueur ;
 *  - le fond : l'étal peint en vert maraîcher, posé sur des lattes de cagette ([Etal]) ;
 *  - le bouton : une pancarte de prix découpée, à l'ombre dure décalée ([Pancarte]) ;
 *  - le bouton à icône : une petite étiquette blanche ([Etiquette]) ;
 *  - la consigne : un carton kraft scotché ([Consigne]) ;
 *  - la jauge : un trait de surligneur sur une bande de ticket ([Surligneur]).
 * Les pièces propres à ce jeu (pancarte-titre suspendue, étoile de promo, pique-prix, réglette,
 * cagettes, ticket de caisse) sont dans ce même dossier et posées directement par les écrans.
 */
object EtalSkin : GameSkin {
    override val palette: SkinPalette = EtalColors.Roles

    @Composable
    override fun Backdrop(
        modifier: Modifier,
        content: @Composable BoxScope.() -> Unit,
    ) = Etal(modifier, content)

    @Composable
    override fun Panel(
        modifier: Modifier,
        content: @Composable ColumnScope.() -> Unit,
    ) = Kraft(modifier, content = content)

    @Composable
    override fun Button(
        spec: ButtonSpec,
        onClick: () -> Unit,
        modifier: Modifier,
    ) = Pancarte(spec, onClick, modifier)

    @Composable
    override fun IconButton(
        spec: IconSpec,
        onClick: () -> Unit,
        modifier: Modifier,
    ) = Etiquette(spec, onClick, modifier)

    @Composable
    override fun Notice(
        text: String,
        tone: NoticeTone,
        icon: ImageVector?,
        modifier: Modifier,
    ) = Consigne(text, tone, icon, modifier)

    @Composable
    override fun Gauge(
        fraction: Float,
        modifier: Modifier,
    ) = Surligneur(fraction, modifier)
}
