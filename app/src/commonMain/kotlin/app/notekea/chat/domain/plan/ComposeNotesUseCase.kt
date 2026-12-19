package app.notekea.chat.domain.plan

import app.notekea.chat.domain.ChatError
import app.notekea.chat.domain.language.SpokenLanguage
import app.notekea.chat.domain.prompt.TextNotesPrompt
import app.notekea.chat.domain.prompt.WritePrompt
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.llm.domain.ReplyText
import app.notekea.core.notes.domain.ChartFile
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath

/**
 * Writes the text a step will add before its card is shown (3.9), so the person confirms the real text: a new note's
 * body from the request, a note written from other notes (long notes read as digests first, so 30 notes fit), or a
 * pasted text turned into linked notes with an index. Steps that write nothing come back as they were.
 */
class ComposeNotesUseCase(
    private val llmEngine: LlmEngine,
    private val noteTextCache: NoteTextCache,
    private val notesReader: TextNotesReader,
    private val clipper: WebPageClipper? = null,
    private val cardMaker: CardMaker? = null,
    private val chartMaker: ChartMaker? = null
) {
    private val notesWriter = NotesWriter(llmEngine = llmEngine, noteTextCache = noteTextCache)
    private val attachedTexts = AttachedTexts(noteTextCache = noteTextCache)
    private val clipReader = ClipReader(llmEngine = llmEngine)
    private val rewriter = NoteRewriter(llmEngine = llmEngine, noteTextCache = noteTextCache)

    suspend operator fun invoke(
        step: ActionStep,
        request: String,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        earlier: List<ActionStep> = emptyList(),
        drawn: Set<RelativePath> = emptySet(),
        onProgress: suspend (PageProgress) -> Unit = {}
    ): Outcome<ActionStep, ActionProblem> = when (step.kind) {
        ActionKind.CLIP_URL -> {
            clipped(step = step, request = request, onProgress = onProgress)
        }

        ActionKind.CREATE_CHART -> {
            charted(step = step, vaultPath = vaultPath, drawn = drawn)
        }

        ActionKind.MAKE_CARDS -> {
            withCards(step = step, vaultPath = vaultPath, notes = notes, earlier = earlier)
        }

        // Its links are the note's own, kept as they are: no cleaning of names a new note may not link.
        ActionKind.REWRITE_NOTE -> {
            rewritten(step = step, vaultPath = vaultPath, notes = notes)
        }

        ActionKind.APPEND_TEXT -> {
            Outcome.Success(
                value = listed(step = step, vaultPath = vaultPath, notes = notes, earlier = earlier)
            )
        }

        else -> {
            composed(step = step, request = request, vaultPath = vaultPath, notes = notes)
        }
    }

    private suspend fun composed(
        step: ActionStep,
        request: String,
        vaultPath: String,
        notes: Collection<NoteEntry>
    ): Outcome<ActionStep, ActionProblem> = try {
        val drafted = when (step.kind) {
            ActionKind.CREATE_NOTE -> {
                newNote(step = step, request = request)
            }

            ActionKind.WRITE_FROM_NOTES -> {
                fromNotes(step = step, request = request, vaultPath = vaultPath, notes = notes)
            }

            ActionKind.NOTES_FROM_TEXT -> {
                Drafted(drafts = fromText(step = step, request = request))
            }

            else -> {
                Drafted(drafts = emptyList())
            }
        }

        val content = drafted.drafts

        val known = (notes.map { it.file.path } + content.map { it.path })
            .mapTo(destination = HashSet()) { it.nameWithoutExtension.lowercase() }

        // The person's own text is kept as written: its headings, code and links are theirs, not a model's slips.
        val written = if (drafted.isKept) {
            content
        } else {
            content.map { it.copy(text = cleaned(text = it.text, known = known)) }
        }

        Outcome.Success(
            value = step.copy(
                pages = step.pages.map { it.named() },
                content = written
            )
        )
    } catch (exception: LlmException) {
        Outcome.Failure(error = ActionProblem.Failed(ChatError.Model(exception.error)))
    } catch (problem: ComposeProblem) {
        Outcome.Failure(error = problem.problem)
    }

    private suspend fun listed(
        step: ActionStep,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        earlier: List<ActionStep>
    ): ActionStep {
        val text = step.text ?: return step

        val note = notes.firstOrNull {
            it.file.path == step.notes.singleOrNull()
        } ?: return step

        val body = noteTextCache
            .textsOf(vaultPath = vaultPath, notes = listOf(note))[note.file.path]
            ?.body
            .orEmpty()

        // The lines the turn adds before it count: two steps added to a numbered list are its 3 and its 4.
        val added = earlier
            .filter {
                it.kind == ActionKind.APPEND_TEXT && it.notes == step.notes
            }
            .mapNotNull { it.text }

        val whole = (listOf(body) + added).joinToString(separator = "\n")
        return step.copy(text = ListedLine.of(text = text, body = whole))
    }

    private suspend fun rewritten(
        step: ActionStep,
        vaultPath: String,
        notes: Collection<NoteEntry>
    ): Outcome<ActionStep, ActionProblem> = try {
        Outcome.Success(value = rewriter.of(step = step, vaultPath = vaultPath, notes = notes))
    } catch (exception: LlmException) {
        Outcome.Failure(error = ActionProblem.Failed(ChatError.Model(exception.error)))
    } catch (problem: ComposeProblem) {
        Outcome.Failure(error = problem.problem)
    }

    private fun problem(problem: ActionProblem): Outcome<ActionStep, ActionProblem> =
        Outcome.Failure(error = problem)

    private fun pageFailed(reason: PageProblem, url: String): Outcome<ActionStep, ActionProblem> =
        problem(problem = ActionProblem.PageFailed(reason = reason, url = url))

    // A chart's file, drawn by the app from the steps and arrows the step's text writes, named by its title.
    private suspend fun charted(
        step: ActionStep,
        vaultPath: String,
        drawn: Set<RelativePath>
    ): Outcome<ActionStep, ActionProblem> {
        val missing = ActionProblem.Missing(step.kind, ActionField.TEXT)
        val maker = chartMaker ?: return problem(problem = missing)
        val file = maker.fileOf(script = step.text.orEmpty()) ?: return problem(problem = missing)

        val baseName = NoteFileName.of(title = step.title)
        val fileName = baseName + ChartFile.EXTENSION

        // A folder asked for, else where the chat drew this chart before, else the charts' folder.
        val folder = step.folder
            ?: drawn.firstOrNull { it.name.equals(other = fileName, ignoreCase = true) }?.parent
            ?: ChartFile.FOLDER

        val place = maker.placeOf(
            vaultPath = vaultPath,
            folder = folder,
            baseName = baseName,
            drawn = drawn
        )

        // A chart there already is the one changed, written over only as it is now ([ActionStep.line]).
        return Outcome.Success(
            value = step.copy(
                notes = listOfNotNull(place.path.takeIf { place.before != null }),
                line = place.before,
                content = listOf(NoteDraft(path = place.path, text = file))
            )
        )
    }

    /**
     * The study cards of the step's note, to add at its end (4.6), made from it with the documents it attaches (a
     * pasted PDF has its cards in the PDF), or from what an [earlier] step of the turn writes it with.
     */
    private suspend fun withCards(
        step: ActionStep,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        earlier: List<ActionStep>
    ): Outcome<ActionStep, ActionProblem> {
        val note =
            step.notes.firstOrNull() ?: return problem(problem = ActionProblem.UnknownNote(name = ""))

        val maker = cardMaker ?: return Outcome.Failure(error = ActionProblem.NoCards)
        val entry = notes.firstOrNull { it.file.path == note }

        val read = entry?.let { attachedTexts.of(vaultPath = vaultPath, note = it, notes = notes) }

        val attached = read?.text?.takeIf { read.attached.isNotEmpty() }
        val drafted = draftedFor(note = note, earlier = earlier).takeIf { entry == null }
        val studied = attached ?: drafted

        return maker
            .cardsFor(vaultPath = vaultPath, note = note, studied = studied)
            .map { step.copy(text = it) }
    }

    // The text a new note of the turn is written with: a note's own, or for the index of notes from a text all of
    // them, the text they were made from; null for a note the vault has.
    private fun draftedFor(note: RelativePath, earlier: List<ActionStep>): String? = earlier
        .firstOrNull { step ->
            step.content.any { it.path == note }
        }
        ?.content
        ?.joinToString(separator = "\n\n") { it.text }

    /** A web page clipped as it is written (4.4): its note is the page's, never cleaned like the model's notes. */
    // The page alone, or with the pages it links under its path when the request says so; asked when it says neither
    // of the one page it pastes.
    private suspend fun clipped(
        step: ActionStep,
        request: String,
        onProgress: suspend (PageProgress) -> Unit
    ): Outcome<ActionStep, ActionProblem> {
        val clipping =
            clipper ?: return problem(ActionProblem.PageFailed(reason = PageProblem.REFUSED))

        val url = step.url.orEmpty()

        val asked = clipAskedOf(url = url, request = request)

        if (asked.isCounted) {
            val counted = clipping.counted(url = url, depth = asked.depth, onProgress = onProgress)

            return when (counted) {
                is Outcome.Success -> problem(ActionProblem.SectionAsked(section = counted.value))
                is Outcome.Failure -> pageFailed(reason = counted.error, url = url)
            }
        }

        if (asked.isSection) {
            return when (
                val clips = clipping.clipSection(
                    url = url,
                    isEvery = asked.isEvery,
                    depth = asked.depth,
                    onProgress = onProgress
                )
            ) {
                is Outcome.Success -> Outcome.Success(value = step.copy(content = clips.value))
                is Outcome.Failure -> pageFailed(reason = clips.error, url = url)
            }
        }

        if (!asked.isOnly) {
            val section = clipping.sectionOf(
                url = url,
                language = SpokenLanguage.of(text = request)
            )

            val linked = section.valueOrNull()?.takeIf { found ->
                found.count > 0 && !found.isOtherSubjects
            }

            if (linked != null) return problem(ActionProblem.SectionAsked(section = linked))
        }

        return when (val clip = clipping.clip(url = url)) {
            is Outcome.Success -> Outcome.Success(value = step.copy(content = listOf(clip.value)))
            is Outcome.Failure -> pageFailed(reason = clip.error, url = url)
        }
    }

    // A page the model found is clipped alone. So is one of several the request pastes, as the sources of research,
    // unless it asks for their linked pages: the question would stop the research for a choice it never offered.
    private suspend fun clipAskedOf(url: String, request: String): ClipAsked {
        val pasted = UrlsNamed.writtenIn(text = request)
        if (url !in pasted) return ClipAsked(isOnly = true)
        val asked = clipReader.of(request = request)
        val isAlone = pasted.size == 1 || asked.isSection
        return if (isAlone) asked else asked.copy(isOnly = true)
    }

    private suspend fun newNote(step: ActionStep, request: String): Drafted {
        val title = step.title.orEmpty()
        val what = step.text
        if (step.template != null) return Drafted(drafts = emptyList())

        // The text the request gives the note is its body, as written; with none and nothing asked of it, it is empty.
        val pasted = PastedText.of(request = request)

        if (pasted != null) {
            val draft = NoteDraft(
                path = pathOf(title = title, folder = step.folder),
                text = "# $title\n\n$pasted\n"
            )

            return Drafted(drafts = listOf(draft), isKept = true)
        }

        if (what == null) return Drafted(drafts = emptyList())

        val body = written(
            messages = WritePrompt.fromRequest(request = request, what = what),
            maxTokens = FREE_TOKENS
        )

        val draft = NoteDraft(
            path = pathOf(folder = step.folder, title = title),
            text = "# $title\n\n$body\n"
        )

        return Drafted(drafts = listOf(draft))
    }

    private suspend fun fromNotes(
        step: ActionStep,
        request: String,
        vaultPath: String,
        notes: Collection<NoteEntry>
    ): Drafted {
        // With nothing to write it from, the note is what the person dictated, as they said it.
        val dictated = DictatedNote.textOf(step = step, request = request)

        val (body, isKept) = if (dictated != null) {
            dictated to false
        } else {
            unreadOr(request = request) {
                notesWriter.bodyOf(
                    step = step,
                    request = request,
                    vaultPath = vaultPath,
                    notes = notes
                )
            }
        }

        val title = step.title.orEmpty()

        // The note goes to the folder asked for, else beside the notes it comes from when they share one.
        val folder = step.folder ?: step.notes.map { it.parent }.distinct().singleOrNull()

        val draft = NoteDraft(
            path = pathOf(folder = folder, title = title),
            text = "# $title\n\n$body\n"
        )

        return Drafted(drafts = listOf(draft), isKept = isKept)
    }

    private suspend fun fromText(step: ActionStep, request: String): List<NoteDraft> {
        val noFolder = ActionProblem.Missing(step.kind, ActionField.FOLDER)
        val folder = step.folder ?: throw ComposeProblem(noFolder)

        val parts = TextParts.of(text = request)

        if (parts.size > MAX_PARTS) {
            throw ComposeProblem(ActionProblem.TextTooLong(request.split(WHITESPACE).size))
        }

        val made = mutableListOf<Pair<String, String>>()

        parts.forEach { part ->
            val json = written(
                messages = TextNotesPrompt.messages(
                    request = request,
                    part = part,
                    usedTitles = made.map { it.first }
                ),
                maxTokens = PART_TOKENS,
                jsonSchema = TextNotesPrompt.SCHEMA
            )

            made += notesReader.readNotes(json = json).orEmpty()
        }

        if (made.isEmpty()) throw ComposeProblem(ActionProblem.Missing(step.kind, ActionField.TEXT))

        val titled = made
            .map { (title, text) ->
                NoteFileName.of(title = title) to text
            }
            .distinctBy { it.first.lowercase() }
            .take(n = MAX_TEXT_NOTES)

        // The index is the folder's note: a part titled as the folder is its own text, not a second note in its place.
        val (own, notes) = titled.partition {
            it.first.equals(other = folder.name, ignoreCase = true)
        }

        val ownText = own.firstOrNull()?.let { "${it.second}\n" }
        val links = notes.joinToString(separator = "") { "- [[${it.first}]]\n" }.ifEmpty { null }
        val heading = "# ${folder.name}\n"
        val index = listOfNotNull(heading, ownText, links).joinToString(separator = "\n")

        return listOf(
            NoteDraft(
                path = folder.child(name = folder.name + MARKDOWN),
                text = index
            )
        ) +
            notes.map { (title, text) ->
                NoteDraft(
                    path = folder.child(name = title + MARKDOWN),
                    text = "# $title\n\n$text\n"
                )
            }
    }

    /**
     * [text] as a note: its own title only (models add one of theirs, or stray `# A # B` lines), and links only to
     * notes that exist or are written with it ([known]); a link to a note that is not there reads as its words.
     */
    private fun cleaned(text: String, known: Set<String>): String {
        val lines = text.lines()
        val body = lines.drop(n = 1).filterNot { TITLE_LINE.matches(input = it) }
        val joined = (listOf(lines.first()) + body).joinToString(separator = "\n")

        return WIKI_LINK.replace(input = joined) { link ->
            val target = link
                .groupValues[1]
                .substringBefore(delimiter = '|')
                .substringBefore(delimiter = '#')

            val isKnown = target.substringAfterLast(delimiter = '/').lowercase() in known

            if (isKnown) link.value else link.groupValues[1].substringAfter(delimiter = '|')
        }
    }

    private suspend fun written(
        messages: List<ChatMessage>,
        maxTokens: Int,
        jsonSchema: String? = null
    ): String {
        val text = ReplyText.of(
            llmEngine = llmEngine,
            messages = messages,
            options = GenerationOptions(
                maxTokens = maxTokens,
                temperature = TEMPERATURE,
                jsonSchema = jsonSchema
            )
        )

        return text.trim()
    }

    // The body [write] gives, or, when the notes it is written from hold nothing to read (an untitled note left
    // empty), the text the request gives the note, which is then the person's own (true).
    private suspend fun unreadOr(
        request: String,
        write: suspend () -> String
    ): Pair<String, Boolean> = try {
        write() to false
    } catch (problem: ComposeProblem) {
        val isUnread = problem.problem is ActionProblem.NothingToRead
        val pasted = PastedText.of(request = request)?.takeIf { isUnread } ?: throw problem
        pasted to true
    }

    /** The notes a step writes; [isKept] when their text is the person's own, pasted, and never cleaned. */
    private class Drafted(
        val drafts: List<NoteDraft>,
        val isKept: Boolean = false
    )

    private fun pathOf(title: String, folder: RelativePath?): RelativePath =
        (folder ?: RelativePath.ROOT).child(name = NoteFileName.of(title = title) + MARKDOWN)

    private companion object {
        const val MARKDOWN = ".md"
        const val TEMPERATURE = 0.3f
        const val FREE_TOKENS = 600
        const val PART_TOKENS = 1_400
        const val MAX_PARTS = 5
        const val MAX_TEXT_NOTES = 15
        val TITLE_LINE = Regex(pattern = "^#\\s.*")
        val WIKI_LINK = Regex(pattern = "\\[\\[([^\\]]+)]]")
        val WHITESPACE = Regex(pattern = "\\s+")
    }
}
