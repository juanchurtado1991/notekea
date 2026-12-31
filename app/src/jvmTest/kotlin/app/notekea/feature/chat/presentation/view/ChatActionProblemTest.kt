package app.notekea.feature.chat.presentation.view

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.core.download.domain.DownloadError
import app.notekea.core.download.domain.InstallProgress
import app.notekea.core.download.domain.InstallSession
import app.notekea.core.web.domain.BrowserState
import app.notekea.core.web.domain.PageProblem
import app.notekea.core.web.presentation.LocalWebBrowser
import app.notekea.core.web.presentation.WebBrowserControls
import app.notekea.core.web.presentation.WebBrowserIntent
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.language.ReplyLanguage
import app.notekea.feature.chat.presentation.model.ActionStatus
import app.notekea.feature.chat.presentation.model.ChatAction
import app.notekea.feature.chat.presentation.model.ChatIntent
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ChatActionProblemTest {
    @Test
    fun `a page that was not read is said to be a page not read, not a note that is missing`() = runComposeUiTest {
        val action = ChatAction(ActionStatus.FAILED, problem = ActionProblem.PageUnread(PAGE))

        setContent {
            NotekeaTheme(false) {
                ChatActionView(1, action, {})
            }
        }

        onNodeWithText(UNREAD).assertExists()
    }

    @Test
    fun `a page with no browser to read it offers one with its size, and goes on with the request once it is there`() =
        runComposeUiTest {
            val asked = mutableListOf<ChatIntent>()
            val action =
                ChatAction(ActionStatus.FAILED, problem = ActionProblem.PageFailed(PageProblem.NO_BROWSER, PAGE))

            val browser = WebBrowserControls(BrowserState(downloadBytes = 132_000_000)) { intent ->
                (intent as? WebBrowserIntent.OnDownload)?.onReady?.invoke()
            }

            setContent {
                NotekeaTheme(false) {
                    CompositionLocalProvider(
                        LocalWebBrowser provides browser
                    ) { ChatActionView(7, action, { asked += it }) }
                }
            }

            onNodeWithText("Download the browser", substring = true).assertTextContains("MB", substring = true)
            onNodeWithText("Download the browser", substring = true).performClick()

            assertEquals(listOf<ChatIntent>(ChatIntent.OnRetry(7)), asked)
        }

    @Test
    fun `where a downloaded browser would not run, none is offered, and what to install is said`() = runComposeUiTest {
        val asked = mutableListOf<ChatIntent>()
        val action = ChatAction(ActionStatus.FAILED, problem = ActionProblem.PageFailed(PageProblem.NO_BROWSER))
        val browser = WebBrowserControls(BrowserState(downloadBytes = 132_000_000, isDownloadable = false))

        setContent {
            NotekeaTheme(false) {
                CompositionLocalProvider(
                    LocalWebBrowser provides browser
                ) { ChatActionView(7, action, { asked += it }) }
            }
        }

        onNodeWithText("Download the browser", substring = true).assertDoesNotExist()
        onNodeWithText("Install Google Chrome or Microsoft Edge", substring = true).assertExists()
        onNodeWithText("Go on").performClick()

        assertEquals(listOf<ChatIntent>(ChatIntent.OnRetry(7)), asked)
    }

    @Test
    fun `a browser is offered in the language of the question, its download too`() = runComposeUiTest {
        val action = ChatAction(ActionStatus.FAILED, problem = ActionProblem.PageFailed(PageProblem.NO_BROWSER))
        val downloading = InstallSession(Unit, InstallProgress.Downloading(33_000_000, 132_000_000))
        var state by mutableStateOf(BrowserState(downloadBytes = 132_000_000))

        setContent {
            NotekeaTheme(false) {
                CompositionLocalProvider(
                    LocalReplyLanguage provides ReplyLanguage.SPANISH,
                    LocalWebBrowser provides WebBrowserControls(state)
                ) { ChatActionView(7, action, {}) }
            }
        }

        listOf("Para leer páginas web necesito", "Notekea puede descargar", "Descargar el navegador · 132 MB")
            .forEach { onNodeWithText(it, substring = true).assertExists() }

        state = state.copy(installation = downloading)
        listOf("33 MB de 132 MB", "Pausar", "Cancelar").forEach { onNodeWithText(it, substring = true).assertExists() }

        state = state.copy(installation = downloading.copy(progress = InstallProgress.Failed(DownloadError.Network)))
        onNodeWithText("La descarga se detuvo", substring = true).assertExists()
    }

    @Test
    fun `each thing left out of the card is said, a due day no line gives too`() = runComposeUiTest {
        val action = ChatAction(
            ActionStatus.PROPOSED,
            steps = listOf(ActionStep(ActionKind.ADD_TASK, listOf(RelativePath("Trip.md")), text = "book the ferry")),
            leftOut = listOf(
                ActionProblem.PageUnread(PAGE),
                ActionProblem.DayUnasked(listOf("2027-05-08")),
                ActionProblem.NotesUnasked(listOf("Books/Sapiens"))
            )
        )

        setContent {
            NotekeaTheme(false) {
                ChatActionView(1, action, {})
            }
        }

        onNodeWithText("Not on the card: $UNREAD").assertExists()
        onNodeWithText(DAY_LEFT_OUT).assertExists()
        onNodeWithText(NOTE_LEFT_OUT).assertExists()
    }

    @Test
    fun `what the card before it had is said in the language of the question, with where it was and its text`() =
        runComposeUiTest {
            val trip = listOf(RelativePath("Trip.md"))

            val left = listOf(
                ActionStep(ActionKind.ADD_TASK, trip, text = "book the ferry", due = "2027-05-08"),
                ActionStep(ActionKind.CHANGE_LINE, trip, text = "Call Ben", line = "Call Ana", section = "Home")
            )

            val action = ChatAction(
                ActionStatus.PROPOSED,
                steps = listOf(ActionStep(ActionKind.ADD_TAG, trip, tag = "sea")),
                leftOut = left.map { ActionProblem.NotCarried(it) }
            )

            setContent {
                NotekeaTheme(false) {
                    CompositionLocalProvider(LocalReplyLanguage provides ReplyLanguage.SPANISH) {
                        ChatActionView(1, action, {})
                    }
                }
            }

            listOf(
                "Añadir tarea · Trip · book the ferry · 2027-05-08",
                "Cambiar una línea · Trip › Home · Call Ana → Call Ben"
            ).forEach { said ->
                onNodeWithText("Solo estaba en la tarjeta que esta reemplaza: $said").assertExists()
            }
        }

    @Test
    fun `the hour a task does not keep is said, with no alert promised`() = runComposeUiTest {
        val action = ChatAction(
            ActionStatus.PROPOSED,
            steps = listOf(ActionStep(ActionKind.ADD_TASK, listOf(RelativePath("Trip.md")), text = "book the ferry")),
            leftOut = listOf(ActionProblem.HourUnkept("Sunday at 8"), ActionProblem.NoReminders)
        )

        setContent {
            NotekeaTheme(false) {
                ChatActionView(1, action, {})
            }
        }

        onNodeWithText(HOUR_LEFT_OUT).assertExists()
        onNodeWithText(ALERT_LEFT_OUT).assertExists()
    }

    @Test
    fun `a card that may not be all is said to be so, as no change left out`() = runComposeUiTest {
        val action = ChatAction(
            ActionStatus.PROPOSED,
            steps = listOf(ActionStep(ActionKind.ADD_TASK, listOf(RelativePath("Trip.md")), text = "book the ferry")),
            leftOut = listOf(ActionProblem.EndedEarly)
        )

        setContent {
            NotekeaTheme(false) {
                ChatActionView(1, action, {})
            }
        }

        onNodeWithText(ENDED_EARLY).assertExists()
    }

    @Test
    fun `notes too many to check are said to be so, as no change left out`() = runComposeUiTest {
        val step = ActionStep(ActionKind.ADD_TAG, listOf(RelativePath("Trip.md")), tag = "x")
        val action =
            ChatAction(ActionStatus.PROPOSED, steps = listOf(step), leftOut = listOf(ActionProblem.NotesUnreviewed))
        setContent { NotekeaTheme(false) { ChatActionView(1, action, {}) } }

        onNodeWithText(UNREVIEWED).assertExists()
    }

    @Test
    fun `a card that broke says what is on disk, and one of a large folder what may be missing`() = runComposeUiTest {
        val step = ActionStep(ActionKind.ADD_TAG, listOf(RelativePath("Trip.md")), tag = "x")
        val problems = listOf(
            ActionProblem.Broken,
            ActionProblem.PartStayed(listOf("Trip", "Home"), emptyList(), ActionProblem.Broken),
            ActionProblem.PartStayed(emptyList(), listOf("Trip"), ActionProblem.UnknownNote("Home"))
        )

        setContent {
            NotekeaTheme(false) {
                Column {
                    problems.forEach {
                        ChatActionView(1, ChatAction(ActionStatus.FAILED, steps = listOf(step), problem = it), {})
                    }

                    ChatActionView(
                        2,
                        ChatAction(
                            ActionStatus.PROPOSED,
                            steps = listOf(step),
                            leftOut = listOf(ActionProblem.MembersUnread)
                        ),
                        {}
                    )
                }
            }
        }

        listOf(NOTHING_CHANGED, STAYED, TRASHED, MISSING).forEach { onNodeWithText(it).assertExists() }
    }

    private companion object {
        const val NOTHING_CHANGED = "Something in Notekea broke while doing this, so nothing was changed. Ask me again."

        const val STAYED =
            "Something in Notekea broke while doing this. And I could not take back all that was already done. Look " +
                "at what stayed changed: Trip, Home."

        const val TRASHED =
            "There is no note called “Home” in this vault. And I could not take back all that was already done. In " +
                "the trash: Trip."

        const val MISSING =
            "There are more notes in that folder than I can read one by one, so some that should be on this card " +
                "may be missing."

        const val UNREVIEWED =
            "There are too many notes here for me to check one by one that each is what you asked for. Look through " +
                "them before you go on."

        const val PAGE = "https://es.wikipedia.org/wiki/Arepa"
        const val UNREAD = "The page $PAGE was not read in this turn, so nothing is written from it."

        const val ENDED_EARLY =
            "I stopped before the end, so this may not be all you asked for. Tell me to go on for the rest."

        const val ALERT_LEFT_OUT =
            "Not on the card: the alert: Notekea cannot remind you of anything, so this is a task in your note."

        const val HOUR_LEFT_OUT =
            "Not on the card: the hour in “Sunday at 8”: a task keeps only its day, and Notekea cannot alert you."

        const val NOTE_LEFT_OUT =
            "Not on the card: Books/Sapiens, which your request does not seem to ask for. If it does, tell me and I " +
                "will add it."

        const val DAY_LEFT_OUT =
            "Not on the card: the due day 2027-05-08, as no line gives it to the task. Tell me the day and I will " +
                "add it."
    }
}
