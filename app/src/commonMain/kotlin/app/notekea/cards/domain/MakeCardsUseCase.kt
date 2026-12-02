package app.notekea.cards.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.llm.domain.ReplyText
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteSections
import app.notekea.core.notes.domain.RelativePath

/**
 * Flashcards made from a note by the model (4.6), a long one part by part ([CardsParts]): the model points at a line
 * of the note ([StudiedText]) and writes a question and an answer; the code takes the sentence, puts the note's name
 * before the question ([NamedCard]) and keeps the card when it passes its checks and the note has no such card.
 */
class MakeCardsUseCase(
    private val llmEngine: LlmEngine,
    private val reader: CardsReader,
    private val noteContentStore: NoteContentStore,
    private val noteSections: NoteSections
) {
    private val checks = CardChecks(llmEngine = llmEngine)

    suspend operator fun invoke(
        vaultPath: String,
        note: RelativePath
    ): Outcome<List<ProposedCard>, CardsProblem> {
        val judged = when (
            val made = judged(
                vaultPath = vaultPath,
                note = note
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

    /** Every card the model proposed for [note], each with what became of it; or why the model gave none. */
    suspend fun judged(
        vaultPath: String,
        note: RelativePath
    ): Outcome<List<JudgedCard>, CardsProblem> {
        val text = noteContentStore.read(vaultPath = vaultPath, path = note)
            ?: return Outcome.Failure(error = CardsProblem.NOTE_UNREADABLE)

        val studied = StudiedText.of(text = text)

        val parts = CardsParts.of(
            text = studied.text,
            sections = noteSections.of(body = studied.text),
            max = CardsPrompt.MAX_NOTE_CHARS
        )

        val replies = parts.mapIndexed { index, part ->
            // Its folders too: "Itinerary" alone does not say it is the Scotland 2027 trip's.
            writtenOf(
                title = note.bare(),
                part = part,
                place = if (parts.size == 1) null else "part ${index + 1} of ${parts.size}"
            )
        }

        if (replies.all { it == null }) return Outcome.Failure(error = CardsProblem.MODEL_FAILED)

        val judging = Judging(
            note = note,
            studied = studied,
            known = CardFormat
                .cardsOf(note = note, text = text)
                .map { it.question.lowercase() }
                .toSet(),
            most = CardsPrompt.MAX_CARDS * parts.size
        )

        return Outcome.Success(
            value = replies
                .filterNotNull()
                .flatten()
                .map { judgedOf(written = it, judging = judging) }
        )
    }

    // The cards the model writes from one [part] of the note, at its [place] when the note has several; null when
    // its reply is not the cards' JSON.
    private suspend fun writtenOf(title: String, part: String, place: String?): List<WrittenCard>? {
        val json = try {
            ReplyText.of(
                llmEngine = llmEngine,
                messages = CardsPrompt.messages(title = title, text = part, place = place),
                options = GenerationOptions(
                    maxTokens = MAX_TOKENS,
                    temperature = 0f,
                    jsonSchema = CardsPrompt.SCHEMA
                )
            )
        } catch (_: LlmException) {
            return null
        }

        return reader.read(json = json)
    }

    // [written] as the card it proposes, and the first check it fails, in the order they cost. What the model wrote
    // is judged as written (the reranker too); what compares questions sees the note's name before it.
    private suspend fun judgedOf(written: WrittenCard, judging: Judging): JudgedCard {
        val sentence = judging.studied.sentenceOf(number = written.line, answer = written.answer)

        val asked = ProposedCard(
            question = written.question,
            answer = written.answer,
            sentence = sentence.orEmpty(),
            subject = written.subject,
            isLasting = written.isLasting
        )

        val card = NamedCard.of(card = asked, note = judging.note)
        val question = card.question.lowercase()

        // A card the note has from before its cards were named, or written by hand, has no name before it.
        val isKnown = question in judging.known || asked.question.lowercase() in judging.known

        val verdict = when {
            asked.question.isBlank() || asked.answer.isBlank() -> CardVerdict.BLANK
            checks.isEcho(card = asked) -> CardVerdict.ECHO
            isKnown -> CardVerdict.KNOWN
            !asked.isLasting -> CardVerdict.FLEETING
            sentence == null -> CardVerdict.UNPLACED
            !checks.isNamed(card = card) -> CardVerdict.UNNAMED
            !checks.isSourced(card = asked) -> CardVerdict.UNSOURCED
            !checks.isFigured(card = asked) -> CardVerdict.UNFIGURED
            !checks.isLimited(card = asked) -> CardVerdict.UNLIMITED
            !checks.isBacked(card = asked) -> CardVerdict.UNBACKED
            question in judging.kept || judging.kept.size >= judging.most -> CardVerdict.REPEATED
            else -> CardVerdict.KEPT
        }

        if (verdict == CardVerdict.KEPT) judging.kept += question

        return JudgedCard(card = card, verdict = verdict)
    }

    private fun failed(problem: CardsProblem): Outcome<List<ProposedCard>, CardsProblem> =
        Outcome.Failure(error = problem)

    // What a note's cards are judged against: the note as it was studied, the questions it already has as cards
    // ([known]), the most it may get ([most]) and the questions kept so far ([kept]).
    private class Judging(
        val note: RelativePath,
        val studied: StudiedText,
        val known: Set<String>,
        val most: Int
    ) {
        val kept = mutableSetOf<String>()
    }

    private companion object {
        // Room for sixteen cards, a line's number, a subject, a yes or no, a question and an answer each.
        const val MAX_TOKENS = 2_200
    }
}
