package app.notekea.feature.cards.domain.making

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.notes.domain.text.NoteParts
import app.notekea.core.notes.domain.text.NoteSections
import app.notekea.feature.cards.domain.changing.NamedCard
import app.notekea.feature.cards.domain.format.CardFormat
import app.notekea.feature.cards.domain.studied.ChosenLines
import app.notekea.feature.cards.domain.studied.StudiedLine
import app.notekea.feature.cards.domain.studied.StudiedText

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

    suspend fun judged(
        vaultPath: String,
        note: RelativePath,
        studied: String? = null
    ): Outcome<List<JudgedCard>, CardsProblem> {
        val text = noteContentStore.read(vaultPath, note)
            ?: studied
            ?: return Outcome.Failure(CardsProblem.NOTE_UNREADABLE)

        val title = note.bare()

        val numbered = StudiedText.of(studied ?: text, note.nameWithoutExtension)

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

    private suspend fun chosenOf(title: String, part: String, place: String?): ChosenLines? {
        val json = ModelQuestion.jsonOf(
            llmEngine,
            WorthPrompt.messages(title, part, place),
            WORTH_TOKENS,
            WorthPrompt.SCHEMA
        )

        return json?.let { reader.chosen(it) }
    }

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

        val isKnown = question in judging.known || named.question.lowercase() in judging.known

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

    private suspend fun isStudied(card: ProposedCard, judging: Judging): Boolean =
        kinds.of(title = judging.title, card = card)?.isStudied != false

    private fun failed(problem: CardsProblem): Outcome<List<ProposedCard>, CardsProblem> = Outcome.Failure(problem)

    private class Judging(
        val note: RelativePath,
        val title: String,
        val known: Set<String>
    ) {
        val kept = mutableSetOf<String>()
    }

    private companion object {
        const val WORTH_TOKENS = 160

        const val CARDS_TOKENS = 420
    }
}
