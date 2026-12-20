package app.notekea.cards.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.llm.domain.ReplyText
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
    private val checks = CardChecks(llmEngine = llmEngine)
    private val kinds = CardKinds(llmEngine = llmEngine, reader = reader)

    suspend operator fun invoke(
        vaultPath: String,
        note: RelativePath,
        studied: String? = null
    ): Outcome<List<ProposedCard>, CardsProblem> {
        val judged = when (
            val made = judged(
                vaultPath = vaultPath,
                note = note,
                studied = studied
            )
        ) {
            is Outcome.Success -> made.value
            is Outcome.Failure -> return Outcome.Failure(error = made.error)
        }

        val kept = judged
            .filter { it.verdict == CardVerdict.KEPT }
            .map { it.card }

        if (kept.isEmpty()) return failed(problem = CardsProblem.NONE_BACKED)

        return Outcome.Success(value = kept)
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
        val text = noteContentStore.read(vaultPath = vaultPath, path = note)
            ?: studied
            ?: return Outcome.Failure(error = CardsProblem.NOTE_UNREADABLE)

        // Its folders too: "Itinerary" alone does not say it is the Scotland 2027 trip's.
        val title = note.bare()

        val numbered = StudiedText.of(
            text = studied ?: text,
            subject = note.nameWithoutExtension
        )

        val parts = NoteParts.of(
            text = numbered.text,
            sections = noteSections.of(body = numbered.text),
            max = WorthPrompt.MAX_NOTE_CHARS
        )

        val chosen = parts.mapIndexed { index, part ->
            chosenOf(
                title = title,
                part = part,
                place = if (parts.size == 1) null else "part ${index + 1} of ${parts.size}"
            )
        }

        if (chosen.all { it == null }) return Outcome.Failure(error = CardsProblem.MODEL_FAILED)

        val judging = Judging(
            note = note,
            title = title,
            known = CardFormat
                .cardsOf(note = note, text = text)
                .map { it.question.lowercase() }
                .toSet()
        )

        // A property of the note's own (servings, season, status) is a fact of it, studied by the code's choice: the
        // model left "season: spring" and "status: planning" out (suite3 15, a fresh batch's 13, 2026-12-13).
        val read = chosen.filterNotNull()

        val withFacts = read.mapIndexed { index, part ->
            if (index == 0) part.copy(lines = numbered.properties + part.lines) else part
        }

        val judged = withFacts.flatMap { part ->
            part
                .lines
                .distinct()
                .mapNotNull { numbered.lineOf(number = it) }
                .flatMap { line ->
                    val written = writtenOf(title = title, line = line, language = part.language)
                    written.map { judgedOf(written = it, line = line, judging = judging) }
                }
        }

        return Outcome.Success(value = judged)
    }

    // The lines the model finds worth a card in one [part] of the note, at its [place] when the note has several;
    // null when its reply is not their JSON.
    private suspend fun chosenOf(title: String, part: String, place: String?): ChosenLines? {
        val json = replyOf(
            messages = WorthPrompt.messages(title = title, text = part, place = place),
            maxTokens = WORTH_TOKENS,
            schema = WorthPrompt.SCHEMA
        )

        return json?.let { reader.chosen(json = it) }
    }

    // The cards the model writes from one [line] of the note; none when it fails or its reply is not their JSON.
    private suspend fun writtenOf(
        title: String,
        line: StudiedLine,
        language: String
    ): List<WrittenCard> {
        val json = replyOf(
            messages = CardsPrompt.messages(title = title, line = line, language = language),
            maxTokens = CARDS_TOKENS,
            schema = CardsPrompt.SCHEMA
        )

        return json?.let { reader.read(json = it) }.orEmpty()
    }

    private suspend fun replyOf(
        messages: List<ChatMessage>,
        maxTokens: Int,
        schema: String
    ): String? = try {
        ReplyText.of(
            llmEngine = llmEngine,
            messages = messages,
            options = GenerationOptions(
                maxTokens = maxTokens,
                temperature = 0f,
                jsonSchema = schema
            )
        )
    } catch (_: LlmException) {
        null
    }

    // [written] as the card it proposes, and the first check it fails, in the order they cost: the model sorts last,
    // and only a card the code would keep. Its subject is judged with the note's name before the question, which is
    // not written: Study shows the note, and in the note it was noise (the developer, 2026-12-07).
    private suspend fun judgedOf(
        written: WrittenCard,
        line: StudiedLine,
        judging: Judging
    ): JudgedCard {
        val asked = ProposedCard(
            question = written.question,
            answer = written.answer,
            sentence = line.sentenceOf(answer = written.answer),
            subject = written.subject
        )

        val named = NamedCard.of(card = asked, note = judging.note)
        val question = asked.question.lowercase()

        // A card the note has from when its cards were written named has the name before it.
        val isKnown = question in judging.known || named.question.lowercase() in judging.known

        // The note's name is its outermost heading, written as a "# " line or not; a section among like ones is named.
        val headings = if (line.isParallel) {
            emptyList()
        } else {
            listOf(judging.note.nameWithoutExtension) + line.headings
        }

        val isNamed = checks.isNamed(card = named, headings = headings, asked = asked.question)

        val verdict = when {
            asked.question.isBlank() || asked.answer.isBlank() -> CardVerdict.BLANK
            checks.isEcho(card = asked) -> CardVerdict.ECHO
            isKnown -> CardVerdict.KNOWN
            !isNamed -> CardVerdict.UNNAMED
            !checks.isSourced(card = asked) -> CardVerdict.UNSOURCED
            !checks.isFigured(card = asked) -> CardVerdict.UNFIGURED
            !checks.isLimited(card = asked) -> CardVerdict.UNLIMITED
            !checks.isBacked(card = asked) -> CardVerdict.UNBACKED
            question in judging.kept -> CardVerdict.REPEATED
            !isStudied(card = named, judging = judging) -> CardVerdict.UNSTUDIED
            else -> CardVerdict.KEPT
        }

        if (verdict == CardVerdict.KEPT) judging.kept += question

        return JudgedCard(card = asked, verdict = verdict)
    }

    // Whether [card] asks what is worth studying, as the model sorts it; a card it could not sort stays.
    private suspend fun isStudied(card: ProposedCard, judging: Judging): Boolean =
        kinds.of(title = judging.title, card = card)?.isStudied != false

    private fun failed(problem: CardsProblem): Outcome<List<ProposedCard>, CardsProblem> =
        Outcome.Failure(error = problem)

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
