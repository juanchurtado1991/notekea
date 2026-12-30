package app.notekea.shell.data

import app.notekea.core.appearance.domain.FakeAppearanceStore
import app.notekea.core.common.FakeClock
import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.ValidateFileNameUseCase
import app.notekea.core.common.time.FakeLocalCalendar
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.FakeNoteFileOperations
import app.notekea.core.notes.domain.files.FakeNoteScanner
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.files.RenameEntryUseCase
import app.notekea.core.notes.domain.frontmatter.AddTagUseCase
import app.notekea.core.notes.domain.frontmatter.SetPropertyUseCase
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.PlanLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.UpdateLinksAfterRenameUseCase
import app.notekea.core.notes.domain.properties.FakePropertyPreferencesStore
import app.notekea.core.notes.domain.properties.NewNoteDefaults
import app.notekea.core.notes.domain.properties.PropertyPreferences
import app.notekea.core.notes.domain.settings.FakeVaultSettingsReader
import app.notekea.core.notes.domain.templates.FillTemplateUseCase
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.DonePlan
import app.notekea.feature.query.data.GhostQueryJsonReader
import app.notekea.feature.query.domain.BuildQueryCatalogUseCase
import app.notekea.feature.query.domain.RunQueryUseCase
import app.notekea.feature.query.domain.describe.TranslateQueryUseCase
import app.notekea.feature.query.domain.save.QueryYaml
import app.notekea.feature.tasks.domain.ListTasksUseCase
import app.notekea.feature.tasks.domain.SetTaskDoneUseCase
import app.notekea.feature.tree.domain.bookmarks.FakeBookmarkStore
import app.notekea.feature.tree.domain.files.ApplyTemplateUseCase
import app.notekea.feature.tree.domain.files.FakeTrash
import app.notekea.feature.tree.domain.files.MoveEntryUseCase
import app.notekea.feature.tree.domain.files.OpenDailyNoteUseCase
import app.notekea.shell.data.chat.VaultActionFinder
import app.notekea.shell.data.chat.VaultActionRunner
import app.notekea.shell.domain.ChatVaultChanges
import kotlin.time.Instant

class ChatRunnerFixture(hasDefaults: Boolean = false) {
    val store = FakeNoteContentStore()
    val operations = FakeNoteFileOperations()
    val trash = FakeTrash()
    val appearance = FakeAppearanceStore()
    val bookmarks = FakeBookmarkStore()
    val changes = ChatVaultChanges()
    private val scanner = FakeNoteScanner { operations.existing }
    val settings = FakeVaultSettingsReader()
    private val calendar = FakeLocalCalendar()
    val clock = FakeClock(Instant.parse("2026-11-10T09:00:00Z"))
    private val apply = ApplyLinkUpdatesUseCase(store)

    val runner = VaultActionRunner(
        store,
        operations,
        scanner,
        RenameEntryUseCase(operations, ValidateFileNameUseCase()),
        UpdateLinksAfterRenameUseCase(PlanLinkUpdatesUseCase(store, JetBrainsMarkdownLinkFinder()), apply),
        MoveEntryUseCase(operations),
        apply,
        ApplyTemplateUseCase(FillTemplateUseCase(settings, store, calendar, clock), store),
        OpenDailyNoteUseCase(settings, operations, store, calendar, clock),
        bookmarks,
        trash,
        VaultActionFinder(
            TranslateQueryUseCase(FakeLlmEngine(), GhostQueryJsonReader()),
            BuildQueryCatalogUseCase(),
            RunQueryUseCase(),
            QueryYaml(),
            ListTasksUseCase(),
            SetTaskDoneUseCase(store, apply),
            SetPropertyUseCase(store, apply),
            AddTagUseCase(store, SetPropertyUseCase(store, apply)),
            NoteTextCache(store),
            scanner,
            settings,
            calendar,
            clock,
            JetBrainsMarkdownLinkFinder()
        ),
        appearance,
        if (hasDefaults) NewNoteDefaults(calendar, clock) else noDefaults(),
        changes
    )

    fun holding(notes: Map<RelativePath, String>) {
        store.texts += notes
        operations.existing += notes.keys

        operations.onMove = { from, to ->
            store.texts
                .filterKeys { it.isWithin(from) }
                .forEach { (path, text) ->
                    store.texts -= path
                    store.texts[path.rebased(from, to)] = text
                }
        }
    }

    suspend fun run(
        notes: Collection<NoteEntry>,
        vararg steps: ActionStep
    ): Outcome<DonePlan, ActionProblem> = runner.run(
        VAULT,
        steps.toList(),
        notes
    )

    suspend fun undo(done: Outcome<DonePlan, ActionProblem>): Outcome<Unit, ActionProblem> = runner.undo(
        VAULT,
        (done as Outcome.Success).value
    )

    companion object {
        const val VAULT = "/vault"

        fun noDefaults(): NewNoteDefaults = NewNoteDefaults(
            FakeLocalCalendar(),
            FakeClock(Instant.fromEpochMilliseconds(0)),
            FakePropertyPreferencesStore(PropertyPreferences(emptySet()))
        )
    }
}
