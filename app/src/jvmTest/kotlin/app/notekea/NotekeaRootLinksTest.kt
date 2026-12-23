package app.notekea

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import app.notekea.core.domain.Outcome
import app.notekea.core.platform.domain.LinkOpener
import app.notekea.core.platform.domain.LinkProblem
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.platform.domain.ResolvePlatformConventionsUseCase
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.core.presentation.platform.LinkOpeningIntent
import app.notekea.core.presentation.platform.LinkOpeningViewModel
import app.notekea.core.presentation.platform.WindowHost
import app.notekea.db.NotekeaDatabase
import app.notekea.di.desktopModules
import com.russhwolf.settings.MapSettings
import com.russhwolf.settings.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.koin.compose.KoinIsolatedContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.createTempDirectory
import kotlin.io.path.deleteRecursively
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the whole window says of its links, over the app's own modules, its data in a folder of the test's. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class, ExperimentalPathApi::class)
class NotekeaRootLinksTest {
    private val folder = createTempDirectory("notekea-root")
    private val store = ViewModelStore()

    private val refusing = object : LinkOpener {
        override suspend fun open(address: String) = Outcome.Failure(LinkProblem.FAILED)
    }

    private val links by lazy { LinkOpeningViewModel(refusing) }

    private val koinApplication = koinApplication {
        allowOverride(true)

        modules(
            desktopModules + module {
                single<PlatformConventions> {
                    get<ResolvePlatformConventionsUseCase>()().copy(appDataDirectory = folder.toString())
                }

                single<Settings> { MapSettings() }
                viewModel { links }

                single<NotekeaDatabase> {
                    val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
                    NotekeaDatabase.Schema.create(driver)
                    NotekeaDatabase(driver)
                }
            }
        )
    }

    @BeforeTest
    fun setUp() = Dispatchers.setMain(Dispatchers.Unconfined)

    @AfterTest
    fun tearDown() {
        store.clear()
        koinApplication.close()
        Dispatchers.resetMain()
        folder.deleteRecursively()
    }

    @Test
    fun `a link that cannot be opened is said in the app's own colors`() = runComposeUiTest {
        var error = Color.Unspecified

        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = store
        }

        setContent {
            NotekeaTheme { error = MaterialTheme.colorScheme.error }

            KoinIsolatedContext(koinApplication) {
                CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                    NotekeaRoot(WindowHost(koinApplication.koin.get())) {}
                }
            }
        }

        links.onIntent(LinkOpeningIntent.OnOpen("https://a.com"))
        waitForIdle()

        val layouts = mutableListOf<TextLayoutResult>()
        onNode(hasText("could not be opened", substring = true))
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }

        assertEquals(
            error,
            layouts
                .single()
                .layoutInput.style.color
        )
    }
}
