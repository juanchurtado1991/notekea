package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.figures.BackedFigures
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.common.markdown.TableRow
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.PlanPaths
import app.notekea.feature.chat.domain.context.ModelProfile
import app.notekea.feature.chat.domain.context.ShownFile
import app.notekea.feature.chat.domain.finish.Held
import app.notekea.feature.chat.domain.finish.HeldReader
import app.notekea.feature.chat.domain.model.ModelJson
import app.notekea.feature.chat.domain.prompt.AnswerPrompt
import app.notekea.feature.chat.domain.prompt.WritePrompt
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

internal class NotesWriter(
    private val llmEngine: LlmEngine,
    noteTextCache: NoteTextCache,
    modelJson: ModelJson
) {
    private val heldReader = HeldReader(llmEngine, modelJson)

    private val attachedTexts = AttachedTexts(noteTextCache)

    suspend fun bodyOf(
        step: ActionStep,
        request: TurnTask,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        earlier: List<ActionStep> = emptyList(),
        links: WebLinks = WebLinks()
    ): WrittenBody {
        val sources = sourcesOf(step, vaultPath, notes, earlier)

        val pageTexts = step.pages.map { it.text }
        val own = sources.map { it.second }.filterNot { it in pageTexts } + request.text
        val known = links.knowing(step.pages, own)
        val chars = sources.sumOf { it.second.length }

        val most = ModelProfile.of(llmEngine).loopTokens
        val read = tokensOf(sources)

        val beside = (read + PROMPT_TOKENS + ANSWER_TOKENS).coerceAtMost(most)
        val tokens = most - ShownFile.keptFor(beside, llmEngine, request.file)
        val isTooLong = read > tokens - PROMPT_TOKENS - ANSWER_TOKENS

        val given = if (isTooLong) {
            val pieceTokens = tokens - PROMPT_TOKENS - DIGEST_TOKENS
            val pieceChars = (pieceTokens.toLong() * chars / read).toInt()
            digested(request.text, sources, pieceChars)
        } else {
            sources
        }

        val words = WritePrompt.wordsFor(sources.size, chars)

        val isGeneral = step.pages.isEmpty()

        val messages = WritePrompt.fromNotes(
            request,
            step.text.orEmpty(),
            given,
            WritePrompt.askedFor(words, chars + request.text.length),
            isGeneral
        )

        val givenTokens = if (isTooLong) tokensOf(given) else read

        val room = (tokens - PROMPT_TOKENS - givenTokens)
            .coerceAtLeast(MIN_OUTPUT_TOKENS)

        val linksTokens = step.pages.size * LINKS_TOKENS
        val maxTokens = (words * TOKENS_PER_WORD + linksTokens).coerceAtMost(room)

        val first = keptOf(messages, maxTokens, known)

        if (isNotInNotes(first.text, request.text, given)) {
            throw ComposeProblem(ActionProblem.NotInNotes)
        }

        val wrong = problemsOf(first.text, sources, request.text)

        val written = if (wrong == null) {
            first
        } else {
            writtenAgain(
                messages + WritePrompt.again(wrong),
                maxTokens,
                known,
                sources
            )
        }

        val body = finished(
            written.text,
            sources,
            step.pages,
            request.text,
            isGeneral
        )

        return written.copy(body, figuresMade(written.text, sources, request.text))
    }

    private suspend fun keptOf(messages: List<ChatMessage>, maxTokens: Int, links: WebLinks): WrittenBody {
        val written = WrittenReply.bodyOf(llmEngine, messages, maxTokens)
        return written.copy(links.kept(written.text))
    }

    private suspend fun writtenAgain(
        messages: List<ChatMessage>,
        maxTokens: Int,
        links: WebLinks,
        sources: List<Pair<String, String>>
    ): WrittenBody {
        val again = keptOf(messages, maxTokens, links)

        if (AnswerPrompt.opensNotFound(again.text)) throw ComposeProblem(ActionProblem.NotInNotes)

        val isFilled = hasPlaceholders(again.text, sources)
        if (isFilled) throw ComposeProblem(ActionProblem.NotBacked)
        return again
    }

    private suspend fun isNotInNotes(
        text: String,
        request: String,
        sources: List<Pair<String, String>>
    ): Boolean {
        val body = text.lines().filterNot {
            it.isBlank() || LineMarks.of(it).isHeading
        }

        if (AnswerPrompt.opensNotFound(text)) return true
        if (body.sumOf { it.length } > SHORT_BODY) return false

        val held = heldReader.of(request, sources.map { (name, written) -> "read \"$name\":\n$written" })

        return held == Held.NOTHING
    }

    private fun hasPlaceholders(text: String, sources: List<Pair<String, String>>): Boolean {
        val (backed, general) = GeneralPart.split(text)

        return Placeholders.isIn("$backed\n${general.orEmpty()}", sources.map { it.second })
    }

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

        val links = LinkResolver.of(PlanPaths.filesAfter(earlier + step, notes.map { it.file.path }) + known)

        val read = found.map { (path, note) ->
            val text = attachedTexts.of(vaultPath, note, notes)

            // Properties are read too: a book's author may be only in its frontmatter.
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
                path !in withNotes
            }.map { (path, named) ->
                links.linkTo(path, step.made.firstOrNull() ?: path) to named.second.text
            }

        val pageSources = step.pages.map {
            "[${it.host}](${it.address})" to it.text
        }

        val sources = (noteSources + pageSources).filter { it.second.isNotBlank() }

        if (sources.isEmpty()) {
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

    private fun checked(
        text: String,
        sources: List<Pair<String, String>>,
        pages: List<ReadPage>,
        request: String?
    ): String {
        val (backed, general) = GeneralPart.split(text)

        val once = CitedOnce.of(whole(backed), sources.map { it.first })

        val cited = PageCited.tablesOf(PageCited.of(SiteLinks.of(once, pages), pages), pages)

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

    private fun whole(text: String): String {
        val last = text.substringAfterLast('\n').trim()
        if (!TableRow.isCut(last)) return text
        return text.substringBeforeLast('\n').trimEnd()
    }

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

        const val DIGESTS_TOKENS = 2_200

        const val PROMPT_TOKENS = 500
        const val SHORT_BODY = 320
        const val MIN_OUTPUT_TOKENS = 300
        const val ANSWER_TOKENS = 1_000
        const val DIGEST_CHARS = 6_000

        const val MAX_PARTS = 10
    }
}
