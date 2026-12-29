package app.notekea.clips.data.browser

import app.notekea.core.platform.data.JvmSystemEnvironment
import app.notekea.core.platform.domain.OperatingSystem
import app.notekea.core.platform.domain.ResolvePlatformConventionsUseCase
import org.junit.Assume.assumeTrue

/** The browser installed on this computer, for the tests that read real pages with it; CI's machines all have one. */
internal object RealBrowser {
    private val environment = JvmSystemEnvironment()

    val system: OperatingSystem = ResolvePlatformConventionsUseCase(environment)().operatingSystem

    /** It, or the test is skipped; never skipped on CI, where it would hide that nothing was tested. */
    fun orSkip(): BrowserProgram {
        val browser = InstalledBrowsers(system, environment).first()
        if (System.getenv("CI") == null) assumeTrue("No browser is installed here", browser != null)
        return requireNotNull(browser) { "CI has no browser to test with" }
    }
}
