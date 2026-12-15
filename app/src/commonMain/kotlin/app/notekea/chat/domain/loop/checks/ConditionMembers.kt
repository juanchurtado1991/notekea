package app.notekea.chat.domain.loop.checks

import app.notekea.chat.domain.loop.TurnState
import app.notekea.chat.domain.loop.frame.FrameCount
import app.notekea.chat.domain.loop.frame.FrameQuestions
import app.notekea.chat.domain.plan.NoteProperties
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.tool.ModelJson
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.change.ProposeTool
import app.notekea.chat.domain.tool.work.AnswerTool
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.TextFolder

/**
 * The last look before a change to, or an answer about, every note a condition picks out ("tag the clients who owe",
 * "the decisions of the October meetings"): each note beside those chosen or read in their folders is read alone and
 * marked, and the code compares. A choice the marks disagree with, or an answer leaving one out, is held once.
 */
internal class ConditionMembers(
    llmEngine: LlmEngine,
    modelJson: ModelJson,
    private val vaultGuide: VaultGuide
) {
    private val asking = FrameQuestions(llmEngine = llmEngine, modelJson = modelJson)

    /** The model told when [call] changes notes other than those meeting the request, or answers without one. */
    suspend fun heldOf(call: ToolCall, state: TurnState): String? {
        val isEvery = state.frame?.count == FrameCount.EVERY
        if (!isEvery) return null

        return when (call.name) {
            ProposeTool.NAME -> proposedOf(state = state)
            AnswerTool.NAME -> answeredOf(call = call, state = state)
            else -> null
        }
    }

    private suspend fun proposedOf(state: TurnState): String? {
        if (LOOKED in state.told) return null
        val chosen = chosenOf(state = state) ?: return null
        val candidates = candidatesOf(chosen = chosen, state = state) ?: return null
        state.told += LOOKED

        val meeting = meetingOf(
            candidates = candidates,
            state = state,
            request = state.task
        ) ?: return null

        val added = meeting - chosen
        val left = chosen - meeting
        val isAgreed = meeting.isEmpty() || (added.isEmpty() && left.isEmpty())
        return if (isAgreed) null else heldWith(meeting = meeting, left = left)
    }

    // An answer about every note a condition picks out, from the notes the loop found by their words: "the decisions of
    // the October meetings" read in the meetings that write "decisions", the Budget meeting's never read (batch 13,
    // 2026-12-12). The notes of a folder where two or more were read, unread or read and left out of the answer (the
    // Design review and the retro read, then not named, suite3 9, 2026-12-13), are each marked, 24 at most; those
    // that meet it are named once.
    private suspend fun answeredOf(call: ToolCall, state: TurnState): String? {
        val read = state.turn.reads.read.toSet()
        val answer = call.text(name = AnswerTool.TEXT)

        if (ANSWER_LOOKED in state.told) {
            return leftAgainOf(answer = answer, read = read, state = state)
        }

        val folders = read
            .groupingBy { it.parent }
            .eachCount()
            .filterValues { it >= MIN_READ_BESIDE }
            .keys

        // The unread among those the loop looked at, and the read the answer does not name.
        val unread = state.turn.looked.filter { note ->
            note.file.path !in read
        }

        val left = state.turn.notes.filter { note ->
            note.file.path in read && !isNamed(path = note.file.path, answer = answer)
        }

        // The unread first, as before; the left out fill what is left of the most marked.
        val first = inFoldersOf(notes = unread, folders = folders)
        if (first.size > MOST_NOTES) return null

        val second = inFoldersOf(notes = left, folders = folders).take(n = MOST_NOTES - first.size)

        val unanswered = (first + second)
            .distinctBy { it.file.path }
            .takeIf { it.isNotEmpty() }
            ?: return null

        state.told += ANSWER_LOOKED

        // Asked by the frame's words for the notes ("las reuniones de octubre"), not the question: asked "what was
        // decided in them", the Budget meeting, whose text never says "decided", was marked no (batch 14).
        val condition = state.frame?.words?.takeIf { it.isNotBlank() } ?: state.task

        val meeting = meetingOf(
            candidates = unanswered,
            state = state,
            request = condition
        ) ?: return null

        if (meeting.isEmpty()) return null
        state.members += meeting

        return answerHeldOf(
            unread = meeting - read,
            left = meeting intersect read
        )
    }

    // Held once, the Retro October was read, marked, and left out again (suite3 9, batch 19c): a note marked as
    // meeting the request and still not named is named once more, alone. One still unread is read by the code and
    // given whole: told twice to read the Vendor call, the 12B answered again without it (held-out 11, batch 20m).
    private suspend fun leftAgainOf(
        answer: String,
        read: Set<RelativePath>,
        state: TurnState
    ): String? {
        val left = state.members.filterNot { isNamed(path = it, answer = answer) }
        val isHeld = left.isNotEmpty() && state.told.add(element = LEFT_AGAIN)
        if (!isHeld) return null

        val (meets, isNot, it) = if (left.size == 1) {
            Triple("meets", "is", "it")
        } else {
            Triple("meet", "are", "them")
        }

        val unread = left.filterNot { path ->
            path in read
        }

        return "(Not done: ${namesOf(paths = left.toSet())} $meets the request too, read above, and $isNot still " +
            "not in the answer. Answer from $it as well: what each writes of what the task asks.)" +
            givenOf(unread = unread, state = state)
    }

    // The unread notes' properties and text, each read for the model and counted as read.
    private suspend fun givenOf(unread: List<RelativePath>, state: TurnState): String {
        val notes = state.turn.looked.filter { note ->
            note.file.path in unread
        }

        if (notes.isEmpty()) return ""

        val texts = vaultGuide.textsOf(vaultPath = state.turn.vaultPath, notes = notes)

        return notes.joinToString(separator = "") { note ->
            val path = note.file.path
            state.turn.reads.add(note = path)
            val lines = NoteProperties.of(note = note) + texts[path].orEmpty()
            val text = lines.joinToString(separator = "\n").take(n = GIVEN_LENGTH)
            "\n\n${path.bare()}:\n$text"
        }
    }

    private fun answerHeldOf(unread: Set<RelativePath>, left: Set<RelativePath>): String {
        if (left.isEmpty()) {
            val (meets, them) = if (unread.size == 1) "meets" to "it" else "meet" to "them"

            return "(Not done: the task is about every note that meets the request, and " +
                "${namesOf(paths = unread)} $meets it too, unread. Read $them, then answer from all of them.)"
        }

        val toRead = if (unread.isEmpty()) {
            ""
        } else {
            " Unread, they meet it too: ${namesOf(paths = unread)}; read them."
        }

        return "(Not done: the task is about every note that meets the request. Read and left out of the answer: " +
            "${namesOf(paths = left)}.$toRead Answer from all of them, each named.)"
    }

    // Whether [answer] names the note at [path]: by its name without its date ("Design review" of "2026-10-23 Design
    // review"), punctuation and accents aside. A note named by its date alone (a daily note) is taken as named.
    private fun isNamed(path: RelativePath, answer: String): Boolean {
        val file = path
            .bare()
            .substringAfterLast(delimiter = '/')
            .replace(regex = DATED, replacement = " ")

        val name = plainOf(text = file)
        return name.isBlank() || name in plainOf(text = answer)
    }

    private fun inFoldersOf(notes: List<NoteEntry>, folders: Set<RelativePath?>): List<NoteEntry> =
        notes.filter { note ->
            note.file.path.isMarkdown && note.file.path.parent in folders
        }

    private fun plainOf(text: String): String = TextFolder
        .fold(text = text)
        .lowercase()
        .replace(regex = NOT_WORD, replacement = " ")
        .split(' ')
        .filter { it.isNotEmpty() }
        .joinToString(separator = " ")

    // The notes the proposal changes, when every change is to whole notes (a tag, a property); else none to look at.
    private fun chosenOf(state: TurnState): Set<RelativePath>? {
        val changes = state.turn.work.changes
        val isOnNotes = changes.isNotEmpty() && changes.all { it.kind.isOnNote }
        if (!isOnNotes) return null

        return changes
            .flatMap { it.notes }
            .mapNotNull { state.turn.noteNamed(name = it) }
            .toSet()
            .takeIf { it.isNotEmpty() }
    }

    // The chosen notes and those beside them in their folders, which the condition could pick out as well; none when
    // there are more than can be read one by one.
    private fun candidatesOf(chosen: Set<RelativePath>, state: TurnState): List<NoteEntry>? {
        val folders = chosen.map { it.parent }.toSet()

        val beside = state.turn.looked.filter { note ->
            note.file.path.isMarkdown && note.file.path.parent in folders
        }

        // The chosen are read whatever the chat's scope: each is said to meet the request or not.
        val picked = state.turn.notes.filter { note ->
            note.file.path in chosen
        }

        return (picked + beside)
            .distinctBy { it.file.path }
            .takeIf { it.size <= MOST_NOTES }
    }

    // The candidates the model says meet the request, each read alone; null when a reply cannot be read.
    private suspend fun meetingOf(
        candidates: List<NoteEntry>,
        state: TurnState,
        request: String
    ): Set<RelativePath>? {
        val texts = vaultGuide.textsOf(vaultPath = state.turn.vaultPath, notes = candidates)
        val meeting = mutableSetOf<RelativePath>()

        candidates.forEach { note ->
            val path = note.file.path

            // Its properties with its text, as a read gives them: shown its text alone, the Vendor call, whose date
            // and meeting tag are in its frontmatter, was no meeting of October (suite3 31, batch 18w).
            val properties = NoteProperties.of(note = note)

            val text = (properties + texts[path].orEmpty()).joinToString(separator = "\n")

            val meets = asking.meetsOf(
                task = request,
                name = path.value,
                text = text,
                memory = state.memory
            ) ?: return null

            if (meets) meeting += path
        }

        return meeting
    }

    private fun heldWith(meeting: Set<RelativePath>, left: Set<RelativePath>): String {
        val notLeft = if (left.isEmpty()) "" else " Not ${namesOf(paths = left)}: they do not."

        return "(Not proposed: read one by one, the notes that meet the request are ${namesOf(paths = meeting)}." +
            "$notLeft Make the change to those, each of them, then propose.)"
    }

    private fun namesOf(paths: Set<RelativePath>): String =
        paths.sortedBy { it.value }.joinToString(separator = "; ") { it.bare() }

    private companion object {
        const val LOOKED = "condition members"
        const val ANSWER_LOOKED = "condition members answered"
        const val LEFT_AGAIN = "condition members left again"

        val DATED = Regex(pattern = "\\d{4}-\\d{2}-\\d{2}")
        val NOT_WORD = Regex(pattern = "[^\\p{L}\\p{N}]+")

        // The notes read in a folder before its others are looked at: one alone is no condition's place.
        const val MIN_READ_BESIDE = 2

        // One call a note: past this many, the look costs more than it saves.
        const val MOST_NOTES = 24

        // A note given to the model whole is cut past this many characters.
        const val GIVEN_LENGTH = 1500
    }
}
