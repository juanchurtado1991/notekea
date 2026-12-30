import org.gradle.api.artifacts.MinimalExternalModuleDependency

object LlamaNatives {
    private val classifiers = mapOf(
        ("Linux" to "amd64") to listOf("cpu-linux-x86-64", "vulkan-linux-x86-64"),
        ("Linux" to "aarch64") to listOf("cpu-linux-aarch64"),
        ("Windows" to "amd64") to listOf("cpu-windows-x86-64", "vulkan-windows-x86-64"),
        ("Windows" to "aarch64") to listOf("cpu-windows-aarch64"),
        ("Mac" to "aarch64") to listOf("metal-macos-aarch64")
    )

    fun dependencies(library: MinimalExternalModuleDependency): List<String> = classifiers().map {
        "${library.module}:${library.versionConstraint.requiredVersion}:$it"
    }

    private fun classifiers(): List<String> {
        val system = classifiers.keys.firstOrNull { BuildHost.os.startsWith(it.first) && BuildHost.arch == it.second }
        return checkNotNull(classifiers[system]) {
            "net.ladenthin:llama has no natives for ${BuildHost.os} on ${BuildHost.arch}"
        }
    }
}
