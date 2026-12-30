package app.notekea.feature.meetings.domain

import app.notekea.core.common.time.twoDigits

/** A meeting as a note: each turn as it was said, under a heading every few minutes that says when. */
object MeetingText {
    fun of(turns: List<TurnWords>, words: MeetingWords): String = buildString {
        var part = NONE
        var voice: MeetingVoice? = null

        withDoubtsJoined(turns).forEach { said ->
            val seconds = said.turn.frames.first / SoundFrames.FRAMES_PER_SECOND
            val text = if (said.isDoubtful) "[${timeOf(seconds)}, ${words.notUnderstood}]" else said.text

            if (partOf(said.turn) != part) {
                part = partOf(said.turn)
                voice = null
                if (isNotEmpty()) append(PARAGRAPH)
                append(HEADING).append(timeOf(part * PART_SECONDS))
            }

            if (said.turn.voice == voice) {
                append(' ').append(text)
            } else {
                voice = said.turn.voice
                append("$PARAGRAPH**${words.voices.getValue(said.turn.voice)}** (${timeOf(seconds)}): $text")
            }
        }

        append('\n')
    }

    /** One mark for what was not understood of a voice in a row: a keyboard would fill the note with them. */
    private fun withDoubtsJoined(turns: List<TurnWords>): List<TurnWords> = turns.filterIndexed { index, said ->
        val before = turns.getOrNull(index - 1)?.takeIf { it.isDoubtful && said.isDoubtful }
        before?.turn?.voice != said.turn.voice || partOf(before.turn) != partOf(said.turn)
    }

    private fun partOf(turn: SpeechTurn): Int = turn.frames.first / SoundFrames.FRAMES_PER_SECOND / PART_SECONDS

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
