package app.notekea.feature.chat.domain.writing

import app.notekea.core.memory.domain.MemoryLines
import app.notekea.core.notes.domain.files.TextFolder
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.turn.TurnTask

internal object DictatedNote {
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
