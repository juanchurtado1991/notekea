package app.notekea.feature.clips.data.browser

import app.notekea.core.common.Outcome
import app.notekea.core.platform.data.JvmAppDispatchers
import app.notekea.core.web.domain.PageProblem
import app.notekea.feature.clips.data.ChromiumPageFetcher
import app.notekea.feature.clips.data.LocalRefusingDns
import app.notekea.feature.clips.domain.article.FetchedPage
import java.io.IOException
import java.net.InetAddress
import java.net.Socket
import java.net.UnknownHostException
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.deleteRecursively
import kotlin.io.path.listDirectoryEntries
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.runBlocking
import okhttp3.Dns

/**
 * `.test` names lead to the site, except `internal.test` (local), `turns.test` (local from second lookup) and
 * `gone.test` (no site).
 */
internal class StandInWeb(
    pages: Map<String, StandInSite.Page>,
    private val endLimit: Duration = END_LIMIT
) : AutoCloseable {
    val site = StandInSite(pages)
    val profiles: Path = Files.createTempDirectory("notekea-browsers")

    var launches = 0
        private set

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

    fun read(path: String): String = outcomeOf(addressOf(path))

    fun outcomeOf(address: String): String = runBlocking { textOf(fetcher.fetch(address)) }

    fun addressOf(path: String): String = "http://site.test$path"

    fun textOf(fetched: Outcome<FetchedPage, PageProblem>): String = when (fetched) {
        is Outcome.Success -> fetched.value.html
        is Outcome.Failure -> fetched.error.name
    }

    fun profilesLeft(): Int = profiles.listDirectoryEntries().size

    fun onlyProfile(): Path = profiles.listDirectoryEntries().single()

    /** Whose profiles are left, which files are held and which browsers run, for the test that finds one to say. */
    @OptIn(ExperimentalPathApi::class)
    fun whatIsHeld(): String {
        val held = profiles.listDirectoryEntries().map { profile ->
            val failure = runCatching { profile.deleteRecursively() }.exceptionOrNull()
            "${profile.fileName}: ${failure?.suppressed?.toList()?.ifEmpty { listOf(failure) } ?: "nothing holds it"}"
        }

        val browser = RealBrowser.orSkip().program.toString()
        val running = ProcessHandle.allProcesses().filter { it.info().command().orElse("") == browser }.toList()
        val parents = running.map { "${it.pid()} of ${it.parent().map(ProcessHandle::pid).orElse(null)}" }
        return "This is process ${ProcessHandle.current().pid()}. Left: $held. Browsers running: $parents"
    }

    fun running(): List<String> = started().map { it.info().command().orElse("unknown") }

    private fun started(): List<ProcessHandle> = ProcessHandle
        .current()
        .descendants()
        .filter { it.isAlive && it !in before }
        .toList()

    @OptIn(ExperimentalPathApi::class)
    override fun close() {
        fetcher.close()
        site.close()
        checkEnded()

        try {
            profiles.deleteRecursively()
        } catch (_: IOException) {
            // Windows holds the files of a program for a moment after it ends; the folder is a temporary one.
        }
    }

    private fun checkEnded() {
        val ends = started().map { it.onExit() }.toTypedArray()

        try {
            CompletableFuture.allOf(*ends).get(endLimit.inWholeMilliseconds, TimeUnit.MILLISECONDS)
        } catch (_: TimeoutException) {
            error("Still running: ${running()}")
        }
    }

    private companion object {
        const val PUBLIC = "93.184.216.34"
        const val LOCAL = "127.0.0.1"
        val START_LIMIT = 30.seconds
        val END_LIMIT = 30.seconds
    }
}
