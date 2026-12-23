package app.notekea.shell.data

import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.DonePlan
import app.notekea.core.appearance.domain.FakeAppearanceStore
import app.notekea.core.domain.FakeClock
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.files.ValidateFileNameUseCase
import app.notekea.core.domain.time.FakeLocalCalendar
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeNoteFileOperations
import app.notekea.core.notes.domain.FakeNoteScanner
import app.notekea.core.notes.domain.FakeVaultSettingsReader
import app.notekea.core.notes.domain.NewNoteDefaults
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.RenameEntryUseCase
import app.notekea.core.notes.domain.frontmatter.AddTagUseCase
import app.notekea.core.notes.domain.frontmatter.SetPropertyUseCase
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.PlanLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.UpdateLinksAfterRenameUseCase
import app.notekea.core.notes.domain.templates.FillTemplateUseCase
import app.notekea.core.preferences.domain.FakePropertyPreferencesStore
import app.notekea.core.preferences.domain.PropertyPreferences
import app.notekea.query.data.GhostQueryJsonReader
import app.notekea.query.domain.BuildQueryCatalogUseCase
import app.notekea.query.domain.QueryYaml
import app.notekea.query.domain.RunQueryUseCase
import app.notekea.query.domain.TranslateQueryUseCase
import app.notekea.shell.data.chat.VaultActionFinder
import app.notekea.shell.data.chat.VaultActionRunner
import app.notekea.shell.domain.ChatVaultChanges
import app.notekea.tasks.domain.ListTasksUseCase
import app.notekea.tasks.domain.SetTaskDoneUseCase
import app.notekea.tree.domain.ApplyTemplateUseCase
import app.notekea.tree.domain.FakeBookmarkStore
import app.notekea.tree.domain.FakeTrash
import app.notekea.tree.domain.MoveEntryUseCase
import app.notekea.tree.domain.OpenDailyNoteUseCase
import kotlin.time.Instant

/**
 * The chat's runner on fakes of the vault, its clock at 2026-11-10; with [hasDefaults], new notes start with the app's
 * default properties.
 */
class ChatRunnerFixture(hasDefaults: Boolean = false) {
    val store = FakeNoteContentStore()
    val operations = FakeNoteFileOperations()
    val trash = FakeTrash()
    val appearance = FakeAppearanceStore()
    val bookmarks = FakeBookmarkStore()
    val changes = ChatVaultChanges()
    private val scanner = FakeNoteScanner { operations.existing }
    private val settings = FakeVaultSettingsReader()
    private val calendar = FakeLocalCalendar()
    private val clock = FakeClock(Instant.parse("2026-11-10T09:00:00Z"))
    private val apply = ApplyLinkUpdatesUseCase(store)

    val runner = VaultActionRunner(
        store,
        operations,
        scanner,
        RenameEntryUseCase(
            operations,
            ValidateFileNameUseCase()
        ),
        UpdateLinksAfterRenameUseCase(
            PlanLinkUpdatesUseCase(
                store,
                JetBrainsMarkdownLinkFinder()
            ),
            apply
        ),
        MoveEntryUseCase(operations),
        apply,
        ApplyTemplateUseCase(
            FillTemplateUseCase(settings, store, calendar, clock),
            store
        ),
        OpenDailyNoteUseCase(settings, operations, store, calendar, clock),
        bookmarks,
        trash,
        VaultActionFinder(
            TranslateQueryUseCase(
                FakeLlmEngine(),
                GhostQueryJsonReader()
            ),
            BuildQueryCatalogUseCase(),
            RunQueryUseCase(),
            QueryYaml(),
            ListTasksUseCase(),
            SetTaskDoneUseCase(store, apply),
            SetPropertyUseCase(
                store,
                apply
            ),
            AddTagUseCase(
                store,
                SetPropertyUseCase(store, apply)
            ),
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

    /** The vault holds [notes], and a move takes a note's text along, as on the disk. */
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

        /** New notes with no property of their own. */
        fun noDefaults(): NewNoteDefaults = NewNoteDefaults(
            FakeLocalCalendar(),
            FakeClock(Instant.fromEpochMilliseconds(0)),
            FakePropertyPreferencesStore(PropertyPreferences(emptySet()))
        )
    }
}
