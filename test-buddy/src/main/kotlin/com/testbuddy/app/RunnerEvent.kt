package com.testbuddy.app

import com.testbuddy.CaseResult

internal sealed class RunnerEvent {
    data class Started(val id: String) : RunnerEvent()

    data class Step(val text: String) : RunnerEvent()

    data class Ended(val result: CaseResult) : RunnerEvent()

    data object Done : RunnerEvent()

    fun line(): String = PREFIX + when (this) {
        is Started -> listOf(STARTED, id)
        is Step -> listOf(STEP, text)
        is Ended -> listOf(ENDED) + CaseResultFields.of(result)
        Done -> listOf(DONE)
    }.joinToString(SEPARATOR) { LineEscape.escape(it) }

    companion object {
        const val PREFIX = "TEST-BUDDY\t"

        fun parse(line: String): RunnerEvent? {
            if (!line.startsWith(PREFIX)) return null

            val fields = line
                .removePrefix(PREFIX)
                .split(SEPARATOR)
                .map(LineEscape::unescape)

            return when (fields.firstOrNull()) {
                STARTED -> fields.getOrNull(1)?.let { Started(it) }
                STEP -> fields.getOrNull(1)?.let { Step(it) }
                ENDED -> CaseResultFields.parse(fields.drop(1))?.let { Ended(it) }
                DONE -> Done
                else -> null
            }
        }

        private const val SEPARATOR = "\t"
        private const val STARTED = "started"
        private const val STEP = "step"
        private const val ENDED = "ended"
        private const val DONE = "done"
    }
}
