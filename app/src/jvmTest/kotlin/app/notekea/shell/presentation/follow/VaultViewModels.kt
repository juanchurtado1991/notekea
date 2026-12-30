package app.notekea.shell.presentation.follow

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.platform.domain.ResolvePlatformConventionsUseCase
import app.notekea.db.NotekeaDatabase
import app.notekea.di.desktopModules
import app.notekea.feature.charts.presentation.ChartsViewModel
import app.notekea.feature.tree.domain.watch.FakeFileWatcher
import app.notekea.feature.tree.domain.watch.FileWatcher
import app.notekea.shell.presentation.workspace.PaneEditors
import app.notekea.shell.presentation.workspace.WorkspaceViewModels
import com.russhwolf.settings.MapSettings
import com.russhwolf.settings.Settings
import java.nio.file.Path
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.createTempDirectory
import kotlin.io.path.deleteRecursively
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.cancel
import org.koin.core.module.Module
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module

internal class VaultViewModels(dispatcher: CoroutineDispatcher, overrides: Module.() -> Unit = {}) : AutoCloseable {
    private val folder: Path = createTempDirectory(TEMP_PREFIX)
    private val created = mutableListOf<ViewModel>()
    val vault: Path = folder.resolve("Vault")

    val koinApplication = koinApplication {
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

                overrides()
            }
        )
    }

    fun workspace(charts: ChartsViewModel = viewModel()) = WorkspaceViewModels(
        viewModel(),
        viewModel(),
        viewModel(),
        viewModel(),
        viewModel(),
        charts,
        viewModel(),
        viewModel(),
        PaneEditors(viewModel(), listOf(viewModel())),
        {},
        {},
        {},
        {}
    )

    inline fun <reified T : ViewModel> viewModel(): T =
        koinApplication.koin.get<T> { parametersOf(vault.toString()) }.also(::keep)

    fun keep(viewModel: ViewModel) {
        created += viewModel
    }

    fun cancel() = created.forEach { it.viewModelScope.cancel() }

    @OptIn(ExperimentalPathApi::class)
    override fun close() {
        cancel()
        koinApplication.close()
        folder.deleteRecursively()
    }

    private companion object {
        const val TEMP_PREFIX = "notekea-vault"
    }
}
