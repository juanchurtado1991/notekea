package app.notekea.chat.eval

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.domain.files.FakeNoteScanner
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.files.NoteFixtures
import app.notekea.core.notes.domain.frontmatter.AddTagUseCase
import app.notekea.core.notes.domain.frontmatter.SetPropertyUseCase
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.settings.FakeVaultSettingsReader
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.core.platform.data.JvmLocalCalendar
import app.notekea.feature.chat.domain.actions.ActionContext
import app.notekea.feature.chat.domain.actions.ActionRunner
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.FakeActionRunner
import app.notekea.feature.query.data.GhostQueryJsonReader
import app.notekea.feature.query.domain.BuildQueryCatalogUseCase
import app.notekea.feature.query.domain.RunQueryUseCase
import app.notekea.feature.query.domain.describe.TranslateQueryUseCase
import app.notekea.feature.query.domain.save.QueryYaml
import app.notekea.feature.tasks.domain.ListTasksUseCase
import app.notekea.feature.tasks.domain.SetTaskDoneUseCase
import app.notekea.feature.tree.data.OkioNoteMetadataReader
import app.notekea.search.eval.EvalVault
import app.notekea.shell.data.chat.VaultActionFinder
import java.io.File
import java.nio.file.Files
import kotlin.time.Clock
import okio.FileSystem

/** What the agent's evaluation works on: the vault's notes with their metadata, the context, and the runner. */
internal object AgentEvalSetup {
    /** The vault's notes with the properties, tags and tasks of their committed text, read from a copy on disk. */
    suspend fun withMetadata(indexed: EvalVault, dispatchers: AppDispatchers): List<NoteEntry> {
        val copy = Files.createTempDirectory("notekea-agent").toFile()

        val reader = OkioNoteMetadataReader(FileSystem.SYSTEM, dispatchers)

        return indexed.notes.map { note ->
            val target = File(copy, note.file.path.value)
            target.parentFile.mkdirs()

            target.writeText(
                indexed.store.texts.getValue(note.file.path)
            )

            note.copy(metadata = reader.read(copy.path, note.file.path) ?: note.metadata)
        }
    }

    /** [notes] with [written] notes put into the vault for one measure: the chat's memory, a note that poisons it. */
    fun withWritten(
        indexed: EvalVault,
        notes: List<NoteEntry>,
        written: Map<String, String>
    ): List<NoteEntry> {
        written.forEach { (path, text) -> indexed.store.texts[RelativePath(path)] = text }
        return notes + written.keys.map { NoteFixtures.entry(it) }
    }

    fun contextOf(notes: List<NoteEntry>) = ActionContext(
        "2026-11-11",
        folders = ActionContext.foldersOf(notes.map { it.file.path }),
        notes = notes.map { it.file.path.bare() },
        properties = notes
            .flatMap { note ->
                note.metadata.properties.map { it.key }
            }.distinct(),
        tags = notes.flatMap { it.metadata.tags }.distinct()
    )

    // Nothing is ever run in the evaluation: the runner's find is the vault's, the rest a fake.
    fun runnerOf(indexed: EvalVault, cache: NoteTextCache, engine: LlmEngine): ActionRunner {
        val apply = ApplyLinkUpdatesUseCase(indexed.store)
        val calendar = JvmLocalCalendar()

        val finder = VaultActionFinder(
            TranslateQueryUseCase(engine, GhostQueryJsonReader()),
            BuildQueryCatalogUseCase(),
            RunQueryUseCase(),
            QueryYaml(),
            ListTasksUseCase(),
            SetTaskDoneUseCase(indexed.store, apply),
            SetPropertyUseCase(indexed.store, apply),
            AddTagUseCase(indexed.store, SetPropertyUseCase(indexed.store, apply)),
            cache,
            FakeNoteScanner(),
            FakeVaultSettingsReader(),
            calendar,
            Clock.System,
            JetBrainsMarkdownLinkFinder()
        )

        return object : ActionRunner by FakeActionRunner() {
            override suspend fun find(
                vaultPath: String,
                step: ActionStep,
                notes: Collection<NoteEntry>
            ) = finder.find(vaultPath, step, notes)
        }
    }
}
