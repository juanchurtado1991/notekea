package app.notekea.chat.domain.writing

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.PlanPaths
import app.notekea.chat.domain.context.ModelProfile
import app.notekea.chat.domain.context.ShownFile
import app.notekea.chat.domain.finish.Held
import app.notekea.chat.domain.finish.HeldReader
import app.notekea.chat.domain.prompt.AnswerPrompt
import app.notekea.chat.domain.prompt.WritePrompt
import app.notekea.chat.domain.answer.CitationMarks
import app.notekea.core.domain.figures.BackedFigures
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.TableRow
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.links.LinkResolver
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/**
 * The body of a note written from other notes, their attached documents and the pages the turn read: whole when they
 * fit, else digested part by part. With nothing to read it writes nothing ([ActionProblem.NothingToRead]); a body of
 * placeholders is written again, then refused.
 */
internal class NotesWriter(
    private val llmEngine: LlmEngine,
    noteTextCache: NoteTextCache
) {
    private val heldReader = HeldReader(llmEngine)

    private val attachedTexts = AttachedTexts(noteTextCache)

    /** The body for [step] and how many notes it was written from. */
    suspend fun bodyOf(
        step: ActionStep,
        request: TurnTask,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        earlier: List<ActionStep> = emptyList(),
        language: String? = null
    ): String {
        val sources = sourcesOf(step, vaultPath, notes, earlier)
        val chars = sources.sumOf { it.text.length }

        // Counted in the model's own tokens, against the context this machine gives it (`docs/agent-loop.md`,
        // step 2): a document that fits is read whole, not digested.
        val most = ModelProfile.of(llmEngine).loopTokens
        val read = tokensOf(sources)

        // A file sent with the request is read beside them, in room the sources leave it.
        val beside = (read + PROMPT_TOKENS + ANSWER_TOKENS).coerceAtMost(most)
        val tokens = most - ShownFile.keptFor(beside, llmEngine, request.file)
        val isTooLong = read > tokens - PROMPT_TOKENS - ANSWER_TOKENS

        val given = if (isTooLong) {
            // A piece digested at once is as long as the context reads beside the digest's instructions and answer.
            val pieceTokens = tokens - PROMPT_TOKENS - DIGEST_TOKENS
            val pieceChars = (pieceTokens.toLong() * chars / read).toInt()
            digested(request.text, sources, pieceChars)
        } else {
            sources
        }

        val words = WritePrompt.wordsFor(sources.size, chars)

        // Written from pages, a note holds only what they say: nothing of the model's, not even marked.
        val isGeneral = step.pages.isEmpty()

        val messages = WritePrompt.fromNotes(
            request,
            step.text.orEmpty(),
            given.map { it.name to it.text },
            WritePrompt.askedFor(
                words,
                chars + request.text.length
            ),
            isGeneral
        )

        // The answer's room is what the context has left after what it reads: asked for more, the model fails.
        val givenTokens = if (isTooLong) tokensOf(given) else read

        val room = (tokens - PROMPT_TOKENS - givenTokens)
            .coerceAtLeast(MIN_OUTPUT_TOKENS)

        val maxTokens = (words * TOKENS_PER_WORD).coerceAtMost(room)

        val first = linked(WrittenReply.of(llmEngine, messages, maxTokens), sources)

        // A body the notes hold nothing for is no note: the turn says so instead and offers the web.
        if (isNotInNotes(first, request.text, given)) {
            throw ComposeProblem(ActionProblem.NotInNotes)
        }

        // Its last step, as a person rereads their work: no placeholders, and no figure the notes do not hold, in
        // the part said to be from them ([GeneralPart]).
        val wrong = problemsOf(first, sources, request.text)

        val text = if (wrong == null) {
            first
        } else {
            writtenAgain(
                messages + WritePrompt.again(wrong),
                maxTokens,
                sources
            )
        }

        return finished(
            text,
            sources,
            step.pages,
            request.text.takeIf { isGeneral },
            language
        )
    }

    // The body written once more, told what was wrong with it; one that still holds placeholders is no note.
    private suspend fun writtenAgain(
        messages: List<ChatMessage>,
        maxTokens: Int,
        sources: List<NoteSource>
    ): String {
        val again = linked(WrittenReply.of(llmEngine, messages, maxTokens), sources)

        // Told to leave out what the notes do not say, it may find that they say nothing.
        if (isRefused(again)) throw ComposeProblem(ActionProblem.NotInNotes)

        val isFilled = hasPlaceholders(again, sources)
        if (isFilled) throw ComposeProblem(ActionProblem.NotBacked)
        return again
    }

    // The notes hold nothing for the note: the writer says so ([isRefused]). Or it wrote a line or two, which may
    // only say so in words of its own ("No se encuentra información sobre ranas"): then how much they hold is asked.
    private suspend fun isNotInNotes(
        text: String,
        request: String,
        sources: List<NoteSource>
    ): Boolean {
        val body = text.lines().filterNot {
            it.isBlank() || LineMarks.of(it).isHeading
        }

        if (isRefused(text)) return true
        if (body.sumOf { it.length } > SHORT_BODY) return false

        val held = heldReader.of(
            request,
            sources.map { "read \"${it.name}\":\n${it.text}" }
        )

        return held == Held.NOTHING
    }

    // Whether the writer says NOT_FOUND in the first line of [text], as a note may well name a NOT_FOUND of its own (an
    // HTTP status in a code vault).
    private fun isRefused(text: String): Boolean {
        val opening = text
            .lineSequence()
            .firstOrNull { it.isNotBlank() }
            .orEmpty()
            .trim {
                !it.isLetter() && it != '_'
            }

        return opening == AnswerPrompt.NOT_FOUND
    }

    // Whether [text] still holds placeholders, in the part from the notes or in the general one.
    private fun hasPlaceholders(text: String, sources: List<NoteSource>): Boolean {
        val (backed, general) = GeneralPart.split(text)

        return Placeholders.isIn(
            "$backed\n${general.orEmpty()}",
            sources.map { it.text }
        )
    }

    // [reply] with the number of each source the model cites made its link; of one source, linked under the text, none.
    private fun linked(reply: String, sources: List<NoteSource>): String = CitationMarks.replaced(reply) { number ->
        sources
            .takeIf { it.size > 1 }
            ?.getOrNull(number - 1)
            ?.link
    }

    // The texts of the notes and of the pages the turn read, and the documents the notes attach; a document named
    // beside the note that attaches it is read once, with that note. None to read stops the step and says which.
    private suspend fun sourcesOf(
        step: ActionStep,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        earlier: List<ActionStep>
    ): List<NoteSource> {
        val found = step.notes.mapNotNull { path ->
            PlanPaths.noteAt(path, earlier, notes)?.let { path to it }
        }

        val known = found.map { (path, _) -> path }

        // As the vault is once the steps before this one are made, the new note in it.
        val links = LinkResolver.of(
            PlanPaths.filesAfter(earlier + step, notes.map { it.file.path }) + known
        )

        val read = found.map { (path, note) ->
            val text = attachedTexts.of(vaultPath, note, notes)

            // Its properties are what it says too, as the read tool shows them: a book's author may be only in its
            // frontmatter.
            // A note that says nothing itself is still one with nothing to read, whatever its properties.
            val properties = NoteProperties.linesOf(note)
            val said = if (text.text.isBlank()) text else text.copy(properties + text.text)
            path.nameWithoutExtension to said
        }

        val noNotes = ActionProblem.Missing(step.kind, ActionField.NOTES)
        val isNothing = read.isEmpty() && step.pages.isEmpty()
        if (isNothing) throw ComposeProblem(noNotes)

        val withNotes = read.flatMapTo(HashSet()) { it.second.attached }

        val noteSources = known
            .zip(other = read)
            .filter { (path, _) ->
                path.name !in withNotes
            }.map { (path, named) ->
                val source = step.made.firstOrNull() ?: path
                val link = links.linkTo(path, source)
                NoteSource(links.wikiTarget(path, source), link, named.second.text)
            }

        val pageSources = step.pages.map {
            NoteSource(it.host, it.link, it.text, true)
        }

        val sources = (noteSources + pageSources)
            .filter { it.text.isNotBlank() }
            .map { it.copy(text = CitationMarks.without(it.text)) }

        if (sources.isEmpty()) {
            // Documents with no text it can read are said by name; notes with nothing written hold nothing of it.
            val unreadable = known
                .zip(other = read)
                .filter { (path, named) -> named.second.isUnreadable(path) }
                .flatMap { (_, named) ->
                    named.second.unread.ifEmpty { listOf(named.first) }
                }

            val names = unreadable + step.pages.map { it.address }

            val problem = if (names.isEmpty()) {
                ActionProblem.NotInNotes
            } else {
                ActionProblem.NothingToRead(names)
            }

            throw ComposeProblem(problem)
        }

        return sources
    }

    private suspend fun tokensOf(sources: List<NoteSource>): Int = sources.sumOf { llmEngine.countTokens(it.text) }

    // What is wrong with a body, as the model is told before it writes it again; null when nothing is. A source's
    // citation backs the figures it writes: a page cited as https://example.org/2019/arepas holds 2019.
    // The figures are checked in the part said to be from the notes ([GeneralPart]); placeholders everywhere.
    private fun problemsOf(
        text: String,
        sources: List<NoteSource>,
        request: String
    ): String? {
        val texts = sources.map { it.text }
        val (backed, general) = GeneralPart.split(text)

        val figures = BackedFigures.missingIn(
            backed,
            sources.map { "${it.link}\n${it.text}" } + request
        )

        val isFilled = Placeholders.isIn("$backed\n${general.orEmpty()}", texts)

        return when {
            isFilled -> WritePrompt.PLACEHOLDERS
            figures.isNotEmpty() -> WritePrompt.FIGURES + figures.joinToString()
            else -> null
        }
    }

    // The body kept, then the pages it was written from that it does not link listed under it by the code.
    private fun finished(
        text: String,
        sources: List<NoteSource>,
        pages: List<ReadPage>,
        request: String?,
        language: String?
    ): String = PageSources.listed(
        checked(
            text,
            sources,
            request,
            language
        ),
        pages,
        language
    )

    // The body as it is kept: whole, its one note linked under it, and what is not from the notes set apart after it.
    private fun checked(
        text: String,
        sources: List<NoteSource>,
        request: String?,
        language: String?
    ): String {
        val (backed, general) = GeneralPart.split(text)

        val cited = under(whole(backed), sources)

        // Not about anything the request asks and the notes lack: left out, never added as if asked.
        if (general == null || request == null) return cited
        val read = sources.map { it.text }

        val isAsked = GeneralPart.isAsked(
            general,
            backed,
            request,
            read
        )

        if (!isAsked) return cited
        return cited + GeneralPart.headed(whole(general), language)
    }

    // [text] with the one note it is written from linked under it, unless it links it; a page is listed as any other.
    private fun under(text: String, sources: List<NoteSource>): String {
        val link = sources.singleOrNull()?.takeUnless { it.isPage }?.link
        return if (link == null || link in text) text else "$text\n\n$link"
    }

    // A table's last row cut where the model ran out of room is left out: half a row breaks the table.
    private fun whole(text: String): String {
        val last = text.substringAfterLast('\n').trim()
        if (!TableRow.isCut(last)) return text
        return text.substringBeforeLast('\n').trimEnd()
    }

    /**
     * Each source read part by part into what matters for the request when together they are too long, each part
     * between [DIGEST_CHARS] and [pieceChars] long.
     */
    private suspend fun digested(
        request: String,
        sources: List<NoteSource>,
        pieceChars: Int
    ): List<NoteSource> = coroutineScope {
        val share = (MAX_PARTS / sources.size).coerceAtLeast(1)

        val pieces = sources.map { source ->
            val size = ((source.text.length + share - 1) / share)
                .coerceAtMost(maximumValue = pieceChars)
                .coerceAtLeast(DIGEST_CHARS)

            source to source.text.chunked(size)
        }

        // The digests are read together afterwards: each gets its share of that room, so 30 notes still fit.
        val digestTokens = (DIGESTS_TOKENS / pieces.sumOf { it.second.size })
            .coerceIn(MIN_DIGEST_TOKENS, DIGEST_TOKENS)

        pieces
            .map { (source, parts) ->
                async {
                    val digests = parts.map { part ->
                        WrittenReply.of(
                            llmEngine,
                            WritePrompt.digest(request, source.name, part),
                            digestTokens
                        )
                    }

                    source.copy(text = digests.joinToString("\n"))
                }
            }.awaitAll()
    }

    // A source by the [name] the model reads, the [link] the note cites it by, and its [text] or digest.
    private data class NoteSource(
        val name: String,
        val link: String,
        val text: String,
        val isPage: Boolean = false
    )

    private companion object {
        const val TOKENS_PER_WORD = 3
        const val DIGEST_TOKENS = 220
        const val MIN_DIGEST_TOKENS = 60

        // What the digests may take together, about what is read at once.
        const val DIGESTS_TOKENS = 2_200

        // The instructions' share of the context, the least an answer is given, and what is kept for the answer
        // when deciding whether the notes are read at once: about 2,600 tokens of notes in a 4,096 context.
        const val PROMPT_TOKENS = 500
        const val SHORT_BODY = 320
        const val MIN_OUTPUT_TOKENS = 300
        const val ANSWER_TOKENS = 1_000
        const val DIGEST_CHARS = 6_000

        // The digests together still fit in what is read at once: ten parts, as long as the context reads each.
        const val MAX_PARTS = 10
    }
}
