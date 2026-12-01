package dev.kevin.kevrayon.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import dev.kevin.kevrayon.domain.model.Level
import dev.kevin.kevrayon.domain.model.Move
import dev.kevin.kevrayon.domain.model.Place
import dev.kevin.kevrayon.domain.session.Hint
import dev.kevin.kevrayon.game.GameEvent
import dev.kevin.kevrayon.game.GameUiState
import dev.kevin.kevrayon.scene.BoardGeometry
import dev.kevin.kevrayon.scene.BoardScene
import dev.kevin.kevrayon.ui.components.LocalAnimated
import dev.kevin.kevrayon.ui.components.RayonIcons
import dev.kevin.kevrayon.ui.text.placeLabel
import dev.kevin.kevrayon.ui.text.placeStatus
import dev.kevin.kevrayon.ui.theme.Dimens
import dev.kevin.kevrayon.ui.theme.RayonColors
import dev.kevin.kevrayon.ui.theme.RayonTheme
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Le plateau : les étals, dessinés d'après la scène à l'instant présent. Il ne redessine en continu
 * que pendant une animation ou un glisser ; au repos, il ne coûte rien. On joue en glissant une
 * marchandise vers une place libre (aperçu de la place visée avant de lâcher), ou en touchant la
 * marchandise puis la place. Chaque place est une cible tactile lisible par un lecteur d'écran.
 */
@Composable
fun BoardView(
    state: GameUiState,
    scene: BoardScene,
    now: () -> Long,
    onEvent: (GameEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val level = state.game.level
    val animated = LocalAnimated.current
    val advised: Move? = (state.hint as? Hint.Play)?.move ?: state.pointAt
    var frame by remember { mutableLongStateOf(now()) }
    val drag = remember { Drag() }
    val pulsing = animated && advised != null
    LaunchedEffect(state.game, state.blocked?.stamp, pulsing) {
        do {
            withFrameNanos { }
            frame = now()
        } while (scene.animating(frame) || pulsing)
    }
    val current by rememberUpdatedState(state)
    val send by rememberUpdatedState(onEvent)
    val measurer = rememberTextMeasurer()
    val lockStyle = RayonTheme.type.number
    BoxWithConstraints(modifier.fillMaxSize()) {
        val g =
            remember(constraints.maxWidth, constraints.maxHeight, level) {
                BoardGeometry(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(), level)
            }
        val beat = if (animated) (sin(frame % GLOW_MS / GLOW_MS.toFloat() * 2 * PI.toFloat()) + 1f) / 2f else 1f
        val held = drag.from ?: state.selected
        val target = drag.finger?.let { g.hit(it.x, it.y) }?.takeIf { it.shelf != held?.shelf && state.game.at(it) == null }
        val marks = Marks(held, drag.finger, target, advised?.from, advised?.to, beat)
        Box(
            Modifier
                .fillMaxSize()
                .dragGoods(g, drag, { current }, { send(it) }),
        ) {
            Canvas(Modifier.fillMaxSize().testTag("plateau")) {
                drawBoard(g, state.game, scene, frame, marks, measurer, lockStyle)
            }
            for (s in level.shelves.indices) {
                for (pos in 0 until Level.WIDTH) PlaceTarget(Place(s, pos), g, state) { onEvent(GameEvent.PlaceTapped(it)) }
            }
            val point = state.pointAt
            if (point != null && drag.from == null) TutorialHand(point, g, frame, animated)
        }
    }
}

/** Le glisser en cours : la marchandise saisie et le doigt. */
private class Drag {
    var from by mutableStateOf<Place?>(null)
    var finger by mutableStateOf<Offset?>(null)

    fun clear() {
        from = null
        finger = null
    }
}

/**
 * Glisser une marchandise vers une place : on la saisit, la place visée s'éclaire, on lâche. Une
 * marchandise d'une étagère sous clé ne se saisit pas : le toucher explique pourquoi.
 */
private fun Modifier.dragGoods(
    g: BoardGeometry,
    drag: Drag,
    state: () -> GameUiState,
    send: (GameEvent) -> Unit,
): Modifier =
    pointerInput(g) {
        detectDragGestures(
            onDragStart = { o ->
                val p = g.hit(o.x, o.y)
                val game = state().game
                if (p != null && game.at(p) != null) {
                    if (game.isLocked(p.shelf)) {
                        send(GameEvent.PlaceTapped(p))
                    } else {
                        drag.from = p
                        drag.finger = o
                    }
                }
            },
            onDragEnd = {
                val from = drag.from
                val to = drag.finger?.let { g.hit(it.x, it.y) }
                if (from != null && to != null && to != from) send(GameEvent.Dropped(from, to))
                drag.clear()
            },
            onDragCancel = { drag.clear() },
            onDrag = { change, amount ->
                change.consume()
                drag.finger = drag.finger?.plus(amount)
            },
        )
    }

/** Cible tactile d'une place : toute sa case, au moins 44 dp. */
@Composable
private fun PlaceTarget(
    place: Place,
    g: BoardGeometry,
    state: GameUiState,
    onTap: (Place) -> Unit,
) {
    val density = LocalDensity.current
    val label = placeLabel(state.game.at(place))
    val status = placeStatus(state.game.isLocked(place.shelf), state.selected == place)
    val tl = g.cellTopLeft(place)
    Box(
        Modifier
            .offset { IntOffset(tl.x.roundToInt(), tl.y.roundToInt()) }
            .size(with(density) { g.slot.toDp() })
            .testTag("place-${place.shelf}-${place.pos}")
            .semantics {
                contentDescription = label
                if (status != null) stateDescription = status
            }.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
            ) { onTap(place) },
    )
}

/** La main du tutoriel glisse de la marchandise à montrer jusqu'à sa place, en boucle. */
@Composable
private fun TutorialHand(
    move: Move,
    g: BoardGeometry,
    frame: Long,
    animated: Boolean,
) {
    val density = LocalDensity.current
    val hand = with(density) { Dimens.hand.toPx() }
    val phase = if (animated) (frame % HAND_MS) / HAND_MS.toFloat() else HAND_REST
    val travel = BoardGeometry.easeOut(((phase - HAND_WAIT) / HAND_TRAVEL).coerceIn(0f, 1f))
    val a = g.centerOf(move.from)
    val b = g.centerOf(move.to)
    val x = a.x + (b.x - a.x) * travel
    val y = a.y + (b.y - a.y) * travel
    Icon(
        RayonIcons.Hand,
        contentDescription = null,
        tint = RayonColors.Ink,
        modifier =
            Modifier
                .offset { IntOffset((x - hand * HAND_TIP_X).roundToInt(), (y - hand * HAND_TIP_Y).roundToInt()) }
                .size(Dimens.hand),
    )
}

private const val GLOW_MS = 1100L
private const val HAND_MS = 1800L
private const val HAND_WAIT = 0.15f
private const val HAND_TRAVEL = 0.55f
private const val HAND_REST = 0f
private const val HAND_TIP_X = 0.38f
private const val HAND_TIP_Y = 0.12f
