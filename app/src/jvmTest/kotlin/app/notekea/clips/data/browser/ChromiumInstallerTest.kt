package app.notekea.clips.data.browser

import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.download.data.ArchiveInstaller
import app.notekea.core.download.data.RangeFileServer
import app.notekea.core.download.domain.DownloadError
import app.notekea.core.download.domain.InstallProgress
import app.notekea.core.platform.domain.FakeSystemEnvironment
import app.notekea.core.platform.domain.OperatingSystem
import app.notekea.core.web.domain.BrowserState
import app.notekea.core.web.domain.DownloadBrowserUseCase
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.HttpUrl.Companion.toHttpUrl
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.deleteRecursively
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock

/** Google's browser downloaded from a real server to a real folder, only where the system has none. */
@OptIn(ExperimentalPathApi::class)
class ChromiumInstallerTest {
    private val root = Files.createTempDirectory("notekea-browser")
    private val zip = zipOf("chrome-headless-shell-linux64/chrome-headless-shell")
    private val server = RangeFileServer(zip)

    // Google's address, answered by the test's server.
    private val client = HttpClient(OkHttp) {
        engine {
            addInterceptor { chain ->
                val request = chain.request()
                chain.proceed(request.newBuilder().url(server.url.toHttpUrl()).build())
            }
        }
    }

    private var system: Path? = null
    private val sandboxSwitch = root.resolve("restrict")
    private val installer = ChromiumInstaller(
        InstalledBrowsers(OperatingSystem.LINUX, FakeSystemEnvironment("Linux", root.toString())) { it == system },
        ChromiumBuild("linux64", zip.size.toLong(), sha256Of(zip)),
        ArchiveInstaller(client, root.resolve("browser"), JvmAppDispatchers()),
        JvmAppDispatchers(),
        Clock.System,
        sandboxSwitch
    )

    @AfterTest
    fun tearDown() {
        installer.close()
        client.close()
        server.close()
        root.deleteRecursively()
    }

    private suspend fun until(isReached: (BrowserState) -> Boolean): BrowserState =
        withTimeout(WAIT_MILLIS) { installer.state.first(isReached) }

    @Test
    fun `with no browser one is downloaded and used, and deleted when asked`() = runBlocking {
        val before = installer.browser()
        val isReady = withTimeout(WAIT_MILLIS) { DownloadBrowserUseCase(installer)() }
        val used = installer.browser()
        installer.delete()
        until { !it.isDownloaded }

        assertEquals<Any?>(
            listOf(null, true, "chrome-headless-shell", null),
            listOf(before, isReady, used?.program?.fileName.toString(), installer.browser())
        )
    }

    @Test
    fun `a download that is cut says so, and the next try goes on from its bytes`() = runBlocking {
        server.cutAfter = zip.size / 2
        val isReady = withTimeout(WAIT_MILLIS) { DownloadBrowserUseCase(installer)() }
        val failed = installer.state.value.installation
            ?.progress
        server.cutAfter = null
        val isReadyAgain = withTimeout(WAIT_MILLIS) { DownloadBrowserUseCase(installer)() }

        assertEquals<Any?>(
            listOf(false, InstallProgress.Failed(DownloadError.Network), true, true),
            listOf(isReady, failed, isReadyAgain, server.ranges.last() != null)
        )
    }

    @Test
    fun `a browser installed meanwhile is seen, and goes before the one downloaded`() = runBlocking {
        withTimeout(WAIT_MILLIS) { DownloadBrowserUseCase(installer)() }
        system = Path.of("/opt/google/chrome/chrome")
        installer.check()

        assertEquals(
            listOf("Google Chrome", "Google Chrome"),
            listOf(until { it.installedName != null }.installedName, installer.browser()?.name)
        )
    }

    // Ubuntu's: 132 MB were offered that could never start.
    @Test
    fun `none is offered where the system does not let a downloaded one close its pages in a sandbox`() = runBlocking {
        val before = installer.state.value.isDownloadable
        Files.writeString(sandboxSwitch, "1\n")
        installer.check()
        val restricted = until { !it.isDownloadable }.isReady
        Files.writeString(sandboxSwitch, "0\n")
        installer.check()

        assertEquals(listOf(true, false, true), listOf(before, restricted, until { it.isDownloadable }.isDownloadable))
    }

    private companion object {
        const val WAIT_MILLIS = 20_000L

        fun zipOf(program: String): ByteArray {
            val bytes = ByteArrayOutputStream()

            ZipOutputStream(bytes).use {
                it.putNextEntry(ZipEntry(program))
                it.write(Random(seed = 5).nextBytes(3_000_000))
            }

            return bytes.toByteArray()
        }

        fun sha256Of(bytes: ByteArray): String = MessageDigest
            .getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }
    }
}
