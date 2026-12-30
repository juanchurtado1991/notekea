package com.testbuddy.crash

import java.time.Clock
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** Record only short action names, never what the person wrote. */
public object Breadcrumbs {
    public const val MAX_STEPS: Int = 50

    private val steps = ArrayDeque<Step>()
    private val timeFormat = DateTimeFormatter.ofPattern("HH:mm:ss")

    public fun record(step: String, clock: Clock = Clock.systemDefaultZone()) {
        val time = LocalTime.now(clock).format(timeFormat)

        synchronized(steps) {
            val last = steps.lastOrNull()

            if (last?.name == step) {
                steps[steps.lastIndex] = last.copy(time, count = last.count + 1)
            } else {
                steps.addLast(Step(time, step, 1))
            }

            while (steps.size > MAX_STEPS) steps.removeFirst()
        }
    }

    public fun recent(): List<String> = synchronized(steps) {
        steps.map {
            "${it.time} ${it.name}" + if (it.count > 1) " (×${it.count})" else ""
        }
    }

    public fun clear() {
        synchronized(steps) { steps.clear() }
    }

    private data class Step(
        val time: String,
        val name: String,
        val count: Int
    )
}
