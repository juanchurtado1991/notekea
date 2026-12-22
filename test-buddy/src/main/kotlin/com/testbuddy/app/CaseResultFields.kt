package com.testbuddy.app

import com.testbuddy.CaseResult
import java.nio.file.Path
import kotlin.time.Duration.Companion.milliseconds

/** A [CaseResult] as a list of texts and back, for the runner's output and the results kept on disk. */
internal object CaseResultFields {
    fun of(result: CaseResult): List<String> = when (result) {
        is CaseResult.Passed -> {
            listOf(result.id, PASSED, result.duration.inWholeMilliseconds.toString())
        }

        is CaseResult.Skipped -> {
            listOf(result.id, SKIPPED)
        }

        is CaseResult.Failed -> {
            listOf(
                result.id,
                FAILED,
                result.duration.inWholeMilliseconds.toString(),
                result.message,
                result.screenshot?.toString().orEmpty()
            ) + result.steps
        }
    }

    fun parse(fields: List<String>): CaseResult? {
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

    private const val PASSED = "passed"
    private const val FAILED = "failed"
    private const val SKIPPED = "skipped"
}

/** Keeps the automatic results in [file], so an app closed after the automatic part still reports them. */
internal fun resultStore(file: Path): LineStore<CaseResult> =
    LineStore(file, CaseResultFields::of, CaseResultFields::parse) { it.id }
