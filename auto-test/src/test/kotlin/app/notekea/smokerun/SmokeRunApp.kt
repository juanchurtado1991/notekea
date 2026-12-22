package app.notekea.smokerun

import androidx.compose.runtime.Composable
import app.notekea.autotest.CaseApp
import app.notekea.autotest.deleteOnExit
import java.io.File
import java.nio.file.Files
import java.nio.file.Path

/**
 * The real app for an automated smoke run: a [CaseApp] on copies of the smoke vaults named
 * [vaults] (and what [prepare] writes into their folder), with its data in a temporary folder instead of the user's.
 */
internal class SmokeRunApp(
    vaults: List<String>,
    prepare: (vaults: File) -> Unit = {}
) : AutoCloseable {
    private val root: Path = Files.createTempDirectory(TEMP_PREFIX)
    private val app: CaseApp

    init {
        vaults.forEach { name ->
            File(SMOKE_VAULTS, name).copyRecursively(
                root
                    .resolve(VAULTS)
                    .resolve(name)
                    .toFile()
            )
        }

        prepare(root.resolve(VAULTS).toFile())

        app = CaseApp(
            root.resolve(APP_DATA),
            root.resolve(VAULTS)
        )
    }

    val folderPicker get() = app.folderPicker
    val windowFocus get() = app.windowFocus

    fun syncOf(name: String) = app.syncOf(name)

    fun vaultPath(name: String): String = app.vaultPath(name)

    @Composable
    fun Content() = app.Content()

    /**
     * Stops the app. Its folder is deleted when the test process ends, not now: work the app started in the background
     * (the note cache's database) may still be finishing, and would fail on a folder already gone.
     */
    override fun close() {
        app.close()
        root.deleteOnExit()
    }

    companion object {
        private const val APP_DATA = "app-data"
        private const val SMOKE_VAULTS = "../smoke-data/vaults"
        private const val TEMP_PREFIX = "notekea-smoke-run"
        private const val VAULTS = "vaults"
    }
}
