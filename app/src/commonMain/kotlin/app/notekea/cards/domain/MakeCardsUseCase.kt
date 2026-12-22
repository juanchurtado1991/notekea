package app.notekea.cards.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteParts
import app.notekea.core.notes.domain.NoteSections
import app.notekea.core.notes.domain.RelativePath

/**
 * Flashcards made from a note (4.6), a long one part by part ([NoteParts]), each call to the model doing one thing:
 * one chooses the lines ([WorthPrompt]), one a line writes its cards ([CardsPrompt]), one a card says what kind of
 * thing it asks ([CardKinds]). The code numbers the lines, takes each card's sentence, and checks it named.
 */
class MakeCardsUseCase(
    private val llmEngine: LlmEngine,
    private val reader: CardsReader,
    private val noteContentStore: NoteContentStore,
    private val noteSections: NoteSections
) {
    private val checks = CardChecks(llmEngine)
    private val kinds = CardKinds(llmEngine, reader)

    suspend operator fun invoke(
        vaultPath: String,
        note: RelativePath,
        studied: String? = null
    ): Outcome<List<ProposedCard>, CardsProblem> {
        val judged = when (
            val made = judged(
                vaultPath,
                note,
                studied
            )
        ) {
            is Outcome.Success -> made.value
            is Outcome.Failure -> return Outcome.Failure(made.error)
        }

        val kept = judged
            .filter { it.verdict == CardVerdict.KEPT }
            .map { it.card }

        if (kept.isEmpty()) return failed(CardsProblem.NONE_BACKED)

        return Outcome.Success(kept)
    }

    /**
     * Every card the model wrote for [note], each with what became of it; or why the model gave none. [studied] is
     * the text to make them from when it is more than the note's own: the documents it attaches, read.
     */
    suspend fun judged(
        vaultPath: String,
        note: RelativePath,
        studied: String? = null
    ): Outcome<List<JudgedCard>, CardsProblem> {
        // A note the turn writes is not there yet: what it will be written with is what it has.
        val text = noteContentStore.read(vaultPath, note)
            ?: studied
            ?: return Outcome.Failure(CardsProblem.NOTE_UNREADABLE)

        // Its folders too: "Itinerary" alone does not say it is the Scotland 2027 trip's.
        val title = note.bare()

        val numbered = StudiedText.of(
            studied ?: text,
            note.nameWithoutExtension
        )

        val parts = NoteParts.of(
            numbered.text,
            noteSections.of(numbered.text),
            WorthPrompt.MAX_NOTE_CHARS
        )

        val chosen = parts.mapIndexed { index, part ->
            chosenOf(
                title,
                part,
                if (parts.size == 1) null else "part ${index + 1} of ${parts.size}"
            )
        }

        if (chosen.all { it == null }) return Outcome.Failure(CardsProblem.MODEL_FAILED)

        val judging = Judging(
            note,
            title,
            CardFormat
                .cardsOf(note = note, text = text)
                .map { it.question.lowercase() }
                .toSet()
        )

        // A property of the note's own (servings, season, status) is a fact of it, studied by the code's choice: the
        // model leaves "season: spring" and "status: planning" out.
        val read = chosen.filterNotNull()

        val withFacts = read.mapIndexed { index, part ->
            if (index == 0) part.copy(lines = numbered.properties + part.lines) else part
        }

        val judged = withFacts.flatMap { part ->
            part
                .lines
                .distinct()
                .mapNotNull { numbered.lineOf(it) }
                .flatMap { line ->
                    val written = writtenOf(title, line, part.language)
                    written.map { judgedOf(it, line, judging) }
                }
        }

        return Outcome.Success(judged)
    }

    // The lines the model finds worth a card in one [part] of the note, at its [place] when the note has several;
    // null when its reply is not their JSON.
    private suspend fun chosenOf(title: String, part: String, place: String?): ChosenLines? {
        val json = ModelQuestion.jsonOf(
            llmEngine,
            WorthPrompt.messages(title, part, place),
            WORTH_TOKENS,
            WorthPrompt.SCHEMA
        )

        return json?.let { reader.chosen(it) }
    }

    // The cards the model writes from one [line] of the note; none when it fails or its reply is not their JSON.
    private suspend fun writtenOf(
        title: String,
        line: StudiedLine,
        language: String
    ): List<WrittenCard> {
        val json = ModelQuestion.jsonOf(
            llmEngine,
            CardsPrompt.messages(title, line, language),
            CARDS_TOKENS,
            CardsPrompt.SCHEMA
        )

        return json?.let { reader.read(it) }.orEmpty()
    }

    // [written] as the card it proposes, and the first check it fails, in the order they cost: the model sorts last,
    // and only a card the code would keep. Its subject is judged with the note's name before the question, which is
    // not written: Study shows the note, and in the note it is noise.
    private suspend fun judgedOf(
        written: WrittenCard,
        line: StudiedLine,
        judging: Judging
    ): JudgedCard {
        val asked = ProposedCard(
            written.question,
            written.answer,
            line.sentenceOf(written.answer),
            written.subject
        )

        val named = NamedCard.of(asked, judging.note)
        val question = asked.question.lowercase()

        // A card the note has from when its cards were written named has the name before it.
        val isKnown = question in judging.known || named.question.lowercase() in judging.known

        // The note's name is its outermost heading, written as a "# " line or not; a section among like ones is named.
        val headings = if (line.isParallel) {
            emptyList()
        } else {
            listOf(judging.note.nameWithoutExtension) + line.headings
        }

        val isNamed = checks.isNamed(named, headings, asked.question)

        val verdict = when {
            asked.question.isBlank() || asked.answer.isBlank() -> CardVerdict.BLANK
            checks.isEcho(asked) -> CardVerdict.ECHO
            isKnown -> CardVerdict.KNOWN
            !isNamed -> CardVerdict.UNNAMED
            !checks.isSourced(asked) -> CardVerdict.UNSOURCED
            !checks.isFigured(asked) -> CardVerdict.UNFIGURED
            !checks.isLimited(asked) -> CardVerdict.UNLIMITED
            !checks.isBacked(asked) -> CardVerdict.UNBACKED
            question in judging.kept -> CardVerdict.REPEATED
            !isStudied(named, judging) -> CardVerdict.UNSTUDIED
            else -> CardVerdict.KEPT
        }

        if (verdict == CardVerdict.KEPT) judging.kept += question

        return JudgedCard(asked, verdict)
    }

    // Whether [card] asks what is worth studying, as the model sorts it; a card it could not sort stays.
    private suspend fun isStudied(card: ProposedCard, judging: Judging): Boolean =
        kinds.of(title = judging.title, card = card)?.isStudied != false

    private fun failed(problem: CardsProblem): Outcome<List<ProposedCard>, CardsProblem> = Outcome.Failure(problem)

    // What a note's cards are judged against: the questions it already has as cards ([known]) and the questions kept
    // so far ([kept]). Its [title] is its folders and name, as the model is told it. The lines chosen are the cap.
    private class Judging(
        val note: RelativePath,
        val title: String,
        val known: Set<String>
    ) {
        val kept = mutableSetOf<String>()
    }

    private companion object {
        // Room for the note's language and sixteen numbers.
        const val WORTH_TOKENS = 160

        // Room for a line's three cards, a subject, a question and an answer each.
        const val CARDS_TOKENS = 420
    }
}
