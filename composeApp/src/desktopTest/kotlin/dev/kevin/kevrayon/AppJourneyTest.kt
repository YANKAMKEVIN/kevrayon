package dev.kevin.kevrayon

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.kevin.kevrayon.di.appModules
import dev.kevin.kevrayon.domain.campaign.Campaign
import dev.kevin.kevrayon.domain.campaign.Daily
import dev.kevin.kevrayon.domain.model.GameState
import dev.kevin.kevrayon.domain.model.Level
import dev.kevin.kevrayon.domain.model.Move
import dev.kevin.kevrayon.domain.model.MoveResult
import dev.kevin.kevrayon.domain.model.Place
import dev.kevin.kevrayon.domain.model.Progress
import dev.kevin.kevrayon.domain.model.Status
import dev.kevin.kevrayon.domain.repository.ProgressRepository
import dev.kevin.kevrayon.domain.rules.Rules
import dev.kevin.kevrayon.domain.solver.Solver
import dev.kevin.kevrayon.domain.usecase.TodayUseCase
import dev.kevin.kevrayon.presentation.AppConfig
import dev.kevin.kevrayon.presentation.home.HomeViewModel
import dev.kevin.kit.i18n.AppLanguage
import dev.kevin.kit.i18n.LanguagePreference
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.ui.NoHaptics
import dev.kevin.kit.ui.NoSounds
import dev.kevin.kit.ui.PlatformServices
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/**
 * Parcours de l'interface complète (bureau, écran de téléphone en portrait) : du premier lancement au
 * premier coffre, avec échec annulé, pause, reprise, indice, marché du jour, carnet et réglages.
 * Puis les contrôles d'ergonomie de la grille QA : écrans avant de jouer, taille des cibles, place du
 * bouton principal, aucun toucher sans effet.
 */
@OptIn(ExperimentalTestApi::class)
class AppJourneyTest {
    @BeforeTest
    fun start() {
        stopKoin()
        // La CI tourne en anglais : on fixe le français, langue des textes vérifiés.
        val store = MemoryStore().also { LanguagePreference(it).select(AppLanguage.FRENCH) }
        startKoin {
            modules(
                appModules(
                    PlatformServices(store, NoHaptics, NoSounds, edgeSwipeBack = false),
                    AppConfig(fast = true, version = "test"),
                ),
            )
        }
    }

    @AfterTest
    fun stop() = stopKoin()

    private val progress: Progress
        get() =
            GlobalContext
                .get()
                .get<ProgressRepository>()
                .progress.value

    private fun ComposeUiTest.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.waitTag(tag: String) = waitUntil(timeoutMillis = TIMEOUT) { exists(tag) }

    private fun ComposeUiTest.waitGone(tag: String) = waitUntil(timeoutMillis = TIMEOUT) { !exists(tag) }

    private fun ComposeUiTest.tap(tag: String) {
        waitTag(tag)
        onNodeWithTag(tag).performClick()
        waitForIdle()
    }

    /** Toucher dans un écran qui défile : le bouton est d'abord amené à l'écran. */
    private fun ComposeUiTest.scrollTap(tag: String) {
        waitTag(tag)
        onNodeWithTag(tag).performScrollTo()
        onNodeWithTag(tag).performClick()
        waitForIdle()
    }

    private fun tagOf(place: Place) = "place-${place.shelf}-${place.pos}"

    /** Un geste au toucher : la marchandise, puis la place où la poser. */
    private fun ComposeUiTest.play(move: Move) {
        tap(tagOf(move.from))
        tap(tagOf(move.to))
    }

    private fun solution(level: Level): List<Move> = Solver.solve(Rules.initial(level)).moves

    /**
     * Une suite de gestes qui mène à l'échec : on essaie d'abord les pires gestes (ceux qui vident une
     * étagère et font avancer le fond), sans repasser par une position déjà vue.
     */
    private fun losingLine(level: Level): List<Move>? {
        val seen = HashSet<String>()
        var budget = LOSS_BUDGET

        fun search(
            state: GameState,
            depth: Int,
        ): List<Move>? {
            if (state.status == Status.LOST) return emptyList()
            if (depth == 0 || state.status != Status.PLAYING || budget-- <= 0) return null
            if (!seen.add(state.fronts.toString())) return null
            for (move in Solver.ordered(state).reversed()) {
                val next = (Rules.play(state, move) as MoveResult.Moved).state
                search(next, depth - 1)?.let { return listOf(move) + it }
            }
            return null
        }
        return search(Rules.initial(level), LOSS_DEPTH)
    }

    private fun ComposeUiTest.win(
        level: Level,
        moves: List<Move> = solution(level),
    ) {
        moves.forEach { play(it) }
        waitTag("victoire")
    }

    @Test
    fun `du premier lancement au premier coffre - puis marche du jour - carnet et reglages`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { Phone { App() } }
            firstLevels()
            failThenUndo()
            pauseThenResume()
            reachFirstChest()
            dailyRun()
            albumAndSettings()
        }

    /** Un écran, un bouton : le premier niveau se gagne en un geste, la main du tutoriel le montre. */
    private fun ComposeUiTest.firstLevels() {
        waitTag("ecran-accueil")
        assertFalse(exists("jour"))
        tap("jouer")
        waitTag("ecran-partie")
        assertTrue(exists("conseil"))
        play(Move(Place(1, 1), Place(0, 2)))
        waitTag("victoire")
        assertEquals(2, progress.level)
        assertEquals(listOf(3), progress.stars)
        next()

        // Toucher une place vide sans rien tenir ne fait rien, et rien n'est sauvegardé.
        val two = Campaign.level(2)
        val empty =
            two.shelves.indices.flatMap { s -> (0 until Level.WIDTH).map { Place(s, it) } }.first {
                Rules.initial(two).at(it) ==
                    null
            }
        tap(tagOf(empty))
        assertTrue(exists("conseil"))
        assertNull(progress.run)
        for (n in 2..LAST_LESSON) {
            win(Campaign.level(n))
            next()
        }
    }

    /** Niveau 5 : un échec s'explique et s'annule d'un toucher ; puis on recommence et on gagne. */
    private fun ComposeUiTest.failThenUndo() {
        val five = Campaign.level(LAST_LESSON + 1)
        assertNotNull(losingLine(five)).forEach { play(it) }
        waitTag("echec")
        tap("annuler-dernier")
        waitGone("echec")
        tap("recommencer")
        assertNull(progress.run)
        win(five)
        next()
    }

    /** Niveau 6 : un geste, pause, accueil ; la partie est gardée et reprend là où elle en était. */
    private fun ComposeUiTest.pauseThenResume() {
        val level = Campaign.level(LAST_LESSON + 2)
        val moves = solution(level)
        play(moves.first())
        tap("pause")
        waitTag("pause-fenetre")
        tap("reprendre")
        waitGone("pause-fenetre")
        tap("pause")
        tap("accueil")
        waitTag("ecran-accueil")
        assertEquals(listOf(moves.first().encode()), progress.run?.moves)
        assertEquals(progress.level > HomeViewModel.DAILY_FROM, exists("jour"))
        tap("jouer")
        waitTag("ecran-partie")
        tap("indice")
        waitUntil(timeoutMillis = TIMEOUT) { progress.run?.hints == 1 }
        win(level, moves.drop(1))
        assertEquals(1, progress.stars.last())
        next()
    }

    /** Jusqu'au niveau 10 : le coffre du premier marché s'ouvre. */
    private fun ComposeUiTest.reachFirstChest() {
        for (n in LAST_LESSON + 3..Campaign.STAGE) {
            win(Campaign.level(n))
            if (n < Campaign.STAGE) next()
        }
        assertTrue(exists("coffre"))
        assertEquals(Campaign.STAGE + 1, progress.level)
        tap("victoire-accueil")
        waitTag("ecran-accueil")
    }

    /** Marché du jour : une victoire fait naître la série, puis il se ferme jusqu'à demain. */
    private fun ComposeUiTest.dailyRun() {
        val day = GlobalContext.get().get<TodayUseCase>()()
        tap("jour")
        waitTag("ecran-partie")
        win(Daily.level(day))
        assertEquals(1, progress.daily.streak)
        tap("suivant")
        waitTag("ecran-accueil")
        tap("jour")
        assertTrue(exists("ecran-accueil"))
    }

    private fun ComposeUiTest.albumAndSettings() {
        tap("carnet")
        waitTag("ecran-carnet")
        assertTrue(exists("marche-0"))
        tap("retour")
        waitTag("ecran-accueil")
        tap("reglages")
        waitTag("ecran-reglages")
        scrollTap("vibrations")
        assertFalse(progress.settings.haptics)
        tap("retour")
        waitTag("ecran-accueil")
    }

    private fun ComposeUiTest.next() {
        tap("suivant")
        waitGone("victoire")
    }

    @Test
    fun `ergonomie - un seul ecran avant de jouer - bouton principal sous le pouce - cibles d'au moins 44 dp`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { Phone { App() } }
            waitTag("ecran-accueil")

            // Le bouton principal : au moins 240 x 52 dp, centré entre 72 et 79 % de la hauteur.
            val play = onNodeWithTag("jouer").fetchSemanticsNode()
            assertTrue(play.size.width >= MAIN_WIDTH && play.size.height >= MAIN_HEIGHT, "bouton principal : ${play.size}")
            val center = play.boundsInRoot.center.y / PHONE_HEIGHT
            assertTrue(center in MAIN_FROM..MAIN_TO, "bouton principal à ${center * PERCENT} % de la hauteur")
            assertTargets("accueil")

            // Un toucher, et on joue : le plateau est le deuxième écran.
            tap("jouer")
            waitTag("ecran-partie")
            assertTrue(exists("place-0-0"))
            assertTargets("niveau 1")
            tap("pause")
            waitTag("pause-fenetre")
            assertTargets("pause")
            tap("reprendre")
            play(Move(Place(1, 1), Place(0, 2)))
            waitTag("victoire")
            assertTargets("victoire")
        }

    @Test
    fun `ergonomie - les cibles restent assez grandes sur les plateaux les plus denses`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { Phone { App() } }
            waitTag("ecran-accueil")
            for (level in listOf(Campaign.STAGE * 2, Campaign.STAGE * 4, Campaign.LEVELS)) {
                GlobalContext.get().get<ProgressRepository>().update { Progress(level = level, stars = List(level - 1) { 1 }) }
                waitForIdle()
                tap("jouer")
                waitTag("ecran-partie")
                assertTargets("niveau $level")
                val lost = losingLine(Campaign.level(level))
                if (lost != null) {
                    lost.forEach { play(it) }
                    waitTag("echec")
                    assertTargets("échec du niveau $level")
                    tap("rejouer")
                    waitGone("echec")
                }
                tap("pause")
                tap("accueil")
                waitTag("ecran-accueil")
            }
        }

    @Test
    fun `aucun toucher sans effet a l'accueil - chaque bouton mene quelque part`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            GlobalContext.get().get<ProgressRepository>().update { Progress(level = 8, stars = List(7) { 2 }) }
            setContent { Phone { App() } }
            waitTag("ecran-accueil")
            val clickable = onAllNodes(hasClickAction()).fetchSemanticsNodes().size
            val destinations =
                listOf("jouer" to "ecran-partie", "jour" to "ecran-partie", "carnet" to "ecran-carnet", "reglages" to "ecran-reglages")
            assertEquals(destinations.size, clickable)
            destinations.forEach { (button, screen) ->
                tap(button)
                waitTag(screen)
                if (screen == "ecran-partie") {
                    tap("pause")
                    tap("accueil")
                } else {
                    tap("retour")
                }
                waitTag("ecran-accueil")
            }
        }

    /** Toute cible tactile à l'écran mesure au moins 44 dp dans ses deux dimensions. */
    private fun ComposeUiTest.assertTargets(where: String) {
        waitForIdle()
        val nodes = onAllNodes(hasClickAction()).fetchSemanticsNodes()
        assertTrue(nodes.isNotEmpty(), "$where : aucune cible")
        nodes.forEach { node ->
            val size = node.size
            assertTrue(size.width >= MIN_TARGET && size.height >= MIN_TARGET, "$where : cible de ${size.width} x ${size.height} dp")
        }
    }

    private companion object {
        const val TIMEOUT = 20_000L
        const val LOSS_DEPTH = 40
        const val LOSS_BUDGET = 20_000
        const val LAST_LESSON = 4
        const val MIN_TARGET = 44
        const val MAIN_WIDTH = 240
        const val MAIN_HEIGHT = 52
        const val MAIN_FROM = 0.72f
        const val MAIN_TO = 0.79f
        const val PERCENT = 100
        val TEST_TIMEOUT = 5.minutes
    }
}

private const val PHONE_WIDTH = 360
private const val PHONE_HEIGHT = 800

/** Cycle de vie « au premier plan » : la fenêtre de bureau le fournit, pas l'hôte de test. */
private class ResumedOwner : LifecycleOwner {
    private val registry = LifecycleRegistry.createUnsafe(this)
    override val lifecycle: Lifecycle get() = registry

    init {
        registry.currentState = Lifecycle.State.RESUMED
    }
}

/** L'appli dans un petit écran de téléphone en portrait, 360 x 800 dp (densité 1 : un pixel vaut un dp). */
@Composable
private fun Phone(content: @Composable () -> Unit) {
    val owner = remember { ResumedOwner() }
    CompositionLocalProvider(LocalLifecycleOwner provides owner) {
        Box(Modifier.size(PHONE_WIDTH.dp, PHONE_HEIGHT.dp)) { content() }
    }
}
