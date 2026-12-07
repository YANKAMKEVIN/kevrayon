package dev.kevin.kevrayon.ui.etal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import dev.kevin.kevrayon.ui.theme.EtalColors
import dev.kevin.kevrayon.ui.theme.Spacing

/**
 * Le panneau du jeu : un carton kraft découpé, bordé au marqueur, avec son ombre dure, tenu sur l'étal
 * par un bout de ruban adhésif en haut. [face] permet le même carton en blanc ou en fluo.
 */
@Composable
fun Kraft(
    modifier: Modifier = Modifier,
    seed: Int = KRAFT_SEED,
    face: Color = EtalColors.Kraft,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = remember(seed) { CutShape(seed) }
    Column(
        modifier
            .carton(shape, face)
            .drawWithContent {
                drawContent()
                drawTape(Offset(size.width / 2, 0f), tilt = if (seed % 2 == 0) TAPE_TILT else -TAPE_TILT)
            }.padding(horizontal = Spacing.l, vertical = Spacing.l),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
        content = content,
    )
}

/** Un bout de ruban adhésif translucide, centré sur [center], un peu de travers. */
fun DrawScope.drawTape(
    center: Offset,
    tilt: Float = TAPE_TILT,
) {
    val w = TAPE_WIDTH.toPx()
    val h = TAPE_HEIGHT.toPx()
    rotate(tilt, center) {
        drawRect(EtalColors.Tape, Offset(center.x - w / 2, center.y - h / 2), Size(w, h))
    }
}

private const val KRAFT_SEED = 7
private const val TAPE_TILT = -6f
private val TAPE_WIDTH = 64.dp
private val TAPE_HEIGHT = 18.dp
