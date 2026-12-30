package app.notekea.core.platform.domain

interface SystemEnvironment {
    val operatingSystemName: String
    val operatingSystemVersion: String
    val userHome: String

    val javaVersion: String

    val appVersion: String

    /** Where the installed app keeps the files that come beside it; empty when nothing was packaged. */
    val resourcesFolder: String

    fun environmentVariable(name: String): String?
}
