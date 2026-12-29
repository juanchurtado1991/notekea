package app.notekea.clips.data.browser

import app.notekea.core.domain.Outcome
import app.notekea.core.platform.domain.OperatingSystem
import app.notekea.core.web.domain.PageProblem
import co.touchlab.kermit.Logger
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.nio.file.Path
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** Starts the browser [browserOf] gives with nothing of the person's in it: a new profile, no extension, no account. */
internal class BrowserLauncher(
    private val browserOf: () -> BrowserProgram?,
    private val system: OperatingSystem,
    private val profiles: Path,
    private val startLimit: Duration = START_LIMIT,
    private val guardOf: () -> PageGuard = ::PageGuard
) {
    private val logger = Logger.withTag(LOG_TAG)

    /** Deletes the profiles of a Notekea that is gone, those the system lets go. */
    fun sweep() = BrowserProcess.sweep(profiles)

    suspend fun launch(): Outcome<RunningBrowser, PageProblem> {
        val browser = browserOf() ?: return Outcome.Failure(PageProblem.NO_BROWSER)
        val guard = guardOf()
        var process: BrowserProcess? = null
        var isStarted = false

        try {
            sweep()
            process = BrowserProcess.start(browser, argumentsOf(browser, guard), system, profiles)
            val running = withTimeoutOrNull(startLimit) { RunningBrowser.open(process, guard) }

            if (running != null) {
                isStarted = true
                return Outcome.Success(running)
            }
        } catch (exception: IOException) {
            logger.w(exception) { "${browser.name} could not be started" }
        } finally {
            if (!isStarted) {
                process?.close()
                guard.close()
            }
        }

        val isSandboxRefused = process?.wasSandboxRefused() == true
        logger.w { "${browser.name} did not start; its sandbox was refused: $isSandboxRefused" }
        return Outcome.Failure(if (isSandboxRefused) PageProblem.NO_SANDBOX else PageProblem.BROWSER_FAILED)
    }

    private fun argumentsOf(browser: BrowserProgram, guard: PageGuard): List<String> =
        ARGUMENTS + listOfNotNull("--headless=new".takeUnless { browser.isShell }, "--proxy-server=${guard.address}") +
            PageLoad.BLANK

    private companion object {
        const val LOG_TAG = "BrowserLauncher"
        val START_LIMIT = 30.seconds

        // What a whole browser asks its maker for on its own, which would leave by the guard as a page's request does.
        val OWN_REQUESTS = listOf(
            "AimEnabled",
            "AimServerEligibilityEnabled",
            "OptimizationHints",
            "PreconnectToSearch"
        )

        val ARGUMENTS = listOf(
            // No port, which any program of the computer could give orders to: pipes only Notekea holds.
            "--remote-debugging-pipe",
            // Everything goes by the guard, this computer's own addresses too, and it alone looks names up.
            "--proxy-bypass-list=<-loopback>",
            "--host-resolver-rules=MAP * ~NOTFOUND , EXCLUDE 127.0.0.1",
            "--force-webrtc-ip-handling-policy=disable_non_proxied_udp",
            "--deny-permission-prompts",
            "--disable-features=${OWN_REQUESTS.joinToString(",")}",
            "--disable-background-networking",
            "--disable-component-update",
            "--disable-sync",
            "--disable-extensions",
            "--disable-gpu",
            "--mute-audio",
            "--no-first-run",
            "--no-default-browser-check",
            "--password-store=basic",
            "--use-mock-keychain"
        )
    }
}
