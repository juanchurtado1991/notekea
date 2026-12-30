package app.notekea.chat.eval

import app.notekea.core.appearance.domain.FakeAppearanceStore
import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.files.ValidateFileNameUseCase
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.data.NoteLocks
import app.notekea.core.notes.data.ObsidianVaultSettingsReader
import app.notekea.core.notes.data.OkioNoteContentStore
import app.notekea.core.notes.data.OkioNoteFileOperations
import app.notekea.core.notes.data.OkioNoteScanner
import app.notekea.core.notes.domain.files.RenameEntryUseCase
import app.notekea.core.notes.domain.frontmatter.AddTagUseCase
import app.notekea.core.notes.domain.frontmatter.SetPropertyUseCase
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.PlanLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.UpdateLinksAfterRenameUseCase
import app.notekea.core.notes.domain.templates.FillTemplateUseCase
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.core.platform.data.JvmLocalCalendar
import app.notekea.feature.query.data.GhostQueryJsonReader
import app.notekea.feature.query.domain.BuildQueryCatalogUseCase
import app.notekea.feature.query.domain.RunQueryUseCase
import app.notekea.feature.query.domain.describe.TranslateQueryUseCase
import app.notekea.feature.query.domain.save.QueryYaml
import app.notekea.feature.tasks.domain.ListTasksUseCase
import app.notekea.feature.tasks.domain.SetTaskDoneUseCase
import app.notekea.feature.tree.data.VaultFolderTrash
import app.notekea.feature.tree.domain.bookmarks.FakeBookmarkStore
import app.notekea.feature.tree.domain.files.ApplyTemplateUseCase
import app.notekea.feature.tree.domain.files.MoveEntryUseCase
import app.notekea.feature.tree.domain.files.OpenDailyNoteUseCase
import app.notekea.shell.data.ChatRunnerFixture
import app.notekea.shell.data.chat.VaultActionFinder
import app.notekea.shell.data.chat.VaultActionRunner
import app.notekea.shell.domain.ChatVaultChanges
import kotlin.time.Clock
import okio.FileSystem

/** The vault actions of a probe, over the real notes on disk and the real model's query translation. */
internal object ProbeRunner {
    fun of(
        store: OkioNoteContentStore,
        scanner: OkioNoteScanner,
        cache: NoteTextCache,
        engine: LlmEngine,
        fileSystem: FileSystem,
        dispatchers: AppDispatchers
    ): VaultActionRunner {
        val operations = OkioNoteFileOperations(fileSystem, dispatchers, NoteLocks())
        val settings = ObsidianVaultSettingsReader(fileSystem, dispatchers)
        val apply = ApplyLinkUpdatesUseCase(store)
        val calendar = JvmLocalCalendar()
        val clock = Clock.System

        val template = ApplyTemplateUseCase(FillTemplateUseCase(settings, store, calendar, clock), store)

        val links = PlanLinkUpdatesUseCase(store, JetBrainsMarkdownLinkFinder())

        return VaultActionRunner(
            store,
            operations,
            scanner,
            RenameEntryUseCase(operations, ValidateFileNameUseCase()),
            UpdateLinksAfterRenameUseCase(links, apply),
            MoveEntryUseCase(operations),
            apply,
            template,
            OpenDailyNoteUseCase(settings, operations, store, calendar, clock),
            FakeBookmarkStore(),
            VaultFolderTrash(fileSystem, dispatchers, NoteLocks()),
            VaultActionFinder(
                TranslateQueryUseCase(engine, GhostQueryJsonReader()),
                BuildQueryCatalogUseCase(),
                RunQueryUseCase(),
                QueryYaml(),
                ListTasksUseCase(),
                SetTaskDoneUseCase(store, apply),
                SetPropertyUseCase(store, apply),
                AddTagUseCase(store, SetPropertyUseCase(store, apply)),
                cache,
                scanner,
                settings,
                calendar,
                Clock.System,
                JetBrainsMarkdownLinkFinder()
            ),
            FakeAppearanceStore(),
            ChatRunnerFixture.noDefaults(),
            ChatVaultChanges()
        )
    }
}
