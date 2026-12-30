package app.notekea.feature.chat.domain.tools.reading

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.links.LinkFinder
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionRunner
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.tools.ChatTool
import app.notekea.feature.chat.domain.tools.CutList
import app.notekea.feature.chat.domain.tools.ToolArgument
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.ToolEffect
import app.notekea.feature.chat.domain.tools.ToolResult
import app.notekea.feature.chat.domain.tools.lookup.FoundRows

class LinksTool(
    private val noteTextCache: NoteTextCache,
    private val linkFinder: LinkFinder,
    actionRunner: ActionRunner
) : ChatTool {
    private val foundRows = FoundRows(actionRunner)

    override val name = NAME

    override val description =
        "a note's name; you get the notes it links to and the notes that link to it. With no note, the " +
            "vault's broken links: the links that lead to no note."

    override val arguments = listOf(ToolArgument(NOTE, false))
    override val effect = ToolEffect.READS

    override suspend fun targetOf(call: ToolCall, context: ToolContext): String = context.shownName(call.text(NOTE))

    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        val name = call.text(NOTE)

        if (name.isBlank()) {
            return foundRows.of(ActionStep(ActionKind.LIST_BROKEN_LINKS), context)
        }

        val path = context.lookedNamed(name)
            ?: return ToolResult("links \"$name\": ${context.unseenOf(name)}")

        val notes = context.notes.filter { it.file.path.isMarkdown }
        val resolver = LinkResolver(notes.map { it.file.path })

        val linked = noteTextCache
            .textsOf(vaultPath = context.vaultPath, notes = notes)
            .mapValues { (source, text) ->
                linkFinder
                    .find(markdown = text.body)
                    .mapNotNull { resolver.closest(it, source) }
                    .distinct()
            }

        val to = linked[path].orEmpty().filter { it != path }

        val from = linked
            .filter { (source, targets) ->
                source != path && path in targets
            }.keys
            .sortedBy { it.value }

        return ToolResult(
            "links \"${path.nameWithoutExtension}\":\n" +
                "It links to: ${namesOf(to)}\nLinked from: ${namesOf(from)}"
        )
    }

    private fun namesOf(notes: List<RelativePath>): String = CutList
        .inLine(notes.map { it.bare() }, MAX_NAMES)
        .ifEmpty { "no note" }

    companion object {
        const val NAME = "links"
        const val NOTE = "note"
        private const val MAX_NAMES = 40
    }
}
