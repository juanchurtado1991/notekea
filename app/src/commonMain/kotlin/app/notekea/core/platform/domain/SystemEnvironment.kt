package app.notekea.core.platform.domain

/**
 * Raw facts read by the platform layer; every decision lives in [ResolvePlatformConventionsUseCase], so it is testable
 * for every system.
 */
interface SystemEnvironment {
    val operatingSystemName: String
    val operatingSystemVersion: String
    val userHome: String

    val javaVersion: String

    /** "development" when the build did not set it, as in tests. */
    val appVersion: String

    fun environmentVariable(name: String): String?
}
