package app.notekea.chat.presentation.view

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.use
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.writing.NoteDraft
import app.notekea.chat.presentation.model.ActionStatus
import app.notekea.chat.presentation.model.ChatAction
import app.notekea.chat.presentation.model.ChatPreviewData
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.core.presentation.platform.LocalPlatformConventions
import app.notekea.tree.presentation.view.UnclearTodayDialog
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File
import java.util.Locale
import kotlin.test.Test

/** Temporary, never committed: the chat's new cards as images, in app/build/final-cards. */
class FinalCardsRenderTest {
    @Test
    fun `heading places and lines gone`() = render("1-places-and-lines-gone", 760) {
        Card(
            ActionStep(
                ActionKind.APPEND_TEXT,
                listOf(WEEK),
                text = "Pack the tent the night before.",
                places = mapOf(WEEK to listOf("Week › Plan (1/2)"))
            ),
            ActionStep(
                ActionKind.ADD_TASK,
                listOf(WEEK),
                text = "Call Ana",
                places = mapOf(WEEK to listOf("Week › Tasks"))
            ),
            ActionStep(
                ActionKind.REWRITE_NOTE,
                listOf(PACKING),
                content = listOf(NoteDraft(PACKING, "# Packing\n\n## Kitchen\n- Stove\n- 2 pots\n\n## Sleep\n- Tent")),
                gone = listOf("Rope", "Call Ana", "Soap"),
                dropped = listOf("45")
            )
        )
    }

    @Test
    fun `study cards shown`() = render("2-study-cards", 460) {
        Card(
            ActionStep(
                ActionKind.MAKE_CARDS,
                listOf(CELL),
                text = "\n\n## Flashcards\n\n#flashcards\n\n" +
                    "What does a cell divide by?::Mitosis <!--source: The cell divides by mitosis.-->\n" +
                    "Where is the DNA?::In the nucleus <!--source: The DNA is in the nucleus.-->\n" +
                    "What makes its energy?::The mitochondria <!--source: Its energy is made in the mitochondria.-->\n",
                places = mapOf(CELL to listOf("Cell"))
            )
        )
    }

    @Test
    fun `a reminder`() = render("3-reminder", 380) {
        Shown(
            ChatAction(
                ActionStatus.PROPOSED,
                steps = listOf(
                    ActionStep(ActionKind.ADD_TASK, listOf(WEEK), text = "Call the dentist at 9 📅 2026-12-29")
                ),
                leftOut = listOf(ActionProblem.NoReminders)
            )
        )
    }

    @Test
    fun `today's note in doubt on the card`() = render("4-today-in-doubt-card", 460) {
        Shown(
            ChatAction(
                ActionStatus.PROPOSED,
                steps = listOf(ActionStep(ActionKind.ADD_TASK, text = "Call Ana")),
                problem = ActionProblem.DayUnclear(TODAY, listOf(UNCLEAR))
            )
        )
    }

    @Test
    fun `today's note in doubt from the sidebar`() = render("5-today-in-doubt-sidebar", 400, 620) {
        UnclearTodayDialog(
            NotesError.DayUnclear(TODAY, listOf(UNCLEAR)),
            PreviewPlatformConventions.linux,
            {},
            {}
        )
    }

    @Test
    fun `an answer above its table`() = render("6-answer-above-table", 420) {
        ChatMessages(
            listOf(
                ChatPreviewData.answered.copy(
                    question = "Which books did I rate 4 or more?",
                    answer = "You rated two books four or more: **Dune**, with a 5, and Deep Work, with a 4.",
                    sources = emptyList(),
                    outcome = TurnOutcome.ANSWERED,
                    action = ChatPreviewData.found
                )
            ),
            {}
        )
    }

    @Composable
    private fun Card(vararg steps: ActionStep) = Shown(ChatAction(ActionStatus.PROPOSED, steps = steps.toList()))

    @Composable
    private fun Shown(action: ChatAction) = ChatActionView(1, action, {})

    // Resources and Markdown are read in the background: frames are drawn until they are in.
    private fun render(name: String, height: Int, width: Int = WIDTH, content: @Composable () -> Unit) {
        Locale.setDefault(Locale.ENGLISH)

        UiThread.run {
            ImageComposeScene(width * SCALE, height * SCALE, Density(SCALE.toFloat())) {
                CompositionLocalProvider(LocalPlatformConventions provides PreviewPlatformConventions.linux) {
                    NotekeaTheme(false) {
                        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                            Box(Modifier.padding(16.dp)) { content() }
                        }
                    }
                }
            }.use { scene ->
                var image: Image? = null

                repeat(FRAMES) { frame ->
                    image = scene.render(frame * FRAME_NANOS)
                    Thread.sleep(PAUSE_MILLIS)
                }

                val file = File("build/final-cards/$name.png")
                file.parentFile.mkdirs()
                file.writeBytes(checkNotNull(image?.encodeToData(EncodedImageFormat.PNG)).bytes)
                println("RENDERED ${file.absolutePath} ${file.length()}")
            }
        }
    }

    private companion object {
        const val WIDTH = 380
        const val SCALE = 2
        const val FRAMES = 60
        const val FRAME_NANOS = 16_000_000L
        const val PAUSE_MILLIS = 20L
        val WEEK = RelativePath("Trips/Week.md")
        val PACKING = RelativePath("Trips/Packing.md")
        val CELL = RelativePath("Biology/Cell.md")
        val UNCLEAR = RelativePath("Diary/28 كانون الأول 2026.md")
        val TODAY = CalendarDate(2026, 12, 28)
    }
}
