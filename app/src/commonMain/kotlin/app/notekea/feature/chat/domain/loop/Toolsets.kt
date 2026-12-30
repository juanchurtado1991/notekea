package app.notekea.feature.chat.domain.loop

import app.notekea.feature.chat.domain.loop.web.WebAsked
import app.notekea.feature.chat.domain.tools.ChatTool
import app.notekea.feature.chat.domain.tools.ToolEffect
import app.notekea.feature.chat.domain.tools.ToolRegistry
import app.notekea.feature.chat.domain.tools.change.ChangeTools
import app.notekea.feature.chat.domain.tools.change.MemoryTool
import app.notekea.feature.chat.domain.tools.change.ProposeTool
import app.notekea.feature.chat.domain.tools.lookup.FetchTool
import app.notekea.feature.chat.domain.tools.web.WebSearchTool
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.domain.understand.WorkKind
import app.notekea.feature.chat.domain.understand.Writes

class Toolsets(private val byKind: Map<WorkKind, List<ChatTool>>) {
    init {
        byKind.forEach { (kind, tools) ->
            require(tools.size <= WORK_TOOLS) {
                "A toolset holds $WORK_TOOLS tools at most: ${kind.written} has ${tools.size}"
            }
        }
    }

    fun of(
        kind: WorkKind,
        task: TurnTask,
        isWeb: Boolean,
        writes: Writes? = null,
        isChange: Boolean = false,
        isAsked: Boolean = false
    ): ToolRegistry {
        // With write_note offered, a search asked only for an answer could be written into a new note.
        val isAnswerOnly =
            kind == WorkKind.WEB &&
                writes == Writes.NOTHING &&
                !isChange

        val isPaged = WebAsked.pagesOf(task).isNotEmpty()

        val tools = (byKind[kind] ?: byKind[WorkKind.ASK].orEmpty())
            .filterNot {
                (isAnswerOnly && it.effect == ToolEffect.PROPOSES) || (!isPaged && it.name == ChangeTools.clip.name)
            }.map {
                when {
                    isAsked && it is ProposeTool -> ProposeTool(true)
                    task.kept != null && it.name == ChangeTools.writeNote.name -> ChangeTools.createNote
                    else -> it
                }
            }.distinctBy { it.name }

        val isOnlyPaged = kind == WorkKind.ORGANIZE && !isWeb
        val isRead = isOnlyPaged && writes == Writes.NOTHING
        val isWebAsked = isWeb || isPaged
        val isClipped = isPaged && !isRead

        val webNames = WEB_TOOLS[kind].orEmpty().filterNot {
            (isOnlyPaged && it == WebSearchTool.NAME) || (!isClipped && it == ChangeTools.clip.name)
        }

        if (!isWebAsked || webNames.isEmpty()) return ToolRegistry(tools)

        val kept = if (tools.size + webNames.size > WORK_TOOLS) {
            tools.filterNot {
                it.name in WEB_LEAVES && !(isRead && it.name == ChangeTools.trash.name)
            }
        } else {
            tools
        }

        val names = kept.map { it.name }.toSet()

        val web = byKind[WorkKind.WEB].orEmpty().filter {
            it.name in webNames && it.name !in names
        }

        val (ends, looks) = kept.partition { it.effect == ToolEffect.ENDS }

        return ToolRegistry((looks + web + ends).take(WORK_TOOLS))
    }

    companion object {
        const val MOST_TOOLS = 28

        private const val WORK_TOOLS = MOST_TOOLS - 1

        private val READS_PAGES = setOf(WebSearchTool.NAME, FetchTool.NAME)

        private val WEB_TOOLS = mapOf(
            WorkKind.ASK to READS_PAGES,
            WorkKind.WRITE to READS_PAGES + ChangeTools.clip.name,
            WorkKind.ORGANIZE to READS_PAGES + ChangeTools.clip.name
        )

        private val WEB_LEAVES = setOf(ChangeTools.trash.name, ChangeTools.bookmark.name, MemoryTool.forget.name)
    }
}
