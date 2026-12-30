package app.notekea.di

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.embedding.data.LlamaTextEmbedder
import app.notekea.core.embedding.domain.TextEmbedder
import app.notekea.core.notes.data.NoteLocks
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.FileOpener
import app.notekea.core.notes.domain.files.KnownFileOpener
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.notes.domain.files.NoteFileOperations
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.links.FindLinkersUseCase
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.db.NotekeaDatabase
import app.notekea.feature.chat.domain.sources.SourceSites
import app.notekea.feature.chat.domain.writing.WebPageClipper
import app.notekea.feature.chat.presentation.viewmodel.ChatViewModel
import app.notekea.feature.editor.presentation.viewmodel.EditorViewModel
import app.notekea.feature.graph.domain.BuildNoteGraphUseCase
import app.notekea.feature.search.domain.SearchNoteContentUseCase
import app.notekea.feature.sync.domain.GitRepository
import app.notekea.feature.sync.domain.RepairChoice
import app.notekea.feature.tree.data.RecordedTrash
import app.notekea.feature.tree.domain.files.Trash
import app.notekea.feature.tree.presentation.viewmodel.VaultTreeViewModel
import app.notekea.feature.vault.domain.recent.RecentVaultsStore
import app.notekea.feature.vault.presentation.welcome.WelcomeViewModel
import com.russhwolf.settings.MapSettings
import com.russhwolf.settings.Settings
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.eclipse.jgit.api.Git
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module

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

        assertSame(expected = koin.get<Trash>(), actual = koin.get<Trash>())
    }

    @Test
    fun `whoever opens a file has the opener that runs no program`() {
        assertIs<KnownFileOpener>(koinApplication.koin.get<FileOpener>())
    }

    // The chat takes its site search with getOrNull, so a missing binding would only silently remove the feature.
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

        assertSame(expected = koin.get<RecentVaultsStore>(), actual = koin.get<RecentVaultsStore>())
    }

    @Test
    fun `closing Koin closes the embedder`() {
        val embedder = koinApplication.koin.get<TextEmbedder>() as LlamaTextEmbedder
        val closedWhileOpen = embedder.isClosed

        koinApplication.close()

        assertEquals(expected = false to true, actual = closedWhileOpen to embedder.isClosed)
    }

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

    @Test
    fun `a folder the app moved out of a synced vault's sight is sent without a question`() = runBlocking {
        val koin = koinApplication.koin
        val root = Files.createTempDirectory("notekea-moved").toFile()
        val vault = File(root, "Notes")
        listOf(
            "Lima.md",
            "Rome.md"
        ).forEach { File(vault, "Trips").resolve(it).apply { parentFile.mkdirs() }.writeText(it) }
        Git
            .init()
            .setBare(true)
            .setDirectory(File(root, "remote.git"))
            .call()
            .close()
        val git = koin.get<GitRepository>()
        git.connect(vault.path, File(root, "remote.git").toURI().toString(), null)

        koin.get<NoteFileOperations>().move(vault.path, RelativePath("Trips"), RelativePath("Travels"))
        File(vault, "Travels").deleteRecursively()
        val sent = git.commitAll(vault.path, "change")

        root.deleteRecursively()
        assertEquals<Any>(Outcome.Success(Unit), sent)
        assertIs<RecordedTrash>(koin.get<Trash>())
        Unit
    }

    companion object {
        // Never read: the main dispatcher is not advanced, so the ViewModel never starts scanning.
        private const val VAULT_PATH = "notekea-unused-vault"
        private val GONE = RelativePath("Gone.md")
    }
}
