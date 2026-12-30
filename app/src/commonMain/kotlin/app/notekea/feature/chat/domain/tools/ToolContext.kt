package app.notekea.feature.chat.domain.tools

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.nameKeyOf
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.templates.TemplateSettings
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.FoundNotes
import app.notekea.feature.chat.domain.actions.VaultNames
import app.notekea.feature.chat.domain.answer.AnswerSource
import app.notekea.feature.chat.domain.frame.TaskFrame
import app.notekea.feature.chat.domain.model.WordsQuestion
import app.notekea.feature.chat.domain.model.WordsReader
import app.notekea.feature.chat.domain.skill.Skill
import app.notekea.feature.chat.domain.sources.SearchPlace
import app.notekea.feature.chat.domain.sources.SourceTrust
import app.notekea.feature.chat.domain.tools.app.DatePhrases
import app.notekea.feature.chat.domain.tools.work.TurnWork
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.domain.understand.Asked
import app.notekea.feature.chat.domain.understand.WorkKind

class ToolContext(
    val vaultPath: String,
    val notes: Collection<NoteEntry>,
    val task: TurnTask,
    val openNote: RelativePath?,
    val today: CalendarDate? = null,
    private val country: suspend (query: String) -> SearchPlace? = { null },
    val trust: SourceTrust = SourceTrust(emptyList(), emptyList()),
    val frame: TaskFrame? = null,
    val scope: Set<RelativePath>? = null,
    asksFirst: Boolean = false,
    val charts: Set<RelativePath> = emptySet(),
    val skill: Skill? = null,
    val lastNotes: List<String> = emptyList(),
    val lastProperties: List<String> = emptyList(),
    val newNotes: String? = null,
    val remembered: List<MemoryLine> = emptyList(),
    val routed: WorkKind? = null,
    val lastAnswer: String? = null,
    val said: List<String> = emptyList(),
    val waiting: List<ActionStep> = emptyList(),
    val reading: Asked? = null,
    private val words: WordsReader? = null,
    private val templates: String = TemplateSettings.DEFAULT_FOLDER
) {
    private val namesakes: Set<RelativePath> = frame?.namesakes.orEmpty()

    val looked: Collection<NoteEntry> = if (scope == null && namesakes.isEmpty()) {
        notes
    } else {
        notes.filter { isLooked(it.file.path) }
    }

    val lookedNotes: List<NoteEntry> get() = looked.filter { it.file.path.isMarkdown }

    val reads = TurnReads()
    val work = TurnWork()
    val web = TurnWeb(asksFirst)

    val tables = mutableListOf<FoundNotes>()

    /** The notes of each list told by the code, as those of a tag or of a value, with none that had to be read. */
    val listed = mutableListOf<Set<RelativePath>>()

    val passages = mutableListOf<AnswerSource>()

    /** Never anything the chat said or did: a value it made up would prove itself. */
    val known: List<String> get() = own + web.pagesRead.map { it.text }

    val own: List<String>
        get() = said +
            remembered.map { it.text } +
            reads.texts +
            passages.map { it.text }

    internal val phrases: DatePhrases get() = DatePhrases.spokenIn(task.spoken)

    private val names = VaultNames(notes, openNote)

    suspend fun country(query: String): SearchPlace? = country.invoke(query)

    /** "" when none of the words say it; null when they could not be read. */
    suspend fun wordsFor(
        question: WordsQuestion,
        text: String = task.words
    ): String? = fieldsFor(question, text)?.values?.first()

    suspend fun fieldsFor(
        question: WordsQuestion,
        text: String = task.words
    ): Map<String, String?>? = words?.of(question, text)

    fun noteNamed(name: String): RelativePath? = runCatching {
        names.noteOf(name)
    }.getOrNull()

    fun isTemplate(path: RelativePath): Boolean {
        val folder = RelativePath(templates.trim('/'))
        return !folder.isRoot && path.isWithinNamed(folder)
    }

    fun lookedNamed(name: String): RelativePath? = noteNamed(name)?.takeIf { isLooked(it) }

    fun unseenOf(name: String): String {
        val path = noteNamed(name)
        val meant = frame?.meant

        return when {
            path == null || isLooked(path) -> NO_NOTE
            path in namesakes && meant != null -> "not the note the task means, ${meant.bare()}; work from that one."
            else -> OUTSIDE
        }
    }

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

    fun pathOf(name: String): String? = noteNamed(name)?.bare()

    fun shownName(name: String): String = pathOf(name) ?: name

    private fun isLooked(path: RelativePath): Boolean = (scope == null || path in scope) && path !in namesakes

    private companion object {
        const val NO_NOTE = "no note of that name."
        const val OUTSIDE = "not in the note or the folder this question is asked of; answer from those only."
    }
}
