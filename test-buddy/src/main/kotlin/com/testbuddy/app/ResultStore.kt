package com.testbuddy.app

import com.testbuddy.CaseResult
import java.nio.file.Files
import java.nio.file.Path
import kotlin.time.Duration.Companion.milliseconds

/** Keeps the automatic results in [file], so an app closed after the automatic part still reports them. */
internal class ResultStore(private val file: Path) {
    fun load(): Map<String, CaseResult> {
        if (!Files.isRegularFile(file)) return emptyMap()

        return Files
            .readAllLines(file)
            .mapNotNull(::parse)
            .associateBy { it.id }
    }

    fun save(results: Collection<CaseResult>) {
        Files.createDirectories(file.parent)
        Files.write(file, results.map(::line))
    }

    private fun line(result: CaseResult): String = when (result) {
        is CaseResult.Passed -> {
            listOf(
                result.id,
                PASSED,
                result.duration.inWholeMilliseconds.toString()
            )
        }

        is CaseResult.Skipped -> {
            listOf(result.id, SKIPPED)
        }

        is CaseResult.Failed -> {
            listOf(
                result.id,
                FAILED,
                result.duration.inWholeMilliseconds.toString(),
                result.message.replace(Regex("\\s+"), " "),
                result.screenshot?.toString().orEmpty()
            ) + result.steps.map { it.replace(Regex("\\s+"), " ") }
        }
    }.joinToString(SEPARATOR)

    private fun parse(line: String): CaseResult? {
        val fields = line.split(SEPARATOR)

        val id = fields.firstOrNull()?.takeIf { it.isNotBlank() } ?: return null

        val duration = fields.getOrNull(2)?.toLongOrNull()?.milliseconds

        return when (fields.getOrNull(1)) {
            PASSED -> {
                duration?.let { CaseResult.Passed(id, it) }
            }

            SKIPPED -> {
                CaseResult.Skipped(id)
            }

            FAILED -> {
                duration?.let {
                    CaseResult.Failed(
                        id,
                        fields.getOrElse(3) { "" },
                        it,
                        fields
                            .getOrNull(4)
                            ?.takeIf(String::isNotBlank)
                            ?.let(Path::of),
                        fields.drop(5)
                    )
                }
            }

            else -> {
                null
            }
        }
    }

    private companion object {
        const val SEPARATOR = "\t"
        const val PASSED = "passed"
        const val FAILED = "failed"
        const val SKIPPED = "skipped"
    }
}
