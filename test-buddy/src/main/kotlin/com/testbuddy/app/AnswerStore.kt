package com.testbuddy.app

import com.testbuddy.ManualAnswer
import java.nio.file.Path

private const val PASSED = "passed"
private const val FAILED = "failed"
private const val NOT_RUN = "not-run"

/** Keeps a tester's manual answers in [file], one per line, so they can close the app and go on later. */
internal fun answerStore(file: Path): LineStore<ManualAnswer> = LineStore(file, ::answerFields, ::parseAnswer) {
    it.id
}

private fun answerFields(answer: ManualAnswer): List<String> = when (answer) {
    is ManualAnswer.Passed -> {
        listOf(answer.id, PASSED)
    }

    is ManualAnswer.NotRun -> {
        listOf(answer.id, NOT_RUN)
    }

    is ManualAnswer.Failed -> {
        listOf(answer.id, FAILED, answer.note, answer.screenshot.orEmpty()) + answer.steps
    }
}

private fun parseAnswer(fields: List<String>): ManualAnswer? {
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
                fields.getOrElse(2) { "" },
                fields.getOrNull(3)?.takeIf { it.isNotBlank() },
                fields.drop(4)
            )
        }

        else -> {
            null
        }
    }
}
