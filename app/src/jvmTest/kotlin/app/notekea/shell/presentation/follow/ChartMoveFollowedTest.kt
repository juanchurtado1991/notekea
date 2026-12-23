package app.notekea.shell.presentation.follow

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import app.notekea.charts.data.GhostChartCodec
import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartEdit
import app.notekea.charts.domain.ChartShape
import app.notekea.charts.presentation.ChartsIntent
import app.notekea.charts.presentation.ChartsViewModel
import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.platform.domain.ResolvePlatformConventionsUseCase
import app.notekea.db.NotekeaDatabase
import app.notekea.di.desktopModules
import app.notekea.shell.domain.ChatVaultChange
import app.notekea.shell.presentation.workspace.PaneEditors
import app.notekea.shell.presentation.workspace.WorkspaceViewModels
import app.notekea.tree.domain.FakeFileWatcher
import app.notekea.tree.domain.FileWatcher
import app.notekea.tree.presentation.model.VaultTreeEffect
import app.notekea.tree.presentation.model.VaultTreeIntent
import com.russhwolf.settings.MapSettings
import com.russhwolf.settings.Settings
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.createDirectories
import kotlin.io.path.createTempDirectory
import kotlin.io.path.deleteRecursively
import kotlin.io.path.moveTo
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** What is moved outside its tab, by the tree or the chat, is followed, over the app's own view models and real files. */
@OptIn(ExperimentalCoroutinesApi::class, ExperimentalPathApi::class)
class ChartMoveFollowedTest {
    private val dispatcher = StandardTestDispatcher()
    private val folder: Path = createTempDirectory(TEMP_PREFIX)
    private val vault: Path = folder.resolve("Vault")
    private val viewModels = mutableListOf<ViewModel>()
    private val codec = GhostChartCodec()

    private val koinApplication = koinApplication {
        allowOverride(true)

        modules(
            desktopModules + module {
                single<PlatformConventions> {
                    get<ResolvePlatformConventionsUseCase>()().copy(
                        appDataDirectory = folder.resolve("data").toString()
                    )
                }

                single<Settings> { MapSettings() }
                single<AppDispatchers> { FakeAppDispatchers(dispatcher) }
                single<FileWatcher> { FakeFileWatcher() }

                single<NotekeaDatabase> {
                    val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
                    NotekeaDatabase.Schema.create(driver)
                    NotekeaDatabase(driver)
                }
            }
        )
    }

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() {
        koinApplication.close()
        Dispatchers.resetMain()
        folder.deleteRecursively()
    }

    @Test
    fun `the edit is saved where the tree moved the chart's folder`() = runTest(dispatcher) {
        val old = vault.resolve(FLOW.value)
        old.parent.createDirectories()
        old.writeText(codec.write(Chart.EMPTY))
        val charts = viewModel<ChartsViewModel>()

        charts.onIntent(ChartsIntent.OnShownChange(false, setOf(FLOW)))
        runCurrent()
        charts.onIntent(ChartsIntent.OnEdit(FLOW, ChartEdit.Add(ChartShape.DIAMOND, 0, 0)))
        old.parent.moveTo(vault.resolve(MOVED.folder.value))

        followTreeEffect(VaultTreeEffect.EntryRenamed(FLOW.folder, MOVED.folder), viewModelsWith(charts))
        runCurrent()
        val done = CompletableDeferred<Boolean>()
        charts.onIntent(ChartsIntent.OnFlushRequest(done))
        runCurrent()
        // The tree and the tasks go on by the clock, which would keep the test from ending.
        viewModels.forEach { it.viewModelScope.cancel() }

        assertEquals(
            Triple(true, 1, false),
            Triple(
                done.await(),
                codec.read(vault.resolve(MOVED.value).readText())?.nodes?.size,
                Files.exists(old)
            )
        )
    }

    @Test
    fun `a folder the chat moved stays open in the tree at its new place`() = runTest(dispatcher) {
        vault.resolve(FLOW.value).parent.createDirectories()
        vault.resolve(FLOW.value).writeText(codec.write(Chart.EMPTY))
        val all = viewModelsWith(viewModel())
        runCurrent()
        all.tree.onIntent(VaultTreeIntent.OnChevronClick(FLOW.folder))

        followChatVaultChange(
            ChatVaultChange.Moved(vault.toString(), FLOW.folder, MOVED.folder, emptyList()),
            all
        )

        runCurrent()
        val moved = all.tree.state.value.preferences.expandedFolders
        followChatVaultChange(ChatVaultChange.Trashed(vault.toString(), MOVED.folder), all)
        runCurrent()
        viewModels.forEach { it.viewModelScope.cancel() }

        assertEquals(
            setOf(MOVED.folder) to emptySet(),
            moved to all.tree.state.value.preferences.expandedFolders
        )
    }

    private fun viewModelsWith(charts: ChartsViewModel) = WorkspaceViewModels(
        viewModel(),
        viewModel(),
        viewModel(),
        viewModel(),
        viewModel(),
        charts,
        viewModel(),
        PaneEditors(viewModel(), listOf(viewModel())),
        {},
        {},
        {},
        {}
    )

    private inline fun <reified T : ViewModel> viewModel(): T =
        koinApplication.koin.get<T> { parametersOf(vault.toString()) }.also { viewModels += it }

    private companion object {
        const val TEMP_PREFIX = "notekea-chart-move"
        val FLOW = RelativePath("Flows/Orders.canvas")
        val MOVED = RelativePath("Shop/Orders.canvas")
    }
}
