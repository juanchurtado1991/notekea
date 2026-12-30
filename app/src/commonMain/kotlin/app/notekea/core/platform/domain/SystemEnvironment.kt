package app.notekea.core.platform.domain

interface SystemEnvironment {
    val operatingSystemName: String
    val operatingSystemVersion: String
    val userHome: String

    val javaVersion: String

    val appVersion: String

    fun environmentVariable(name: String): String?
}
