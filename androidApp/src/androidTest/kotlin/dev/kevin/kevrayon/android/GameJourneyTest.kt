package dev.kevin.kevrayon.android

import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.kevin.kevrayon.domain.campaign.Campaign
import dev.kevin.kevrayon.domain.model.GameState
import dev.kevin.kevrayon.domain.model.Level
import dev.kevin.kevrayon.domain.model.Move
import dev.kevin.kevrayon.domain.model.MoveResult
import dev.kevin.kevrayon.domain.model.Place
import dev.kevin.kevrayon.domain.model.Status
import dev.kevin.kevrayon.domain.rules.Rules
import dev.kevin.kevrayon.domain.solver.Solver
import dev.kevin.kit.i18n.AppLanguage
import dev.kevin.kit.i18n.LanguagePreference
import dev.kevin.kit.ui.AndroidStore
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Parcours complet sur un vrai Android : accueil, premier niveau gagné en un geste, niveaux suivants,
 * glisser une marchandise, échec annulé, retour système (pause), reprise après fermeture, carnet et réglages.
 * Mesure le temps jusqu'au premier geste et prend une capture à chaque étape (récupérées par la CI).
 */
@RunWith(AndroidJUnit4::class)
class GameJourneyTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private lateinit var scenario: ActivityScenario<MainActivity>
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private var launchedAt = 0L

    @Before
    fun launch() {
        context
            .getSharedPreferences("kevrayon", 0)
            .edit()
            .clear()
            .commit()
        // La CI tourne en anglais : on fixe le français, langue des textes vérifiés.
        LanguagePreference(AndroidStore(context, "kevrayon")).select(AppLanguage.FRENCH)
        launchedAt = SystemClock.elapsedRealtime()
        scenario = ActivityScenario.launch(Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_FAST, true))
    }

    @After
    fun close() = scenario.close()

    private fun ComposeTestRule.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeTestRule.waitTag(tag: String) = waitUntil(TIMEOUT) { exists(tag) }

    private fun ComposeTestRule.waitGone(tag: String) = waitUntil(TIMEOUT) { !exists(tag) }

    private fun ComposeTestRule.tap(tag: String) {
        waitTag(tag)
        onNodeWithTag(tag).performClick()
        waitForIdle()
    }

    private fun capture(name: String) {
        rule.waitForIdle()
        val shot: Bitmap = instrumentation.uiAutomation.takeScreenshot() ?: return
        val dir = File(context.getExternalFilesDir(null), "captures").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it) }
    }

    private fun tagOf(place: Place) = "place-${place.shelf}-${place.pos}"

    /** Un geste au toucher : la marchandise, puis la place où la poser. */
    private fun play(move: Move) {
        rule.tap(tagOf(move.from))
        rule.tap(tagOf(move.to))
    }

    private fun win(number: Int) {
        Solver.solve(Rules.initial(Campaign.level(number))).moves.forEach { play(it) }
        rule.waitTag("victoire")
    }

    /** Une suite de gestes qui mène à l'échec : les pires gestes d'abord, sans repasser par une position vue. */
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

    @Test
    fun deLAccueilAuSixiemeNiveau() {
        // Premier geste : accueil, un bouton, le plateau. Moins de dix secondes, deux écrans.
        rule.waitTag("ecran-accueil")
        capture("01-accueil")
        rule.tap("jouer")
        rule.waitTag("place-0-0")
        val firstGesture = SystemClock.elapsedRealtime() - launchedAt
        assertTrue("Premier geste possible après $firstGesture ms", firstGesture < FIRST_GESTURE_MS)
        capture("02-niveau-1")
        play(Move(Place(1, 1), Place(0, 2)))
        rule.waitTag("victoire")
        capture("03-victoire")
        rule.tap("suivant")
        rule.waitGone("victoire")

        // Niveau 2 : une marchandise tenue est mise en avant avant d'être posée.
        val two = Solver.solve(Rules.initial(Campaign.level(2))).moves
        rule.tap(tagOf(two.first().from))
        capture("04-tenue")
        rule.tap(tagOf(two.first().from))
        win(2)
        rule.tap("suivant")
        rule.waitGone("victoire")
        win(LAST_LESSON - 1)
        rule.tap("suivant")
        rule.waitGone("victoire")
        capture("05-niveau-4")
        win(LAST_LESSON)
        rule.tap("suivant")
        rule.waitGone("victoire")

        // Niveau 5 : échec, expliqué, annulé d'un toucher.
        checkNotNull(losingLine(Campaign.level(LOSS_LEVEL))).forEach { play(it) }
        rule.waitTag("echec")
        capture("06-echec")
        rule.tap("annuler-dernier")
        rule.waitGone("echec")
        rule.tap("recommencer")
        win(LOSS_LEVEL)
        rule.tap("suivant")
        rule.waitGone("victoire")

        // Niveau 6 : un coup, retour système (pause), puis l'appli se ferme et reprend la partie.
        val six = Solver.solve(Rules.initial(Campaign.level(LOSS_LEVEL + 1))).moves
        play(six.first())
        scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitTag("pause-fenetre")
        capture("07-pause")
        rule.tap("accueil")
        rule.waitTag("ecran-accueil")
        capture("08-accueil-en-cours")
        scenario.recreate()
        rule.waitTag("ecran-accueil")
        rule.tap("jouer")
        rule.waitTag("ecran-partie")
        capture("09-reprise")
        six.drop(1).forEach { play(it) }
        rule.waitTag("victoire")
        rule.tap("victoire-accueil")
        rule.waitTag("ecran-accueil")

        // Carnet de route et réglages.
        rule.tap("carnet")
        rule.waitTag("ecran-carnet")
        capture("10-carnet")
        rule.tap("retour")
        rule.waitTag("ecran-accueil")
        rule.tap("reglages")
        rule.waitTag("ecran-reglages")
        capture("11-reglages")
        rule.tap("retour")
        rule.waitTag("ecran-accueil")
    }

    private companion object {
        const val TIMEOUT = 30_000L
        const val PNG_QUALITY = 100
        const val FIRST_GESTURE_MS = 10_000L
        const val LAST_LESSON = 4
        const val LOSS_LEVEL = 5
        const val LOSS_DEPTH = 40
        const val LOSS_BUDGET = 20_000
    }
}
