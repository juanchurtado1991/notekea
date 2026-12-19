package app.notekea.chat.domain.loop.end

import app.notekea.chat.domain.agent.AgentFinalAnswer
import app.notekea.chat.domain.agent.AgentProposal
import app.notekea.chat.domain.agent.AgentStep
import app.notekea.chat.domain.agent.FoundAnswer
import app.notekea.chat.domain.agent.GroundedSteps
import app.notekea.chat.domain.agent.Held
import app.notekea.chat.domain.agent.ProposalCheck
import app.notekea.chat.domain.agent.ProposalVault
import app.notekea.chat.domain.language.SpokenLanguage
import app.notekea.chat.domain.loop.TurnState
import app.notekea.chat.domain.loop.checks.AnswerFigures
import app.notekea.chat.domain.loop.frame.FrameCount
import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.loop.route.Writes
import app.notekea.chat.domain.plan.ActionContext
import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.AnswerCited
import app.notekea.chat.domain.plan.PastedText
import app.notekea.chat.domain.prompt.AnswerPrompt
import app.notekea.chat.domain.prompt.ToolTraces
import app.notekea.chat.domain.tool.ChatTool
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.change.ProposeTool
import app.notekea.chat.domain.tool.change.TemplateNote
import app.notekea.chat.domain.tool.change.UnaskedDue
import app.notekea.chat.domain.tool.words.WordsQuestions
import app.notekea.chat.domain.tool.work.AnswerTool
import app.notekea.chat.domain.tool.work.AskUserTool
import app.notekea.core.notes.domain.ChartFile
import app.notekea.core.notes.domain.RelativePath

/**
 * How a turn of the loop ends, by the call that ends it: a question, the card of its changes, or an answer written
 * from what it found. A turn that tried to change the notes and added no change says so.
 */
internal class TurnEnd(
    private val finalAnswer: AgentFinalAnswer,
    private val proposal: ProposalCheck,
    private val review: ProposalReview,
    private val isAboutPerson: suspend (task: String) -> Boolean = { false },
    private val webQueryOf: suspend (task: String) -> String? = { null }
) {
    /** The step the turn ends on; what it shows while it writes its notes or its answer goes to [report]. */
    suspend fun stepOf(
        call: ToolCall,
        tool: ChatTool,
        state: TurnState,
        report: suspend (AgentStep) -> Unit
    ): AgentStep {
        val isEmpty = state.turn.work.changes.isEmpty()

        // A refused change and no change added: the answer is written knowing it, from what the model concluded.
        val isRefused = isEmpty && state.refused.isNotEmpty()

        return when (tool.name) {
            AskUserTool.NAME -> {
                AgentStep.Asked(
                    question = call.text(name = AskUserTool.QUESTION),
                    options = AskUserTool
                        .optionsOf(call = call)
                        .map { optionOf(option = it, state = state) },
                    remembering = state.frame?.rememberingOf(task = state.task)
                )
            }

            ProposeTool.NAME -> {
                if (isEmpty) {
                    unchanged(state = state, summary = "", report = report)
                } else {
                    reviewed(
                        summary = call.text(name = ProposeTool.SUMMARY),
                        answer = call.text(name = ProposeTool.ANSWER),
                        state = state,
                        report = report
                    )
                }
            }

            else -> {
                val summary = call.text(name = AnswerTool.TEXT)

                // An answer never drops what the turn added: "recuerda que soy vegetariano" remembered, then answered
                // twice when told to propose (the user suite, 2026-12-09). The changes go on the card.
                when {
                    !isEmpty -> reviewed(summary = summary, state = state, report = report)
                    isRefused -> unchanged(state = state, summary = summary, report = report)
                    else -> answered(state = state, summary = summary, report = report)
                }
            }
        }
    }

    /**
     * [step], an end that shows no card (the guide's reply, steps shown, the web's sources to pick), unless the turn
     * added changes: then their card, as an answer ends, for that end would drop them unsaid.
     */
    suspend fun cardOr(
        step: AgentStep,
        state: TurnState,
        report: suspend (AgentStep) -> Unit
    ): AgentStep = if (state.turn.work.changes.isEmpty()) step else reviewed("", state, report)

    /** Whether what the turn found answers its task at all, as the answer ending on [summary] would be written. */
    suspend fun isAnswered(state: TurnState, summary: String): Boolean = finalAnswer.answers(
        task = state.task,
        found = fittedOf(state = state),
        summary = summary,
        memory = state.memory.map { it.text }
    )

    // An option that names a note shown to choose, as it was shown: the model copies the paths alone, and
    // Personal/Mantenimiento tells no one it is the van's.
    private fun optionOf(option: String, state: TurnState): String {
        val path = state.turn.noteNamed(name = option) ?: return option
        return state.labels[path] ?: state.frame?.labels?.get(path) ?: option
    }

    /**
     * The end of a turn whose next call could not be read, or whose steps ran out: the changes it added on the card,
     * an answer from what it found, the model's failure when it found nothing because the model failed, or stopped.
     */
    suspend fun unread(state: TurnState, report: suspend (AgentStep) -> Unit): AgentStep {
        val hasLooked = state.found.any { AgentFinalAnswer.isResult(entry = it) }
        val failure = state.failures.lastOrNull()

        return when {
            state.turn.work.changes.isNotEmpty() -> {
                reviewed(summary = "", state = state, report = report)
            }

            !hasLooked && failure != null -> {
                AgentStep.Failed(error = failure)
            }

            !hasLooked -> {
                AgentStep.Stopped(problem = null)
            }

            else -> {
                answered(state, "", report)
            }
        }
    }

    // The final answer, written from what the turn [found], else from all it found as far as the context goes.
    private suspend fun writtenOf(
        state: TurnState,
        summary: String,
        report: suspend (AgentStep) -> Unit,
        found: List<String>?
    ): FoundAnswer {
        // With no conclusion of its own, the last answer drafted is it: written from what was found with none, the 12B
        // answered "no dated task" over the two its held drafts named (batch 14, 2026-12-12).
        val drafted = summary.ifBlank { state.drafts.lastOrNull().orEmpty() }

        return finalAnswer.written(
            task = state.task,
            found = found ?: fittedOf(state = state),
            summary = summary,
            memory = state.memory.map { it.text },
            onText = { report(AgentStep.Writing(answer = it)) },
            language = state.context.language,
            conclusion = AnswerFigures.workedFor(conclusion = drafted, state = state) ?: drafted,
            isFromWeb = state.turn.web.pagesRead.isNotEmpty(),
            isOfNoNote = isOfNoNote(state = state),
            isOfEach = state.frame?.count == FrameCount.EVERY,
            short = state.short
        )
    }

    /**
     * The answer written from what the turn [found] (all it found, as far as the context goes, unless said), shown as
     * it is written ([report]), with the tables and the sources of the notes it is from; the call's own
     * [summary] when it looked nothing up.
     */
    private suspend fun answered(
        state: TurnState,
        summary: String,
        report: suspend (AgentStep) -> Unit,
        found: List<String>? = null
    ): AgentStep {
        val written = writtenOf(state = state, summary = summary, report = report, found = found)
        if (written.failure != null) return AgentStep.Failed(error = written.failure)
        val text = AnswerCited.inAnswer(answer = written.text, read = state.turn.web.pagesRead)

        val isLacked = isLacked(
            answer = written.copy(text = text),
            state = state
        )

        val sources = TurnSources.of(
            answer = text,
            passages = state.turn.passages,
            read = state.turn.reads.read,
            isShort = state.short.isNotEmpty() && !isLacked
        )

        val pages = TurnSources.pagesOf(answer = text, read = state.turn.web.pagesRead)

        // The web is offered under an answer that says what the notes lack (the developer, 2026-12-10, reversing
        // 2026-12-07's offer under every answer from the notes; held-out web 1 and 2), never for a private person's
        // details (holdout web 6: a neighbour's phone offered twice): a question's, or a note's to write ("crea notas
        // sobre gemma 4" found nothing and offered nothing, 2026-12-14). The router knows when the web was asked;
        // else asked of such an answer alone, as it costs a call.
        // What is asked to be written, and the notes lack, is offered it too: "averigua cuántas páginas tiene dune y
        // ponlo en su nota" (practice web, 2026-12-17). Never a note to delete or tag that is not there.
        val kind = state.kind ?: WorkKind.ASK

        val isLacking = pages.isEmpty() && isLacked

        val isFactLacked =
            isLacking &&
                kind == WorkKind.ORGANIZE &&
                state.frame?.notes.orEmpty().isNotEmpty() &&
                state.writes in WRITTEN

        val isOffered = isLacking && (kind in WEB_OFFERED || isFactLacked)

        // The person is said not to be searched only when the web was asked for them; an answer that merely names
        // someone gets no offer and no word on it.
        val isPrivate = state.isPrivate || (
            isOffered &&
                !state.isWeb &&
                isAboutPerson(state.task)
            )

        val isWebOffered = isOffered && !isPrivate
        val webTopic = if (isWebOffered) webQueryOf(state.task) else null

        return AgentStep.Finished(
            summary = text,
            tables = TurnSources.tablesOf(
                answer = text,
                tables = state.turn.tables,
                meant = state.frame?.takeUnless { it.isGuessed }?.meant
            ),
            sources = sources,
            pages = pages,
            isWebOffered = isWebOffered,
            isPersonWithheld = state.isPrivate,
            webTopic = webTopic
        )
    }

    // Whether the notes lack some of what the task asks: asked of what was found before the answer is written, never
    // read from its words; where nothing was looked up, they lack what its frame found no note about.
    private fun isLacked(answer: FoundAnswer, state: TurnState): Boolean {
        if (AnswerPrompt.isNotFoundReply(text = answer.text)) return true

        return when (answer.held) {
            Held.ALL -> false
            Held.PART, Held.NOTHING -> true
            null -> isOfNoNote(state = state)
        }
    }

    // Neither a page read nor a sum worked out is the notes lacking it.
    private fun isOfNoNote(state: TurnState): Boolean =
        state.frame?.count == FrameCount.NONE &&
            state.turn.web.pagesRead.isEmpty() &&
            !AnswerFigures.isWorked(state = state)

    // Whether the request names a day, or the text it gives, which is asked only for a task due today; one that could
    // not be read may name one.
    private suspend fun isTimed(state: TurnState): Boolean {
        if (state.reading?.isTimed != false) return true

        val given = PastedText.of(request = state.task) ?: return false
        val today = state.turn.today?.iso

        val isDueToday = state.turn.work.changes.any {
            it[ActionField.DUE] == today
        }

        return isDueToday &&
            state.turn.wordsFor(question = WordsQuestions.WHEN, text = given) != ""
    }

    // The card of what the review left: a summary written before it would tell of notes the card no longer changes.
    private suspend fun reviewed(
        summary: String,
        state: TurnState,
        report: suspend (AgentStep) -> Unit,
        answer: String = ""
    ): AgentStep {
        val isCut = review.review(state = state, found = fittedOf(state = state))

        // The answer to a question asked beside the changes stands whatever becomes of them, and is said alone: the
        // card shows the changes.
        val said = answer.ifBlank {
            if (isCut) "" else ToolTraces.ofChange(summary = summary)
        }

        return proposed(
            state = state,
            summary = said.takeUnless { isOtherLanguage(summary = it, state = state) }.orEmpty(),
            report = report
        )
    }

    // A line told in another language than the person's, the names of the notes it changes aside ("Moved
    // Recetas de la abuela to Cocina" is English) and what it quotes of them too: left out, the card says the
    // changes in the app's words. A line too short to tell is kept.
    private fun isOtherLanguage(summary: String, state: TurnState): Boolean {
        val language = state.context.language ?: return false

        val names = state.turn.work.changes.flatMap { step ->
            step.notes.map { it.substringAfterLast(delimiter = "/") } +
                listOfNotNull(step[ActionField.TITLE], step[ActionField.FOLDER])
        }

        val words = names.fold(initial = summary) { text, name ->
            text.replace(oldValue = name, newValue = " ")
        }

        val said = SpokenLanguage.of(
            text = QUOTED.replace(input = words, replacement = " ")
        ) ?: return false

        return said != language
    }

    /** What the answer is written from: what was found, as far as the context goes. */
    private suspend fun fittedOf(state: TurnState): List<String> = state
        .budget
        .fit(state.found, state.dropped)
        .entries

    /**
     * The changes the turn added, checked against the vault and written out for the card; the notes it read are
     * what a note it writes is written from.
     */
    private suspend fun proposed(
        state: TurnState,
        summary: String,
        report: suspend (AgentStep) -> Unit
    ): AgentStep {
        val grounded = GroundedSteps.of(
            proposal = AgentProposal(
                summary = summary,
                // A note from a template dated once every change is known: the day read may be a task's.
                steps = AnswerCited.of(
                    steps = UnaskedDue.of(
                        steps = TemplateNote.dated(
                            changes = state.turn.work.changes,
                            context = state.turn
                        ),
                        task = state.turn.task,
                        isTimed = isTimed(state = state),
                        today = state.turn.today
                    ),
                    answer = state.turn.lastAnswer,
                    read = state.turn.web.pagesRead,
                    task = state.turn.task
                )
            ),
            read = state.turn.reads.sources,
            task = state.task
        )

        val step = proposal.stepOf(
            proposal = grounded,
            unreadable = state.turn.reads.blind,
            task = state.task,
            vault = ProposalVault(
                path = state.turn.vaultPath,
                notes = state.turn.notes,
                openNote = state.turn.openNote,
                pages = state.turn.web.pagesRead,
                drawn = drawnOf(context = state.context),
                charts = state.turn.charts
            ),
            report = report
        )

        // A note the notes hold nothing for offers the web as an answer does, never for a private person's details.
        val isPrivate =
            step is AgentStep.Finished &&
                step.isWebOffered &&
                (state.isPrivate || isAboutPerson(state.task))

        return when {
            step !is AgentStep.Finished || !step.isWebOffered -> step
            isPrivate -> step.copy(isWebOffered = false)
            else -> step.copy(webTopic = webQueryOf(state.task))
        }
    }

    // The charts the last answer drew: only those are changed when drawn again, never one the person drew.
    private fun drawnOf(context: ActionContext): Set<RelativePath> = context
        .lastNotes
        .filter { it.endsWith(suffix = ChartFile.EXTENSION) }
        .mapTo(destination = HashSet()) { RelativePath(value = it) }

    // A turn may end "Lowered the rating to 3 for Atomic Habits and Sapiens" with every set_property refused: the
    // [summary] is what the model concluded, and the answer keeps only what the found text backs.
    private suspend fun unchanged(
        state: TurnState,
        summary: String,
        report: suspend (AgentStep) -> Unit
    ): AgentStep = answered(
        state = state,
        summary = summary,
        report = report,
        found = fittedOf(state = state) + NOTHING_CHANGED
    )

    companion object {
        // The works whose answer may say the notes lack it: the web can answer them, or write the note.
        private val WRITTEN = setOf(Writes.NEW_NOTE, Writes.IN_A_NOTE)
        private val WEB_OFFERED = setOf(WorkKind.ASK, WorkKind.WRITE)

        // 'Mix the flour…', a line of an English note told of in Spanish; an apostrophe opens no quote.
        private val QUOTED = Regex(
            pattern = "(?<!\\w)'[^\\n]+?'(?!\\w)|\"[^\"\\n]+\"|“[^”\\n]+”|«[^»\\n]+»"
        )

        const val NOTHING_CHANGED =
            "No change was added in this turn, so the notes are as they were. When the task asked for one, " +
                "the answer says so plainly, with what stopped it; it never says a change was made."
    }
}
