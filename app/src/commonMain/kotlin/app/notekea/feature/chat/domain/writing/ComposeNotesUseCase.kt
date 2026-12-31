package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.Outcome
import app.notekea.core.common.figures.BackedFigures
import app.notekea.core.common.files.ChartFile
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.nameKeyOf
import app.notekea.core.common.markdown.FenceTracker
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.common.markdown.MarkdownCode
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.common.markdown.MarkdownSyntax
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.links.NoteLink
import app.notekea.core.notes.domain.templates.FillTemplateUseCase
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.core.web.domain.PageProblem
import app.notekea.feature.chat.domain.ChatError
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.NoteFileName
import app.notekea.feature.chat.domain.actions.PlanPaths
import app.notekea.feature.chat.domain.actions.UrlsNamed
import app.notekea.feature.chat.domain.language.SpokenLanguage
import app.notekea.feature.chat.domain.model.ModelJson
import app.notekea.feature.chat.domain.prompt.WritePrompt
import app.notekea.feature.chat.domain.turn.TurnTask

class ComposeNotesUseCase(
    private val llmEngine: LlmEngine,
    private val noteTextCache: NoteTextCache,
    private val notesReader: TextNotesReader,
    modelJson: ModelJson,
    private val clipper: WebPageClipper? = null,
    private val cardMaker: CardMaker? = null,
    private val chartMaker: ChartMaker? = null,
    private val fillTemplate: FillTemplateUseCase? = null
) {
    private val notesWriter = NotesWriter(llmEngine, noteTextCache, modelJson)
    private val attachedTexts = AttachedTexts(noteTextCache)
    private val clipReader = ClipReader(llmEngine, modelJson)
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

        ActionKind.REWRITE_NOTE -> {
            written { rewriter.of(step, vaultPath, notes, earlier) }
        }

        ActionKind.APPEND_TEXT -> {
            val linked = linked(step, request, vaultPath, notes, earlier, links)
            Outcome.Success(placed(listed(linked, vaultPath, notes, earlier), vaultPath, notes, earlier))
        }

        ActionKind.ADD_TASK -> {
            val linked = linked(step, request, vaultPath, notes, earlier, links)
            Outcome.Success(placed(linked, vaultPath, notes, earlier))
        }

        ActionKind.CHANGE_LINE -> {
            Outcome.Success(linked(step, request, vaultPath, notes, earlier, links))
        }

        ActionKind.SET_PROPERTY -> {
            val linked = linked(step, request, vaultPath, notes, earlier, links)
            Outcome.Success(linked.copy(overwritten = OverwrittenValues.of(linked, notes, earlier)))
        }

        else -> {
            written { composed(step, request, vaultPath, notes, earlier, links) }
        }
    }

    private suspend fun written(write: suspend () -> ActionStep): Outcome<ActionStep, ActionProblem> = try {
        Outcome.Success(write())
    } catch (exception: LlmException) {
        Outcome.Failure(ActionProblem.Failed(ChatError.Model(exception.error)))
    } catch (problem: ComposeProblem) {
        Outcome.Failure(problem.problem)
    }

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

        return step.copy(text = step.text?.let(known::kept), value = step.value?.let(known::kept))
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
            unbacked = drafted.unbacked,
            isCut = drafted.isCut
        )
    }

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

        val added = PlanPaths
            .changesOf(path, earlier)
            .filter { it.kind == ActionKind.APPEND_TEXT }
            .mapNotNull { it.text }

        val whole = (listOf(body) + added).joinToString("\n")
        return step.copy(text = ListedLine.of(text, whole), unmarked = text)
    }

    private fun problem(problem: ActionProblem): Outcome<ActionStep, ActionProblem> = Outcome.Failure(problem)

    private fun pageFailed(reason: PageProblem, url: String): Outcome<ActionStep, ActionProblem> =
        problem(ActionProblem.PageFailed(reason, url))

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

        val folder = step.folder
            ?: drawn.firstOrNull { nameKeyOf(it.name) == nameKeyOf(fileName) }?.parent
            ?: ChartFile.FOLDER

        val place = maker.placeOf(
            vaultPath,
            folder,
            baseName,
            drawn
        )

        return Outcome.Success(
            step.copy(
                notes = listOfNotNull(place.path.takeIf { place.before != null }),
                line = place.before,
                content = listOf(NoteDraft(place.path, file))
            )
        )
    }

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

        val isUnwritten =
            entry == null && origin.maker != null && drafted == null
        if (isUnwritten) return problem(ActionProblem.UnknownNote(note.nameWithoutExtension))

        val known = links.knowing(emptyList(), listOfNotNull(read?.text, drafted))

        return maker
            .cardsFor(vaultPath = vaultPath, note = origin.path, studied = attached ?: drafted)
            .map { placed(step.copy(text = known.kept(it)), vaultPath, notes, earlier) }
    }

    private fun draftedBy(maker: ActionStep?): String? = maker
        ?.takeIf { it.template == null }
        ?.content
        ?.takeIf { it.isNotEmpty() }
        ?.joinToString(separator = "\n\n") { it.text }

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
            val section = clipping.sectionOf(url, SpokenLanguage.of(request.text))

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

    private suspend fun clipAskedOf(url: String, request: TurnTask): ClipAsked {
        val pasted = UrlsNamed.writtenIn(request.text)
        if (url !in pasted) return ClipAsked(true)
        val asked = clipReader.of(request)
        val isAlone = pasted.size == 1 || asked.isSection
        return if (isAlone) asked else asked.copy(true)
    }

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

        val pasted = request.given

        if (pasted != null) {
            val draft = NoteDraft(NoteFileName.pathIn(title, step.folder), "# $title\n\n$pasted\n")

            return Drafted(listOf(draft), isKept = true, isGiven = true)
        }

        if (what == null) return Drafted(emptyList())

        val written = WrittenReply.bodyOf(
            llmEngine,
            WritePrompt.fromRequest(request.text, what),
            FREE_TOKENS
        )

        val body = links.knowing(step.pages, listOf(request.text)).kept(written.text)

        val draft = NoteDraft(NoteFileName.pathIn(title, step.folder), "# $title\n\n$body\n")

        return Drafted(listOf(draft), isCut = written.isCut)
    }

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

        val draft = NoteDraft(NoteFileName.pathIn(title, step.newNoteFolder), "# $title\n\n${written.text}\n")

        return Drafted(
            listOf(draft),
            isKept,
            isKept || dictated != null,
            unbacked = written.unbacked,
            isCut = written.isCut
        )
    }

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

    private fun isTitle(line: String): Boolean {
        val marks = LineMarks.of(line)
        return marks.headingLevel == 1 && marks.blockStart == 0
    }

    private suspend fun givenOr(request: TurnTask, write: suspend () -> WrittenBody): Pair<WrittenBody, Boolean> = try {
        write() to false
    } catch (problem: ComposeProblem) {
        val given = request.given?.takeUnless { UrlsNamed.isOnlyIn(it) }
        WrittenBody(given ?: throw problem) to true
    }

    private class Drafted(
        val drafts: List<NoteDraft>,
        val isKept: Boolean = false,
        val isGiven: Boolean = false,
        val dropped: List<String> = emptyList(),
        val unbacked: List<String> = emptyList(),
        val isCut: Boolean = false
    )

    private companion object {
        const val FREE_TOKENS = 600
    }
}
