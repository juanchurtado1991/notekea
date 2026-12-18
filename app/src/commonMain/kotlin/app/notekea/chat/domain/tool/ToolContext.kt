package app.notekea.chat.domain.tool

import app.notekea.chat.domain.answer.AnswerSource
import app.notekea.chat.domain.loop.frame.TaskFrame
import app.notekea.chat.domain.loop.route.Asked
import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.FoundNotes
import app.notekea.chat.domain.plan.PastedText
import app.notekea.chat.domain.plan.VaultNames
import app.notekea.chat.domain.skill.Skill
import app.notekea.chat.domain.tool.words.WordsQuestion
import app.notekea.chat.domain.tool.words.WordsReader
import app.notekea.chat.domain.tool.work.TurnWork
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.templates.TemplateSettings
import app.notekea.core.web.domain.SourceTrust

/**
 * What one turn's tools work on: the vault, its [notes], the [task], what it read, found and works on. A question of
 * the open note or its folder has those notes as its [scope]: the looking tools see only them ([looked]), the changing
 * ones the whole vault ("move this note to Archive"). The web's country and trust, and the [frame], are said apart.
 */
class ToolContext(
    val vaultPath: String,
    val notes: Collection<NoteEntry>,
    val task: String,
    val openNote: RelativePath?,
    val today: CalendarDate? = null,
    val country: String? = null,
    val trust: SourceTrust = SourceTrust(sources = emptyList(), memory = emptyList()),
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
    val remembered: List<String> = emptyList(),
    // The work the router sent the turn to: organizing changes notes that are there.
    val routed: WorkKind? = null,
    // The chat's last answer as the model was given it: text appended from it cites its pages ([AnswerCited]).
    val lastAnswer: String? = null,
    // The kinds of change the card still waiting holds, which the turn's own replaces.
    val waiting: Set<ActionKind> = emptySet(),
    // What the request asks for, when it could be read (`RequestReader`).
    val reading: Asked? = null,
    // Reads which of its words say one thing, asked by the rule that needs it.
    private val words: WordsReader? = null,
    // The vault's own folder of templates, as its settings say; blank when it has none.
    private val templates: String = TemplateSettings.DEFAULT_FOLDER
) {
    /** The notes the looking tools see: the [scope]'s, or the whole vault's. */
    val looked: Collection<NoteEntry> = scope?.let { only ->
        notes.filter {
            it.file.path in only
        }
    }
        ?: notes

    val reads = TurnReads()
    val work = TurnWork()
    val web = TurnWeb(asksFirst = asksFirst)

    /** The tables the turn's finding calls made, in order: shown under its answer, each row opening its note. */
    val tables = mutableListOf<FoundNotes>()

    /** The passages the turn's searches gave the model: an answer's sources, with the notes it read. */
    val passages = mutableListOf<AnswerSource>()

    /** The passages each of the turn's searches showed, by its words: the same search run again shows the next. */
    val searched = mutableMapOf<String, MutableList<AnswerSource>>()

    private val names = VaultNames(notes = notes, openNote = openNote)

    /**
     * The words of [text], the request when none is given, that answer [question]'s first field: "" when none of them
     * do, null when nothing could read them.
     */
    suspend fun wordsFor(
        question: WordsQuestion,
        text: String = PastedText.wordsOf(request = task)
    ): String? = fieldsFor(question = question, text = text)?.values?.first()

    /** The same, of every field of [question] by its name. */
    suspend fun fieldsFor(
        question: WordsQuestion,
        text: String = PastedText.wordsOf(request = task)
    ): Map<String, String>? = words?.of(question = question, text = text)

    /** The note [name] names (its name, its path, "this note"); null when the vault has none. */
    fun noteNamed(name: String): RelativePath? = runCatching {
        names.noteOf(name = name)
    }.getOrNull()

    /** Whether [path], a note or a folder, is in the vault's folder of templates, or is that folder. */
    fun isTemplate(path: RelativePath): Boolean {
        val folder = templates.trim('/')
        val isSet = folder.isNotEmpty()
        return isSet && "${path.value}/".startsWith(prefix = "$folder/", ignoreCase = true)
    }

    /**
     * The notes the looking tools see tagged [tag], templates left out: a template carries the tag of the notes made
     * from it and is none of them (Templates/Meeting summed up among the meetings, suite3 25, 2026-12-18).
     */
    fun tagged(tag: String): List<NoteEntry> = looked.filter { note ->
        val path = note.file.path
        val isWritten = path.isMarkdown && !isTemplate(path = path)
        isWritten && note.hasTag(tag = tag)
    }

    /** The note [name] names when it is one the looking tools see ([looked]); null otherwise. */
    fun lookedNamed(name: String): RelativePath? = noteNamed(name = name)?.takeIf {
        scope == null || it in scope
    }

    /** The notes that share the bare name [name], by their paths: more than one is a name the person must settle. */
    fun sharing(name: String): List<String> {
        val bare = name.trim().removeSuffix(suffix = RelativePath.MARKDOWN_EXTENSION).lowercase()

        if ('/' in bare) return emptyList()

        return notes
            .map { it.file.path }
            .filter {
                it.isMarkdown && it.nameWithoutExtension.lowercase() == bare
            }
            .map { it.bare() }
            .takeIf { it.size > 1 }
            .orEmpty()
    }

    /** The vault's path of the note [name] names, without its extension; null when no note has that name. */
    fun pathOf(name: String): String? = noteNamed(name = name)?.bare()
}
