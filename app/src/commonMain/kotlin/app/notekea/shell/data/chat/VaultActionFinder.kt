package app.notekea.shell.data.chat

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.FoundNotes
import app.notekea.chat.domain.actions.FoundRow
import app.notekea.chat.domain.actions.TaskMatch
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.LocalCalendar
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.AddTagUseCase
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.domain.frontmatter.SetPropertyUseCase
import app.notekea.core.notes.domain.links.LinkFinder
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.links.NoteRewrite
import app.notekea.core.notes.domain.links.RewriteProblem
import app.notekea.core.notes.domain.tasks.NoteTask
import app.notekea.query.domain.BuildQueryCatalogUseCase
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
 * What the chat's actions find and the writes that go through the features' own use cases (3.8, 3.9): notes by
 * their properties through the query of 2.10, tasks through the Tasks tab's list of 2.11, notes without tags and broken
 * links from the note cache, a property or a tag set, a task checked.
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
    private val linkFinder: LinkFinder,
    private val localCalendar: LocalCalendar,
    private val clock: Clock
) {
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
                Outcome.Success(
                    tasks(step, notes)
                )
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
            val translated = translateQuery(request, catalog, today().iso)
        ) {
            is QueryTranslation.Query -> {
                translated.query
            }

            is QueryTranslation.UnknownProperty -> {
                return Outcome.Failure(
                    ActionProblem.UnknownQuery(translated.property)
                )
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

        val nearby = if (result.rows.isEmpty()) nearbyOf(query, notes) else emptyList()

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

    // The properties the notes the query's folder and tag filters choose do have, most written first; none when it
    // has no such filter, as the whole vault's would tell nothing.
    private fun nearbyOf(query: VaultQuery, notes: Collection<NoteEntry>): List<String> {
        val scope = query.filters.filter { it.property.isEmpty() }
        if (scope.isEmpty()) return emptyList()

        val chosen = runQuery(query = VaultQuery(scope), notes = notes)
            .rows
            .map { it.path }
            .toSet()

        return notes
            .filter {
                it.file.path in chosen
            }.flatMap { note ->
                note.metadata.properties.map { it.key }
            }.groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key }
            .take(MOST_NEARBY)
    }

    private fun tasks(step: ActionStep, notes: Collection<NoteEntry>): FoundNotes {
        // A period of no name here is no period: its tasks were every open task, shown under that name (T14).
        val named = step.period?.lowercase()?.takeIf {
            it in PERIODS
        }

        val period = PERIODS[named]

        val view = TaskView(
            TaskGrouping.DATE,
            step.folder?.value,
            step.tag,
            period == TaskWhen.DONE
        )

        val rows = listTasks(
            view = view,
            notes = notes.filter {
                step.notes.isEmpty() || it.file.path in step.notes
            },
            today = today()
        ).groups
            .flatMap { it.rows }
            .filter {
                period == null || it.due == period
            }

        return FoundNotes(
            isTasks = true,
            period = named,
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
            .filter {
                it.metadata.tags.isEmpty() && it.metadata.textTags.isEmpty()
            }.sortedBy {
                it.file.path.value
                    .lowercase()
            }.map { FoundRow(it.file.path) }
    )

    private suspend fun brokenLinks(vaultPath: String, notes: Collection<NoteEntry>): FoundNotes {
        val resolver = LinkResolver(notes.map { it.file.path })

        val texts = noteTextCache.textsOf(vaultPath, notes)

        val rows = notes.flatMap { note ->
            val text = texts[note.file.path]?.body.orEmpty()

            linkFinder
                .find(markdown = text)
                .filter {
                    resolver.resolve(link = it, source = note.file.path) == null
                }.map { FoundRow(note.file.path, listOf(it.target)) }
        }

        return FoundNotes(rows = rows)
    }

    /**
     * Sets the step's property, and returns what was written or why nothing was; or adds its tag to the note's tags,
     * and returns what was written, or null when nothing was (a tag the note had gives no answer).
     */
    suspend fun setProperty(
        vaultPath: String,
        step: ActionStep,
        path: RelativePath,
        notes: Collection<NoteEntry>
    ): Outcome<NoteRewrite, RewriteProblem>? {
        if (step.kind == ActionKind.ADD_TAG) {
            return addTag(
                vaultPath,
                path,
                step.tag.orEmpty()
            )?.let { Outcome.Success(it) }
        }

        val property = NoteProperty(
            step.property.orEmpty(),
            valueOf(step.value.orEmpty())
        )

        return setPropertyUseCase.written(vaultPath, path, property)
    }

    /**
     * Checks the open task of [tasks], the note's as it is now, that the card's words mean ([TaskMatch]), and returns
     * what was written. Several that read alike are no choice of the app's: the first of them was ticked (A7).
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

        val done = setTaskDone(
            vaultPath,
            TaskRow(path, match.task, TaskWhen.NO_DATE)
        )

        return done?.let { Outcome.Success(it) } ?: unknown
    }

    private fun valueOf(text: String): PropertyValue {
        val trimmed = text.trim()

        val date = ISO_DATE
            .matchEntire(trimmed)
            ?.destructured
            ?.let { (year, month, day) ->
                CalendarDate(
                    year = year.toInt(),
                    month = month.toInt(),
                    day = day.toInt()
                ).takeIf { it.isValid }
            }

        return when {
            trimmed.equals("true", true) -> PropertyValue.Checkbox(true)
            trimmed.equals("false", true) -> PropertyValue.Checkbox(false)
            PLAIN_NUMBER.matches(trimmed) -> PropertyValue.Number(trimmed)
            date != null -> PropertyValue.Date(date)
            else -> PropertyValue.Text(trimmed)
        }
    }

    private fun cellOf(property: NoteProperty?): String = when (val value = property?.value) {
        null -> ""
        is PropertyValue.Text -> value.text
        is PropertyValue.Number -> value.text
        is PropertyValue.Checkbox -> value.isChecked.toString()
        is PropertyValue.Date -> value.date.iso
        is PropertyValue.Items -> value.items.joinToString()
        is PropertyValue.Other -> value.source
    }

    private fun today(): CalendarDate = CalendarDate.today(
        localCalendar,
        clock
    )

    private companion object {
        const val MOST_NEARBY = 12

        // Written bare only as a plain decimal: "08001", "+34600111222", "1e5" or "NaN" stay text, as a YAML reader
        // drops the zero or the plus, or reads another number (A8).
        val PLAIN_NUMBER = Regex("-?(0|[1-9]\\d*)(\\.\\d+)?")
        val ISO_DATE = Regex("(\\d{4})-(\\d{2})-(\\d{2})")
        val PERIODS = mapOf(
            "overdue" to TaskWhen.OVERDUE,
            "today" to TaskWhen.TODAY,
            "this week" to TaskWhen.THIS_WEEK,
            "later" to TaskWhen.LATER,
            "no date" to TaskWhen.NO_DATE,
            "done" to TaskWhen.DONE,
            // As a small model may leave them, in the request's Spanish.
            "vencidas" to TaskWhen.OVERDUE,
            "atrasadas" to TaskWhen.OVERDUE,
            "hoy" to TaskWhen.TODAY,
            "esta semana" to TaskWhen.THIS_WEEK,
            "después" to TaskWhen.LATER,
            "sin fecha" to TaskWhen.NO_DATE,
            "hechas" to TaskWhen.DONE,
            "terminadas" to TaskWhen.DONE
        )
    }
}
