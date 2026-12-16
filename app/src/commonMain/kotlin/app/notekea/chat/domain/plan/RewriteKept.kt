package app.notekea.chat.domain.plan

import app.notekea.core.domain.markdown.FenceTracker

/**
 * What a note written again must keep of its own as written (the developer's Arepas lost its picture, 2026-12-07):
 * its links and pictures, block ids, tags, addresses, and how many of its tasks are open and done.
 */
internal object RewriteKept {
    private val MARK = Regex(
        pattern = "!?\\[\\[[^\\]]+]]|!?\\[[^\\]]*]\\([^)]+\\)|\\^[\\w-]+$|(?<![\\w#&/])#[\\p{L}][\\p{L}\\d_/-]*|" +
            "https?://[^\\s)\\]>]+",
        option = RegexOption.MULTILINE
    )

    private val BLOCK_ID = Regex(pattern = "\\^[\\w-]+")
    private val BOX = Regex(pattern = "\\[[ xX]]")

    // A labelled word list: what asks a task to be ticked or not.
    private val TICKS = Regex(
        pattern = "\\b(un)?(tick|check|mark)(ed|s)?\\b|\\b(complete|done|finish)(d|ed)?\\b|" +
            "\\b(des)?mar(ca|que)\\w*|\\b(hech|complet|terminad)[oa]s?\\b",
        option = RegexOption.IGNORE_CASE
    )

    private val OPEN_TASK = Regex(pattern = "(?m)^\\s*[-*+] \\[ ]")
    private val DONE_TASK = Regex(pattern = "(?m)^\\s*[-*+] \\[[xX]]")
    private val FENCE = Regex(pattern = "^```[a-zA-Z]*\\n([\\s\\S]*?)\\n```$")

    fun isKept(written: String, body: String): Boolean {
        val isMarked = MARK.findAll(input = body).all {
            it.value in written
        }

        val isOpen = countOf(
            task = OPEN_TASK,
            text = body
        ) == countOf(task = OPEN_TASK, text = written)

        val isDone = countOf(
            task = DONE_TASK,
            text = body
        ) == countOf(task = DONE_TASK, text = written)

        return isMarked &&
            isOpen &&
            isDone
    }

    /**
     * [written] with the lines of [body] that are only links, pictures or tags put back at its end when it left them
     * out: the summary's `[[Dune]]` under its text was dropped from its table (the user suite, 2026-12-09).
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
     * [written] with each task's box as [body] has it, found by its text: a list put in alphabetical order came back
     * with every box ticked, and was refused (practice, 2026-12-17). Asked [what] names a
     * tick of, it is left as it came, to be refused: `complete_task` ticks.
     */
    fun boxed(written: String, body: String, what: String): String {
        if (TICKS.containsMatchIn(input = what)) return written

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
                line.replaceFirst(regex = BOX, replacement = "[$own]")
            }
        }
    }

    private fun countOf(task: Regex, text: String): Int = task.findAll(input = text).count()

    /** [text] out of the one fence a small model may wrap it in, and trimmed. */
    fun unwrapped(text: String): String {
        val trimmed = text.trim()

        return FENCE
            .matchEntire(input = trimmed)
            ?.groupValues
            ?.get(1)
            ?.trim() ?: trimmed
    }
}
