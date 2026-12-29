package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.FoundNotes
import app.notekea.chat.domain.answer.AnswerSource
import app.notekea.chat.domain.finish.Remembering
import app.notekea.chat.domain.replies.HelpTopic
import app.notekea.chat.domain.sources.FoundSource
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.chat.domain.writing.PageProgress
import app.notekea.chat.domain.writing.ReadPage
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.web.domain.WebSearchProblem

/** Where agent mode stands while it works, as the chat shows it. */
sealed interface AgentStep {
    /** Move [number] of the turn: what it does ([move]), on what ([target]), and whether it proposes a change. */
    data class Moving(
        val number: Int,
        val move: String,
        val target: String,
        val isChange: Boolean = false
    ) : AgentStep

    /** The work the turn was routed to ([kind]) and the tools its skill owns ([tools]): what it sets out to do. */
    data class Routed(
        val kind: WorkKind,
        val tools: Set<String> = emptySet()
    ) : AgentStep

    /**
     * The notes of its changes being written before the card (a clip of many pages: how far it is, [progress]), or
     * its answer as it is written so far ([answer]).
     */
    data class Writing(
        val progress: PageProgress? = null,
        val answer: String? = null
    ) : AgentStep

    /**
     * The changes it proposes, written out, waiting for the card's Do it, what it found ([summary]), and why what
     * it could not write was left out ([leftOut]): one that failed does not take the others with it. The figures of its
     * answer, or of a text it adds, that nothing backs are told under it ([unbacked]). [isAnswer] when its [summary]
     * answers a question asked beside the changes: it is shown, and a line on the changes is not, as the card says it.
     */
    data class Proposed(
        val steps: List<ActionStep>,
        val summary: String,
        val leftOut: List<ActionProblem> = emptyList(),
        val unbacked: List<String> = emptyList(),
        val isAnswer: Boolean = false,
        // Why the web it searched gave nothing: the app says it.
        val webProblem: WebSearchProblem? = null
    ) : AgentStep

    /**
     * Nothing to change: what it found, the [tables] of notes or tasks its finding calls made, the [sources] of the
     * notes its answer names, and the web [pages] it read, by their title alone.
     */
    data class Finished(
        val summary: String,
        val tables: List<FoundNotes> = emptyList(),
        val sources: List<AnswerSource> = emptyList(),
        val pages: List<ReadPage> = emptyList(),
        // Whether the answer offers Search the web: it says what the notes lack, and asks nothing private.
        val isWebOffered: Boolean = false,
        // Whether the web it asked for was a private person's, which the chat says it does not search.
        val isPersonWithheld: Boolean = false,
        // What the web offered would be searched for, in the request's own words ([WebQuery]); null: the request.
        val webTopic: String? = null,
        // The figures it still gives that nothing found or worked out backs: told under it, not as the notes' own.
        val unbacked: List<String> = emptyList(),
        // Why the web it searched gave nothing: the app says it, and offers no other search.
        val webProblem: WebSearchProblem? = null,
        // The answer to a question asked beside a note to write that the notes hold nothing for.
        val beside: String = "",
        // The figures worked with whose mark nothing explains, with how each was read: told under it.
        val assumed: List<String> = emptyList()
    ) : AgentStep

    /**
     * A question to the person in place of a guess, with the [options] to choose from as buttons, and what each that is
     * a note or a line of one stands for ([choices]). [beside] is the answer to a question asked with the change
     * it asks about, and [unbacked] its figures that nothing backs.
     */
    data class Asked(
        val question: String,
        val options: List<String>,
        val remembering: Remembering? = null,
        val choices: Map<String, Chosen> = emptyMap(),
        val beside: String = "",
        val unbacked: List<String> = emptyList()
    ) : AgentStep

    /**
     * A web search found sources the person has not trusted yet: the turn stops so they approve the ones to read,
     * trusted ones ticked already.
     */
    data class SourcesFound(
        val sources: List<FoundSource>,
        val omitted: Int
    ) : AgentStep

    /** Steps the app shows now (a note opened, a panel, the theme): nothing in the notes changes. */
    data class Shown(val steps: List<ActionStep>) : AgentStep

    /**
     * Not work for tools: the chat's own reply of this [kind] (talk, help, the vault's overview) answers it; help from
     * the guide's [topics], null when they were not read.
     */
    data class Replied(val kind: WorkKind, val topics: List<HelpTopic>? = null) : AgentStep

    /** The model could not be run ([error]) before anything was found: the chat says so, and Retry asks again. */
    data class Failed(val error: LlmError) : AgentStep

    /**
     * Its proposal could not be checked against the vault, or it ran out of moves or time; [beside] is the answer to a
     * question asked beside the changes, which stands without them, and [unbacked] its figures that nothing backs.
     */
    data class Stopped(
        val problem: ActionProblem?,
        val beside: String = "",
        val unbacked: List<String> = emptyList()
    ) : AgentStep
}
