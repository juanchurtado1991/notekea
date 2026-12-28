package app.notekea.clips.data.browser

import app.notekea.core.download.data.ArchivedProgram
import app.notekea.core.download.domain.DownloadFile
import app.notekea.core.platform.domain.OperatingSystem

/**
 * Chrome's shell for pages, with no window, as Google publishes it for tests (Chrome for Testing): its zip for a
 * [platform] by the name Google gives it.
 */
internal data class ChromiumBuild(
    val platform: String,
    val size: Long,
    val sha256: String
) {
    val archived: ArchivedProgram
        get() {
            val folder = "$SHELL-$platform"
            val program = if (platform == WINDOWS) "$SHELL.exe" else SHELL

            return ArchivedProgram(
                DownloadFile("$folder.zip", "$REPOSITORY/$VERSION/$platform/$folder.zip", size, sha256),
                VERSION,
                program,
                folder
            )
        }

    companion object {
        private const val VERSION = "159.0.8154.112"
        private const val REPOSITORY = "https://storage.googleapis.com/chrome-for-testing-public"
        private const val SHELL = "chrome-headless-shell"
        private const val WINDOWS = "win64"
        private val ARM = setOf("aarch64", "arm64")

        // Each zip downloaded once on 2026-12-28; its MD5 matched the one Google's own server gives.
        private val BUILDS = listOf(
            ChromiumBuild("linux64", 131_970_436, "698e182d4e1144476a76e1453057a7cd8b4a5532270ff8813942df620b02a802"),
            ChromiumBuild(
                "linux-arm64",
                130_065_932,
                "c9133d3f2ab193c266b6b5611e65d30813c8168896e15d00440df4030757bd00"
            ),
            ChromiumBuild("mac-arm64", 105_866_992, "8f64b835cbc04ab0a6f6cf014fcf5b1acd97bc386045e96d5e3d8fddc9714a54"),
            ChromiumBuild("mac-x64", 112_225_692, "07deeee4d25bd2e561f7c5c215dd777e0d691f2088956f73d473323a8d3075a8"),
            ChromiumBuild(WINDOWS, 130_120_919, "7ad3b156ffc0c19e6cb6ecb2767c00b4d97496425d1792688e1a98bed58e8ccd")
        )

        /** The build for [system] on its [architecture]. */
        fun of(system: OperatingSystem, architecture: String): ChromiumBuild {
            val isArm = architecture.lowercase() in ARM

            val platform = when (system) {
                OperatingSystem.LINUX -> if (isArm) "linux-arm64" else "linux64"

                OperatingSystem.MACOS -> if (isArm) "mac-arm64" else "mac-x64"

                // Windows on ARM runs the programs of the other processors.
                OperatingSystem.WINDOWS -> WINDOWS
            }

            return BUILDS.first { it.platform == platform }
        }
    }
}
