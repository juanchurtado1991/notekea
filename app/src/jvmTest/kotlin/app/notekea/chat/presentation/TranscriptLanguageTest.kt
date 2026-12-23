package app.notekea.chat.presentation

import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatState
import app.notekea.chat.presentation.model.ChatStep
import app.notekea.chat.presentation.viewmodel.ChatTranscript
import app.notekea.core.preferences.domain.AppLanguage
import app.notekea.core.presentation.platform.AppLocale
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The transcript's lines of the app's own are in the language the screen shows them in. */
class TranscriptLanguageTest {
    private val transcript = ChatTranscript(ResourceReplyLines())

    @AfterTest
    fun tearDown() {
        AppLocale.apply(AppLanguage.SYSTEM)
    }

    @Test
    fun `a turn whose language was never told is copied in the app's, another in its own`() = runTest {
        AppLocale.apply(AppLanguage.SPANISH)

        val shown = listOf(null, "English").map { language ->
            transcript
                .of(ChatState(listOf(notFound(language))))
                .lines()
                .single { it.startsWith("Shown:") }
        }

        assertEquals(
            listOf("Shown: No encontré esto en tus notas.", "Shown: I couldn't find this in your notes."),
            shown
        )
    }

    private fun notFound(language: String?) = ChatEntry(
        1,
        "a q hora abre el castillo de sintra?",
        ChatScope.VAULT,
        ChatStep.WRITING,
        "",
        emptyList(),
        null,
        TurnOutcome.NOT_FOUND,
        null,
        spoken = language
    )
}
