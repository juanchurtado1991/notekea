package app.notekea.chat.domain.actions

import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.writing.ReadPage
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.ChartFile
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.percentDecoded

/**
 * The vault's notes and folders by the names a person gives them: a note by its name without `.md` (or its path),
 * ignoring case, "this note" the [openNote]; a folder by its path or its last name; a page by its address, among the
 * [pages] the turn read. Folders a plan creates count for its later steps, so "create Archive and move Retro" checks.
 */
internal class VaultNames(
    private val notes: Collection<NoteEntry>,
    private val openNote: RelativePath?,
    private val pages: List<ReadPage> = emptyList(),
    private val charts: Collection<RelativePath> = emptyList()
) {
    private val paths = notes.map { it.file.path }.toMutableList()
    private val folders = paths.flatMap { ancestorsOf(path = it) }.toMutableSet()

    fun targetsOf(step: PlannedStep): Outcome<StepTargets, ActionProblem> = try {
        Outcome.Success(value = resolve(step = step))
    } catch (problem: ProblemFound) {
        Outcome.Failure(error = problem.problem)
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
                folder = folderName?.let { movedTo(name = it) } ?: openNote?.parent?.takeIf {
                    kind == ActionKind.CREATE_NOTE && !it.isRoot
                },
                template = step[ActionField.TEMPLATE]?.let { noteOf(name = it) }
            ).also { created(step = step, folder = it.folder) }

            ActionKind.CREATE_FOLDER -> StepTargets(folder = newFolder(name = folderName.orEmpty()))

            ActionKind.WRITE_FROM_NOTES -> writtenFrom(step = step, folderName = folderName)

            ActionKind.APPEND_TEXT, ActionKind.ADD_TASK -> StepTargets(
                notes = listOfNotNull(named?.let { noteOf(name = it) })
            )

            // One note, the one named or open, of Markdown: a document's text is no note to write again.
            ActionKind.REWRITE_NOTE -> StepTargets(notes = listOf(rewritten(name = named)))

            ActionKind.LINK_NOTES -> linked(
                note = named.orEmpty(),
                target = step[ActionField.TARGET].orEmpty()
            )

            ActionKind.MOVE -> StepTargets(
                notes = selected(step = step, isOpenByDefault = true),
                folder = folderName?.let { folderOf(name = it) },
                target = movedTo(name = step[ActionField.TARGET].orEmpty())
            ).also { moved(targets = it) }

            ActionKind.RENAME, ActionKind.BOOKMARK, ActionKind.TRASH -> StepTargets(
                notes = notesUnlessFolder(step = step, folderName = folderName),
                folder = folderName?.let { folderOf(name = it) }
            ).also { renamed(step = step, targets = it) }

            ActionKind.SHOW_TASKS -> StepTargets(folder = folderName?.let { folderOf(name = it) })

            // A folder's cards are its notes' cards, written into each; a document in it has no line to hold them.
            ActionKind.MAKE_CARDS -> StepTargets(
                notes = carded(step = step, folderName = folderName)
            )

            // The chat's memory is one note, whatever note is open.
            ActionKind.REMEMBER, ActionKind.FORGET -> StepTargets(notes = listOf(VaultGuide.MEMORY))

            else -> StepTargets(
                notes = selected(step = step, isOpenByDefault = kind.isWriting)
            )
        }
    }

    private fun rewritten(name: String?): RelativePath {
        val path = name?.let { noteOf(name = it) } ?: openNote

        val missing = ActionProblem.Missing(
            kind = ActionKind.REWRITE_NOTE,
            field = ActionField.NOTE
        )

        if (path == null) throw ProblemFound(problem = missing)
        val notNote = ActionProblem.UnknownNote(name = path.nameWithoutExtension)
        if (!path.isMarkdown) throw ProblemFound(problem = notNote)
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
        val problem = ActionProblem.TooManyNotes(count = notes.size, most = MOST_CARDED)
        throw ProblemFound(problem = problem)
    }

    /** A note written from notes, registered where the writer puts it: the folder asked for, else beside them. */
    private fun writtenFrom(step: PlannedStep, folderName: String?): StepTargets {
        // A source written as a web address is the page the turn read there; any other is a note of the vault.
        val (addresses, written) = step
            .notes
            .map { shownOf(source = it) }
            .partition { ReadPage.isAddress(source = it) }

        val read = addresses.map { pageAt(address = it) }

        // A new note is not written from itself: a small model names the note it creates as its only source, and
        // then the open note is no source by default either.
        val names = written.filterNot { isItself(name = it, step = step) }
        val isAllNamed = names.size == written.size

        // The folder asked for is where the note goes, not what it is written from: its notes are no source (a note
        // on the RTX 50 launch put in Tech was written from Tech's phone and workstation notes).
        val targets = StepTargets(
            notes = selected(
                step = step.copy(
                    notes = names,
                    fields = step.fields - ActionField.FOLDER
                ),
                isOpenByDefault = read.isEmpty() && isAllNamed
            ),
            pages = read,
            folder = folderName?.let { folderOf(name = it) }
        )

        written(
            step = step,
            folder = targets.folder ?: ActionStep.besideOf(notes = targets.notes)
        )

        return targets
    }

    // A source as a small model names it from what the turn showed: under its result's heading (read "No-Till
    // Notes" (33 words)), what the heading names; and where that is no note of the vault nor an address, the one
    // page read whose address holds it or whose title begins with it ("10-Compositores-de-Pasillo", "Pasillo
    // ecuatoriano - Wikipedia"), by its address. The E2B's research of 2026-12-03: nine turns named sources so.
    private fun shownOf(source: String): String {
        if (isNote(name = source)) return source

        val named = HEADED
            .find(input = source)
            ?.groupValues
            ?.get(index = 1)
            ?: source

        val key = keyOf(text = named)

        val isSettled =
            isNote(name = named) ||
                ReadPage.isAddress(source = named) ||
                key.length < SPECIFIC_NAME

        if (isSettled) return named

        val page = pages.singleOrNull {
            val isInAddress = key in keyOf(text = it.address)
            val isTitle = keyOf(text = it.title).startsWith(prefix = key)
            isInAddress || isTitle
        }

        return page?.address ?: named
    }

    private fun isNote(name: String): Boolean = runCatching { noteOf(name = name) }.isSuccess

    // Whether [name] is the note [step] writes, by its title alone or with its folder, and no note of the vault.
    private fun isItself(name: String, step: PlannedStep): Boolean {
        val title = step[ActionField.TITLE].orEmpty()

        val named = name
            .trim()
            .removeSuffix(suffix = MARKDOWN)
            .substringAfterLast(delimiter = '/')

        val isTitled = title.isNotEmpty() && named.equals(other = title, ignoreCase = true)

        return isTitled && !isNote(name = name)
    }

    /** The step's notes, unless it names a folder, which it then acts on whole. */
    private fun notesUnlessFolder(
        step: PlannedStep,
        folderName: String?
    ): List<RelativePath> = folderName?.let { emptyList() } ?: selected(
        step = step,
        isOpenByDefault = true
    )

    /** The notes a step acts on: those named, a folder's or a tag's, or the open one when it names none. */

    private fun selected(step: PlannedStep, isOpenByDefault: Boolean): List<RelativePath> {
        val named = (listOfNotNull(step[ActionField.NOTE]) + step.notes).map { noteOf(name = it) }
        val folder = step[ActionField.FOLDER]?.let { folderOf(name = it) }

        val inFolder = folder?.let { found ->
            paths.filter { it.isWithin(folder = found) }
        }.orEmpty()

        val tagged = step[ActionField.TAG]
            ?.takeIf { step.kind != ActionKind.ADD_TAG }
            ?.let { tag ->
                val wanted = CheckPlanUseCase.tagOf(written = tag)

                notes.filter { note ->
                    note.metadata.tags.any { it.equals(other = wanted, ignoreCase = true) }
                }.map { it.file.path }
            }
            .orEmpty()

        val all = (named + inFolder + tagged).distinct()
        if (all.isNotEmpty() || !isOpenByDefault) return all

        return listOfNotNull(openNote)
    }

    // A link from a note to a note or one of the vault's charts ("conéctalo con el gráfico", the developer's use of
    // 2026-12-10: the chart was not found, as the chat knew only notes). A chart holds no link: one named as the
    // note that gets it is put in the other, the note.
    private fun linked(note: String, target: String): StepTargets {
        val chart = namedOf(name = note).takeIf { it.isChart }

        return if (chart != null) {
            StepTargets(notes = listOf(noteOf(name = target)), target = chart)
        } else {
            StepTargets(notes = listOf(noteOf(name = note)), target = namedOf(name = target))
        }
    }

    // The chart or note [name] names. A note of the name comes before a chart whose name only holds it: "Qwen" is
    // the note Qwen, not the chart "Ecosistema Qwen y Study Cards".
    private fun namedOf(name: String): RelativePath {
        val chart = chartOf(name = name, isWhole = true)
        if (chart != null) return chart
        val note = runCatching { noteOf(name = name) }
        return note.getOrNull() ?: chartOf(name = name) ?: note.getOrThrow()
    }

    // The vault's chart [name] names, by its path or name; unless [isWhole], also by a part of its name in whole
    // words when one chart's alone holds it: the E4B wrote "Ecosistema Qwen" for "Ecosistema Qwen y Study Cards",
    // and the 12B at 3 bits split it at its "y" into two links, the second "Study Cards" (the feedback suite).
    private fun chartOf(name: String, isWhole: Boolean = false): RelativePath? {
        val wanted = name
            .trim()
            .removeSurrounding(prefix = "[[", suffix = "]]")
            .removeSuffix(ChartFile.EXTENSION)
            .lowercase()

        if (wanted.isEmpty()) return null

        val named = charts.firstOrNull {
            val path = it.value.removeSuffix(suffix = ChartFile.EXTENSION).lowercase()
            val bare = it.name.removeSuffix(suffix = ChartFile.EXTENSION).lowercase()
            path == wanted || bare == wanted
        }

        if (named != null || isWhole) return named

        return charts
            .filter {
                val bare = it.name.removeSuffix(suffix = ChartFile.EXTENSION).lowercase()
                " $wanted " in " $bare "
            }
            .singleOrNull()
    }

    fun noteOf(name: String): RelativePath {
        val wanted = name
            .trim()
            .removeSuffix(suffix = MARKDOWN)
            .removeSurrounding(prefix = "[[", suffix = "]]")

        val isOpen = wanted.lowercase() in THIS_NOTE
        if (isOpen) return openNote ?: throw ProblemFound(ActionProblem.UnknownNote(name = name))

        val named = paths.filter { it.nameWithoutExtension.equals(wanted, ignoreCase = true) }

        return paths.firstOrNull { it.bare().equals(wanted, ignoreCase = true) }
            ?: oneOf(name = wanted, named = named)
            ?: alikeOf(wanted = wanted)
            ?: throw ProblemFound(problem = ActionProblem.UnknownNote(name = name))
    }

    // The one note whose path, or else whose name, has the same letters and digits: a model splits a name's word
    // ("Payout s v2" for "Payouts v2") and cannot write it otherwise. Two such notes are none.
    private fun alikeOf(wanted: String): RelativePath? {
        val key = keyOf(text = wanted)
        if (key.isEmpty()) return null

        return paths
            .filter {
                keyOf(text = it.bare()) == key
            }
            .ifEmpty {
                paths.filter {
                    keyOf(text = it.nameWithoutExtension) == key
                }
            }
            .singleOrNull()
    }

    private fun keyOf(text: String): String = text.lowercase().filter { it.isLetterOrDigit() }

    // The page read at [address], written whole or as a link; one the turn did not read is refused, so nothing is
    // written from an address alone.
    private fun pageAt(address: String): ReadPage {
        val wanted = UrlsNamed.writtenIn(text = address).first()

        return pages.firstOrNull {
            samePage(address = it.address) == samePage(address = wanted)
        } ?: throw ProblemFound(problem = ActionProblem.PageUnread(url = wanted))
    }

    // An address as it names its page, however it is written: without the place in the page ("#History"), its last
    // "/", its case, or its letters written as codes ("T%C3%BAnel" is "Túnel").
    private fun samePage(address: String): String = percentDecoded(
        target = address.substringBefore(delimiter = '#')
    ).trimEnd('/').lowercase()

    private fun folderOf(name: String): RelativePath {
        val wanted = name.trim().trim('/')

        val named = folders.filter { it.name.equals(wanted, ignoreCase = true) }

        return folders.firstOrNull { it.value.equals(wanted, ignoreCase = true) }
            ?: oneOf(name = wanted, named = named)
            ?: throw ProblemFound(problem = ActionProblem.UnknownFolder(name = name))
    }

    // The one note or folder of [named] a bare name says. Several say none of them, as the first would be a guess:
    // the call is refused with their paths, so the whole path of the one meant is written or the person is asked.
    private fun oneOf(name: String, named: Collection<RelativePath>): RelativePath? {
        if (named.size < 2) return named.singleOrNull()

        val shared = ActionProblem.SharedName(
            name = name,
            paths = named.map { it.bare() }
        )

        throw ProblemFound(problem = shared)
    }

    /** Where a move or a new note goes: a folder of the vault, by its path or name, or a new one it makes. */
    private fun movedTo(name: String): RelativePath = runCatching { folderOf(name = name) }
        .getOrElse {
            val isShared = (it as? ProblemFound)?.problem is ActionProblem.SharedName
            if (isShared) throw it
            newFolder(name = name)
        }

    /** A folder a step creates: an existing one is fine, and later steps may use it. */
    private fun newFolder(name: String): RelativePath {
        val wanted = name.trim().trim('/')

        // "..", "." or a hidden name ("../x", ".obsidian") is no folder of the vault a request may make.
        val isRefused =
            wanted.isEmpty() ||
                !RelativePath(value = wanted).isInside ||
                wanted.split('/').any { it.startsWith(prefix = ".") }

        if (isRefused) throw ProblemFound(problem = ActionProblem.UnknownFolder(name = name))

        val existing = folders.firstOrNull { it.value.equals(wanted, ignoreCase = true) }
        if (existing != null) return existing

        // "Recipes/Desserts" lands in the vault's Recipes, as the person sees it, whatever its case; the folder made is
        // named in lowercase, as every folder Notekea makes (the developer's choice of 2026-12-14).
        val parent = wanted.substringBeforeLast(delimiter = '/', missingDelimiterValue = "")

        val base = if (parent.isEmpty()) RelativePath.ROOT else folderOf(name = parent)
        val created = base.child(name = wanted.substringAfterLast(delimiter = '/').lowercase())

        folders += ancestorsOf(path = created.child(name = "x")) + created

        return created
    }

    /**
     * The note a new-note step makes, so a later step may name it: "create Budget, status todo"; of notes from a text,
     * their index, the folder's own note ("the notes of this text, with their study cards").
     */
    private fun created(step: PlannedStep, folder: RelativePath?) {
        when (step.kind) {
            ActionKind.CREATE_NOTE -> written(step = step, folder = folder)
            ActionKind.NOTES_FROM_TEXT -> folder?.let { indexed(folder = it) }
            else -> Unit
        }
    }

    // Registered under the file's name the writer gives it, not the raw title: "Ideas?" is written `Ideas.md`.
    private fun written(step: PlannedStep, folder: RelativePath?) {
        val title = step[ActionField.TITLE] ?: return
        val name = NoteFileName.of(title = title) + MARKDOWN
        paths += (folder ?: RelativePath.ROOT).child(name = name)
    }

    private fun indexed(folder: RelativePath) {
        paths += folder.child(name = folder.name + MARKDOWN)
    }

    // A note moved or renamed is at its new path for the later steps: a tag after a move was written nowhere.
    private fun moved(targets: StepTargets) {
        val into = targets.target ?: return
        val from = targets.folder

        if (from != null) {
            rebased(
                from = from,
                to = into.child(name = from.name)
            )

            return
        }

        targets.notes.forEach {
            rebased(
                from = it,
                to = into.child(name = it.name)
            )
        }
    }

    private fun renamed(step: PlannedStep, targets: StepTargets) {
        val title = step[ActionField.TITLE]?.trim()
        val isRenamed = step.kind == ActionKind.RENAME && !title.isNullOrEmpty()
        if (!isRenamed) return

        val from = targets.folder ?: targets.notes.singleOrNull() ?: return
        val renamed = NoteFileName.renamed(title = title.orEmpty())
        val name = if (from.isMarkdown) "$renamed$MARKDOWN" else renamed

        rebased(
            from = from,
            to = (from.parent ?: RelativePath.ROOT).child(name = name)
        )
    }

    // [from], a note or a folder, and everything in it, now under [to].
    private fun rebased(from: RelativePath, to: RelativePath) {
        if (from.isRoot) return
        val moved = paths.map { it.rebased(from = from, to = to) }
        paths.clear()
        paths += moved
        folders += moved.flatMap { ancestorsOf(path = it) }
    }

    private fun ancestorsOf(path: RelativePath): List<RelativePath> =
        generateSequence(path.parent) { it.parent }.filterNot { it.isRoot }.toList()

    private class ProblemFound(val problem: ActionProblem) : RuntimeException()

    private companion object {
        const val MARKDOWN = ".md"
        const val MOST_CARDED = 10
        val THIS_NOTE =
            setOf("this note", "esta nota", "la nota abierta", "the open note", "current note")

        // A result's heading as the loop writes it: the tool, then in quotes what it was called with.
        val HEADED = Regex(pattern = "^\\w+ \"(.+?)\"")

        // The fewest letters and digits of a name that says which page: fewer are in any address.
        const val SPECIFIC_NAME = 8
    }
}
