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
 * placeholders is written again, then refused, and one with figures its sources lack is written again, then told.
 */
internal class NotesWriter(
    private val llmEngine: LlmEngine,
    noteTextCache: NoteTextCache
) {
    private val heldReader = HeldReader(llmEngine)

    private val attachedTexts = AttachedTexts(noteTextCache)

    /** The body for [step], with the figures in it that its sources do not back. */
    suspend fun bodyOf(
        step: ActionStep,
        request: TurnTask,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        earlier: List<ActionStep> = emptyList()
    ): WrittenBody {
        val sources = sourcesOf(step, vaultPath, notes, earlier)
        val chars = sources.sumOf { it.second.length }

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
            given,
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

        // A page's links are long and its every point cites it, so a note from pages has more room before it is cut.
        val linksTokens = step.pages.size * LINKS_TOKENS
        val maxTokens = (words * TOKENS_PER_WORD + linksTokens).coerceAtMost(room)

        // Its pages linked by their own address before it is checked: a retyped one is no figure to write again.
        val first = PageLinks.kept(
            WrittenReply.of(llmEngine, messages, maxTokens),
            step.pages
        )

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
                step.pages,
                sources
            )
        }

        val body = finished(
            text,
            sources,
            step.pages,
            request.text,
            isGeneral
        )

        return WrittenBody(body, figuresMade(text, sources, request.text))
    }

    // The body written once more, told what was wrong with it; one that still holds placeholders is no note.
    private suspend fun writtenAgain(
        messages: List<ChatMessage>,
        maxTokens: Int,
        pages: List<ReadPage>,
        sources: List<Pair<String, String>>
    ): String {
        val again = PageLinks.kept(
            WrittenReply.of(llmEngine, messages, maxTokens),
            pages
        )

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
        sources: List<Pair<String, String>>
    ): Boolean {
        val body = text.lines().filterNot {
            it.isBlank() || LineMarks.of(it).isHeading
        }

        if (isRefused(text)) return true
        if (body.sumOf { it.length } > SHORT_BODY) return false

        val held = heldReader.of(
            request,
            sources.map { (name, written) -> "read \"$name\":\n$written" }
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
    private fun hasPlaceholders(text: String, sources: List<Pair<String, String>>): Boolean {
        val (backed, general) = GeneralPart.split(text)

        return Placeholders.isIn(
            "$backed\n${general.orEmpty()}",
            sources.map { it.second }
        )
    }

    // The texts of the notes and of the pages the turn read, each as the note cites it ([[a note]], [site](address)
    // for a page), and the documents the notes attach; a document named beside the note that attaches it is read
    // once, with that note. None to read stops the step and says which.
    private suspend fun sourcesOf(
        step: ActionStep,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        earlier: List<ActionStep>
    ): List<Pair<String, String>> {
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
                links.linkTo(path, step.made.firstOrNull() ?: path) to named.second.text
            }

        val pageSources = step.pages.map {
            "[${it.host}](${it.address})" to it.text
        }

        val sources = (noteSources + pageSources).filter { it.second.isNotBlank() }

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

    private suspend fun tokensOf(sources: List<Pair<String, String>>): Int =
        sources.sumOf { llmEngine.countTokens(it.second) }

    // What is wrong with a body, as the model is told before it writes it again; null when nothing is. A source's
    // citation backs the figures it writes: a page cited as https://example.org/2019/arepas holds 2019.
    // The figures are checked in the part said to be from the notes ([GeneralPart]); placeholders everywhere.
    private fun problemsOf(
        text: String,
        sources: List<Pair<String, String>>,
        request: String
    ): String? {
        val figures = figuresMade(text, sources, request)

        return when {
            hasPlaceholders(text, sources) -> WritePrompt.PLACEHOLDERS
            figures.isNotEmpty() -> WritePrompt.FIGURES + figures.joinToString()
            else -> null
        }
    }

    private fun figuresMade(
        text: String,
        sources: List<Pair<String, String>>,
        request: String
    ): List<String> = BackedFigures.missingIn(
        GeneralPart.split(text).first,
        sources.map { (cited, read) -> "$cited\n$read" } + request
    )

    // The body kept, then the pages it was written from that it does not link listed under it by the code.
    private fun finished(
        text: String,
        sources: List<Pair<String, String>>,
        pages: List<ReadPage>,
        request: String,
        isGeneral: Boolean
    ): String = PageSources.listed(
        checked(
            text,
            sources,
            pages,
            request.takeIf { isGeneral }
        ),
        pages,
        request
    )

    // The body as it is kept: whole, its one note cited once, each line a page backs citing it, and what is not
    // from the notes set apart after it, with no citation.
    private fun checked(
        text: String,
        sources: List<Pair<String, String>>,
        pages: List<ReadPage>,
        request: String?
    ): String {
        val (backed, general) = GeneralPart.split(text)

        val once = CitedOnce.of(
            whole(backed),
            sources.map { it.first }
        )

        val cited = PageCited.tablesOf(
            PageCited.of(
                SiteLinks.of(once, pages),
                pages
            ),
            pages
        )

        // Not about anything the request asks and the notes lack: left out, never added as if asked.
        if (general == null || request == null) return cited
        val read = sources.map { it.second }

        val isAsked = GeneralPart.isAsked(
            general,
            backed,
            request,
            read
        )

        if (!isAsked) return cited
        return cited + GeneralPart.headed(whole(general), request)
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
        sources: List<Pair<String, String>>,
        pieceChars: Int
    ): List<Pair<String, String>> = coroutineScope {
        val share = (MAX_PARTS / sources.size).coerceAtLeast(1)

        val pieces = sources.map { (name, text) ->
            val size = ((text.length + share - 1) / share)
                .coerceAtMost(maximumValue = pieceChars)
                .coerceAtLeast(DIGEST_CHARS)

            name to text.chunked(size)
        }

        // The digests are read together afterwards: each gets its share of that room, so 30 notes still fit.
        val digestTokens = (DIGESTS_TOKENS / pieces.sumOf { it.second.size })
            .coerceIn(MIN_DIGEST_TOKENS, DIGEST_TOKENS)

        pieces
            .map { (name, parts) ->
                async {
                    val digests = parts.map { part ->
                        WrittenReply.of(
                            llmEngine,
                            WritePrompt.digest(request, name, part),
                            digestTokens
                        )
                    }

                    name to digests.joinToString("\n")
                }
            }.awaitAll()
    }

    private companion object {
        const val TOKENS_PER_WORD = 3
        const val LINKS_TOKENS = 200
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
