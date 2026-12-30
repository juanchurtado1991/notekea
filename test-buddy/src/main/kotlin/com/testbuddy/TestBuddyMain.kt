package com.testbuddy

import androidx.compose.runtime.Composable
import androidx.compose.ui.window.ApplicationScope
import com.testbuddy.app.AppProcess
import com.testbuddy.app.AutoTestFolders
import com.testbuddy.app.ManagerSession
import com.testbuddy.app.ManagerWindow
import com.testbuddy.app.OutputCapture
import com.testbuddy.app.runAutomatedCases
import kotlin.system.exitProcess

public fun testBuddyMain(
    args: Array<String>,
    suite: Suite,
    folders: AutoTestFolders = AutoTestFolders.default(suite.appName, suite.version),
    runApp: (manager: @Composable ApplicationScope.() -> Unit) -> Unit
) {
    if (AppProcess.RUNNER_FLAG in args) {
        runAutomatedCases(suite, folders.work.resolve(RUNS))

        exitProcess(0)
    }

    folders.create()
    OutputCapture.start(folders.report.resolve(OUTPUT))

    val session = ManagerSession(suite, folders)

    runApp { ManagerWindow(suite, session, folders) }
}

private const val RUNS = "runs"
private const val OUTPUT = "output.txt"
