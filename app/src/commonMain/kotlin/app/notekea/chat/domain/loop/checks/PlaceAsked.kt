package app.notekea.chat.domain.loop.checks

import app.notekea.chat.domain.loop.TurnState
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.work.AskUserTool
import app.notekea.core.notes.domain.TextFolder

/**
 * A question of where a change goes, held back once: the app places a new note, cards or a chart the request places
 * nowhere ("Where should I create the new note 'Focus'?", a fresh batch, 2026-12-13). Asked again, or asked because a
 * tool said to ask (a note to move with no folder named), it is asked.
 */
internal object PlaceAsked {
    /** What the model is told when [call] asks the person where a change goes, else null. */
    fun of(call: ToolCall, state: TurnState): String? {
        val question = TextFolder.fold(text = call.text(name = AskUserTool.QUESTION))

        val isPlaceAsked =
            call.name == AskUserTool.NAME &&
                PLACE.containsMatchIn(input = question) &&
                !TurnChecks.isAskedFor(state = state)

        val isHeld = isPlaceAsked && state.told.add(PLACED)
        return if (isHeld) PLACED else null
    }

    // Where in English or Spanish, and which folder: the question's own words, folded ("dónde" is "donde").
    private val PLACE =
        Regex(pattern = "\\b(?:where|donde|which folder|what folder|que carpeta|cual carpeta)\\b")

    private const val PLACED =
        "(Not asked yet: where a new note, cards or a chart go is the app's to decide when the request names no " +
            "place: make it without a folder. A note to move with no folder named is asked where.)"
}
