package app.notekea.chat.presentation.model

import app.notekea.chat.domain.AnswerFeedback
import app.notekea.chat.domain.ChatError
import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.ChatTurn
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.PlanPaths
import app.notekea.chat.domain.answer.AnswerSource
import app.notekea.chat.domain.conversation.ProposalOutcome
import app.notekea.chat.domain.conversation.ProposedChange
import app.notekea.chat.domain.conversation.TurnAsked
import app.notekea.chat.domain.conversation.TurnItem
import app.notekea.chat.domain.finish.Remembering
import app.notekea.chat.domain.language.ReplyLanguage
import app.notekea.chat.domain.sources.FoundSource
import app.notekea.chat.domain.sources.SourcePage
import app.notekea.chat.domain.tools.web.WebSearchTool
import app.notekea.chat.domain.turn.Chosen
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.writing.PageProgress
import app.notekea.chat.domain.writing.ReadPage
import app.notekea.chat.domain.writing.SectionAsked
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.web.domain.WebSearchProblem

/**
 * A question of the chat and its answer, keyed by [id]: [step] says where it stands, [sources] are the passages its
 * `[n]` cite, an action holds its [action], and a help answer may offer a request ([offered], "…" where they finish
 * it).
 */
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
    // A pasted page that links pages under its path: the chat asks whether to clip only it or them too.
    val sectionAsked: SectionAsked? = null,
    // A clip of many pages under way: how far it is, shown under the step's line.
    val progress: PageProgress? = null,
    val moves: List<AgentMoveLine> = emptyList(),
    // The steps it already left, oldest first: the checked lines over the one it is on.
    val passed: List<ChatStep> = emptyList(),
    // The notes did not hold the answer: the sites of the vault's web sources it may be looked for in ([sites]),
    // then their pages that may hold it ([sitePages], null until looked for), the ones ticked [pickedPages].
    val sites: List<String> = emptyList(),
    val sitePages: List<SourcePage>? = null,
    val pickedPages: Set<String> = emptySet(),
    val isLookingInSites: Boolean = false,
    // The answers to choose from when the chat asked back in place of guessing: buttons under its question.
    val options: List<String> = emptyList(),
    // What each of the [options] that is a note, or a line of one, stands for.
    val choices: Map<String, Chosen> = emptyMap(),
    // What the chosen answer can be remembered as, with a checkbox under the buttons (docs/agent-memory.md).
    val remembering: Remembering? = null,
    // The web is offered, its query the question (docs/agent-web.md): the loop found nothing in the notes, or
    // answered from them alone.
    val canSearchWeb: Boolean = false,
    // What the web offer names, in the request's own words ("ranas"); the question itself when null.
    val webTopic: String? = null,
    // The web asked for was a private person's: the chat says it does not search it.
    val isPersonWithheld: Boolean = false,
    // Why the web it searched gave nothing, said under it.
    val webProblem: WebSearchProblem? = null,
    // Whether its [answer] answers a question asked beside a change, and is shown over what became of it; else, with a
    // card, it is the model's line on the changes, which the card says already.
    val isAnswered: Boolean = false,
    // The figures of the answer nothing backs, said under it.
    val unbacked: List<String> = emptyList(),
    // The figures it worked with whose mark nothing explains, with how each was read, said under it.
    val assumed: List<String> = emptyList(),
    // The pages or the note its answer was written from the start of alone, said under it.
    val cut: List<String> = emptyList(),
    // The notes of the person for the chat (instructions, skills) that it is not given whole, said once under it.
    val guideCut: List<String> = emptyList(),
    // The web pages the answer read, shown apart from the notes it cites.
    val pages: List<ReadPage> = emptyList(),
    // Sources a web search found, for the person to approve (docs/agent-web.md): the ticked ones are read.
    val foundSources: List<FoundSource> = emptyList(),
    val omittedSources: Int = 0,
    val pickedSources: Set<String> = emptySet(),
    // The sources found and not ticked when those that were are read: offered, none ticked, if none of them could be.
    val untickedSources: List<FoundSource> = emptyList(),
    // A turn of an earlier session: what it proposed then and how that ended, said in a line in the card's place.
    val proposal: TurnItem.Proposal? = null,
    // The note a question of the open note or its folder was asked around, which stays its own when another note
    // opens; null for the whole vault, and for a turn of an earlier session.
    val place: RelativePath? = null,
    // The language the chat replies to it in: the question's, or the chat's before it when the question is too short
    // to tell ("ok"), as the reply the model writes.
    val language: ReplyLanguage = ReplyLanguage.of(question),
    // The request the loop worked on: the question, unless a button or an earlier question back worded it.
    val task: TurnTask = TurnTask(question),
    // The turn this one goes on with, whose card its own replaces; a Retry goes on with it too.
    val follows: Long? = null,
    // What the turn asked the person back, which the next message answers.
    val askedBack: String? = null,
    // What the turn sets out to do, the title of its folded steps; null until routed, and for an earlier session.
    val goal: ChatGoal? = null,
    // The person's thumbs up or down on how it went, kept with the turn.
    val feedback: AnswerFeedback? = null,
    // Keeping what the web said is offered: a turn of this session that read pages, until kept or declined. Never
    // kept in the history, so an old answer does not ask again.
    val isSaveOffered: Boolean = false
) {
    /** The request the loop works on when [reply] answers this turn's question back; [reply] alone otherwise. */
    fun taskAnswered(reply: String): TurnTask = askedBack
        ?.let { task.answered(it, reply, options, choices[reply], choices.values.toList()) }
        ?: TurnTask(reply)

    /** Its [task] with what the person chose as its card, once done, left it: what the next message goes on with. */
    val taskLeft: TurnTask
        get() = task.changedBy(action?.takeIf { it.status == ActionStatus.DONE }?.steps.orEmpty())

    /** What it told the web: its searches and the request they were for; nothing when it made none. */
    val searched: List<String>
        get() {
            val queries = moves.filter { it.move == WebSearchTool.NAME }.map { it.target }
            return if (queries.isEmpty()) emptyList() else queries + task.request
        }

    /**
     * Whether the conversation keeps it from the moment it is asked; a question about a page's links is only buttons,
     * which a reload does not bring back.
     */
    val isKept: Boolean get() = sectionAsked == null

    fun toTurn(): ChatTurn {
        val calls = moves.map { line ->
            TurnItem.Call(line.move, line.target, line.isChange)
        }

        val proposal = action?.let { proposalOf(it) } ?: this.proposal

        val said = ChatTurn.saidOf(
            TurnItem.Text(answer, sources, pages, unbacked, webProblem, isAnswered, assumed)
        )

        // Still being answered when it is kept: closed there, the app shows it as stopped.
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

    // What the person chose and the choice it leaves open, kept with the chat. Not with a file sent, whose text the
    // history does not hold, nor of a request a button worded.
    private val asked: TurnAsked?
        get() = TurnAsked(taskLeft, options, choices, remembering?.said).takeIf {
            (options.isNotEmpty() || task.choices.isNotEmpty()) && task.file == null && task.choice == null
        }

    val isAnswering: Boolean get() = outcome == null

    /** Its [action] while the card waits for Do it or Cancel. */
    val proposed: ChatAction? get() = action?.takeIf { it.status == ActionStatus.PROPOSED }

    companion object {
        private const val CHAINS = "; "

        /** A [turn] of the history, shown again as entry [id]. */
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

        // Nothing proposed and nothing refused is no proposal: what it found or showed is all.
        private fun proposalOf(action: ChatAction): TurnItem.Proposal? {
            val isNone = action.steps.isEmpty() && action.problem == null
            if (isNone) return null

            val outcome = when (action.status) {
                ActionStatus.DONE, ActionStatus.FINISHED -> ProposalOutcome.DONE
                ActionStatus.PROPOSED, ActionStatus.RUNNING -> ProposalOutcome.PROPOSED
                ActionStatus.UNDONE -> ProposalOutcome.UNDONE
                ActionStatus.CANCELLED, ActionStatus.REPLACED -> ProposalOutcome.CANCELLED
                ActionStatus.FAILED -> ProposalOutcome.FAILED
            }

            return TurnItem.Proposal(
                action.steps.mapIndexed { index, step ->
                    // Done, a note is where the plan left it: "that note" is looked for there.
                    val done = if (outcome == ProposalOutcome.DONE) action.steps.drop(index) else emptyList()
                    changeOf(step, done)
                },
                outcome,
                action.problem?.toString()
            )
        }

        // A chart is kept by its file, so it is drawn again in its place later, and by its text as the chat wrote it,
        // a line each joined as its chains are ("A -> B; C"), since its file is JSON. [done]: the step and those after it,
        // once done.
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
