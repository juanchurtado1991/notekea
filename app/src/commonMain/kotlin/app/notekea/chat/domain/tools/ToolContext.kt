package app.notekea.chat.domain.tools

import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.FoundNotes
import app.notekea.chat.domain.actions.VaultNames
import app.notekea.chat.domain.answer.AnswerSource
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.model.WordsQuestion
import app.notekea.chat.domain.model.WordsReader
import app.notekea.chat.domain.skill.Skill
import app.notekea.chat.domain.sources.SearchPlace
import app.notekea.chat.domain.sources.SourceTrust
import app.notekea.chat.domain.tools.work.TurnWork
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.understand.Asked
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.nameKeyOf
import app.notekea.core.notes.domain.templates.TemplateSettings

/**
 * What one turn's tools work on. With a [scope] (the open note or its folder), the looking tools see only those notes,
 * the changing ones the whole vault. Nor do they see a namesake of the one note the task means ([TaskFrame.namesakes]).
 */
class ToolContext(
    val vaultPath: String,
    val notes: Collection<NoteEntry>,
    val task: TurnTask,
    val openNote: RelativePath?,
    val today: CalendarDate? = null,
    // The country the web is searched in for a query, read when a search needs it.
    private val country: suspend (query: String) -> SearchPlace? = { null },
    val trust: SourceTrust = SourceTrust(emptyList(), emptyList()),
    val frame: TaskFrame? = null,
    val scope: Set<RelativePath>? = null,
    asksFirst: Boolean = false,
    // The vault's charts and the ones the last answer drew: a chart is a file of the vault, never among its notes.
    val charts: Set<RelativePath> = emptySet(),
    // The skill the router chose for the turn, if one.
    val skill: Skill? = null,
    // The notes the chat's last answer wrote, changed or cited ([TurnNotes]): what "that note" may mean.
    val lastNotes: List<String> = emptyList(),
    // The properties the chat's last answer set: a follow-up's "also" carries on their values.
    val lastProperties: List<String> = emptyList(),
    // The folder Settings → Chat memory says new notes go in, if the person set one.
    val newNotes: String? = null,
    // The lines the chat's memory holds: a fact it has is not remembered again.
    val remembered: List<MemoryLine> = emptyList(),
    // The work the router sent the turn to: organizing changes notes that are there.
    val routed: WorkKind? = null,
    // The chat's last answer as the model was given it: text appended from it cites its pages ([AnswerCited]).
    val lastAnswer: String? = null,
    // What the person wrote in the messages of the chat before the request's.
    val said: List<String> = emptyList(),
    // The changes the card still waiting holds, which the turn's own replaces.
    val waiting: List<ActionStep> = emptyList(),
    // What the request asks for, when it could be read (`RequestReader`).
    val reading: Asked? = null,
    // Reads which of its words say one thing, asked by the rule that needs it.
    private val words: WordsReader? = null,
    // The vault's own folder of templates, as its settings say; blank when it has none.
    private val templates: String = TemplateSettings.DEFAULT_FOLDER
) {
    private val namesakes: Set<RelativePath> = frame?.namesakes.orEmpty()

    /** The notes the looking tools see: the [scope]'s, or the whole vault's, without the meant note's namesakes. */
    val looked: Collection<NoteEntry> = if (scope == null && namesakes.isEmpty()) {
        notes
    } else {
        notes.filter { isLooked(it.file.path) }
    }

    /** Those of [looked] written in Markdown: no document. */
    val lookedNotes: List<NoteEntry> get() = looked.filter { it.file.path.isMarkdown }

    val reads = TurnReads()
    val work = TurnWork()
    val web = TurnWeb(asksFirst)

    /** The tables the turn's finding calls made, in order: shown under its answer, each row opening its note. */
    val tables = mutableListOf<FoundNotes>()

    /** The passages the turn's searches gave the model: an answer's sources, with the notes it read. */
    val passages = mutableListOf<AnswerSource>()

    /**
     * What proves a value beside the request: what the person wrote before, the memory, and the notes and pages read.
     * Never what the chat said or did, in an answer or in a tool's reply: a value it made up would prove itself.
     */
    val known: List<String> get() = own + web.pagesRead.map { it.text }

    /** Those of them that are the person's own: all but the pages. */
    val own: List<String>
        get() = said +
            remembered.map { it.text } +
            reads.texts +
            passages.map { it.text }

    private val names = VaultNames(notes, openNote)

    /** Where the web is searched for [query], as it, the request or the memory names it; null when none does. */
    suspend fun country(query: String): SearchPlace? = country.invoke(query)

    /**
     * The words of [text], the request when none is given, that answer [question]'s first field: "" when none of them
     * do, null when they could not be read.
     */
    suspend fun wordsFor(
        question: WordsQuestion,
        text: String = task.words
    ): String? = fieldsFor(question, text)?.values?.first()

    /** Like [wordsFor], for every field of [question] by its name. */
    suspend fun fieldsFor(
        question: WordsQuestion,
        text: String = task.words
    ): Map<String, String?>? = words?.of(question, text)

    /** The note [name] names (its name, its path, "this note"); null when the vault has none. */
    fun noteNamed(name: String): RelativePath? = runCatching {
        names.noteOf(name)
    }.getOrNull()

    /** Whether [path], a note or a folder, is in the vault's folder of templates, or is that folder. */
    fun isTemplate(path: RelativePath): Boolean {
        val folder = RelativePath(templates.trim('/'))
        return !folder.isRoot && path.isWithinNamed(folder)
    }

    /** The note [name] names when it is one the looking tools see ([looked]); null otherwise. */
    fun lookedNamed(name: String): RelativePath? = noteNamed(name)?.takeIf { isLooked(it) }

    /** What a looking tool says of [name] when [lookedNamed] gives no note. */
    fun unseenOf(name: String): String {
        val path = noteNamed(name)
        val meant = frame?.meant

        return when {
            path == null || isLooked(path) -> NO_NOTE
            path in namesakes && meant != null -> "not the note the task means, ${meant.bare()}; work from that one."
            else -> OUTSIDE
        }
    }

    /** The notes that share the bare name [name], by their paths: more than one is a name the person must settle. */
    fun sharing(name: String): List<String> {
        val bare = nameKeyOf(name.trim().removeSuffix(RelativePath.MARKDOWN_EXTENSION))

        if ('/' in bare) return emptyList()

        return notes
            .map { it.file.path }
            .filter {
                it.isMarkdown && nameKeyOf(it.nameWithoutExtension) == bare
            }.map { it.bare() }
            .takeIf { it.size > 1 }
            .orEmpty()
    }

    /** The vault's path of the note [name] names, without its extension; null when no note has that name. */
    fun pathOf(name: String): String? = noteNamed(name)?.bare()

    /** [name] as a step's line shows it: the note's path, or as written when no note has that name. */
    fun shownName(name: String): String = pathOf(name) ?: name

    private fun isLooked(path: RelativePath): Boolean = (scope == null || path in scope) && path !in namesakes

    private companion object {
        const val NO_NOTE = "no note of that name."
        const val OUTSIDE = "not in the note or the folder this question is asked of; answer from those only."
    }
}
