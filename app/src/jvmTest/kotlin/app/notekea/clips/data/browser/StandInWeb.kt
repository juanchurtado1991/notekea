package app.notekea.clips.data.browser

import app.notekea.clips.data.ChromiumPageFetcher
import app.notekea.clips.data.LocalRefusingDns
import app.notekea.clips.domain.FetchedPage
import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.web.domain.PageProblem
import kotlinx.coroutines.runBlocking
import okhttp3.Dns
import java.net.InetAddress
import java.net.Socket
import java.net.UnknownHostException
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.deleteRecursively
import kotlin.io.path.listDirectoryEntries
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * A web of one site, [pages], read with the browser installed here: any name that ends in `.test` leads to it by the
 * guard alone, but `internal.test`, which is local, `turns.test`, local from its second look on, and `gone.test`,
 * which is no site.
 */
internal class StandInWeb(pages: Map<String, StandInSite.Page>) : AutoCloseable {
    val site = StandInSite(pages)
    val profiles: Path = Files.createTempDirectory("notekea-browsers")

    /** How many browsers were started. */
    var launches = 0
        private set

    // What other tests of this process left, on Windows its console.
    private val before = ProcessHandle
        .current()
        .descendants()
        .toList()

    private val names = object : Dns {
        private var turns = 0

        override fun lookup(hostname: String): List<InetAddress> {
            val address = when (hostname) {
                "gone.test" -> throw UnknownHostException(hostname)
                "internal.test" -> LOCAL
                "turns.test" -> if (turns++ == 0) PUBLIC else LOCAL
                else -> PUBLIC.takeIf { hostname.endsWith(".test") } ?: return Dns.SYSTEM.lookup(hostname)
            }

            return listOf(InetAddress.getByName(address))
        }
    }

    val fetcher = fetcherOf {
        launches += 1
        RealBrowser.orSkip()
    }

    fun fetcherOf(startLimit: Duration = START_LIMIT, browserOf: () -> BrowserProgram?): ChromiumPageFetcher =
        ChromiumPageFetcher(
            BrowserLauncher(browserOf, RealBrowser.system, profiles, startLimit) {
                PageGuard(LocalRefusingDns(names)) { Socket(InetAddress.getLoopbackAddress(), site.port) }
            },
            JvmAppDispatchers()
        )

    /** The text of the site's page at [path], or the name of why there is none. */
    fun read(path: String): String = outcomeOf(addressOf(path))

    fun outcomeOf(address: String): String = runBlocking { textOf(fetcher.fetch(address)) }

    fun addressOf(path: String): String = "http://site.test$path"

    fun textOf(fetched: Outcome<FetchedPage, PageProblem>): String = when (fetched) {
        is Outcome.Success -> fetched.value.html
        is Outcome.Failure -> fetched.error.name
    }

    fun profilesLeft(): Int = profiles.listDirectoryEntries().size

    fun onlyProfile(): Path = profiles.listDirectoryEntries().single()

    /** The programs started since the test began that are still there. */
    fun running(): List<String> = ProcessHandle
        .current()
        .descendants()
        .filter { it.isAlive && it !in before }
        .map { it.info().command().orElse("unknown") }
        .toList()

    @OptIn(ExperimentalPathApi::class)
    override fun close() {
        fetcher.close()
        site.close()
        profiles.deleteRecursively()
    }

    private companion object {
        const val PUBLIC = "93.184.216.34"
        const val LOCAL = "127.0.0.1"
        val START_LIMIT = 30.seconds
    }
}
