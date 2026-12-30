package app.notekea.feature.meetings.presentation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.core.download.domain.InstallProgress
import app.notekea.core.download.domain.InstallSession
import app.notekea.feature.meetings.domain.MeetingError
import app.notekea.feature.meetings.domain.MeetingVoice
import app.notekea.feature.meetings.domain.SpeechModelState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

@OptIn(ExperimentalTestApi::class)
class MeetingsContentTest {
    private val idle = MeetingsPreviewData.idle
    private val recording = MeetingsPreviewData.recording

    @Test
    fun `before recording it says what it does and that the others must know`() {
        val intents = clicksOn(idle, "Record")

        assertEquals(listOf<MeetingsIntent>(MeetingsIntent.OnRecord), intents)

        shows(
            idle,
            "Word for word, in the language it was spoken. Nothing leaves this computer.",
            "Tell the others before you record: in many places you need their permission."
        )
    }

    @Test
    fun `while recording the time is seen, and it can be stopped`() {
        shows(recording, "12:43")
        assertEquals(listOf<MeetingsIntent>(MeetingsIntent.OnStop), clicksOn(recording, "Stop and write the note"))
    }

    @Test
    fun `a voice with a problem or with no sound says so`() {
        val session = assertNotNull(recording.session)
        val problems = mapOf(MeetingVoice.YOU to MeetingError.NoDevice(MeetingVoice.YOU))

        shows(
            recording.copy(session = session.copy(heard = emptySet(), problems = problems)),
            "No microphone was found.",
            "Nothing heard yet. If there is sound, check that the system lets Notekea record it"
        )
    }

    @Test
    fun `each recording offers what can be done with it`() {
        shows(idle, "Writing 40 %", "The speech model could not write it. The sound is kept.")

        assertEquals(
            listOf(
                MeetingsIntent.OnWritingCancel("3"),
                MeetingsIntent.OnNoteOpen(assertNotNull(MeetingsPreviewData.written.meeting.note)),
                MeetingsIntent.OnWrite("1")
            ),
            clicksOn(idle, "Cancel", "Open note", "Try again")
        )
    }

    @Test
    fun `without the model it says its size before downloading it`() {
        val missing = idle.copy(rows = emptyList(), model = SpeechModelState(1_019_142_080, false))

        assertEquals(
            listOf<MeetingsIntent>(MeetingsIntent.OnModelInstall),
            clicksOn(missing, "Download (1.0 GB)")
        )

        val session = InstallSession(Unit, InstallProgress.Downloading(1, 2))
        shows(missing.copy(model = missing.model.copy(installation = session)), "Pause")
    }

    @Test
    fun `deleting asks first and says what is lost`() {
        val asked = idle.copy(rows = emptyList(), asked = MeetingsQuestion.DeleteMeeting("3"))

        shows(asked, "It cannot be written again. Its note, if it has one, stays in your vault.")
        assertEquals(listOf<MeetingsIntent>(MeetingsIntent.OnDeleteConfirm), clicksOn(asked, "Delete"))
    }

    private fun shows(state: MeetingsState, vararg texts: String) = runComposeUiTest {
        setContent {
            NotekeaTheme(false) { MeetingsContent(state, {}) }
        }

        texts.forEach { onNodeWithText(it).assertExists() }
    }

    private fun clicksOn(state: MeetingsState, vararg texts: String): List<MeetingsIntent> {
        val intents = mutableListOf<MeetingsIntent>()

        runComposeUiTest {
            setContent {
                NotekeaTheme(false) { MeetingsContent(state, { intents += it }) }
            }

            texts.forEach { onNodeWithText(it).performClick() }
        }

        return intents
    }
}
