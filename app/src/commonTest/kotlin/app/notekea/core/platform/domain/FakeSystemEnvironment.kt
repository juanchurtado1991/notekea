package app.notekea.core.platform.domain

class FakeSystemEnvironment(
    override val operatingSystemName: String,
    override val userHome: String,
    private val environmentVariables: Map<String, String> = emptyMap(),
    override val operatingSystemVersion: String = "7.2",
    override val javaVersion: String = "21.0.11",
    override val appVersion: String = "1.0.0",
    override val resourcesFolder: String = "/opt/notekea/resources"
) : SystemEnvironment {
    override fun environmentVariable(name: String): String? = environmentVariables[name]
}
