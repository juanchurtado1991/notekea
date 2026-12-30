package app.notekea.feature.meetings.domain

import app.notekea.core.common.time.twoDigits

/** A meeting as a note: each turn as it was said, under a heading every few minutes that says when. */
object MeetingText {
    fun of(turns: List<Pair<SpeechTurn, String>>, words: MeetingWords): String = buildString {
        var part = NONE
        var voice: MeetingVoice? = null

        turns.forEach { (turn, text) ->
            val seconds = turn.frames.first / SoundFrames.FRAMES_PER_SECOND

            if (seconds / PART_SECONDS != part) {
                part = seconds / PART_SECONDS
                voice = null
                if (isNotEmpty()) append(PARAGRAPH)
                append(HEADING).append(timeOf(part * PART_SECONDS))
            }

            if (turn.voice == voice) {
                append(' ').append(text)
            } else {
                voice = turn.voice
                append("$PARAGRAPH**${words.voices.getValue(turn.voice)}** (${timeOf(seconds)}): $text")
            }
        }

        append('\n')
    }

    fun timeOf(seconds: Int): String {
        val hours = seconds / SECONDS_IN_HOUR
        val minutes = (seconds / SECONDS_IN_MINUTE % MINUTES_IN_HOUR).twoDigits()
        val rest = "$minutes:${(seconds % SECONDS_IN_MINUTE).twoDigits()}"
        return if (hours > 0) "$hours:$rest" else rest
    }

    private const val PARAGRAPH = "\n\n"
    private const val HEADING = "## "
    private const val NONE = -1
    private const val PART_SECONDS = 300
    private const val SECONDS_IN_MINUTE = 60
    private const val MINUTES_IN_HOUR = 60
    private const val SECONDS_IN_HOUR = 3_600
}
