package app.notekea.feature.chat.domain.actions

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.ChartFile
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.nameKeyOf
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.files.TextFolder
import app.notekea.feature.chat.domain.skill.VaultGuide
import app.notekea.feature.chat.domain.writing.ReadPage

internal class VaultNames(
    private val notes: Collection<NoteEntry>,
    private val openNote: RelativePath?,
    private val pages: List<ReadPage> = emptyList(),
    private val charts: Collection<RelativePath> = emptyList()
) {
    private val paths = notes.map { it.file.path }.toMutableList()
    private val folders = paths.flatMap { it.ancestors }.toMutableSet()

    fun targetsOf(step: PlannedStep): Outcome<StepTargets, ActionProblem> = try {
        Outcome.Success(resolve(step))
    } catch (problem: ProblemFound) {
        Outcome.Failure(problem.problem)
    }

    private fun resolve(step: PlannedStep): StepTargets {
        val kind = step.kind
        val named = step[ActionField.NOTE] ?: step.notes.firstOrNull()
        val folderName = step[ActionField.FOLDER]

        return when (kind) {
            ActionKind.CREATE_NOTE,
            ActionKind.NOTES_FROM_TEXT,
            ActionKind.CREATE_CHART -> StepTargets(
                folder = folderName?.let { rootOf(kind, it) ?: movedTo(it) } ?: openNote?.parent?.takeIf {
                    kind == ActionKind.CREATE_NOTE && !it.isRoot
                },
                template = step[ActionField.TEMPLATE]?.let { noteOf(it) }
            ).also { created(step, it.folder) }

            ActionKind.CREATE_FOLDER -> StepTargets(folder = newFolder(folderName.orEmpty()))

            ActionKind.WRITE_FROM_NOTES -> writtenFrom(step, folderName)

            ActionKind.APPEND_TEXT, ActionKind.ADD_TASK -> StepTargets(listOfNotNull(named?.let { noteOf(it) }))

            // A document's text is no note to write again, so only Markdown is rewritten.
            ActionKind.REWRITE_NOTE -> StepTargets(listOf(rewritten(named)))

            ActionKind.LINK_NOTES -> linked(named.orEmpty(), step[ActionField.TARGET].orEmpty())

            ActionKind.MOVE -> StepTargets(
                notes = selected(step, true),
                folder = folderName?.let { folderOf(it) },
                target = folderOf(step[ActionField.TARGET].orEmpty())
            ).also { moved(it) }

            ActionKind.RENAME, ActionKind.BOOKMARK, ActionKind.TRASH -> StepTargets(
                notes = notesUnlessFolder(step, folderName),
                folder = folderName?.let { folderOf(it) }
            ).also { renamed(step, it) }

            ActionKind.SHOW_TASKS -> StepTargets(folder = folderName?.let { folderOf(it) })

            ActionKind.MAKE_CARDS -> StepTargets(carded(step, folderName))

            ActionKind.REMEMBER, ActionKind.FORGET -> StepTargets(listOf(VaultGuide.MEMORY))

            else -> StepTargets(selected(step, kind.isWriting))
        }
    }

    private fun rewritten(name: String?): RelativePath {
        val path = name?.let { noteOf(it) } ?: openNote

        val missing = ActionProblem.Missing(ActionKind.REWRITE_NOTE, ActionField.NOTE)

        if (path == null) throw ProblemFound(missing)
        val notNote = ActionProblem.UnknownNote(path.nameWithoutExtension)
        if (!path.isMarkdown) throw ProblemFound(notNote)
        return path
    }

    private fun carded(step: PlannedStep, folderName: String?): List<RelativePath> {
        val notes = selected(step = step, isOpenByDefault = folderName == null).filter { it.isMarkdown }

        val isTooMany = notes.size > MOST_CARDED
        if (!isTooMany) return notes
        val problem = ActionProblem.TooManyNotes(notes.size, MOST_CARDED)
        throw ProblemFound(problem)
    }

    private fun writtenFrom(step: PlannedStep, folderName: String?): StepTargets {
        val (addresses, written) = step
            .notes
            .map { shownOf(it) }
            .partition { ReadPage.isAddress(it) }

        val read = addresses.map { pageAt(it) }.distinct()

        val names = written.filterNot { isItself(it, step) }
        val isAllNamed = names.size == written.size

        // The folder asked for is where the note goes, not its source: its notes are not read.
        val targets = StepTargets(
            selected(step.copy(notes = names, fields = step.fields - ActionField.FOLDER), read.isEmpty() && isAllNamed),
            read,
            folderName?.let { rootOf(step.kind, it) ?: folderOf(it) }
        )

        written(step, targets.folder ?: ActionStep.besideOf(targets.notes))

        return targets
    }

    // Small models name a source by its result heading, or part of a page's title or address.
    private fun shownOf(source: String): String {
        if (isNote(source)) return source

        val named = HEADED
            .find(source)
            ?.groupValues
            ?.get(index = 1)
            ?: source

        val key = TextFolder.lettersAndDigits(named)

        val isSettled =
            isNote(named) ||
                ReadPage.isAddress(named) ||
                key.length < SPECIFIC_NAME

        if (isSettled) return named

        val page = pages.singleOrNull {
            val isInAddress = key in TextFolder.lettersAndDigits(it.address)
            val isTitle = TextFolder.lettersAndDigits(it.title).startsWith(key)
            isInAddress || isTitle
        }

        return page?.address ?: named
    }

    private fun isNote(name: String): Boolean = runCatching { noteOf(name) }.isSuccess

    private fun isItself(name: String, step: PlannedStep): Boolean {
        val title = step[ActionField.TITLE].orEmpty()

        val named = RelativePath(name.trim()).nameWithoutExtension

        val isTitled = title.isNotEmpty() && nameKeyOf(named) == nameKeyOf(title)

        return isTitled && !isNote(name)
    }

    private fun notesUnlessFolder(
        step: PlannedStep,
        folderName: String?
    ): List<RelativePath> = folderName?.let { emptyList() } ?: selected(step, true)

    private fun selected(step: PlannedStep, isOpenByDefault: Boolean): List<RelativePath> {
        val named = (listOfNotNull(step[ActionField.NOTE]) + step.notes).map { noteOf(it) }
        val folder = step[ActionField.FOLDER]?.let { folderOf(it) }

        val inFolder = folder
            ?.let { found ->
                paths.filter { it.isWithin(found) }
            }.orEmpty()

        val tagged = step[ActionField.TAG]
            ?.takeIf { step.kind != ActionKind.ADD_TAG }
            ?.let { tag ->
                val wanted = CheckPlanUseCase.tagOf(tag)

                notes
                    .filter { note ->
                        note.metadata.tags.any { it.equals(wanted, true) }
                    }.map { it.file.path }
            }.orEmpty()

        val all = (named + inFolder + tagged).distinct()
        if (all.isNotEmpty() || !isOpenByDefault) return all

        return listOfNotNull(openNote)
    }

    private fun linked(note: String, target: String): StepTargets {
        val chart = namedOf(name = note).takeIf { it.isChart }

        return if (chart != null) {
            StepTargets(listOf(noteOf(target)), target = chart)
        } else {
            StepTargets(listOf(noteOf(note)), target = namedOf(target))
        }
    }

    private fun namedOf(name: String): RelativePath {
        val chart = chartOf(name, true)
        if (chart != null) return chart
        val note = runCatching { noteOf(name) }
        return note.getOrNull() ?: chartOf(name) ?: note.getOrThrow()
    }

    private fun chartOf(name: String, isWhole: Boolean = false): RelativePath? {
        val wanted = nameKeyOf(ChartFile.withoutExtension(MarkdownPatterns.targetOf(name).trim()))

        if (wanted.isEmpty()) return null

        val named = charts.firstOrNull { nameKeyOf(ChartFile.withoutExtension(it.value)) == wanted }
            ?: oneOf(name, charts.filter { nameKeyOf(ChartFile.nameOf(it)) == wanted })

        if (named != null || isWhole) return named

        return charts
            .filter {
                " $wanted " in " ${nameKeyOf(ChartFile.nameOf(it))} "
            }.singleOrNull()
    }

    fun noteOf(name: String): RelativePath {
        val wanted = MarkdownPatterns
            .targetOf(written = name)
            .trim()
            .removeSuffix(RelativePath.MARKDOWN_EXTENSION)

        val key = nameKeyOf(wanted)
        val named = paths.filter { nameKeyOf(it.nameWithoutExtension) == key }

        return paths.firstOrNull { nameKeyOf(it.bare()) == key }
            ?: oneOf(wanted, named)
            ?: openNote.takeIf { key == OPEN_NOTE }
            ?: alikeOf(wanted)
            ?: throw ProblemFound(ActionProblem.UnknownNote(name))
    }

    private fun alikeOf(wanted: String): RelativePath? {
        val key = TextFolder.lettersAndDigits(wanted)
        if (key.isEmpty()) return null

        return paths
            .filter {
                TextFolder.lettersAndDigits(it.bare()) == key
            }.ifEmpty {
                paths.filter {
                    TextFolder.lettersAndDigits(it.nameWithoutExtension) == key
                }
            }.singleOrNull()
    }

    private fun pageAt(address: String): ReadPage {
        val wanted = UrlsNamed.writtenIn(address).first()

        return pages.firstOrNull {
            ReadPage.keyOf(it.address).equals(ReadPage.keyOf(wanted), true)
        } ?: throw ProblemFound(ActionProblem.PageUnread(wanted))
    }

    private fun folderOf(name: String): RelativePath = oneOf(
        name.trim().trim('/'),
        NamedFolders.of(name, folders)
    ) ?: throw ProblemFound(ActionProblem.UnknownFolder(name))

    // A name several notes share is refused with their paths, never guessed.
    private fun oneOf(name: String, named: Collection<RelativePath>): RelativePath? {
        if (named.size < 2) return named.singleOrNull()

        val shared = ActionProblem.SharedName(name, named.map { it.bare() })

        throw ProblemFound(shared)
    }

    private fun rootOf(kind: ActionKind, name: String): RelativePath? =
        RelativePath.ROOT.takeIf { kind in ActionKind.ONE_NEW_NOTE && name == NamedFolders.VAULT }

    private fun movedTo(name: String): RelativePath = runCatching { folderOf(name) }
        .getOrElse {
            val isShared = (it as? ProblemFound)?.problem is ActionProblem.SharedName
            if (isShared) throw it
            newFolder(name)
        }

    private fun newFolder(name: String): RelativePath {
        val wanted = name.trim().trim('/')

        // A "..", "." or hidden name ("../x", ".obsidian") is never a folder a request may make.
        val isRefused =
            wanted.isEmpty() ||
                !RelativePath(wanted).isInside ||
                RelativePath(wanted).isHidden

        if (isRefused) throw ProblemFound(ActionProblem.UnknownFolder(name))

        val existing = folders.firstOrNull { nameKeyOf(it.value) == nameKeyOf(wanted) }
        if (existing != null) return existing

        val parent = wanted.substringBeforeLast('/', "")

        val base = if (parent.isEmpty()) RelativePath.ROOT else folderOf(parent)
        val created = base.child(wanted.substringAfterLast('/').lowercase())

        val there = folders.firstOrNull { nameKeyOf(it.value) == nameKeyOf(created.value) }
        if (there != null) return there

        folders += created.ancestors + created

        return created
    }

    private fun created(step: PlannedStep, folder: RelativePath?) {
        when (step.kind) {
            ActionKind.CREATE_NOTE -> written(step, folder)
            ActionKind.NOTES_FROM_TEXT -> folder?.let { paths += NoteFileName.indexIn(it) }
            else -> Unit
        }
    }

    private fun written(step: PlannedStep, folder: RelativePath?) {
        val title = step[ActionField.TITLE] ?: return
        paths += NoteFileName.pathIn(title, folder)
    }

    // Later steps must see the new path: a tag after a move was written nowhere.
    private fun moved(targets: StepTargets) {
        val into = targets.target ?: return
        val from = targets.folder

        if (from != null) {
            rebased(from, into.child(from.name))

            return
        }

        targets.notes.forEach {
            rebased(it, into.child(it.name))
        }
    }

    private fun renamed(step: PlannedStep, targets: StepTargets) {
        val title = step[ActionField.TITLE]?.trim()
        val isRenamed = step.kind == ActionKind.RENAME && !title.isNullOrEmpty()
        if (!isRenamed) return

        val from = targets.folder ?: targets.notes.singleOrNull() ?: return
        val renamed = renamedOf(title.orEmpty(), targets)
        val name = if (from.isMarkdown) "$renamed${RelativePath.MARKDOWN_EXTENSION}" else renamed

        rebased(from, from.folder.child(name))
    }

    fun renamedOf(title: String, targets: StepTargets): String {
        val renamed = NoteFileName.renamed(title)

        val extension = targets.notes
            .singleOrNull()
            ?.takeIf { targets.folder == null && !it.isMarkdown }
            ?.extension
            ?.takeIf { it.isNotEmpty() }
            ?: return renamed

        val isWritten = RelativePath.extensionOf(renamed).equals(extension, true)
        return if (isWritten) renamed else "$renamed.$extension"
    }

    private fun rebased(from: RelativePath, to: RelativePath) {
        if (from.isRoot) return
        val moved = paths.map { it.rebased(from, to) }
        paths.clear()
        paths += moved
        folders += moved.flatMap { it.ancestors }
    }

    private class ProblemFound(val problem: ActionProblem) : RuntimeException()

    companion object {
        const val OPEN_NOTE = "this note"
        private const val MOST_CARDED = 10

        private val HEADED = Regex("^\\w+ \"(.+?)\"")

        private const val SPECIFIC_NAME = 8
    }
}
