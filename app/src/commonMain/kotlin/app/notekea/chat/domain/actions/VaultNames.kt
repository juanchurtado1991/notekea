package app.notekea.chat.domain.actions

import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.writing.ReadPage
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.markdown.WebAddress
import app.notekea.core.notes.domain.ChartFile
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.TextFolder
import app.notekea.core.notes.domain.links.percentDecoded
import app.notekea.core.notes.domain.nameKeyOf

/**
 * The vault's notes and folders by the names a person gives them: a note by its name without `.md` (or its path),
 * ignoring case, "this note" the [openNote]; a folder as [NamedFolders] says; a page by its address, among the
 * [pages] the turn read. Folders a plan creates count for its later steps, so "create Archive and move Retro" checks.
 */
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
        // A small model may write a step's one note in its list: the same note.
        val named = step[ActionField.NOTE] ?: step.notes.firstOrNull()
        val folderName = step[ActionField.FOLDER]

        return when (kind) {
            ActionKind.CREATE_NOTE,
            ActionKind.NOTES_FROM_TEXT,
            ActionKind.CREATE_CHART -> StepTargets(
                // A folder asked for is made when the vault has none of that name. With none asked for, a new note
                // goes beside the open one, not to the vault's root; the card says where and lets the person change it.
                folder = folderName?.let { movedTo(it) } ?: openNote?.parent?.takeIf {
                    kind == ActionKind.CREATE_NOTE && !it.isRoot
                },
                template = step[ActionField.TEMPLATE]?.let { noteOf(it) }
            ).also { created(step, it.folder) }

            ActionKind.CREATE_FOLDER -> StepTargets(folder = newFolder(folderName.orEmpty()))

            ActionKind.WRITE_FROM_NOTES -> writtenFrom(step, folderName)

            ActionKind.APPEND_TEXT, ActionKind.ADD_TASK -> StepTargets(
                listOfNotNull(named?.let { noteOf(it) })
            )

            // One note, the one named or open, of Markdown: a document's text is no note to write again.
            ActionKind.REWRITE_NOTE -> StepTargets(listOf(rewritten(named)))

            ActionKind.LINK_NOTES -> linked(
                named.orEmpty(),
                step[ActionField.TARGET].orEmpty()
            )

            ActionKind.MOVE -> StepTargets(
                notes = selected(step, true),
                folder = folderName?.let { folderOf(it) },
                target = movedTo(step[ActionField.TARGET].orEmpty())
            ).also { moved(it) }

            ActionKind.RENAME, ActionKind.BOOKMARK, ActionKind.TRASH -> StepTargets(
                notes = notesUnlessFolder(step, folderName),
                folder = folderName?.let { folderOf(it) }
            ).also { renamed(step, it) }

            ActionKind.SHOW_TASKS -> StepTargets(folder = folderName?.let { folderOf(it) })

            // A folder's cards are its notes' cards, written into each; a document in it has no line to hold them.
            ActionKind.MAKE_CARDS -> StepTargets(
                carded(step, folderName)
            )

            // The chat's memory is one note, whatever note is open.
            ActionKind.REMEMBER, ActionKind.FORGET -> StepTargets(listOf(VaultGuide.MEMORY))

            else -> StepTargets(
                selected(step, kind.isWriting)
            )
        }
    }

    private fun rewritten(name: String?): RelativePath {
        val path = name?.let { noteOf(it) } ?: openNote

        val missing = ActionProblem.Missing(
            ActionKind.REWRITE_NOTE,
            ActionField.NOTE
        )

        if (path == null) throw ProblemFound(missing)
        val notNote = ActionProblem.UnknownNote(path.nameWithoutExtension)
        if (!path.isMarkdown) throw ProblemFound(notNote)
        return path
    }

    // A folder's notes, its folders' included, each costing the model a few calls: a folder of more is asked of a part.
    private fun carded(step: PlannedStep, folderName: String?): List<RelativePath> {
        val notes = selected(
            step = step,
            isOpenByDefault = folderName == null
        ).filter { it.isMarkdown }

        val isTooMany = notes.size > MOST_CARDED
        if (!isTooMany) return notes
        val problem = ActionProblem.TooManyNotes(notes.size, MOST_CARDED)
        throw ProblemFound(problem)
    }

    /** A note written from notes, registered where the writer puts it: the folder asked for, else beside them. */
    private fun writtenFrom(step: PlannedStep, folderName: String?): StepTargets {
        // A source written as a web address is the page the turn read there; any other is a note of the vault.
        val (addresses, written) = step
            .notes
            .map { shownOf(it) }
            .partition { ReadPage.isAddress(it) }

        // One page may be named twice, by its title and its address.
        val read = addresses.map { pageAt(it) }.distinct()

        // A new note is not written from itself: a small model names the note it creates as its only source, and
        // then the open note is no source by default either.
        val names = written.filterNot { isItself(it, step) }
        val isAllNamed = names.size == written.size

        // The folder asked for is where the note goes, not what it is written from: its notes are no source (a note
        // on the RTX 50 launch put in Tech was written from Tech's phone and workstation notes).
        val targets = StepTargets(
            selected(
                step.copy(
                    notes = names,
                    fields = step.fields - ActionField.FOLDER
                ),
                read.isEmpty() && isAllNamed
            ),
            read,
            folderName?.let { folderOf(it) }
        )

        written(
            step,
            targets.folder ?: ActionStep.besideOf(targets.notes)
        )

        return targets
    }

    // A source as a small model names it from what the turn showed: under its result's heading (read "No-Till
    // Notes" (33 words)), what the heading names; and where that is no note of the vault nor an address, the one
    // page read whose address holds it or whose title begins with it ("10-Compositores-de-Pasillo", "Pasillo
    // ecuatoriano - Wikipedia"), by its address, as small models name sources so.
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

    // Whether [name] is the note [step] writes, by its title alone or with its folder, and no note of the vault.
    private fun isItself(name: String, step: PlannedStep): Boolean {
        val title = step[ActionField.TITLE].orEmpty()

        val named = RelativePath(name.trim()).nameWithoutExtension

        val isTitled = title.isNotEmpty() && nameKeyOf(named) == nameKeyOf(title)

        return isTitled && !isNote(name)
    }

    /** The step's notes, unless it names a folder, which it then acts on whole. */
    private fun notesUnlessFolder(
        step: PlannedStep,
        folderName: String?
    ): List<RelativePath> = folderName?.let { emptyList() } ?: selected(
        step,
        true
    )

    /** The notes a step acts on: those named, a folder's or a tag's, or the open one when it names none. */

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

    // A link from a note to a note or one of the vault's charts ("conéctalo con el gráfico"). A chart holds no link:
    // one named as the note that gets it is put in the other, the note.
    private fun linked(note: String, target: String): StepTargets {
        val chart = namedOf(name = note).takeIf { it.isChart }

        return if (chart != null) {
            StepTargets(listOf(noteOf(target)), target = chart)
        } else {
            StepTargets(listOf(noteOf(note)), target = namedOf(target))
        }
    }

    // The chart or note [name] names. A note of the name comes before a chart whose name only holds it: "Qwen" is
    // the note Qwen, not the chart "Ecosistema Qwen y Study Cards".
    private fun namedOf(name: String): RelativePath {
        val chart = chartOf(name, true)
        if (chart != null) return chart
        val note = runCatching { noteOf(name) }
        return note.getOrNull() ?: chartOf(name) ?: note.getOrThrow()
    }

    // The vault's chart [name] names, by its path or name; one that several have is asked about. Unless [isWhole], also
    // by a part of its name in whole words when one chart's alone holds it: a small model writes "Ecosistema Qwen" for
    // "Ecosistema Qwen y Study Cards", or splits it at its "y" into two links.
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

        val isOpen = wanted.lowercase() in THIS_NOTE
        if (isOpen) return openNote ?: throw ProblemFound(ActionProblem.UnknownNote(name))

        val key = nameKeyOf(wanted)
        val named = paths.filter { nameKeyOf(it.nameWithoutExtension) == key }

        return paths.firstOrNull { nameKeyOf(it.bare()) == key }
            ?: oneOf(wanted, named)
            ?: alikeOf(wanted)
            ?: throw ProblemFound(ActionProblem.UnknownNote(name))
    }

    // The one note whose path, or else whose name, has the same letters and digits: a model splits a name's word
    // ("Payout s v2" for "Payouts v2") and cannot write it otherwise. Two such notes are none.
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

    // The page read at [address], written whole or as a link; one the turn did not read is refused, so nothing is
    // written from an address alone.
    private fun pageAt(address: String): ReadPage {
        val wanted = UrlsNamed.writtenIn(address).first()

        return pages.firstOrNull {
            samePage(address = it.address) == samePage(wanted)
        } ?: throw ProblemFound(ActionProblem.PageUnread(wanted))
    }

    // An address as it names its page, however it is written: without the place in the page ("#History"), its last
    // "/", its case, or its letters written as codes ("T%C3%BAnel" is "Túnel").
    private fun samePage(address: String): String = percentDecoded(
        target = WebAddress.withoutFragment(address)
    ).trimEnd('/').lowercase()

    private fun folderOf(name: String): RelativePath = oneOf(
        name.trim().trim('/'),
        NamedFolders.of(name, folders)
    ) ?: throw ProblemFound(ActionProblem.UnknownFolder(name))

    // The one note or folder of [named] a bare name says. Several say none of them, as the first would be a guess:
    // the call is refused with their paths, so the whole path of the one meant is written or the person is asked.
    private fun oneOf(name: String, named: Collection<RelativePath>): RelativePath? {
        if (named.size < 2) return named.singleOrNull()

        val shared = ActionProblem.SharedName(
            name,
            named.map { it.bare() }
        )

        throw ProblemFound(shared)
    }

    /** Where a move or a new note goes: a folder of the vault, by its path or name, or a new one it makes. */
    private fun movedTo(name: String): RelativePath = runCatching { folderOf(name) }
        .getOrElse {
            val isShared = (it as? ProblemFound)?.problem is ActionProblem.SharedName
            if (isShared) throw it
            newFolder(name)
        }

    /** A folder a step creates: an existing one is fine, and later steps may use it. */
    private fun newFolder(name: String): RelativePath {
        val wanted = name.trim().trim('/')

        // "..", "." or a hidden name ("../x", ".obsidian") is no folder of the vault a request may make.
        val isRefused =
            wanted.isEmpty() ||
                !RelativePath(wanted).isInside ||
                RelativePath(wanted).isHidden

        if (isRefused) throw ProblemFound(ActionProblem.UnknownFolder(name))

        val existing = folders.firstOrNull { nameKeyOf(it.value) == nameKeyOf(wanted) }
        if (existing != null) return existing

        // "Recipes/Desserts" lands in the vault's Recipes, as the person sees it, whatever its case; the folder made is
        // named in lowercase, as every folder Notekea makes.
        val parent = wanted.substringBeforeLast('/', "")

        val base = if (parent.isEmpty()) RelativePath.ROOT else folderOf(parent)
        val created = base.child(wanted.substringAfterLast('/').lowercase())

        // Its parent may be named by its last names: "Projects/Web" is in the vault as Work/Projects/Web.
        val there = folders.firstOrNull { nameKeyOf(it.value) == nameKeyOf(created.value) }
        if (there != null) return there

        folders += created.ancestors + created

        return created
    }

    /**
     * The note a new-note step makes, so a later step may name it: "create Budget, status todo"; of notes from a text,
     * their index, the folder's own note ("the notes of this text, with their study cards").
     */
    private fun created(step: PlannedStep, folder: RelativePath?) {
        when (step.kind) {
            ActionKind.CREATE_NOTE -> written(step, folder)
            ActionKind.NOTES_FROM_TEXT -> folder?.let { paths += NoteFileName.indexIn(it) }
            else -> Unit
        }
    }

    // Registered under the file's name the writer gives it, not the raw title: "Ideas?" is written `Ideas.md`.
    private fun written(step: PlannedStep, folder: RelativePath?) {
        val title = step[ActionField.TITLE] ?: return
        paths += NoteFileName.pathIn(title, folder)
    }

    // A note moved or renamed is at its new path for the later steps: a tag after a move was written nowhere.
    private fun moved(targets: StepTargets) {
        val into = targets.target ?: return
        val from = targets.folder

        if (from != null) {
            rebased(
                from,
                into.child(from.name)
            )

            return
        }

        targets.notes.forEach {
            rebased(
                it,
                into.child(it.name)
            )
        }
    }

    private fun renamed(step: PlannedStep, targets: StepTargets) {
        val title = step[ActionField.TITLE]?.trim()
        val isRenamed = step.kind == ActionKind.RENAME && !title.isNullOrEmpty()
        if (!isRenamed) return

        val from = targets.folder ?: targets.notes.singleOrNull() ?: return
        val renamed = renamedOf(title.orEmpty(), targets)
        val name = if (from.isMarkdown) "$renamed${RelativePath.MARKDOWN_EXTENSION}" else renamed

        rebased(
            from,
            from.folder.child(name)
        )
    }

    /**
     * The name a rename to [title] gives [targets]' entry: a document keeps its extension when [title] leaves it out.
     */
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

    // [from], a note or a folder, and everything in it, now under [to].
    private fun rebased(from: RelativePath, to: RelativePath) {
        if (from.isRoot) return
        val moved = paths.map { it.rebased(from, to) }
        paths.clear()
        paths += moved
        folders += moved.flatMap { it.ancestors }
    }

    private class ProblemFound(val problem: ActionProblem) : RuntimeException()

    private companion object {
        const val MOST_CARDED = 10

        // A note is required in a call, so a model with none to name writes the open one its own way: only words tell.
        val THIS_NOTE = setOf("this note", "esta nota", "la nota abierta", "the open note", "current note")

        // A result's heading as the loop writes it: the tool, then in quotes what it was called with.
        val HEADED = Regex("^\\w+ \"(.+?)\"")

        // The fewest letters and digits of a name that says which page: fewer are in any address.
        const val SPECIFIC_NAME = 8
    }
}
