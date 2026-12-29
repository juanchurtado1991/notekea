package app.notekea.shell.data.chat

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.FoundNotes
import app.notekea.chat.domain.actions.FoundRow
import app.notekea.chat.domain.actions.NearbyNotes
import app.notekea.chat.domain.actions.TaskMatch
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.LocalCalendar
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteScanner
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultSettingsReader
import app.notekea.core.notes.domain.frontmatter.AddTagUseCase
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.domain.frontmatter.SetPropertyUseCase
import app.notekea.core.notes.domain.links.BrokenLinks
import app.notekea.core.notes.domain.links.LinkFinder
import app.notekea.core.notes.domain.links.NoteRewrite
import app.notekea.core.notes.domain.links.RewriteProblem
import app.notekea.core.notes.domain.nameKeyOf
import app.notekea.core.notes.domain.tasks.NoteTask
import app.notekea.query.domain.BuildQueryCatalogUseCase
import app.notekea.query.domain.QueryCondition
import app.notekea.query.domain.QueryFilter
import app.notekea.query.domain.QueryTranslation
import app.notekea.query.domain.QueryYaml
import app.notekea.query.domain.RunQueryUseCase
import app.notekea.query.domain.TranslateQueryUseCase
import app.notekea.query.domain.VaultQuery
import app.notekea.tasks.domain.ListTasksUseCase
import app.notekea.tasks.domain.SetTaskDoneUseCase
import app.notekea.tasks.domain.TaskGrouping
import app.notekea.tasks.domain.TaskRow
import app.notekea.tasks.domain.TaskView
import app.notekea.tasks.domain.TaskWhen
import kotlin.time.Clock

/**
 * What the chat's actions find, and the writes that go through the features' own use cases: notes by property query,
 * tasks from the Tasks tab's list, untagged notes and broken links from the note cache, setting a property or tag,
 * checking a task.
 */
class VaultActionFinder(
    private val translateQuery: TranslateQueryUseCase,
    private val buildCatalog: BuildQueryCatalogUseCase,
    private val runQuery: RunQueryUseCase,
    private val queryYaml: QueryYaml,
    private val listTasks: ListTasksUseCase,
    private val setTaskDone: SetTaskDoneUseCase,
    private val setPropertyUseCase: SetPropertyUseCase,
    private val addTag: AddTagUseCase,
    private val noteTextCache: NoteTextCache,
    private val noteScanner: NoteScanner,
    private val vaultSettingsReader: VaultSettingsReader,
    private val localCalendar: LocalCalendar,
    private val clock: Clock,
    linkFinder: LinkFinder
) {
    private val brokenLinks = BrokenLinks(linkFinder)

    suspend fun find(
        vaultPath: String,
        step: ActionStep,
        notes: Collection<NoteEntry>
    ): Outcome<FoundNotes, ActionProblem> {
        return when (step.kind) {
            ActionKind.FIND_NOTES -> {
                query(
                    step.request ?: step.text.orEmpty(),
                    notes
                )
            }

            ActionKind.SHOW_TASKS -> {
                Outcome.Success(tasks(notes))
            }

            ActionKind.LIST_UNTAGGED -> {
                Outcome.Success(untagged(notes))
            }

            ActionKind.LIST_BROKEN_LINKS -> {
                Outcome.Success(
                    brokenLinks(vaultPath, notes)
                )
            }

            else -> {
                Outcome.Success(FoundNotes())
            }
        }
    }

    private suspend fun query(
        request: String,
        notes: Collection<NoteEntry>
    ): Outcome<FoundNotes, ActionProblem> {
        val catalog = buildCatalog(notes)

        val query = when (
            val translated = translateQuery(request, catalog, CalendarDate.today(localCalendar, clock).iso)
        ) {
            is QueryTranslation.Query -> {
                translated.query
            }

            is QueryTranslation.UnknownProperty -> {
                return Outcome.Failure(
                    ActionProblem.UnknownQuery(translated.property)
                )
            }

            // The model is shown the query that found nothing, and tries other words by itself.
            is QueryTranslation.UnknownTag -> {
                translated.query
            }

            is QueryTranslation.UnknownFolder,
            QueryTranslation.NoModel,
            QueryTranslation.Failed -> {
                return Outcome.Failure(ActionProblem.UnknownQuery(null))
            }
        }

        // No filter and no order chooses nothing: every note came back as if it matched ("projects with open
        // tasks", which no property says).
        if (query.filters.isEmpty() && query.sort == null) {
            return Outcome.Failure(ActionProblem.UnknownQuery(null))
        }

        val result = runQuery(query, notes)

        val nearby = if (result.rows.isEmpty()) nearbyOf(query, notes) else null

        return Outcome.Success(
            FoundNotes(
                result.columns,
                result.rows.map { row ->
                    FoundRow(
                        row.path,
                        row.cells.map { cellOf(it) }
                    )
                },
                queryYaml.write(query),
                nearby = nearby
            )
        )
    }

    // The notes the query's folder and tag filters choose; null when it has no such filter, as the whole vault's would
    // tell nothing. A filter by a property none of them has a value for tells none of them apart, so it is left out.
    private fun nearbyOf(query: VaultQuery, notes: Collection<NoteEntry>): NearbyNotes? {
        val scope = query.filters.filter { it.property.isEmpty() }
        if (scope.isEmpty()) return null

        val chosen = pathsOf(VaultQuery(scope), notes).toSet()
        if (chosen.isEmpty()) return null

        val lacking = query.filters.filter { filter ->
            val blank = QueryFilter(QueryCondition.IS_EMPTY, filter.property)

            filter !in scope &&
                filter.condition != QueryCondition.IS_EMPTY &&
                pathsOf(VaultQuery(scope + blank), notes).size == chosen.size
        }

        val rest = query.copy(filters = query.filters - lacking.toSet())

        return NearbyNotes(
            propertiesOf(notes.filter { it.file.path in chosen }),
            lacking.map { it.property }.distinct(),
            if (lacking.isEmpty()) emptyList() else pathsOf(rest, notes)
        )
    }

    private fun pathsOf(query: VaultQuery, notes: Collection<NoteEntry>): List<RelativePath> =
        runQuery(query, notes).rows.map { it.path }

    // Most written first.
    private fun propertiesOf(notes: Collection<NoteEntry>): List<String> = notes
        .flatMap { note ->
            note.metadata.properties.map { it.key }
        }.groupingBy { it }
        .eachCount()
        .entries
        .sortedByDescending { it.value }
        .map { it.key }
        .take(MOST_NEARBY)

    private fun tasks(notes: Collection<NoteEntry>): FoundNotes {
        val rows = listTasks(TaskView(TaskGrouping.DATE), notes, CalendarDate.today(localCalendar, clock))
            .groups
            .flatMap { it.rows }

        return FoundNotes(
            isTasks = true,
            rows = rows.map {
                FoundRow(
                    it.path,
                    listOf(it.task.text),
                    it.task.stateIndex,
                    date = it.task.date,
                    due = it.due.name
                        .lowercase()
                        .replace('_', ' ')
                )
            }
        )
    }

    private fun untagged(notes: Collection<NoteEntry>): FoundNotes = FoundNotes(
        rows = notes
            .filter { it.allTags.isEmpty() }
            .sortedBy { nameKeyOf(it.file.path.value) }
            .map { FoundRow(it.file.path) }
    )

    // The links the suggestions offer to make a note for.
    private suspend fun brokenLinks(vaultPath: String, notes: Collection<NoteEntry>): FoundNotes {
        val broken = brokenLinks.of(
            notes,
            noteScanner
                .scan(vaultPath)
                .valueOrNull()
                ?.attachments
                .orEmpty()
                .map { it.path },
            noteTextCache.textsOf(vaultPath, notes),
            CalendarDate.today(localCalendar, clock),
            vaultSettingsReader.dailyNotesOrDefault(vaultPath),
            vaultSettingsReader.templates(vaultPath)?.folder
        )

        return FoundNotes(rows = broken.map { FoundRow(it.source, listOf(it.target)) })
    }

    /**
     * Sets the step's property or adds its tag, and returns what was written, null when the note already had the tag,
     * or why nothing was.
     */
    suspend fun setProperty(
        vaultPath: String,
        step: ActionStep,
        path: RelativePath
    ): Outcome<NoteRewrite?, RewriteProblem> {
        if (step.kind == ActionKind.ADD_TAG) {
            return addTag(
                vaultPath,
                path,
                step.tag.orEmpty()
            )
        }

        val property = NoteProperty(
            step.property.orEmpty(),
            valueOf(step.value.orEmpty())
        )

        return setPropertyUseCase.written(vaultPath, path, property)
    }

    /**
     * Checks the open task of [tasks] (the note's current ones) that the card's words mean ([TaskMatch]) and returns
     * what was written. Among several written the same the first is ticked, once the step says where they are: with no
     * section, its task was the only one of the note.
     */
    suspend fun completeTask(
        vaultPath: String,
        step: ActionStep,
        tasks: List<NoteTask>
    ): Outcome<NoteRewrite, ActionProblem> {
        val path = step.notes.firstOrNull()
        val unknown = Outcome.Failure(ActionProblem.UnknownTask(step.text.orEmpty()))

        val match = TaskMatch.of(
            tasks,
            step.text.orEmpty(),
            true
        )

        if (path == null || match !is TaskMatch.One) return unknown

        val copies = tasks.count { !it.isDone && it.text.trim() == match.task.text.trim() }
        if (step.section == null && copies > 1) return unknown

        val done = setTaskDone(
            vaultPath,
            TaskRow(path, match.task, TaskWhen.NO_DATE)
        )

        return done?.let { Outcome.Success(it) } ?: unknown
    }

    private fun valueOf(text: String): PropertyValue {
        val trimmed = text.trim()

        val date = CalendarDate.ofExactIso(trimmed)

        return when {
            trimmed.equals("true", true) -> PropertyValue.Checkbox(true)
            trimmed.equals("false", true) -> PropertyValue.Checkbox(false)
            PLAIN_NUMBER.matches(trimmed) -> PropertyValue.Number(trimmed)
            date != null -> PropertyValue.Date(date)
            else -> PropertyValue.Text(trimmed)
        }
    }

    private fun cellOf(property: NoteProperty?): String = property
        ?.value
        ?.texts
        .orEmpty()
        .joinToString()

    private companion object {
        const val MOST_NEARBY = 12

        // Written bare only as a plain decimal: "08001", "+34600111222", "1e5" or "NaN" stay text, as a YAML reader
        // drops the zero or the plus, or reads another number (A8).
        val PLAIN_NUMBER = Regex("-?(0|[1-9]\\d*)(\\.\\d+)?")
    }
}
