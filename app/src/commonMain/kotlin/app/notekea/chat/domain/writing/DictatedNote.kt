package app.notekea.chat.domain.writing

import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.core.notes.domain.TextFolder

/** A note the person dictates: its text is the task's words, written by the code, never by the model. */
internal object DictatedNote {
    /**
     * The text of [step] as [request] writes it, null when it is to be written: the text the request gives the note
     * ([TurnTask.given]) when the step repeats it; with none given, the step's own when it has no source and says only
     * words of the request. Of a text given, a step that says other words of the request would lose it.
     */
    fun textOf(step: ActionStep, request: TurnTask): String? {
        val text = step.text?.trim().orEmpty()
        val isUnsourced = step.notes.isEmpty() && step.pages.isEmpty()
        val given = request.given

        return when {
            given != null && isRepeated(given, text, step, request) -> given
            isUnsourced && given != null && MemoryLines.says(given, text) -> given
            isUnsourced && given == null && MemoryLines.says(request.text, text) -> text
            else -> null
        }
    }

    // Whether [step] is asked to hold [given] itself, with notes beside it the request does not name. Beside one it
    // names ("a note from Budget", and under it "include the prices") those lines may say how to write it.
    private fun isRepeated(
        given: String,
        text: String,
        step: ActionStep,
        request: TurnTask
    ): Boolean {
        val asked = request.said.trim().substringBefore('\n') + request.after.joinToString("") { it.text }

        return step.pages.isEmpty() &&
            TextFolder.words(text) == TextFolder.words(given) &&
            step.notes.none { MemoryLines.says(asked, it.nameWithoutExtension) }
    }
}
