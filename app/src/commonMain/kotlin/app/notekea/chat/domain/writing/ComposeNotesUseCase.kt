package app.notekea.chat.domain.writing

import app.notekea.chat.domain.ChatError
import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.NoteFileName
import app.notekea.chat.domain.actions.PlanPaths
import app.notekea.chat.domain.actions.UrlsNamed
import app.notekea.chat.domain.language.SpokenLanguage
import app.notekea.chat.domain.prompt.WritePrompt
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.figures.BackedFigures
import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownCode
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.notes.domain.ChartFile
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.links.NoteLink
import app.notekea.core.notes.domain.nameKeyOf
import app.notekea.core.notes.domain.templates.FillTemplateUseCase
import app.notekea.core.web.domain.PageProblem

/**
 * Writes the text a step will add before its card is shown, so the person confirms the real text: a new note's body, a
 * note written from other notes (long ones digested first), a template filled in, or a pasted text turned into linked
 * notes with an index. Steps that write nothing come back as they were. The web links of what the model writes are
 * checked ([WebLinks]); a page clipped, a note written again and the person's own text keep theirs.
 */
class ComposeNotesUseCase(
    private val llmEngine: LlmEngine,
    private val noteTextCache: NoteTextCache,
    private val notesReader: TextNotesReader,
    private val clipper: WebPageClipper? = null,
    private val cardMaker: CardMaker? = null,
    private val chartMaker: ChartMaker? = null,
    private val fillTemplate: FillTemplateUseCase? = null
) {
    private val notesWriter = NotesWriter(llmEngine, noteTextCache)
    private val attachedTexts = AttachedTexts(noteTextCache)
    private val clipReader = ClipReader(llmEngine)
    private val rewriter = NoteRewriter(llmEngine, noteTextCache)
    private val textNotes = TextNotesComposer(llmEngine, notesReader)

    suspend operator fun invoke(
        step: ActionStep,
        request: TurnTask,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        earlier: List<ActionStep> = emptyList(),
        drawn: Set<RelativePath> = emptySet(),
        links: WebLinks = WebLinks(),
        onProgress: suspend (PageProgress) -> Unit = {}
    ): Outcome<ActionStep, ActionProblem> = when (step.kind) {
        ActionKind.CLIP_URL -> {
            clipped(step, request, onProgress)
        }

        ActionKind.CREATE_CHART -> {
            charted(step, vaultPath, drawn)
        }

        ActionKind.MAKE_CARDS -> {
            withCards(step, vaultPath, notes, earlier, links)
        }

        // Its links are the note's own, kept as they are: no cleaning of names a new note may not link.
        ActionKind.REWRITE_NOTE -> {
            written { rewriter.of(step, vaultPath, notes, earlier) }
        }

        ActionKind.APPEND_TEXT -> {
            written {
                val linked = linked(step, request, vaultPath, notes, earlier, links)
                placed(listed(linked, vaultPath, notes, earlier), vaultPath, notes, earlier)
            }
        }

        ActionKind.ADD_TASK -> {
            written { placed(linked(step, request, vaultPath, notes, earlier, links), vaultPath, notes, earlier) }
        }

        ActionKind.CHANGE_LINE, ActionKind.SET_PROPERTY -> {
            written { linked(step, request, vaultPath, notes, earlier, links) }
        }

        else -> {
            written { composed(step, request, vaultPath, notes, earlier, links) }
        }
    }

    // What [write] makes of a step, or why it could not: the model failed, or there was nothing to write.
    private suspend fun written(write: suspend () -> ActionStep): Outcome<ActionStep, ActionProblem> = try {
        Outcome.Success(write())
    } catch (exception: LlmException) {
        Outcome.Failure(ActionProblem.Failed(ChatError.Model(exception.error)))
    } catch (problem: ComposeProblem) {
        Outcome.Failure(problem.problem)
    }

    // [step] with the web links of what it adds checked, those of the notes it changes known as the person's own.
    private suspend fun linked(
        step: ActionStep,
        request: TurnTask,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        earlier: List<ActionStep>,
        links: WebLinks
    ): ActionStep {
        val bodies = step.notes
            .mapNotNull { PlanPaths.noteAt(it, earlier, notes) }
            .map { noteTextCache.bodyOf(vaultPath, it).orEmpty() }

        val known = links.knowing(step.pages, bodies + request.text)

        return step.copy(
            text = step.text?.let { linkedText(it, known) },
            value = step.value?.let { linkedText(it, known) }
        )
    }

    // A text that was a link to nowhere, and nothing else, is not written.
    private fun linkedText(text: String, links: WebLinks): String {
        val kept = links.kept(text)
        if (kept.isBlank() && text.isNotBlank()) throw ComposeProblem(ActionProblem.NotBacked)
        return kept
    }

    private suspend fun composed(
        step: ActionStep,
        request: TurnTask,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        earlier: List<ActionStep>,
        links: WebLinks
    ): ActionStep {
        val drafted = when (step.kind) {
            ActionKind.CREATE_NOTE -> {
                step.template?.let { fromTemplate(step, it, vaultPath) } ?: newNote(step, request, links)
            }

            ActionKind.WRITE_FROM_NOTES -> {
                fromNotes(step, request, vaultPath, notes, earlier, links)
            }

            ActionKind.NOTES_FROM_TEXT -> {
                fromText(step, request, notes, links)
            }

            else -> {
                Drafted(emptyList())
            }
        }

        val content = drafted.drafts

        val placed = PlanPaths.filesAfter(earlier, notes.map { it.file.path })
        val known = LinkResolver.of(placed + step.notes + content.map { it.path })

        // The person's own text is kept as written: its headings, code and links are theirs, not a model's slips.
        val written = if (drafted.isKept) {
            content
        } else {
            content.map { it.copy(text = cleaned(it, known)) }
        }

        return step.copy(
            pages = step.pages.map { it.named() },
            content = written,
            isGiven = drafted.isGiven,
            dropped = drafted.dropped,
            unbacked = drafted.unbacked
        )
    }

    // [step] with where its text goes in each of its notes the vault has, as they are once the [earlier] steps added
    // theirs.
    private suspend fun placed(
        step: ActionStep,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        earlier: List<ActionStep>
    ): ActionStep {
        val places = step.notes.mapNotNull { path ->
            val note = PlanPaths.noteAt(path, earlier, notes) ?: return@mapNotNull null
            val body = noteTextCache.bodyOf(vaultPath, note).orEmpty()
            val before = PlanPaths.changesOf(path, earlier).fold(body, ::added)
            path to AddedPlace.of(before, added(before, step))
        }

        return step.copy(places = places.toMap())
    }

    // [text] once [step] adds its own to it, where Do it puts it.
    private fun added(text: String, step: ActionStep): String {
        val own = step.text.orEmpty()

        return when (step.kind) {
            ActionKind.APPEND_TEXT, ActionKind.MAKE_CARDS -> AppendedText.of(text, own)
            ActionKind.ADD_TASK -> TaskInserted.of(text, MarkdownSyntax.BULLET + MarkdownSyntax.TASK_BOX + own)
            else -> text
        }
    }

    private suspend fun listed(
        step: ActionStep,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        earlier: List<ActionStep>
    ): ActionStep {
        val text = step.text ?: return step

        val path = step.notes.singleOrNull() ?: return step
        val note = PlanPaths.noteAt(path, earlier, notes) ?: return step

        val body = noteTextCache
            .bodyOf(vaultPath, note)
            .orEmpty()

        // The lines the turn adds before it count: two steps added to a numbered list are its 3 and its 4.
        val added = PlanPaths
            .changesOf(path, earlier)
            .filter { it.kind == ActionKind.APPEND_TEXT }
            .mapNotNull { it.text }

        val whole = (listOf(body) + added).joinToString("\n")
        return step.copy(text = ListedLine.of(text, whole))
    }

    private fun problem(problem: ActionProblem): Outcome<ActionStep, ActionProblem> = Outcome.Failure(problem)

    private fun pageFailed(reason: PageProblem, url: String): Outcome<ActionStep, ActionProblem> =
        problem(ActionProblem.PageFailed(reason, url))

    // A chart's file, drawn by the app from the steps and arrows the step's text writes, named by its title.
    private suspend fun charted(
        step: ActionStep,
        vaultPath: String,
        drawn: Set<RelativePath>
    ): Outcome<ActionStep, ActionProblem> {
        val missing = ActionProblem.Missing(step.kind, ActionField.TEXT)
        val maker = chartMaker ?: return problem(missing)
        val file = maker.fileOf(step.text.orEmpty()) ?: return problem(missing)

        val baseName = NoteFileName.of(step.title)
        val fileName = baseName + ChartFile.EXTENSION

        // A folder asked for, else where the chat drew this chart before, else the charts' folder.
        val folder = step.folder
            ?: drawn.firstOrNull { nameKeyOf(it.name) == nameKeyOf(fileName) }?.parent
            ?: ChartFile.FOLDER

        val place = maker.placeOf(
            vaultPath,
            folder,
            baseName,
            drawn
        )

        // A chart there already is the one changed, written over only as it is now ([ActionStep.line]).
        return Outcome.Success(
            step.copy(
                notes = listOfNotNull(place.path.takeIf { place.before != null }),
                line = place.before,
                content = listOf(NoteDraft(place.path, file))
            )
        )
    }

    /**
     * The study cards of the step's note, to add at its end, made from it with its attached documents, or from what an
     * [earlier] step of the turn writes it with.
     */
    private suspend fun withCards(
        step: ActionStep,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        earlier: List<ActionStep>,
        links: WebLinks
    ): Outcome<ActionStep, ActionProblem> {
        val note = step.notes.firstOrNull() ?: return problem(ActionProblem.UnknownNote(""))

        val maker = cardMaker ?: return Outcome.Failure(ActionProblem.NoCards)
        val origin = PlanPaths.originOf(note, earlier)
        val entry = PlanPaths.noteAt(note, earlier, notes)

        val read = entry?.let { attachedTexts.of(vaultPath, it, notes) }

        val attached = read?.text?.takeIf { read.attached.isNotEmpty() }
        val drafted = draftedBy(origin.maker).takeIf { entry == null }

        // Made with no text of its own yet (from a template): what the vault has at its path is another note.
        val isUnwritten =
            entry == null && origin.maker != null && drafted == null
        if (isUnwritten) return problem(ActionProblem.UnknownNote(note.nameWithoutExtension))

        val known = links.knowing(emptyList(), listOfNotNull(read?.text, drafted))

        return maker
            .cardsFor(vaultPath = vaultPath, note = origin.path, studied = attached ?: drafted)
            .map { placed(step.copy(text = known.kept(it)), vaultPath, notes, earlier) }
    }

    // The text the step that makes a new note writes: a note's own, or for the index of notes from a text all of
    // them, the text they were made from; null for a note the vault has, or a template with nothing written in it yet.
    private fun draftedBy(maker: ActionStep?): String? = maker
        ?.takeIf { it.template == null }
        ?.content
        ?.takeIf { it.isNotEmpty() }
        ?.joinToString(separator = "\n\n") { it.text }

    /** A web page clipped as written: its note is the page's, never cleaned like the model's notes. */
    // The page alone, or with the pages it links under its path when the request says so; asked when it says neither
    // of the one page it pastes.
    private suspend fun clipped(
        step: ActionStep,
        request: TurnTask,
        onProgress: suspend (PageProgress) -> Unit
    ): Outcome<ActionStep, ActionProblem> {
        val clipping = clipper ?: return problem(ActionProblem.PageFailed(PageProblem.REFUSED))

        val url = step.url.orEmpty()

        val asked = clipAskedOf(url, request)

        if (asked.isCounted) {
            val counted = clipping.counted(url, asked.depth, onProgress)

            return when (counted) {
                is Outcome.Success -> problem(ActionProblem.SectionAsked(counted.value))
                is Outcome.Failure -> pageFailed(counted.error, url)
            }
        }

        if (asked.isSection) {
            return when (
                val clips = clipping.clipSection(
                    url,
                    asked.isEvery,
                    asked.depth,
                    onProgress
                )
            ) {
                is Outcome.Success -> Outcome.Success(step.copy(content = clips.value))
                is Outcome.Failure -> pageFailed(clips.error, url)
            }
        }

        if (!asked.isOnly) {
            val section = clipping.sectionOf(
                url,
                SpokenLanguage.of(request.text)
            )

            val linked = section.valueOrNull()?.takeIf { found ->
                found.count > 0 && !found.isOtherSubjects
            }

            if (linked != null) return problem(ActionProblem.SectionAsked(linked))
        }

        return when (val clip = clipping.clip(url)) {
            is Outcome.Success -> Outcome.Success(step.copy(content = listOf(clip.value)))
            is Outcome.Failure -> pageFailed(clip.error, url)
        }
    }

    // A page the model found is clipped alone. So is one of several the request pastes, as the sources of research,
    // unless it asks for their linked pages: the question would stop the research for a choice it never offered.
    private suspend fun clipAskedOf(url: String, request: TurnTask): ClipAsked {
        val pasted = UrlsNamed.writtenIn(request.text)
        if (url !in pasted) return ClipAsked(true)
        val asked = clipReader.of(request)
        val isAlone = pasted.size == 1 || asked.isSection
        return if (isAlone) asked else asked.copy(true)
    }

    // The template as Do it fills it in, kept as the person wrote it. One that cannot be read makes no note.
    private suspend fun fromTemplate(
        step: ActionStep,
        template: RelativePath,
        vaultPath: String
    ): Drafted {
        val fill = fillTemplate ?: return Drafted(emptyList())
        val path = NoteFileName.pathIn(step.title, step.folder)
        val day = step.due?.let { CalendarDate.ofIso(it) }
        val filled = fill(vaultPath, template, path.nameWithoutExtension, day).valueOrNull()
        val text = filled?.toText() ?: throw ComposeProblem(ActionProblem.UnknownNote(template.nameWithoutExtension))

        return Drafted(listOf(NoteDraft(path, text)), true)
    }

    private suspend fun newNote(step: ActionStep, request: TurnTask, links: WebLinks): Drafted {
        val title = step.title.orEmpty()
        val what = step.text

        // The text the request gives the note is its body, as written; with none and nothing asked of it, it is empty.
        val pasted = request.given

        if (pasted != null) {
            val draft = NoteDraft(
                NoteFileName.pathIn(title, step.folder),
                "# $title\n\n$pasted\n"
            )

            return Drafted(listOf(draft), isKept = true, isGiven = true)
        }

        if (what == null) return Drafted(emptyList())

        val written = WrittenReply.of(
            llmEngine,
            WritePrompt.fromRequest(request.text, what),
            FREE_TOKENS
        )

        val body = linkedText(written, links.knowing(step.pages, listOf(request.text)))

        val draft = NoteDraft(
            NoteFileName.pathIn(title, step.folder),
            "# $title\n\n$body\n"
        )

        return Drafted(listOf(draft))
    }

    // The notes are in the model's own words, so of the text they keep only its figures and addresses can be compared.
    private suspend fun fromText(
        step: ActionStep,
        request: TurnTask,
        notes: Collection<NoteEntry>,
        links: WebLinks
    ): Drafted {
        val known = links.knowing(emptyList(), listOf(request.text))

        val drafts = textNotes
            .of(step, request.text, notes.map { it.file.path })
            .map { it.copy(text = known.kept(it.text)) }

        val written = drafts.joinToString("\n") { it.text }
        val pasted = request.given ?: request.text

        return Drafted(
            drafts,
            dropped = BackedFigures.missingIn(pasted, listOf(written)) +
                UrlsNamed.writtenIn(pasted).filter { it !in written },
            unbacked = BackedFigures.missingIn(written, listOf(request.text))
        )
    }

    private suspend fun fromNotes(
        step: ActionStep,
        request: TurnTask,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        earlier: List<ActionStep>,
        links: WebLinks
    ): Drafted {
        // What the person dictated is the note, as they said it.
        val dictated = DictatedNote.textOf(step, request)

        val (written, isKept) = if (dictated != null) {
            WrittenBody(dictated) to (dictated == request.given)
        } else {
            givenOr(request) {
                notesWriter.bodyOf(
                    step,
                    request,
                    vaultPath,
                    notes,
                    earlier,
                    links
                )
            }
        }

        val title = step.title.orEmpty()

        val draft = NoteDraft(
            NoteFileName.pathIn(title, step.newNoteFolder),
            "# $title\n\n${written.text}\n"
        )

        return Drafted(
            listOf(draft),
            isKept,
            isKept || dictated != null,
            unbacked = written.unbacked
        )
    }

    /**
     * [draft]'s text as a note: its own title only (models add their own or stray `# A # B` lines), and links only to
     * notes that exist or are written with it ([known]); others read as plain words. Its code stays as written.
     */
    private fun cleaned(draft: NoteDraft, known: LinkResolver): String {
        val lines = draft.text.lines()
        val fences = FenceTracker()
        val body = lines.drop(n = 1).filterNot { !fences.read(it) && isTitle(it) }
        val joined = (listOf(lines.first()) + body).joinToString("\n")
        val code = MarkdownCode.rangesOf(joined)

        return MarkdownPatterns.WIKI_LINK.replace(joined) { link ->
            val target = link.groupValues[MarkdownPatterns.TARGET_GROUP]
            val note = MarkdownPatterns.noteOfTarget(MarkdownPatterns.withoutTableEscape(target))
            val isKept = MarkdownCode.isWithin(link.range, code) || known.isLinked(note, draft.path)

            if (isKept) {
                link.value
            } else {
                MarkdownPatterns.wikiTextOf(link)
            }
        }
    }

    private fun LinkResolver.isLinked(target: String, from: RelativePath): Boolean =
        closest(NoteLink(0, target.length, target, LinkKind.WIKI), from) != null

    // A title of the model's own: a heading of the first level, at a line's start.
    private fun isTitle(line: String): Boolean {
        val marks = LineMarks.of(line)
        return marks.headingLevel == 1 && marks.blockStart == 0
    }

    // The body [write] gives, or, when what it is written from gives none (a note about something else, or left empty),
    // the text the request gives the note, which is then the person's own (true): no source makes it "not found". The
    // addresses of the pages to write it from are no text of it.
    private suspend fun givenOr(
        request: TurnTask,
        write: suspend () -> WrittenBody
    ): Pair<WrittenBody, Boolean> = try {
        write() to false
    } catch (problem: ComposeProblem) {
        val given = request.given?.takeUnless { UrlsNamed.isOnlyIn(it) }
        WrittenBody(given ?: throw problem) to true
    }

    /**
     * The notes a step writes; [isGiven] when their text is the person's own, and [isKept] when it was pasted, and so
     * is never cleaned; [dropped] is what they left out of the text they are made of, and [unbacked] what they hold
     * that it does not.
     */
    private class Drafted(
        val drafts: List<NoteDraft>,
        val isKept: Boolean = false,
        val isGiven: Boolean = false,
        val dropped: List<String> = emptyList(),
        val unbacked: List<String> = emptyList()
    )

    private companion object {
        const val FREE_TOKENS = 600
    }
}
