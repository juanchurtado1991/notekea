package com.testbuddy.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ApplicationScope
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberWindowState
import com.testbuddy.Suite
import com.testbuddy.crash.AppEnvironment
import com.testbuddy.crash.copyToClipboard
import java.awt.GraphicsEnvironment
import kotlin.system.exitProcess

/**
 * The manager: a small window of its own next to the app, always on top, at the bottom left of the screen, which the
 * tester moves and minimizes as any window; closing it only minimizes it, so it is never lost. It is never taller than
 * the screen leaves room for, and its tabs scroll in it ([TabLayout]).
 */
@Composable
internal fun ApplicationScope.ManagerWindow(
    suite: Suite,
    session: ManagerSession,
    folders: AutoTestFolders
) {
    val state by session.state.collectAsState()

    val windowState = rememberWindowState(
        position = WindowPosition(Alignment.BottomStart),
        size = DpSize(
            WIDTH_DP.dp,
            heightOnScreen().dp
        )
    )

    val machine = remember {
        AppEnvironment.current().let { "${it.system.substringBefore(" (")} · ${it.screen}" }
    }

    val actions = remember {
        managerActions(
            session,
            folders,
            TesterTexts.of(suite.language)
        )
    }

    Window(
        { windowState.isMinimized = true },
        windowState,
        title = "${suite.appName} QA",
        alwaysOnTop = true
    ) {
        AutoTestTheme {
            val texts = TesterTexts.of(suite.language)

            CompositionLocalProvider(LocalTesterTexts provides texts) {
                ManagerContent(
                    suite,
                    machine,
                    folders.data,
                    state,
                    actions
                )
            }
        }
    }
}

private fun managerActions(
    session: ManagerSession,
    folders: AutoTestFolders,
    texts: TesterTexts
): ManagerActions {
    fun restart() {
        AppProcess.start(
            emptyList(),
            session.launchEnvironment()
        )

        exitProcess(0)
    }

    return ManagerActions(
        session::select,
        session::startAutomatic,
        session::stopAutomatic,
        session::nextStep,
        session::previousStep,
        session::pass,
        session::fail,
        session::skip,
        session::previousCase,
        { restart() },
        { DesktopActions.pickPicture(texts.addScreenshot) },
        ::copyToClipboard,
        { DesktopActions.open(folders.report) }
    )
}

/** [HEIGHT_DP], or less on a short screen: the room the taskbar or the Dock leaves, with a margin. */
private fun heightOnScreen(): Int {
    val room = if (GraphicsEnvironment.isHeadless()) {
        HEIGHT_DP
    } else {
        GraphicsEnvironment
            .getLocalGraphicsEnvironment()
            .maximumWindowBounds
            .height - SCREEN_MARGIN_DP
    }

    return room.coerceIn(MIN_HEIGHT_DP, HEIGHT_DP)
}

private const val WIDTH_DP = 380
private const val HEIGHT_DP = 640
private const val MIN_HEIGHT_DP = 360
private const val SCREEN_MARGIN_DP = 40
