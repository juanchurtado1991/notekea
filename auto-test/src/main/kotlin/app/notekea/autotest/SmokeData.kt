package app.notekea.autotest

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.copyToRecursively

@OptIn(ExperimentalPathApi::class)
object SmokeData {
    private const val TEMP_PREFIX = "notekea-auto-test"

    val folder: Path by lazy { build() }

    private fun build(): Path {
        val root = Files.createTempDirectory(TEMP_PREFIX)

        root.deleteOnExit()

        val bundle = BundledSmokeData.extract(root.resolve("bundle"))
        val data = root.resolve("data")

        SmokeScenarios(bundle, data).prepare()

        Files.list(bundle.resolve("vaults")).use { vaults ->
            vaults.forEach {
                it.copyToRecursively(
                    data.resolve(it.fileName.toString()),
                    followLinks = false,
                    overwrite = true
                )
            }
        }

        return data
    }
}
