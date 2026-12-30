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

sealed interface AgentStep {
    data class Moving(
        val number: Int,
        val move: String,
        val target: String,
        val isChange: Boolean = false
    ) : AgentStep

    data class Routed(val kind: WorkKind, val tools: Set<String> = emptySet()) : AgentStep

    data class Writing(val progress: PageProgress? = null, val answer: String? = null) : AgentStep

    data class Proposed(
        val steps: List<ActionStep>,
        val summary: String,
        val leftOut: List<ActionProblem> = emptyList(),
        val unbacked: List<String> = emptyList(),
        val isAnswer: Boolean = false,
        val webProblem: WebSearchProblem? = null
    ) : AgentStep

    data class Finished(
        val summary: String,
        val tables: List<FoundNotes> = emptyList(),
        val sources: List<AnswerSource> = emptyList(),
        val pages: List<ReadPage> = emptyList(),
        val isWebOffered: Boolean = false,
        val isPersonWithheld: Boolean = false,
        val webTopic: String? = null,
        val unbacked: List<String> = emptyList(),
        val webProblem: WebSearchProblem? = null,
        val beside: String = "",
        val assumed: List<String> = emptyList()
    ) : AgentStep

    data class Asked(
        val question: String,
        val options: List<String>,
        val remembering: Remembering? = null,
        val choices: Map<String, Chosen> = emptyMap(),
        val beside: String = "",
        val unbacked: List<String> = emptyList()
    ) : AgentStep

    data class SourcesFound(val sources: List<FoundSource>, val omitted: Int) : AgentStep

    data class Shown(val steps: List<ActionStep>) : AgentStep

    data class Replied(val kind: WorkKind, val topics: List<HelpTopic>? = null) : AgentStep

    data class Failed(val error: LlmError) : AgentStep

    data class Stopped(
        val problem: ActionProblem?,
        val beside: String = "",
        val unbacked: List<String> = emptyList()
    ) : AgentStep
}
