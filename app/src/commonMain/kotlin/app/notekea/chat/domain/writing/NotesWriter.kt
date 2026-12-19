package app.notekea.chat.domain.writing

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.context.ModelProfile
import app.notekea.chat.domain.finish.Held
import app.notekea.chat.domain.finish.HeldReader
import app.notekea.chat.domain.prompt.AnswerPrompt
import app.notekea.chat.domain.prompt.WritePrompt
import app.notekea.core.domain.figures.BackedFigures
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ReplyText
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteTextCache
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/**
 * The body of a note written from other notes (3.9), the documents they attach and the pages the turn read: read whole
 * when they fit, else part by part into digests first, so a long contract is read to its end. With no text to read it
 * writes nothing ([ActionProblem.NothingToRead]), and a body of placeholders is written again, then refused.
 */
internal class NotesWriter(
    private val llmEngine: LlmEngine,
    noteTextCache: NoteTextCache
) {
    private val heldReader = HeldReader(llmEngine = llmEngine)

    private val attachedTexts = AttachedTexts(noteTextCache = noteTextCache)

    /** The body for [step] and how many notes it was written from. */
    suspend fun bodyOf(
        step: ActionStep,
        request: String,
        vaultPath: String,
        notes: Collection<NoteEntry>
    ): String {
        val sources = sourcesOf(step = step, vaultPath = vaultPath, notes = notes)
        val chars = sources.sumOf { it.second.length }

        // Counted in the model's own tokens, against the context this machine gives it (`docs/agent-loop.md`,
        // step 2): a document that fits is read whole, not digested.
        val tokens = ModelProfile.of(llmEngine = llmEngine).loopTokens
        val read = tokensOf(sources = sources)
        val isTooLong = read > tokens - PROMPT_TOKENS - ANSWER_TOKENS

        val given = if (isTooLong) {
            // A piece digested at once is as long as the context reads beside the digest's instructions and answer.
            val pieceTokens = tokens - PROMPT_TOKENS - DIGEST_TOKENS
            val pieceChars = (pieceTokens.toLong() * chars / read).toInt()
            digested(request = request, sources = sources, pieceChars = pieceChars)
        } else {
            sources
        }

        val words = WritePrompt.wordsFor(notes = sources.size, chars = chars)

        // Written from pages, a note holds only what they say: nothing of the model's, not even marked.
        val isGeneral = step.pages.isEmpty()

        val messages = WritePrompt.fromNotes(
            request = request,
            what = step.text.orEmpty(),
            sources = given,
            words = WritePrompt.askedFor(
                words = words,
                chars = chars + request.length
            ),
            isGeneral = isGeneral
        )

        // The answer's room is what the context has left after what it reads: asked for more, the model fails.
        val givenTokens = if (isTooLong) tokensOf(sources = given) else read

        val room = (tokens - PROMPT_TOKENS - givenTokens)
            .coerceAtLeast(minimumValue = MIN_OUTPUT_TOKENS)

        // A page's links are long and its every point cites it: a note of companion plants with fifteen links was cut
        // before its basil (the live web suite's 5, 2026-12-13).
        val linksTokens = step.pages.size * LINKS_TOKENS
        val maxTokens = (words * TOKENS_PER_WORD + linksTokens).coerceAtMost(maximumValue = room)

        // Its pages linked by their own address before it is checked: a retyped one is no figure to write again.
        val first = PageLinks.kept(
            text = written(messages = messages, maxTokens = maxTokens),
            pages = step.pages
        )

        // A body the notes hold nothing for is no note: the turn says so instead and offers the web.
        if (isNotInNotes(text = first, request = request, sources = given)) {
            throw ComposeProblem(problem = ActionProblem.NotInNotes)
        }

        // Its last step, as a person rereads their work: no placeholders, and no figure the notes do not hold, in
        // the part said to be from them ([GeneralPart]).
        val wrong = problemsOf(text = first, sources = sources, request = request)

        val text = if (wrong == null) {
            first
        } else {
            writtenAgain(
                messages = messages + WritePrompt.again(problem = wrong),
                maxTokens = maxTokens,
                pages = step.pages,
                sources = sources
            )
        }

        return finished(
            text = text,
            sources = sources,
            pages = step.pages,
            request = request,
            isGeneral = isGeneral
        )
    }

    // The body written once more, told what was wrong with it; one that still holds placeholders is no note.
    private suspend fun writtenAgain(
        messages: List<ChatMessage>,
        maxTokens: Int,
        pages: List<ReadPage>,
        sources: List<Pair<String, String>>
    ): String {
        val again = PageLinks.kept(
            text = written(messages = messages, maxTokens = maxTokens),
            pages = pages
        )

        val isFilled = hasPlaceholders(text = again, sources = sources)
        if (isFilled) throw ComposeProblem(problem = ActionProblem.NotBacked)
        return again
    }

    // The notes hold nothing for the note: the writer says NOT_FOUND in the reply's first line, as a note may well name
    // a NOT_FOUND of its own (an HTTP status in a code vault). Or it wrote a line or two, which may only say so in
    // words of its own ("No se encuentra información sobre ranas"): then how much they hold is asked.
    private suspend fun isNotInNotes(
        text: String,
        request: String,
        sources: List<Pair<String, String>>
    ): Boolean {
        val body = text.lines().filterNot {
            it.isBlank() || it.trimStart().startsWith(prefix = "#")
        }

        val opening = text
            .lineSequence()
            .firstOrNull { it.isNotBlank() }
            .orEmpty()
            .trim {
                !it.isLetter() && it != '_'
            }

        if (opening == AnswerPrompt.NOT_FOUND) return true
        if (body.sumOf { it.length } > SHORT_BODY) return false

        val held = heldReader.of(
            task = request,
            found = sources.map { (name, written) -> "read \"$name\":\n$written" }
        )

        return held == Held.NOTHING
    }

    // Whether [text] still holds placeholders, in the part from the notes or in the general one.
    private fun hasPlaceholders(text: String, sources: List<Pair<String, String>>): Boolean {
        val (backed, general) = GeneralPart.split(text = text)

        return Placeholders.isIn(
            text = "$backed\n${general.orEmpty()}",
            sources = sources.map { it.second }
        )
    }

    // The texts of the notes and of the pages the turn read, each as the note cites it ([[a note]], [site](address)
    // for a page), and the documents the notes attach; a document named beside the note that attaches it is read
    // once, with that note. None to read stops the step and says which.
    private suspend fun sourcesOf(
        step: ActionStep,
        vaultPath: String,
        notes: Collection<NoteEntry>
    ): List<Pair<String, String>> {
        val known = step.notes.filter { path ->
            notes.any { it.file.path == path }
        }

        val read = known.map { path ->
            val note = notes.first { it.file.path == path }
            val text = attachedTexts.of(vaultPath = vaultPath, note = note, notes = notes)

            // Its properties are what it says too, as the read tool shows them: a list of books "with its author"
            // was written without one, each book's author in its frontmatter (dogfood, 2026-12-07).
            // A note that says nothing itself is still one with nothing to read, whatever its properties.
            val properties = NoteProperties.of(note = note).joinToString(separator = "") { "$it\n" }
            val said = if (text.text.isBlank()) text else text.copy(text = properties + text.text)
            path.nameWithoutExtension to said
        }

        val noNotes = ActionProblem.Missing(step.kind, ActionField.NOTES)
        val isNothing = read.isEmpty() && step.pages.isEmpty()
        if (isNothing) throw ComposeProblem(problem = noNotes)

        val withNotes = read.flatMapTo(destination = HashSet()) { it.second.attached }

        val noteSources = known
            .zip(other = read)
            .filter { (path, _) ->
                path.name !in withNotes
            }
            .map { (_, named) ->
                "[[${named.first}]]" to named.second.text
            }

        val pageSources = step.pages.map {
            "[${it.host}](${it.address})" to it.text
        }

        val sources = (noteSources + pageSources).filter { it.second.isNotBlank() }

        if (sources.isEmpty()) {
            // Documents with no text it can read are said by name; notes with nothing written hold nothing of it.
            val unreadable = known
                .zip(other = read)
                .filter { (path, named) -> named.second.isUnreadable(path = path) }
                .flatMap { (_, named) ->
                    named.second.unread.ifEmpty { listOf(named.first) }
                }

            val names = unreadable + step.pages.map { it.address }

            val problem = if (names.isEmpty()) {
                ActionProblem.NotInNotes
            } else {
                ActionProblem.NothingToRead(names = names)
            }

            throw ComposeProblem(problem = problem)
        }

        return sources
    }

    private suspend fun tokensOf(sources: List<Pair<String, String>>): Int =
        sources.sumOf { llmEngine.countTokens(text = it.second) }

    // What is wrong with a body, as the model is told before it writes it again; null when nothing is. A source's
    // citation backs the figures it writes: a page cited as https://example.org/2019/arepas holds 2019.
    // The figures are checked in the part said to be from the notes ([GeneralPart]); placeholders everywhere.
    private fun problemsOf(
        text: String,
        sources: List<Pair<String, String>>,
        request: String
    ): String? {
        val texts = sources.map { it.second }
        val (backed, general) = GeneralPart.split(text = text)

        val figures = BackedFigures.missingIn(
            text = backed,
            sources = sources.map { (cited, read) -> "$cited\n$read" } + request
        )

        val isFilled = Placeholders.isIn(text = "$backed\n${general.orEmpty()}", sources = texts)

        return when {
            isFilled -> WritePrompt.PLACEHOLDERS
            figures.isNotEmpty() -> WritePrompt.FIGURES + figures.joinToString()
            else -> null
        }
    }

    // The body kept, then the pages it was written from that it does not link listed under it by the code.
    private fun finished(
        text: String,
        sources: List<Pair<String, String>>,
        pages: List<ReadPage>,
        request: String,
        isGeneral: Boolean
    ): String = PageSources.listed(
        text = checked(
            text = text,
            sources = sources,
            pages = pages,
            request = request.takeIf { isGeneral }
        ),
        pages = pages,
        request = request
    )

    // The body as it is kept: whole, its one note cited once, each line a page backs citing it, and what is not
    // from the notes set apart after it, with no citation.
    private fun checked(
        text: String,
        sources: List<Pair<String, String>>,
        pages: List<ReadPage>,
        request: String?
    ): String {
        val (backed, general) = GeneralPart.split(text = text)

        val once = CitedOnce.of(
            text = whole(text = backed),
            cited = sources.map { it.first }
        )

        val cited = PageCited.tablesOf(
            text = PageCited.of(
                text = SiteLinks.of(text = once, pages = pages),
                pages = pages
            ),
            pages = pages
        )

        // Not about anything the request asks and the notes lack: left out, never added as if asked.
        if (general == null || request == null) return cited
        val read = sources.map { it.second }

        val isAsked = GeneralPart.isAsked(
            general = general,
            backed = backed,
            request = request,
            sources = read
        )

        if (!isAsked) return cited
        return cited + GeneralPart.headed(general = whole(text = general), request = request)
    }

    // A table's last row cut where the model ran out of room is left out: half a row breaks the table.
    private fun whole(text: String): String {
        val last = text.substringAfterLast(delimiter = '\n').trim()
        val isCutRow = last.startsWith(prefix = "|") && !last.endsWith(suffix = "|")
        return if (isCutRow) text.substringBeforeLast(delimiter = '\n').trimEnd() else text
    }

    /**
     * Each source read part by part, to its end, into what matters for the request, when together they are too long
     * to read: in its share of the parts, each at least [DIGEST_CHARS] and at most [pieceChars] long.
     */
    private suspend fun digested(
        request: String,
        sources: List<Pair<String, String>>,
        pieceChars: Int
    ): List<Pair<String, String>> = coroutineScope {
        val share = (MAX_PARTS / sources.size).coerceAtLeast(minimumValue = 1)

        val pieces = sources.map { (name, text) ->
            val size = ((text.length + share - 1) / share)
                .coerceAtMost(maximumValue = pieceChars)
                .coerceAtLeast(minimumValue = DIGEST_CHARS)

            name to text.chunked(size = size)
        }

        // The digests are read together afterwards: each gets its share of that room, so 30 notes still fit.
        val digestTokens = (DIGESTS_TOKENS / pieces.sumOf { it.second.size })
            .coerceIn(MIN_DIGEST_TOKENS, DIGEST_TOKENS)

        pieces.map { (name, parts) ->
            async {
                val digests = parts.map { part ->
                    written(
                        messages = WritePrompt.digest(request = request, name = name, text = part),
                        maxTokens = digestTokens
                    )
                }

                name to digests.joinToString(separator = "\n")
            }
        }.awaitAll()
    }

    private suspend fun written(messages: List<ChatMessage>, maxTokens: Int): String {
        val text = ReplyText.of(
            llmEngine = llmEngine,
            messages = messages,
            options = GenerationOptions(maxTokens = maxTokens, temperature = TEMPERATURE)
        )

        return text.trim()
    }

    private companion object {
        const val TEMPERATURE = 0.3f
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
