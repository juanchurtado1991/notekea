package app.notekea.core.memory.domain

import app.notekea.core.common.markdown.LineMarks

enum class MemorySection(val heading: String) {
    PEOPLE("People and names"),
    PLACES("Where things go"),
    AREAS("Areas"),
    ANSWERS("How I like answers"),
    ABOUT("About me"),
    SOURCES("Sources"),
    OTHER("");

    companion object {
        fun of(heading: String): MemorySection = entries.firstOrNull {
            it != OTHER && it.heading.equals(heading.trim(), true)
        } ?: OTHER

        fun ofHeadingLine(line: String): MemorySection? = LineMarks
            .of(line = line.trim())
            .takeIf {
                it.headingLevel == SECTION_LEVEL && it.quoteDepth == 0
            }?.headingTitle
            ?.takeIf { it.isNotEmpty() }
            ?.let { of(it) }

        private const val SECTION_LEVEL = 2
    }
}
