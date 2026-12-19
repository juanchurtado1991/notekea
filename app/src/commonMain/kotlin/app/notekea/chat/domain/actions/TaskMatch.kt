package app.notekea.chat.domain.actions

import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.tasks.NoteTask

/**
 * The open task of a note a step's words mean: the task of those words, else the ones that hold them, else the
 * longest they hold (never for a card's words), Markdown and task dates left out. Tasks alike that differ ("call":
 * "Call mom", "Call dentist") are [Several], never the first of them; identical lines are one.
 */
sealed interface TaskMatch {
    data class One(val task: NoteTask) : TaskMatch

    data class Several(val texts: List<String>) : TaskMatch

    data object None : TaskMatch

    companion object {
        private val DATE = Regex(pattern = "[📅⏳🛫✅➕]\\s*\\d{4}-\\d{2}-\\d{2}")
        private val BLOCK_ID = Regex(pattern = "\\s\\^[\\w-]+\\s*$")
        private val WIKI = Regex(pattern = "\\[\\[(?:[^\\]|]*\\|)?([^\\]]*)]]")
        private val LINK = Regex(pattern = "\\[([^\\]]*)]\\([^)]*\\)")
        private val MARKS = Regex(pattern = "\\*\\*|__|~~|==|[*`]")
        private val SPACES = Regex(pattern = "\\s+")

        fun of(tasks: List<NoteTask>, wanted: String, isShown: Boolean = false): TaskMatch {
            val open = tasks.filterNot { it.isDone }

            val tier = closest(items = open, wanted = wanted, isShown = isShown) { it.text }

            val texts = tier
                .map { it.text.trim() }
                .distinctBy { plain(text = it) }

            return when {
                tier.isEmpty() -> None
                texts.size > 1 -> Several(texts = texts)
                else -> One(task = tier.first())
            }
        }

        /** The tasks of [note]: the vault's, and those the plan's steps [before] add, which may be ticked after. */
        fun tasksOf(
            note: RelativePath,
            notes: Collection<NoteEntry>,
            before: List<ActionStep>
        ): List<NoteTask> {
            val indexed = notes.firstOrNull { it.file.path == note }?.metadata?.tasks.orEmpty()

            val added = before
                .filter {
                    it.kind == ActionKind.ADD_TASK && note in it.notes
                }
                .map {
                    NoteTask(
                        stateIndex = -1,
                        endIndex = -1,
                        text = it.text.orEmpty(),
                        isDone = false
                    )
                }

            return indexed + added
        }

        /**
         * The [items] whose text ([textOf]) [wanted] means: those of its words, else those that hold them, else, unless
         * a card [isShown] them, the longest they hold; none when it has no words. Shared with [LineMatch].
         */
        fun <T> closest(
            items: List<T>,
            wanted: String,
            isShown: Boolean,
            textOf: (T) -> String
        ): List<T> {
            val words = plain(text = wanted)
            if (words.isEmpty()) return emptyList()

            val plains = items
                .map {
                    it to plain(text = textOf(it))
                }
                .filter { (_, text) -> text.isNotEmpty() }

            val same = plains.filter { (_, text) -> text == words }

            val holding = plains.filter { (_, text) -> holdsWhole(text = text, part = words) }

            // A line saying only some of what a card showed is another ("Pay rent" for "Pay rent and utilities").
            val held = plains.filter { (_, text) ->
                !isShown && holdsWhole(text = words, part = text)
            }

            val longest = held.maxOfOrNull { (_, text) -> text.length }

            return same
                .ifEmpty { holding }
                .ifEmpty {
                    held.filter { (_, text) -> text.length == longest }
                }
                .map { (item, _) -> item }
        }

        /**
         * Whether [text] holds [part] as whole words: a word cut inside ("tea" in "steak", "rent" in "current") is
         * another word, so it never names the line.
         */
        private fun holdsWhole(text: String, part: String): Boolean {
            val opensWord = part.first().isLetterOrDigit()
            val closesWord = part.last().isLetterOrDigit()
            var start = text.indexOf(string = part)

            while (start >= 0) {
                val end = start + part.length

                val isOpen =
                    !opensWord ||
                        start == 0 ||
                        !text[start - 1].isLetterOrDigit()

                val isClosed =
                    !closesWord ||
                        end == text.length ||
                        !text[end].isLetterOrDigit()

                if (isOpen && isClosed) return true

                start = text.indexOf(
                    string = part,
                    startIndex = start + 1
                )
            }

            return false
        }

        /** [text] as its words alone: no Markdown marks, no link targets, no task dates, lower case. */
        fun plain(text: String): String = text
            .replace(regex = DATE, replacement = "")
            .replace(regex = BLOCK_ID, replacement = "")
            .replace(regex = WIKI, replacement = "\$1")
            .replace(regex = LINK, replacement = "\$1")
            .replace(regex = MARKS, replacement = "")
            .replace(regex = SPACES, replacement = " ")
            .trim()
            .lowercase()
    }
}
