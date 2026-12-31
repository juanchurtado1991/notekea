package app.notekea.feature.chat.presentation.model

import app.notekea.core.common.files.RelativePath
import app.notekea.core.web.domain.PageProblem
import app.notekea.core.web.domain.WebSearchProblem
import app.notekea.feature.chat.domain.AnswerFeedback
import app.notekea.feature.chat.domain.ChatError
import app.notekea.feature.chat.domain.ChatScope
import app.notekea.feature.chat.domain.ChatTurn
import app.notekea.feature.chat.domain.TurnOutcome
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.PlanPaths
import app.notekea.feature.chat.domain.answer.AnswerSource
import app.notekea.feature.chat.domain.conversation.ProblemRecord
import app.notekea.feature.chat.domain.conversation.ProposalOutcome
import app.notekea.feature.chat.domain.conversation.ProposedChange
import app.notekea.feature.chat.domain.conversation.TurnAsked
import app.notekea.feature.chat.domain.conversation.TurnItem
import app.notekea.feature.chat.domain.finish.Remembering
import app.notekea.feature.chat.domain.language.ReplyLanguage
import app.notekea.feature.chat.domain.sources.FoundSource
import app.notekea.feature.chat.domain.sources.SourcePage
import app.notekea.feature.chat.domain.tools.web.WebSearchTool
import app.notekea.feature.chat.domain.turn.Chosen
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.domain.writing.PageProgress
import app.notekea.feature.chat.domain.writing.ReadPage
import app.notekea.feature.chat.domain.writing.SectionAsked

data class ChatEntry(
    val id: Long,
    val question: String,
    val scope: ChatScope,
    val step: ChatStep,
    val answer: String,
    val sources: List<AnswerSource>,
    val scopeName: String?,
    val outcome: TurnOutcome?,
    val error: ChatError?,
    val action: ChatAction? = null,
    val offered: String? = null,
    val sectionAsked: SectionAsked? = null,
    val progress: PageProgress? = null,
    val moves: List<AgentMoveLine> = emptyList(),
    val passed: List<ChatStep> = emptyList(),
    val sites: List<String> = emptyList(),
    val sitePages: List<SourcePage>? = null,
    val pickedPages: Set<String> = emptySet(),
    val isLookingInSites: Boolean = false,
    val siteProblem: PageProblem? = null,
    val isSiteSearchBroken: Boolean = false,
    val options: List<String> = emptyList(),
    val choices: Map<String, Chosen> = emptyMap(),
    val remembering: Remembering? = null,
    val canSearchWeb: Boolean = false,
    val webTopic: String? = null,
    val isPersonWithheld: Boolean = false,
    val webProblem: WebSearchProblem? = null,
    val isAnswered: Boolean = false,
    val unbacked: List<String> = emptyList(),
    val assumed: List<String> = emptyList(),
    val isCut: Boolean = false,
    val readInPart: List<String> = emptyList(),
    val guideCut: List<String> = emptyList(),
    val pages: List<ReadPage> = emptyList(),
    val foundSources: List<FoundSource> = emptyList(),
    val omittedSources: Int = 0,
    val pickedSources: Set<String> = emptySet(),
    val untickedSources: List<FoundSource> = emptyList(),
    val proposal: TurnItem.Proposal? = null,
    val place: RelativePath? = null,
    val language: ReplyLanguage = ReplyLanguage.of(question),
    val task: TurnTask = TurnTask(question),
    val follows: Long? = null,
    val askedBack: String? = null,
    val goal: ChatGoal? = null,
    val feedback: AnswerFeedback? = null,
    // Never kept in the history, so an old answer does not ask again.
    val isSaveOffered: Boolean = false
) {
    fun taskAnswered(reply: String): TurnTask = askedBack
        ?.let { task.answered(it, reply, options, choices[reply], choices.values.toList()) }
        ?: TurnTask(reply)

    val taskLeft: TurnTask
        get() = task.changedBy(action?.takeIf { it.status == ActionStatus.DONE }?.steps.orEmpty())

    val searched: List<String>
        get() {
            val queries = moves.filter { it.move == WebSearchTool.NAME }.map { it.target }
            return if (queries.isEmpty()) emptyList() else queries + task.request
        }

    val isKept: Boolean get() = sectionAsked == null

    fun toTurn(): ChatTurn {
        val calls = moves.map { line ->
            TurnItem.Call(line.move, line.target, line.isChange)
        }

        val proposal = action?.let { proposalOf(it) } ?: this.proposal

        val said = ChatTurn.saidOf(
            TurnItem.Text(answer, sources, pages, unbacked, webProblem, isAnswered, assumed, isCut, readInPart)
        )

        return ChatTurn(
            question,
            scope,
            outcome ?: TurnOutcome.STOPPED,
            calls + listOfNotNull(proposal) + said,
            scopeName,
            feedback,
            asked
        )
    }

    private val asked: TurnAsked?
        get() = TurnAsked(taskLeft, options, choices, remembering?.said).takeIf {
            (options.isNotEmpty() || task.choices.isNotEmpty()) && task.file == null && task.choice == null
        }

    val isAnswering: Boolean get() = outcome == null

    val proposed: ChatAction? get() = action?.takeIf { it.status == ActionStatus.PROPOSED }

    companion object {
        private const val CHAINS = "; "

        fun of(turn: ChatTurn, id: Long): ChatEntry = ChatEntry(
            id,
            turn.question,
            turn.scope,
            ChatStep.WRITING,
            turn.answer,
            turn.sources,
            pages = turn.pages,
            scopeName = turn.scopeName,
            outcome = turn.outcome,
            error = null,
            moves = turn.calls.map { call ->
                AgentMoveLine(call.name, call.target, call.isChange)
            },
            proposal = turn.proposal,
            isAnswered = turn.isAnswered,
            unbacked = turn.unbacked,
            assumed = turn.assumed,
            isCut = turn.isCut,
            readInPart = turn.readInPart,
            webProblem = turn.webProblem,
            feedback = turn.feedback,
            options = turn.asked?.options.orEmpty(),
            task = turn.asked?.task ?: TurnTask(turn.question),
            askedBack = turn.asked?.takeIf { it.options.isNotEmpty() }?.let { turn.answer },
            choices = turn.asked?.choices.orEmpty(),
            remembering = turn.asked?.let { asked ->
                asked.remembered?.let { said -> Remembering(said, asked.choices.values.map { it.note }) }
            }
        )

        private fun proposalOf(action: ChatAction): TurnItem.Proposal? {
            val isNone = action.steps.isEmpty() && action.problem == null
            if (isNone) return null

            val outcome = when (action.status) {
                ActionStatus.DONE, ActionStatus.FINISHED -> ProposalOutcome.DONE
                ActionStatus.PROPOSED, ActionStatus.RUNNING -> ProposalOutcome.PROPOSED
                ActionStatus.UNDONE -> ProposalOutcome.UNDONE
                ActionStatus.CANCELLED, ActionStatus.REPLACED -> ProposalOutcome.CANCELLED
                ActionStatus.FAILED -> failedOf(action.problem)
            }

            return TurnItem.Proposal(
                action.steps.mapIndexed { index, step ->
                    val done = if (outcome == ProposalOutcome.DONE) action.steps.drop(index) else emptyList()
                    changeOf(step, done)
                },
                outcome,
                action.problem?.let { ProblemRecord.of(it) }
            )
        }

        private fun failedOf(problem: ActionProblem?): ProposalOutcome = when (problem) {
            is ActionProblem.PartStayed -> ProposalOutcome.PART_DONE
            ActionProblem.CannotUndo -> ProposalOutcome.PART_UNDONE
            else -> ProposalOutcome.FAILED
        }

        // A chart is kept by the text the chat wrote, since its file is JSON.
        private fun changeOf(step: ActionStep, done: List<ActionStep>): ProposedChange {
            val isChart = step.kind == ActionKind.CREATE_CHART
            val written = if (isChart) step.text else step.content.firstOrNull()?.text
            val notes = if (isChart) step.content.map { it.path } else step.notes
            val lineBreak = if (isChart) CHAINS else " "

            return ProposedChange(
                step.kind,
                notes.map { PlanPaths.endOf(it, done) },
                written
                    .orEmpty()
                    .take(n = ProposedChange.START_CHARS)
                    .replace("\n", lineBreak),
                step.title,
                step.property,
                step.pages.map { it.address },
                step.isGiven,
                step.made.map { PlanPaths.endOf(it, done) }
            )
        }
    }
}
