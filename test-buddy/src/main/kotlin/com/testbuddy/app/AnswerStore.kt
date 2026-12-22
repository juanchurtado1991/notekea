package com.testbuddy.app

import com.testbuddy.ManualAnswer
import java.nio.file.Files
import java.nio.file.Path

/** Keeps a tester's manual answers in [file], one per line, so they can close the app and go on later. */
internal class AnswerStore(private val file: Path) {
    fun load(): Map<String, ManualAnswer> {
        if (!Files.isRegularFile(file)) return emptyMap()

        return Files
            .readAllLines(file)
            .mapNotNull(::parse)
            .associateBy { it.id }
    }

    fun save(answers: Collection<ManualAnswer>) {
        Files.createDirectories(file.parent)
        Files.write(file, answers.map(::line))
    }

    private fun line(answer: ManualAnswer): String = when (answer) {
        is ManualAnswer.Passed -> {
            listOf(answer.id, PASSED)
        }

        is ManualAnswer.NotRun -> {
            listOf(answer.id, NOT_RUN)
        }

        is ManualAnswer.Failed -> {
            listOf(
                answer.id,
                FAILED,
                LineEscape.escape(answer.note),
                answer.screenshot.orEmpty()
            ) + answer.steps.map(LineEscape::escape)
        }
    }.joinToString(SEPARATOR)

    private fun parse(line: String): ManualAnswer? {
        val fields = line.split(SEPARATOR)

        val id = fields.firstOrNull()?.takeIf { it.isNotBlank() } ?: return null

        return when (fields.getOrNull(1)) {
            PASSED -> {
                ManualAnswer.Passed(id)
            }

            NOT_RUN -> {
                ManualAnswer.NotRun(id)
            }

            FAILED -> {
                ManualAnswer.Failed(
                    id,
                    LineEscape.unescape(fields.getOrElse(2) { "" }),
                    fields.getOrNull(3)?.takeIf { it.isNotBlank() },
                    fields.drop(n = 4).map(LineEscape::unescape)
                )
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
        const val NOT_RUN = "not-run"
    }
}
