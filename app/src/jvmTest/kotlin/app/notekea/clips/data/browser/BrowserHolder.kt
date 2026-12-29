package app.notekea.clips.data.browser

import app.notekea.BrowserWithApp
import app.notekea.clips.data.ChromiumPageFetcher
import app.notekea.core.data.JvmAppDispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import java.nio.file.Path
import kotlin.system.exitProcess

/** Another Notekea, whose browser is reading: it quits at the first line it is told, unless it is killed before. */
internal object BrowserHolder {
    const val READY = "ready"

    @JvmStatic
    fun main(arguments: Array<String>) {
        val launcher = BrowserLauncher(RealBrowser::orSkip, RealBrowser.system, Path.of(arguments.single()))
        val fetcher = ChromiumPageFetcher(launcher, JvmAppDispatchers())
        BrowserWithApp.install(koinApplication { modules(module { single { fetcher } }) }.koin)

        CoroutineScope(Dispatchers.IO).launch {
            fetcher.kept {
                // No such site: the browser is started all the same, and stays.
                fetcher.fetch("http://gone.invalid/")
                println(READY)
                awaitCancellation()
            }
        }

        readln()
        exitProcess(0)
    }
}
