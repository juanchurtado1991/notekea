package app.notekea.clips.data.browser

import kotlinx.coroutines.runBlocking
import java.nio.file.Path

/** Another Notekea that has its browser running and never closes it, to be killed by [ChromiumPageFetcherTest]. */
internal object BrowserHolder {
    const val READY = "ready"

    @JvmStatic
    fun main(arguments: Array<String>) {
        val profiles = Path.of(arguments.single())
        val launcher = BrowserLauncher(RealBrowser::orSkip, RealBrowser.system, profiles, DevTools.client())
        val launched = runBlocking { launcher.launch() }
        println(if (launched.valueOrNull() != null) READY else "$launched")
        Thread.sleep(Long.MAX_VALUE)
    }
}
