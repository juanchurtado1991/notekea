package app.notekea.feature.meetings.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class MeetingTextTest {
    @Test
    fun `what was not understood of a voice in a row is told once in each part`() {
        val turns = listOf(
            TurnWords(turnAt(MeetingVoice.YOU, 1), "Hello."),
            TurnWords(turnAt(MeetingVoice.YOU, 9), "", true),
            TurnWords(turnAt(MeetingVoice.YOU, 12), "", true),
            TurnWords(turnAt(MeetingVoice.OTHERS, 20), "", true),
            TurnWords(turnAt(MeetingVoice.YOU, 30), "Bye."),
            TurnWords(turnAt(MeetingVoice.YOU, 290), "", true),
            TurnWords(turnAt(MeetingVoice.YOU, 301), "", true)
        )
        val voices = mapOf(MeetingVoice.OTHERS to "Others", MeetingVoice.YOU to "You")

        assertEquals(
            "## 00:00\n\n**You** (00:01): Hello. [00:09, not understood]\n\n" +
                "**Others** (00:20): [00:20, not understood]\n\n" +
                "**You** (00:30): Bye. [04:50, not understood]\n\n" +
                "## 05:00\n\n**You** (05:01): [05:01, not understood]\n",
            MeetingText.of(turns, MeetingWords("", "", voices, "not understood"))
        )
    }

    @Test
    fun `the time has hours only when there are`() {
        assertEquals(
            listOf("00:00", "12:43", "59:59", "1:00:00", "2:05:09"),
            listOf(0, 763, 3_599, 3_600, 7_509).map(MeetingText::timeOf)
        )
    }

    private fun turnAt(voice: MeetingVoice, second: Int) =
        SpeechTurn(voice, second * SoundFrames.FRAMES_PER_SECOND until (second + 1) * SoundFrames.FRAMES_PER_SECOND)
}
