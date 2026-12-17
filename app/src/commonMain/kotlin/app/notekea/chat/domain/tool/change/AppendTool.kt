package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.PastedText
import app.notekea.chat.domain.tool.ChatTool
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.chat.domain.tool.ToolResult
import app.notekea.core.notes.domain.NoteTextCache

/**
 * `append`, its text put under the one heading of the note the person's last message names ([SectionNamed]), read in
 * the note as it is now; any other call is the change's own.
 */
class AppendTool(
    private val noteTextCache: NoteTextCache,
    private val change: ChangeTool = ChangeTools.append
) : ChatTool by change {
    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        val path = context.noteNamed(name = call.text(name = ActionField.NOTE.written))
        val entry = context.notes.firstOrNull { it.file.path == path }
        val text = call.text(name = ActionField.TEXT.written)

        if (entry == null || text.isEmpty()) return change.run(call = call, context = context)

        val note = noteTextCache
            .textsOf(vaultPath = context.vaultPath, notes = listOf(entry))[entry.file.path]
            ?.body
            .orEmpty()

        // The message as said: one that goes on with a request names its section itself.
        val message = context.task.substringAfterLast(delimiter = PastedText.GOES_ON)
        val said = PastedText.wordsOf(request = message)
        val headed = SectionNamed.headed(text = text, note = note, said = said)
        if (headed == text) return change.run(call = call, context = context)

        val placed = call.copy(arguments = call.arguments + (ActionField.TEXT.written to headed))
        return change.run(call = placed, context = context)
    }
}
