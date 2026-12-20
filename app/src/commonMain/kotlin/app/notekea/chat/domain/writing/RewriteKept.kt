package app.notekea.chat.domain.writing

import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.markdown.MarkdownSyntax

/**
 * What a note written again must keep of its own as written: its links and pictures, block ids, tags, addresses, and
 * how many of its tasks are open and done.
 */
internal object RewriteKept {
    private val MARK = MarkdownPatterns.linkOr(
        others = listOf("\\^[\\w-]+$", MarkdownSyntax.TAG.pattern, "https?://[^\\s)\\]>]+"),
        options = setOf(RegexOption.MULTILINE)
    )

    private val BLOCK_ID = Regex(pattern = "\\^[\\w-]+")

    fun isKept(written: String, body: String): Boolean {
        val isMarked = MARK.findAll(input = body).all {
            it.value in written
        }

        val isOpen = countOf(
            text = body,
            isCounted = ::isOpenTask
        ) == countOf(text = written, isCounted = ::isOpenTask)

        val isDone = countOf(
            text = body,
            isCounted = LineMarks::isDone
        ) == countOf(text = written, isCounted = LineMarks::isDone)

        return isMarked &&
            isOpen &&
            isDone
    }

    /**
     * [written] with the lines of [body] that are only links, pictures or tags put back at its end when it left them
     * out, as a summary's `[[Dune]]` under its text is dropped when it is made a table.
     */
    fun restored(written: String, body: String): String {
        val fences = FenceTracker()

        // A block id is its paragraph's, never one at the end; a line of code stays in its block.
        val missing = body
            .lines()
            .filterNot { fences.read(text = it) }
            .map { it.trim() }
            .filter { line ->
                val left = MARK.replace(input = line, replacement = "")

                val isMarks =
                    MARK.containsMatchIn(input = line) &&
                        left.isBlank() &&
                        !BLOCK_ID.matches(input = line)

                isMarks && MARK.findAll(input = line).any { it.value !in written }
            }
            .distinct()

        if (missing.isEmpty()) return written

        return written.trimEnd() + "\n\n" + missing.joinToString(separator = "\n")
    }

    /**
     * [written] with each task's box as [body] has it, found by its text, as a list put in order may come back with
     * every box ticked. `complete_task` ticks, never a rewrite.
     */
    fun boxed(written: String, body: String): String {
        val boxes = body
            .lines()
            .filter { LineEdit.boxOf(line = it).isNotEmpty() }
            .groupBy(
                keySelector = { LineEdit.textOf(line = it) },
                valueTransform = { LineEdit.boxOf(line = it) }
            )

        val fences = FenceTracker()

        return written.lines().joinToString(separator = "\n") { line ->
            val isCode = fences.read(text = line)
            val box = LineEdit.boxOf(line = line)

            val own = boxes[LineEdit.textOf(line = line)]?.distinct()?.singleOrNull()

            val isChanged =
                box.isNotEmpty() &&
                    own != null &&
                    own != box

            if (isCode || !isChanged) {
                line
            } else {
                val state = LineMarks.of(line = line).boxStart + 1

                line.replaceRange(
                    startIndex = state,
                    endIndex = state + 1,
                    replacement = own
                )
            }
        }
    }

    private fun countOf(text: String, isCounted: (LineMarks) -> Boolean): Int = text
        .lines()
        .count { isCounted(LineMarks.of(line = it)) }

    private fun isOpenTask(
        marks: LineMarks
    ): Boolean = marks.taskState == MarkdownSyntax.TASK_OPEN_STATE

    /** [text] out of the one fence a small model may wrap it in, and trimmed. */
    fun unwrapped(text: String): String {
        val trimmed = text.trim()
        val lines = trimmed.lines()
        val fences = FenceTracker()

        // Open from its first line to its last, which closes it.
        val isOpen = lines.map {
            fences.read(text = it)
            fences.isOpen
        }

        val isWrapped =
            lines.size > 1 &&
                isOpen.dropLast(n = 1).all { it } &&
                !isOpen.last()

        if (!isWrapped) return trimmed

        return lines
            .subList(fromIndex = 1, toIndex = lines.lastIndex)
            .joinToString(separator = "\n")
            .trim()
    }
}
