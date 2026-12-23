package app.notekea.di

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import app.notekea.chat.domain.sources.SourceSites
import app.notekea.chat.domain.writing.WebPageClipper
import app.notekea.chat.presentation.viewmodel.ChatViewModel
import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.embedding.data.LlamaTextEmbedder
import app.notekea.core.embedding.domain.TextEmbedder
import app.notekea.core.notes.data.NoteLocks
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FileOpener
import app.notekea.core.notes.domain.KnownFileOpener
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteFileOperations
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.FindLinkersUseCase
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.db.NotekeaDatabase
import app.notekea.editor.presentation.viewmodel.EditorViewModel
import app.notekea.graph.domain.BuildNoteGraphUseCase
import app.notekea.search.domain.SearchNoteContentUseCase
import app.notekea.sync.domain.GitRepository
import app.notekea.sync.domain.RepairChoice
import app.notekea.tree.domain.Trash
import app.notekea.tree.presentation.viewmodel.VaultTreeViewModel
import app.notekea.vault.domain.RecentVaultsStore
import app.notekea.vault.presentation.welcome.WelcomeViewModel
import com.russhwolf.settings.MapSettings
import com.russhwolf.settings.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.eclipse.jgit.api.Git
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * Builds the real desktop dependency graph (no global Koin) and resolves its root bindings. The settings file and
 * database are replaced by in-memory ones and the main dispatcher is never advanced, so nothing touches the user's
 * data.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DesktopModulesTest {
    private val inMemorySettings = module {
        single<Settings> { MapSettings() }

        single<NotekeaDatabase> {
            val driver = JdbcSqliteDriver(url = JdbcSqliteDriver.IN_MEMORY)
            NotekeaDatabase.Schema.create(driver)
            NotekeaDatabase(driver = driver)
        }
    }
    private val koinApplication = koinApplication {
        allowOverride(override = true)
        modules(desktopModules + inMemorySettings)
    }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher = StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        koinApplication.close()
        Dispatchers.resetMain()
    }

    @Test
    fun `platform conventions resolve once from the real environment`() {
        val koin = koinApplication.koin
        val first = koin.get<PlatformConventions>()
        val second = koin.get<PlatformConventions>()
        assertSame(expected = first, actual = second)
        assertTrue(actual = first.appDataDirectory.isNotBlank())
    }

    @Test
    fun `the vault tree and the editor resolve for a vault path with all their adapters`() {
        val koin = koinApplication.koin

        assertNotNull(actual = koin.get<VaultTreeViewModel> { parametersOf(VAULT_PATH) })

        assertNotNull(actual = koin.get<EditorViewModel> { parametersOf(VAULT_PATH) })

        assertSame(
            expected = koin.get<Trash>(),
            actual = koin.get<Trash>()
        )
    }

    @Test
    fun `whoever opens a file has the opener that runs no program`() {
        assertIs<KnownFileOpener>(koinApplication.koin.get<FileOpener>())
    }

    // The chat takes its site search with getOrNull: a binding missing there would only make the feature vanish,
    // so it is asked for by name here (2026-11-13).
    @Test
    fun `the chat resolves with the web sources it looks further in and the page clipper`() {
        val koin = koinApplication.koin
        assertNotNull(actual = koin.get<SourceSites>())
        assertNotNull(actual = koin.get<WebPageClipper>())
        assertNotNull(actual = koin.get<ChatViewModel> { parametersOf(VAULT_PATH) })
    }

    @Test
    fun `the welcome flow resolves with all its use cases`() {
        val koin = koinApplication.koin

        assertNotNull(actual = koin.get<WelcomeViewModel>())

        assertSame(
            expected = koin.get<RecentVaultsStore>(),
            actual = koin.get<RecentVaultsStore>()
        )
    }

    // Audit: nothing ended the embedder's timer or freed its model when Koin stopped, as it does after every Auto-Test
    // case.
    @Test
    fun `closing Koin closes the embedder`() {
        val embedder = koinApplication.koin.get<TextEmbedder>() as LlamaTextEmbedder
        val closedWhileOpen = embedder.isClosed

        koinApplication.close()

        assertEquals(
            expected = false to true,
            actual = closedWhileOpen to embedder.isClosed
        )
    }

    // Every search, graph and panel kept a copy of its own of the whole vault.
    @Test
    fun `what reads the whole vault shares one copy of its texts`() = runTest {
        val contents = FakeNoteContentStore()
        val notes = listOf("Home.md", "Plan.md").map { entry(it) }
        notes.forEach { contents.texts[it.file.path] = "Corn" }
        koinApplication.modules(module { single<NoteContentStore> { contents } })
        val koin = koinApplication.koin

        koin.get<SearchNoteContentUseCase>()(VAULT_PATH, notes, "corn")
        koin.get<BuildNoteGraphUseCase>()(VAULT_PATH, notes)
        koin.get<FindLinkersUseCase>()(VAULT_PATH, notes, emptyList(), emptySet())
        koin.get<SearchNoteContentUseCase>()(VAULT_PATH, notes, "corn")

        assertEquals(notes.map { it.file.path }, contents.reads)
    }

    // Locks of their own would let a save make a note again in the place it had just moved from.
    @Test
    fun `saves, moves, the trash and a sync wait for each other`() = runTest {
        val dispatchers = FakeAppDispatchers(StandardTestDispatcher(testScheduler))
        koinApplication.modules(module { single<AppDispatchers> { dispatchers } })
        val koin = koinApplication.koin

        val vault = Files.createTempDirectory("notekea-locks").toFile()
        Git
            .init()
            .setDirectory(vault)
            .call()
            .close()

        val changes = listOf<suspend () -> Unit>(
            { koin.get<NoteContentStore>().replace(VAULT_PATH, GONE, "", "") },
            { koin.get<NoteFileOperations>().move(VAULT_PATH, GONE, GONE) },
            { koin.get<Trash>().moveToTrash(VAULT_PATH, GONE) },
            { koin.get<GitRepository>().repair(vault.path, RepairChoice.KEEP_MINE) }
        )

        val waiting = koin.get<NoteLocks>().moving {
            val jobs = changes.map { change -> launch { change() } }
            advanceUntilIdle()
            jobs.map { it.isActive }.also { jobs.forEach { it.cancel() } }
        }

        vault.deleteRecursively()
        assertEquals(changes.map { true }, waiting)
    }

    companion object {
        // Never read: the main dispatcher is not advanced, so the ViewModel never starts scanning.
        private const val VAULT_PATH = "notekea-unused-vault"
        private val GONE = RelativePath("Gone.md")
    }
}
