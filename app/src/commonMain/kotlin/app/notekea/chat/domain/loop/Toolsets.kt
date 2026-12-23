package app.notekea.chat.domain.loop

import app.notekea.chat.domain.loop.web.WebAsked
import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.ToolRegistry
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.change.MemoryTool
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.tools.lookup.FetchTool
import app.notekea.chat.domain.tools.web.WebSearchTool
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.chat.domain.understand.Writes

/**
 * The tools a turn is given for its kind of work, and no others, [MOST_TOOLS] at most with the recall of its steps
 * ([StepRecall]): a set missing the tool a task needs costs more than the choice among more tools does. A kind with no
 * set works as a question does.
 */
class Toolsets(private val byKind: Map<WorkKind, List<ChatTool>>) {
    init {
        byKind.forEach { (kind, tools) ->
            require(tools.size <= WORK_TOOLS) {
                "A toolset holds $WORK_TOOLS tools at most: ${kind.written} has ${tools.size}"
            }
        }
    }

    /**
     * The tools for [kind], and the web's own when the turn asks for the web ([WEB_TOOLS]): a question that needs it
     * searches and reads pages beside the notes. A page's address in [task] asks for the web as [isWeb] does, and only
     * one it writes is clipped, so with none there is no clip. A question [isAsked] beside the changes is answered with
     * them.
     */
    fun of(
        kind: WorkKind,
        task: TurnTask,
        isWeb: Boolean,
        writes: Writes? = null,
        isChange: Boolean = false,
        isAsked: Boolean = false
    ): ToolRegistry {
        // A research the person asks only an answer of is not written: with write_note at hand, "search the web for
        // how to keep basil from flowering" could go into a new note. "And tag it travel" after it writes nothing, and
        // is a change.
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

                    // An answer to keep is kept as written, by create_note, never written again from the notes.
                    task.kept != null && it.name == ChangeTools.writeNote.name -> ChangeTools.createNote

                    else -> it
                }
            }.distinctBy { it.name }

        // A change that writes an address asks for no search. Its page can always be read, and clipped when what it
        // says is to be written: "delete the note that links to https://…" keeps its trash.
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

        // Before the ends, so the model meets them among the tools that look.
        val (ends, looks) = kept.partition { it.effect == ToolEffect.ENDS }

        return ToolRegistry((looks + web + ends).take(WORK_TOOLS))
    }

    companion object {
        /** The tools a turn is offered at most: its work's own, and the recall of its steps. */
        const val MOST_TOOLS = 28

        // A work's own tools, one left for the recall.
        private const val WORK_TOOLS = MOST_TOOLS - 1

        private val READS_PAGES = setOf(WebSearchTool.NAME, FetchTool.NAME)

        // The web's tools each work is given when its turn asks for the web; the others, none.
        private val WEB_TOOLS = mapOf(
            WorkKind.ASK to READS_PAGES,
            WorkKind.WRITE to READS_PAGES + ChangeTools.clip.name,
            WorkKind.ORGANIZE to READS_PAGES + ChangeTools.clip.name
        )

        // What nothing read on the web asks for: their places are the web's, as organizing has its tools full.
        private val WEB_LEAVES = setOf(ChangeTools.trash.name, ChangeTools.bookmark.name, MemoryTool.forget.name)
    }
}
