package app.notekea.feature.meetings.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PlanTurnsUseCaseTest {
    private val planTurns = PlanTurnsUseCase()

    @Test
    fun `a pause does not end a turn and the other one speaking does`() {
        val others = track(40, 4..9, 13..16, 30..35)
        val you = track(40, 20..25)

        val turns = planTurns(mapOf(MeetingVoice.OTHERS to others, MeetingVoice.YOU to you))

        assertEquals(
            listOf(
                SpeechTurn(MeetingVoice.OTHERS, 3..17),
                SpeechTurn(MeetingVoice.YOU, 19..26),
                SpeechTurn(MeetingVoice.OTHERS, 29..36)
            ),
            turns
        )
    }

    @Test
    fun `a faint voice in a quiet room is found as a loud one in a noisy one is`() {
        val faint = track(20, 5..9, quiet = 2f, loud = 400f)
        val loud = track(20, 5..9, quiet = 40_000f, loud = 30_000_000f)

        assertEquals(
            listOf(listOf(5..9), listOf(5..9)),
            listOf(SpeechFinder.runsIn(faint), SpeechFinder.runsIn(loud))
        )
    }

    @Test
    fun `a track with no sound at all has no turns`() {
        assertEquals(emptyList(), planTurns(mapOf(MeetingVoice.OTHERS to FloatArray(50))))
    }

    @Test
    fun `a long silence between two turns of one voice is left out`() {
        val turns = planTurns(mapOf(MeetingVoice.OTHERS to track(2_000, 10..20, 1_900..1_910)))

        assertEquals(listOf(9..21, 1_899..1_911), turns.map { it.frames })
    }

    @Test
    fun `a long turn is cut at its quietest place and nothing of it is lost`() {
        val most = PlanTurnsUseCase.MAX_SECONDS * SoundFrames.FRAMES_PER_SECOND
        val track = track(most * 3, 0..most * 3 - 3).also { it[most - 10] = LOUD / 2 }

        val turns = planTurns(mapOf(MeetingVoice.OTHERS to track))

        assertEquals(most - 10, turns.first().frames.last)
        assertTrue(turns.all { it.length <= most })
        assertEquals((0 until most * 3 - 1).toList(), turns.flatMap { it.frames })
    }

    private fun track(frames: Int, vararg speech: IntRange, quiet: Float = QUIET, loud: Float = LOUD) =
        FloatArray(frames) { frame -> if (speech.any { frame in it }) loud else quiet }

    private companion object {
        const val QUIET = 30f
        const val LOUD = 900_000f
    }
}
