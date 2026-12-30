package app.notekea.feature.clips.data.browser

import app.notekea.core.platform.data.JvmSystemEnvironment
import app.notekea.core.platform.domain.OperatingSystem
import app.notekea.core.platform.domain.ResolvePlatformConventionsUseCase
import org.junit.Assume.assumeTrue

internal object RealBrowser {
    private val environment = JvmSystemEnvironment()

    val system: OperatingSystem = ResolvePlatformConventionsUseCase(environment)().operatingSystem

    /** Never skipped on CI, where skipping would hide that nothing was tested. */
    fun orSkip(): BrowserProgram {
        val browser = InstalledBrowsers(system, environment).first()
        if (System.getenv("CI") == null) assumeTrue("No browser is installed here", browser != null)
        return requireNotNull(browser) { "CI has no browser to test with" }
    }
}
