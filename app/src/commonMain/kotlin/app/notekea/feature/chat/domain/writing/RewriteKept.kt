package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.markdown.FenceTracker
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.common.markdown.MarkdownCode
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.common.markdown.MarkdownSyntax

internal object RewriteKept {
    private val MARK = MarkdownPatterns.linkOr(
        listOf("\\^[\\w-]+$", MarkdownSyntax.TAG.pattern, "https?://[^\\s)\\]>]+"),
        setOf(RegexOption.MULTILINE)
    )

    private val BLOCK_ID = Regex("\\^[\\w-]+")

    fun isKept(written: String, body: String): Boolean {
        val isMarked = MARK.findAll(input = body).all {
            it.value in written
        }

        val isOpen = countOf(text = body, isCounted = ::isOpenTask) == countOf(written, ::isOpenTask)

        val isDone = countOf(text = body, isCounted = LineMarks::isDone) == countOf(written, LineMarks::isDone)

        return isMarked &&
            isOpen &&
            isDone
    }

    fun restored(written: String, body: String): String {
        val missing = MarkdownCode
            .linesOutsideFences(body)
            .map { it.trim() }
            .filter { line ->
                val left = MARK.replace(line, "")

                val isMarks =
                    MARK.containsMatchIn(line) &&
                        left.isBlank() &&
                        !BLOCK_ID.matches(line)

                isMarks && MARK.findAll(input = line).any { it.value !in written }
            }.distinct()

        if (missing.isEmpty()) return written

        return written.trimEnd() + "\n\n" + missing.joinToString("\n")
    }

    fun boxed(written: String, body: String): String {
        val boxes = MarkdownCode
            .linesOutsideFences(body)
            .filter { LineEdit.boxOf(it).isNotEmpty() }
            .groupBy({ LineEdit.textOf(it) }, { LineEdit.boxOf(it) })

        val fences = FenceTracker()

        return written.lines().joinToString("\n") { line ->
            val isCode = fences.read(line)
            val box = LineEdit.boxOf(line)

            val own = boxes[LineEdit.textOf(line)]?.distinct()?.singleOrNull()

            val isChanged =
                box.isNotEmpty() &&
                    own != null &&
                    own != box

            if (isCode || !isChanged) {
                line
            } else {
                val state = LineMarks.of(line = line).boxStart + 1

                line.replaceRange(
                    state,
                    state + 1,
                    own
                )
            }
        }
    }

    private fun countOf(text: String, isCounted: (LineMarks) -> Boolean): Int = text
        .lines()
        .count { isCounted(LineMarks.of(it)) }

    private fun isOpenTask(marks: LineMarks): Boolean = marks.taskState == MarkdownSyntax.TASK_OPEN_STATE

    fun unwrapped(text: String): String {
        val trimmed = text.trim()
        val lines = trimmed.lines()
        val fences = FenceTracker()

        val isOpen = lines.map {
            fences.read(it)
            fences.isOpen
        }

        val isWrapped =
            lines.size > 1 &&
                isOpen.dropLast(n = 1).all { it } &&
                !isOpen.last()

        if (!isWrapped) return trimmed

        return lines
            .subList(fromIndex = 1, toIndex = lines.lastIndex)
            .joinToString("\n")
            .trim()
    }
}
