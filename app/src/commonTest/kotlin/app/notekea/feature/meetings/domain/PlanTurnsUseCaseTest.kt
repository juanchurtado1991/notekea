package app.notekea.feature.meetings.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PlanTurnsUseCaseTest {
    private val planTurns = PlanTurnsUseCase()

    @Test
    fun `a pause does not end a turn and the other one speaking does`() {
        val tracks = mapOf(
            MeetingVoice.OTHERS to track(40, 4..9, 13..16, 30..35),
            MeetingVoice.YOU to track(40, 20..25)
        )

        assertEquals(listOf(0..28, 29..39), framesOf(tracks, MeetingVoice.OTHERS))
        assertEquals(listOf(0..18, 19..39), framesOf(tracks, MeetingVoice.YOU))
    }

    @Test
    fun `what was read and had no words cuts nobody`() {
        val tracks = mapOf(
            MeetingVoice.OTHERS to track(40, 4..9, 30..35),
            MeetingVoice.YOU to track(40, 20..25)
        )
        val noise = planTurns(tracks, MeetingVoice.YOU)

        assertEquals(listOf(0..39), planTurns(tracks, MeetingVoice.OTHERS, noise).map { it.frames })
    }

    @Test
    fun `a low voice beside a loud one is read too`() {
        val track = FloatArray(60) { if (it < 30) LOUD else LOUD / 10_000 }

        assertEquals(listOf(0..59), framesOf(mapOf(MeetingVoice.OTHERS to track), MeetingVoice.OTHERS))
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
    fun `where there is no sound at all nothing is read`() {
        assertEquals(emptyList(), framesOf(mapOf(MeetingVoice.OTHERS to FloatArray(500)), MeetingVoice.OTHERS))

        val track = track(2_000, 10..20, 1_900..1_910, quiet = 0f)
        assertEquals(listOf(10..20, 1_900..1_910), framesOf(mapOf(MeetingVoice.OTHERS to track), MeetingVoice.OTHERS))
    }

    @Test
    fun `a long turn is cut at its quietest place and nothing of it is lost`() {
        val most = PlanTurnsUseCase.MAX_SECONDS * SoundFrames.FRAMES_PER_SECOND
        val track = track(most * 3, 0..most * 3 - 3).also { it[most - 10] = LOUD / 2 }

        val parts = framesOf(mapOf(MeetingVoice.OTHERS to track), MeetingVoice.OTHERS)

        assertEquals(most - 10, parts.first().last)
        assertTrue(parts.all { it.count() <= most })
        assertEquals((0 until most * 3).toList(), parts.flatten())
    }

    private fun framesOf(tracks: Map<MeetingVoice, FloatArray>, voice: MeetingVoice) =
        planTurns(tracks, voice).map { it.frames }

    private fun track(frames: Int, vararg speech: IntRange, quiet: Float = QUIET, loud: Float = LOUD) =
        FloatArray(frames) { frame -> if (speech.any { frame in it }) loud else quiet }

    private companion object {
        const val QUIET = 30f
        const val LOUD = 900_000f
    }
}
