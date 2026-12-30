package com.testbuddy.crash

/** An error as Java prints it, without the messages: they can hold a note's text or a path with the person's name. */
internal object ErrorTrace {
    fun of(error: Throwable): List<String> = lines(error, "", emptyList(), mutableSetOf())

    private fun lines(
        error: Throwable,
        label: String,
        outer: List<StackTraceElement>,
        told: MutableSet<Throwable>
    ): List<String> {
        val title = label + error.javaClass.name
        if (!told.add(error)) return listOf(title)

        val frames = error.stackTrace.toList()
        val shared = frames
            .asReversed()
            .zip(outer.asReversed())
            .takeWhile { (own, other) -> own == other }
            .size
        val more = if (shared > 0) listOf("\t... $shared more") else emptyList()

        return listOf(title) +
            frames.dropLast(shared).map { "\tat $it" } +
            more +
            error.suppressed.flatMap { lines(it, SUPPRESSED, frames, told) } +
            error.cause?.let { lines(it, CAUSED_BY, frames, told) }.orEmpty()
    }

    private const val CAUSED_BY = "Caused by: "
    private const val SUPPRESSED = "Suppressed: "
}
