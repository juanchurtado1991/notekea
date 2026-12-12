package app.notekea.autotest

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.copyToRecursively
import kotlin.io.path.deleteRecursively

/**
 * The test data every case gets a fresh copy of: the vaults of `smoke-data/vaults` (Personal Notes, Work Obsidian,
 * the Ghost Serializer vault…) next to what [SmokeScenarios.prepare] builds (the Playground Vault, the Daily Vault…),
 * all in one folder, built once per process from the data bundled in the Auto-Test and deleted when it ends.
 */
@OptIn(ExperimentalPathApi::class)
object SmokeData {
    private const val TEMP_PREFIX = "notekea-auto-test"

    val folder: Path by lazy { build() }

    private fun build(): Path {
        val root = Files.createTempDirectory(TEMP_PREFIX)

        // Each process left its 10,000 files in the temp folder, which Linux empties while it starts: 20 copies in
        // an evening of checks (2026-12-11).
        Runtime.getRuntime().addShutdownHook(
            Thread {
                root.toFile().walkBottomUp().forEach { it.setWritable(true) }
                root.deleteRecursively()
            }
        )

        val bundle = BundledSmokeData.extract(target = root.resolve("bundle"))
        val data = root.resolve("data")

        SmokeScenarios(smokeData = bundle, scratch = data).prepare()

        Files.list(bundle.resolve("vaults")).use { vaults ->
            vaults.forEach {
                it.copyToRecursively(
                    target = data.resolve(it.fileName.toString()),
                    followLinks = false,
                    overwrite = true
                )
            }
        }

        return data
    }
}
