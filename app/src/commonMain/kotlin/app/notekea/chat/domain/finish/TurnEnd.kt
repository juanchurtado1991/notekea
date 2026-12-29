package app.notekea.chat.domain.finish

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.LineMatch
import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.guards.AnswerFigures
import app.notekea.chat.domain.guards.NeedlessEnd
import app.notekea.chat.domain.guards.WhichOpen
import app.notekea.chat.domain.language.ReplyLanguage
import app.notekea.chat.domain.language.ReplyLines
import app.notekea.chat.domain.language.SpokenLanguage
import app.notekea.chat.domain.loop.web.WebAsked
import app.notekea.chat.domain.prompt.AnswerPrompt
import app.notekea.chat.domain.prompt.ToolTraces
import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.tools.change.TemplateNote
import app.notekea.chat.domain.tools.change.UnkeptHour
import app.notekea.chat.domain.tools.web.WebSearchTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.tools.work.AskUserTool
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.turn.Chosen
import app.notekea.chat.domain.turn.Found
import app.notekea.chat.domain.turn.FoundOrigin
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.understand.AskedChange
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.chat.domain.writing.AnswerCited
import app.notekea.chat.domain.writing.LinePlace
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
    private val webQueryOf: suspend (words: String) -> String? = { null },
    private val replyLines: ReplyLines? = null,
    private val openOf: suspend (state: TurnState, rewrites: List<ActionStep>) -> WhichOpen? = { _, _ -> null }
) {
    private val countryQuestion = replyLines?.let { CountryQuestion(it) }

    /** What the code asks when the words of [task] fit several notes or entries: which one of [frame]'s options. */
    suspend fun askedOf(frame: TaskFrame, task: TurnTask, language: String?): AgentStep.Asked = AgentStep.Asked(
        whichOne(frame.isCut, language),
        frame.options,
        frame.rememberingOf(task.own),
        frame.choices
    )

    /**
     * What the code asks in place of [call], a search for where to buy with no country known: its shops would be of
     * any country. It is asked again when what the person typed says none. Null for any other call, or once they took
     * its button to search anywhere.
     */
    suspend fun countryAskedOf(call: ToolCall, state: TurnState): AgentStep.Asked? {
        val question = countryQuestion ?: return null
        val query = WebSearchTool.writtenIn(call)

        val isUnplaced =
            call.name == WebSearchTool.NAME &&
                state.turn.country(query) == null &&
                !question.isAnywhere(state.task)

        val isLeft = isUnplaced && WebSearchTool.isBuying(query, state.turn)
        return if (isLeft) question.of(ReplyLanguage.named(state.context.language)) else null
    }

    /**
     * The step the turn ends on; what it shows while it writes its notes or its answer goes to [report]. A call the
     * model had to end on, its steps out or its calls repeated, [isCut] the turn short.
     */
    suspend fun stepOf(
        call: ToolCall,
        tool: ChatTool,
        state: TurnState,
        isCut: Boolean,
        report: suspend (AgentStep) -> Unit
    ): AgentStep {
        val isAsking = tool.name == AskUserTool.NAME
        val which = if (isAsking && asksOther(call, state)) null else whichOf(state, isAsking)
        if (which != null) return withAnswer(which, besideOf(state, call.text(ProposeTool.ANSWER), report), state)

        val isEmpty = state.turn.work.changes
            .isEmpty()

        return when (tool.name) {
            AskUserTool.NAME -> {
                val offered = AskUserTool.optionsOf(call).map { optionOf(it, state) }

                val notes = state.frame
                    ?.labels
                    .orEmpty()
                    .entries
                    .associate { (note, label) -> label to Chosen(note) }

                AgentStep.Asked(
                    call.text(AskUserTool.QUESTION),
                    offered,
                    choices = notes.filterKeys { it in offered } + linesOf(offered, state)
                )
            }

            ProposeTool.NAME -> {
                if (isEmpty) {
                    unchanged(state, "", report)
                } else {
                    reviewed(
                        call.text(ProposeTool.SUMMARY),
                        answer = call.text(ProposeTool.ANSWER),
                        state = state,
                        report = report,
                        isCut = isCut
                    )
                }
            }

            else -> {
                val summary = call.text(AnswerTool.TEXT)

                // An answer never drops what the turn added: "recuerda que soy vegetariano" remembered goes on the
                // card, not answered. The changes go on the card.
                if (isEmpty) concluded(state, summary, report) else reviewed(summary, state, report, isCut = isCut)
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
    ): AgentStep = if (state.turn.work.changes
            .isEmpty()
    ) {
        step
    } else {
        whichOf(state) ?: reviewed("", state, report)
    }

    // Whether [call] offers the person to choose something else than which note or entry: "today or next month?". With
    // nothing to choose from it may well ask which, and that is the code's to ask, with what there is.
    private fun asksOther(call: ToolCall, state: TurnState): Boolean {
        val entries = state.frame
            ?.openEntries
            .orEmpty()
            .map { it.line }

        val notes = state.frame?.openNotes.orEmpty()
        val options = AskUserTool.optionsOf(call)

        return options.isNotEmpty() &&
            options.all { LineMatch.of(entries, it) == LineMatch.None && state.turn.noteNamed(it) !in notes }
    }

    // The question between what is open that the end of the turn cannot settle, or that the model [isAsking] about;
    // null when it needs none. What a note written again changes is known by its [rewrites].
    private suspend fun whichOf(
        state: TurnState,
        isAsking: Boolean = false,
        rewrites: List<ActionStep> = emptyList()
    ): AgentStep? {
        val frame = state.frame
        val language = state.context.language
        val which = openOf(state, rewrites)

        return when {
            which != null -> {
                val question = whichOne(which.isCut, language)
                AgentStep.Asked(question, which.choices.keys.toList(), choices = which.choices)
            }

            isAsking && frame != null && frame.isOpen && !frame.isAsked -> {
                askedOf(frame, state.task, language)
            }

            else -> {
                null
            }
        }
    }

    private suspend fun whichOne(isCut: Boolean, language: String?): String =
        replyLines?.whichOne(ReplyLanguage.named(language), isCut).orEmpty()

    // Those of [options] that are lines the model was told to ask about, with what each stands for.
    private fun linesOf(options: List<String>, state: TurnState): Map<String, Chosen> {
        val offered = state.turn.work.offered
        val lines = offered.mapNotNull { chosen -> chosen.entry?.let { it to chosen } }

        return options
            .mapNotNull { option ->
                val line = LinePlace.copied(lines, option) { it.first }.singleOrNull()
                line?.let { option to it.second }
            }.toMap()
    }

    // An option that names a note shown to choose, as it was shown: the model copies the paths alone, and
    // Personal/Mantenimiento tells no one it is the van's.
    private fun optionOf(option: String, state: TurnState): String {
        val path = state.turn.noteNamed(option) ?: return option
        return state.frame?.labels?.get(path) ?: option
    }

    /**
     * The end of a turn whose next call could not be read, or whose steps ran out: the model's failure when it did
     * nothing because the model failed, which entry when they are open, the changes it added on the card, an answer
     * from what it found, or stopped.
     */
    suspend fun unread(state: TurnState, report: suspend (AgentStep) -> Unit): AgentStep {
        val hasLooked = state.found.any { it.isResult }
        val failure = state.failures.lastOrNull()

        val isChanged = state.turn.work.changes
            .isNotEmpty()

        val isIdle = !hasLooked && !isChanged
        if (isIdle && failure != null) return AgentStep.Failed(failure)

        val which = whichOf(state)

        return when {
            which != null -> {
                which
            }

            isChanged -> {
                reviewed("", state, report, isCut = true)
            }

            isIdle -> {
                AgentStep.Stopped(null)
            }

            else -> {
                concluded(state, "", report)
            }
        }
    }

    // The answer of a turn with no change added, written knowing it when one was refused, or asked and never made. One
    // whose searches all came back empty says the notes lack it, which tells of no change either.
    private suspend fun concluded(
        state: TurnState,
        summary: String,
        report: suspend (AgentStep) -> Unit
    ): AgentStep {
        val looked = state.found.filter { it.isResult }
        val isEmptyHanded = looked.isNotEmpty() && looked.all { it.result.isEmpty }
        val isUnmade = NeedlessEnd.isUnmade(state) && !isEmptyHanded

        return if (state.refused.isNotEmpty() || isUnmade) {
            unchanged(state, summary, report)
        } else {
            answered(state, summary, report)
        }
    }

    // The final answer, written from what the turn [found], else from all it found as far as the context goes.
    private suspend fun writtenOf(
        state: TurnState,
        summary: String,
        report: suspend (AgentStep) -> Unit,
        found: List<Found>?,
        isUnchanged: Boolean = false
    ): FoundAnswer {
        // With no conclusion of its own, the last answer drafted is it: written from what was found with none, the
        // answer can deny what the held drafts named.
        val drafted = summary.ifBlank { state.drafts.lastOrNull().orEmpty() }

        return finalAnswer.written(
            state.task,
            found ?: fittedOf(state),
            summary,
            state.memory.map { it.text },
            { report(AgentStep.Writing(answer = it)) },
            state.context.language,
            AnswerFigures.workedFor(drafted, state) ?: drafted,
            state.turn.web.pagesRead
                .isNotEmpty(),
            isOfNoNote(state),
            state.frame?.count == FrameCount.EVERY,
            state.short,
            isMeantRead(state),
            isUnchanged,
            { AnswerFigures.madeUpIn(it, state) }
        )
    }

    // Whether the note the task means was read: the one its words or the person settled, or the open one it points at.
    // Any other pick of the model's may be the wrong note, which the notes' own silence then tells.
    private fun isMeantRead(state: TurnState): Boolean {
        val frame = state.frame ?: return false
        val isSure = !frame.isGuessed || frame.meant == state.turn.openNote
        return isSure && frame.meant in state.turn.reads.opened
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
        found: List<Found>? = null,
        isUnchanged: Boolean = false
    ): AgentStep {
        val written = writtenOf(state, summary, report, found, isUnchanged)
        if (written.failure != null) return AgentStep.Failed(written.failure)
        val text = AnswerCited.inAnswer(written.text, state.turn.web.pagesRead)

        val isLacked = isLacked(
            written.copy(text),
            state
        )

        val pages = TurnSources.pagesOf(text, state.turn.web.pagesRead)

        val sources = TurnSources.of(
            text,
            state.turn.passages,
            state.turn.reads.read,
            state.short.isNotEmpty() && !isLacked,
            state.turn.reads.related,
            state.frame?.meant.takeIf { pages.isEmpty() && isMeantRead(state) }
        )

        // The web is offered under an answer that says what the notes lack, never for a private person's details: a
        // question's, or a note's to write ("crea notas sobre gemma 4"). The router knows when the web was asked;
        // else asked of such an answer alone, as it costs a call.
        // What is asked to be written, and the notes lack, is offered it too: "averigua cuántas páginas tiene dune y
        // ponlo en su nota". Never a note to delete or tag that is not there.
        val kind = state.kind ?: WorkKind.ASK

        // A web that gave nothing a moment ago is told of, never offered again.
        val webProblem = state.turn.web.problem

        val isLacking =
            pages.isEmpty() &&
                isLacked &&
                webProblem == null

        val isFactLacked =
            isLacking &&
                kind == WorkKind.ORGANIZE &&
                state.frame
                    ?.notes
                    .orEmpty()
                    .isNotEmpty() &&
                state.writes?.isInNote == true

        val isOffered = isLacking && (kind in WEB_OFFERED || isFactLacked)

        // The person is said not to be searched only when the web was asked for them; an answer that merely names
        // someone gets no offer and no word on it.
        val isPrivate = state.isPrivate || (
            isOffered &&
                !state.isWeb &&
                isOfPerson(state)
        )

        val isWebOffered = isOffered && !isPrivate
        val webTopic = if (isWebOffered) webQueryOf(state.task.words) else null

        return AgentStep.Finished(
            text,
            TurnSources.tablesOf(
                text,
                state.turn.tables,
                state.frame?.takeUnless { it.isGuessed }?.meant
            ),
            sources,
            pages,
            isWebOffered,
            state.isPrivate,
            webTopic,
            AnswerFigures.madeUpIn(text, state),
            webProblem
        )
    }

    // Whether the notes lack some of what the task asks: asked of what was found before the answer is written, never
    // read from its words; where nothing was looked up, they lack what its frame found no note about.
    private fun isLacked(answer: FoundAnswer, state: TurnState): Boolean {
        if (AnswerPrompt.isNotFoundReply(answer.text)) return true

        return when (answer.held) {
            Held.ALL -> false
            Held.PART, Held.NOTHING -> true
            null -> isOfNoNote(state)
        }
    }

    // Whether the task is about a private person: the router's answer when it asked, else asked once and kept.
    private suspend fun isOfPerson(state: TurnState): Boolean =
        state.person.firstOrNull() ?: isAboutPerson(state.task.text).also { state.person += it }

    // Neither a page read nor a sum worked out is the notes lacking it.
    private fun isOfNoNote(state: TurnState): Boolean =
        state.frame?.count == FrameCount.NONE &&
            state.turn.web.pagesRead
                .isEmpty() &&
            !AnswerFigures.isWorked(state)

    // The card of what the review left: a summary written before it would tell of notes the card no longer changes.
    private suspend fun reviewed(
        summary: String,
        state: TurnState,
        report: suspend (AgentStep) -> Unit,
        answer: String = "",
        isCut: Boolean = false
    ): AgentStep {
        val fitted = fittedOf(state)
        val unasked = review.review(state, Found.textsOf(fitted))

        // Said alone: the card shows the changes.
        val beside = besideOf(state, answer, report)

        val said = when {
            beside.isNotEmpty() -> beside
            unasked.isNotEmpty() -> ""
            else -> ToolTraces.ofChange(summary).takeUnless { isOtherLanguage(it, state) }.orEmpty()
        }

        val card = proposed(
            state,
            said,
            listOfNotNull(
                unasked.takeIf { it.isNotEmpty() }?.let { ActionProblem.NotesUnasked(it) },
                ActionProblem.EndedEarly.takeIf { isCut }
            ),
            report
        )

        val rewrites = (card as? AgentStep.Proposed)?.steps.orEmpty().filter { it.kind == ActionKind.REWRITE_NOTE }
        val end = if (rewrites.isEmpty()) card else whichOf(state, rewrites = rewrites) ?: card
        return withAnswer(end, beside, state)
    }

    // [end] with the answer to a question asked [beside] the changes, which stands whatever becomes of them, and the
    // figures nothing backs: the answer's, and those of the lines a card adds, held as the answer was.
    private fun withAnswer(end: AgentStep, beside: String, state: TurnState): AgentStep {
        val figures = AnswerFigures.madeUpIn(beside, state).distinct()

        return when (end) {
            is AgentStep.Proposed -> {
                val added = state.turn.work.changes
                    .filter { it.kind == ActionKind.APPEND_TEXT }
                    .mapNotNull { it[ActionField.TEXT] }
                    .flatMap { AnswerFigures.madeUpIn(it, state) }

                end.copy(unbacked = (figures + added).distinct(), isAnswer = beside.isNotEmpty())
            }

            is AgentStep.Asked -> {
                end.copy(beside = beside, unbacked = figures)
            }

            is AgentStep.Finished -> {
                end.copy(beside = beside, unbacked = figures)
            }

            is AgentStep.Stopped -> {
                end.copy(beside = beside, unbacked = figures)
            }

            else -> {
                end
            }
        }
    }

    // The [answer] to a question asked beside the changes, cleaned as any other is: one with a figure no tool gave,
    // beside one a tool did, is written again from what was found, and stands as it was when nothing is written.
    private suspend fun besideOf(
        state: TurnState,
        answer: String,
        report: suspend (AgentStep) -> Unit
    ): String {
        if (answer.isBlank()) return ""
        val isMadeUp = AnswerFigures.workedFor(answer, state) != null

        val again = if (isMadeUp) {
            writtenOf(state, answer, report, null).text
        } else {
            ""
        }

        val text = again
            .ifEmpty { finalAnswer.cleaned(answer, state.found, state.task) }
            .ifEmpty { answer }

        return AnswerCited.inAnswer(text, state.turn.web.pagesRead)
    }

    // A line told in another language than the person's, the names of the notes it changes aside ("Moved
    // Recetas de la abuela to Cocina" is English) and what it quotes of them too: left out, the card says the
    // changes in the app's words. A line too short to tell is kept.
    private fun isOtherLanguage(summary: String, state: TurnState): Boolean {
        val language = state.context.language ?: return false

        val names = state.turn.work.changes.flatMap { step ->
            step.notes.map { it.substringAfterLast("/") } +
                listOfNotNull(step[ActionField.TITLE], step[ActionField.FOLDER])
        }

        val words = names.fold(summary) { text, name ->
            text.replace(name, " ")
        }

        val said = SpokenLanguage.of(
            QUOTED.replace(words, " ")
        ) ?: return false

        return said != language
    }

    /** What the answer is written from: what was found, as far as the context goes. */
    private suspend fun fittedOf(state: TurnState): List<Found> {
        val fitted = state.budget.fit(Found.textsOf(state.found), state.dropped)
        return Found.fittedOf(fitted, state.found)
    }

    /**
     * The changes the turn added, checked against the vault and written out for the card, with what is [told] under
     * them; the notes it read are what a note it writes is written from.
     */
    private suspend fun proposed(
        state: TurnState,
        summary: String,
        told: List<ActionProblem>,
        report: suspend (AgentStep) -> Unit
    ): AgentStep {
        val grounded = GroundedSteps.of(
            AgentProposal(
                // A note from a template dated once every change is known: the day read may be a task's.
                AnswerCited.of(
                    TemplateNote.dated(state.turn.work.changes, state.turn),
                    state.turn.lastAnswer,
                    state.turn.web.pagesRead,
                    state.task.text
                ),
                summary
            ),
            state.turn.reads.sources,
            pagesOf(state)
        )

        val step = proposal.stepOf(
            grounded,
            state.turn.reads.blind,
            state.task,
            ProposalVault(
                state.turn.vaultPath,
                state.turn.notes,
                state.turn.openNote,
                state.turn.web.pagesRead,
                drawnOf(state.context),
                state.turn.charts
            ),
            report
        )

        // A note the notes hold nothing for offers the web as an answer does, never for a private person's details.
        val isPrivate =
            step is AgentStep.Finished &&
                step.isWebOffered &&
                (state.isPrivate || isOfPerson(state))

        val webProblem = state.turn.web.problem

        return when {
            step is AgentStep.Proposed -> toldOf(step, state).let { it.copy(leftOut = it.leftOut + told) }
            step is AgentStep.Finished && webProblem != null -> step.copy(isWebOffered = false, webProblem = webProblem)
            step !is AgentStep.Finished || !step.isWebOffered -> step
            isPrivate -> step.copy(isWebOffered = false)
            else -> step.copy(webTopic = webQueryOf(state.task.words))
        }
    }

    // The due days, the hour and the alert left out, told on the card after the whole changes left out.
    private fun toldOf(step: AgentStep.Proposed, state: TurnState): AgentStep.Proposed {
        val unasked = state.turn.work.daysLeftOut
            .takeIf { it.isNotEmpty() }
            ?.let { ActionProblem.DayUnasked(it) }

        val hour = UnkeptHour.toldOf(state.reading?.timed.orEmpty(), step.steps, state.turn.today)
        val isReminder = AskedChange.REMINDER in state.reading?.changes.orEmpty()
        val isTask = step.steps.any { it.kind == ActionKind.ADD_TASK }

        // The hour left out says already that nothing will alert.
        val alert = hour ?: ActionProblem.NoReminders.takeIf { isReminder && isTask }
        val leftOut = step.leftOut + listOfNotNull(unasked, alert)
        return step.copy(leftOut = leftOut, webProblem = state.turn.web.problem)
    }

    // The pages the newest message writes that the turn read: what it asks of them is written from them.
    private fun pagesOf(state: TurnState): List<String> {
        val read = state.turn.web.pagesRead
            .map { it.address }

        return WebAsked.pagesOf(state.task.newest).filter { it in read }
    }

    // The charts the last answer drew: only those are changed when drawn again, never one the person drew.
    private fun drawnOf(context: ActionContext): Set<RelativePath> = context
        .lastNotes
        .filter { it.endsWith(ChartFile.EXTENSION) }
        .mapTo(HashSet()) { RelativePath(it) }

    // A turn may end "Lowered the rating to 3 for Atomic Habits and Sapiens" with every set_property refused: the
    // [summary] is what the model concluded, and the answer keeps only what the found text backs.
    private suspend fun unchanged(
        state: TurnState,
        summary: String,
        report: suspend (AgentStep) -> Unit
    ): AgentStep = answered(
        state,
        summary,
        report,
        fittedOf(state = state) + Found(
            NOTHING_CHANGED,
            FoundOrigin.NO_CHANGE
        ),
        isUnchanged = true
    )

    companion object {
        // The works whose answer may say the notes lack it: the web can answer them, or write the note.
        private val WEB_OFFERED = setOf(WorkKind.ASK, WorkKind.WRITE)

        // 'Mix the flour…', a line of an English note told of in Spanish; an apostrophe opens no quote.
        private val QUOTED = Regex(
            "(?<!\\w)'[^\\n]+?'(?!\\w)|\"[^\"\\n]+\"|“[^”\\n]+”|«[^»\\n]+»"
        )

        const val NOTHING_CHANGED =
            "No change was added in this turn, so the notes are as they were. When the task asked for one, " +
                "the answer says so plainly, with what stopped it; it never says a change was made."
    }
}
