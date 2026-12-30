package app.notekea

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ApplicationScope
import androidx.compose.ui.window.LocalWindowExceptionHandlerFactory
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import app.notekea.core.appearance.domain.WindowBoundsStore
import app.notekea.core.logging.data.FileLogWriter
import app.notekea.core.platform.domain.OperatingSystem
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.platform.domain.SystemEnvironment
import app.notekea.core.presentation.IntentTrail
import app.notekea.core.presentation.designsystem.gallery.DesignSystemGallery
import app.notekea.core.presentation.designsystem.theme.NotekeaBrand
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.core.presentation.platform.AppEnvironment
import app.notekea.core.presentation.platform.AppLocale
import app.notekea.core.presentation.platform.FollowWindowBounds
import app.notekea.core.presentation.platform.FollowWindowCrash
import app.notekea.core.presentation.platform.LocalAwtWindow
import app.notekea.core.presentation.platform.LocalTitleBarSpace
import app.notekea.core.presentation.platform.MacMenuBar
import app.notekea.core.presentation.platform.MacTitleBar
import app.notekea.core.presentation.platform.SystemAppMenu
import app.notekea.core.presentation.platform.SystemQuit
import app.notekea.core.presentation.platform.WindowHost
import app.notekea.core.presentation.platform.WindowOpening
import app.notekea.core.presentation.platform.WindowQuit
import app.notekea.core.presentation.platform.WindowSizes
import app.notekea.di.desktopModules
import co.touchlab.kermit.Logger
import co.touchlab.kermit.platformLogWriter
import com.testbuddy.crash.Breadcrumbs
import com.testbuddy.crash.CrashBuddy
import com.testbuddy.crash.CrashNotice
import io.github.vinceglb.filekit.FileKit
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.koin.core.context.startKoin
import org.koin.core.module.Module

private const val SCREEN_MENU_BAR = "apple.laf.useScreenMenuBar"
private const val APP_ID = "Notekea"
private const val CRASH_TEST_DELAY_MILLIS = 3_000L
private const val CRASH_TEST_MESSAGE = "Crash test: NOTEKEA_CRASH_TEST is set"
private const val CRASH_TEST_ON = "1"
private const val CRASH_TEST_VARIABLE = "NOTEKEA_CRASH_TEST"
private const val GALLERY_HEIGHT_DP = 900
private const val GALLERY_PROPERTY = "notekea.gallery"
private const val GALLERY_TITLE = "Notekea — Design system gallery"
private const val GALLERY_WIDTH_DP = 1280
private const val WINDOW_LOG_TAG = "Window"
private const val WINDOW_OPENED = "Window opened"

fun main() = runNotekea()

@OptIn(ExperimentalComposeUiApi::class)
fun runNotekea(modules: List<Module> = desktopModules, extraWindows: @Composable ApplicationScope.() -> Unit = {}) {
    System.setProperty(SCREEN_MENU_BAR, "true")

    val koin = startKoin { modules(modules) }.koin
    ModelsAtExit.install(koin)
    BrowserWithApp.install(koin)

    val environment = koin.get<AppEnvironment>()

    // Blocking on purpose, as the appearance below: the first window never opens in the default language or theme.
    val keptPreferences = runBlocking { environment.preferencesStore.observe().first() }
    AppLocale.apply(keptPreferences.language)

    val crashBuddy = crashBuddyOf(koin, APP_ID)

    crashBuddy.installThreadHandler()
    IntentTrail.listener = Breadcrumbs::record
    Logger.setLogWriters(platformLogWriter(), koin.get<FileLogWriter>())
    FileKit.init(APP_ID)
    val showGallery = System.getProperty(GALLERY_PROPERTY).toBoolean()

    val isCrashTest = koin.get<SystemEnvironment>().environmentVariable(name = CRASH_TEST_VARIABLE) ==
        CRASH_TEST_ON

    val conventions = koin.get<PlatformConventions>()

    val keptAppearance = runBlocking { environment.appearanceStore.observe().first() }

    val windowOpening = WindowSizes.system.opening(runBlocking { koin.get<WindowBoundsStore>().bounds() })

    application {
        NotekeaAppLocals(environment, keptAppearance, keptPreferences) {
            CompositionLocalProvider(LocalWindowExceptionHandlerFactory provides crashBuddy.windowExceptionHandlers()) {
                if (showGallery) {
                    GalleryWindow()
                } else {
                    NotekeaWindow(
                        crashBuddy,
                        isCrashTest,
                        windowOpening,
                        conventions
                    )
                }

                CrashNotice(
                    crashBuddy,
                    {
                        NotekeaTheme { it() }
                    }
                )

                extraWindows()
            }
        }
    }
}

@Composable
private fun ApplicationScope.GalleryWindow() {
    Window(
        ::exitApplication,
        title = GALLERY_TITLE,
        state = rememberWindowState(width = GALLERY_WIDTH_DP.dp, height = GALLERY_HEIGHT_DP.dp)
    ) { DesignSystemGallery() }
}

@Composable
private fun ApplicationScope.NotekeaWindow(
    crashBuddy: CrashBuddy,
    isCrashTest: Boolean,
    opening: WindowOpening,
    conventions: PlatformConventions
) {
    val host = remember { WindowHost(conventions) }

    val quit = rememberSystemIntegration(host)

    val windowState = rememberWindowState(
        opening.placement,
        position = opening.position,
        size = opening.size
    )

    FollowWindowCrash(crashBuddy.crash, host.closeGuard)

    val onClose = { quit.request(::exitApplication) }

    Window(
        onClose,
        title = host.title,
        icon = rememberVectorPainter(NotekeaBrand.Logo),
        state = windowState,
        onPreviewKeyEvent = host.shortcuts::dispatch
    ) {
        // The check of a packaged app waits for this line (.github/scripts/check-start.sh).
        LaunchedEffect(Unit) {
            Logger.withTag(tag = WINDOW_LOG_TAG).i { WINDOW_OPENED }
        }

        FollowWindowBounds(windowState)
        if (isCrashTest) CrashTest()

        val isMac = conventions.operatingSystem == OperatingSystem.MACOS

        val titleBar = if (isMac) {
            with(MacTitleBar) { rememberTitleBar(windowState) }
        } else {
            null
        }

        if (isMac) {
            with(MacMenuBar) {
                Menus(conventions, host.shortcuts, host.dialogs)
            }
        }

        CompositionLocalProvider(
            LocalTitleBarSpace provides titleBar,
            LocalAwtWindow provides window
        ) { NotekeaRoot(host, onClose) }
    }
}

@Composable
private fun rememberSystemIntegration(host: WindowHost): WindowQuit {
    val scope = rememberCoroutineScope()

    val quit = remember { WindowQuit(host.closeGuard, scope) }

    LaunchedEffect(quit) {
        SystemQuit(quit).install()
        SystemAppMenu(host.dialogs).install()
    }

    return quit
}

@Composable
private fun CrashTest() {
    var isTime by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(CRASH_TEST_DELAY_MILLIS)
        isTime = true
    }

    check(!isTime) { CRASH_TEST_MESSAGE }
}
