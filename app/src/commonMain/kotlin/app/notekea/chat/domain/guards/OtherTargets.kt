package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.frame.FrameCandidates
import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameGroups
import app.notekea.chat.domain.frame.FramePrompts
import app.notekea.chat.domain.frame.FrameQuestions
import app.notekea.chat.domain.frame.FrameReason
import app.notekea.chat.domain.frame.FrameWords
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.model.ModelJson
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.change.ChangeChecks
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.tools.work.Told
import app.notekea.chat.domain.turn.TurnState
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

/**
 * The last look before a change to one thing is proposed: whether the request could be about another one as well. The
 * frame judges before anything is read; here the note and the line to change are known, so the code finds those beside
 * it (the other entries of its section, the notes its name is shared with) and the model marks each, as in the frame.
 */
internal class OtherTargets(
    llmEngine: LlmEngine,
    modelJson: ModelJson,
    private val vaultGuide: VaultGuide
) {
    private val asking = FrameQuestions(llmEngine, modelJson)

    /** The hold of a [call] that proposes a change the request could mean of several, else null. */
    suspend fun heldOf(call: ToolCall, state: TurnState): Hold? {
        val frame = state.frame?.takeIf {
            it.count == FrameCount.ONE && !it.isOpen
        } ?: return null

        val isLooked = call.name != ProposeTool.NAME || state.told.has(Told.OTHER_TARGETS)
        if (isLooked) return null

        val target = targetOf(state) ?: return null

        // The open note ("this note") and one the memory names are the person's own words for it.
        val isSaid = target == state.turn.openNote || frame.reason == FrameReason.MEMORY
        if (isSaid) return null

        // A note whose whole name the task writes is the one: only its own entries can still be open.
        val alike = alikeOf(target, state).takeUnless { isWhollyNamed(target, it, state.task.text) }
        val notes = alike?.let { notesOf(it, frame, state) }.orEmpty()

        notes.forEach { state.labels[it.path] = FrameCandidates.optionOf(it) }

        val options = notes.map { FrameCandidates.optionOf(it) }

        val look = when {
            notes.isNotEmpty() -> Look.of(options)
            else -> entriesOf(target, frame, state, alike)
        }

        return when (look) {
            is Look.Settled -> null
            is Look.Open -> openOf(look.options, state)
            is Look.Unnamed -> unnamedOf(look.line, state)
        }
    }

    /**
     * What the last look found: the change [Settled] on the one thing the request names, [Open] between several, or
     * made to a line the request does not name ([Unnamed]), with nothing else it could be about.
     */
    private sealed interface Look {
        data object Settled : Look

        class Open(val options: List<String>) : Look

        class Unnamed(val line: String) : Look

        companion object {
            fun of(options: List<String>): Look = when {
                options.size < 2 -> Settled
                else -> Open(options)
            }
        }
    }

    private fun openOf(options: List<String>, state: TurnState): Hold {
        state.told.add(Told.OTHER_TARGETS)

        return Hold(
            "(Not proposed: the request could be about any of ${options.size}, and does not say which: " +
                "${options.joinToString("; ")}. Ask the person with ask_user, these as the options.)",
            mustAsk = true
        )
    }

    private fun unnamedOf(line: String, state: TurnState): Hold {
        state.told.add(Told.OTHER_TARGETS)

        return Hold(
            "(Not proposed: \"$line\" is not what the request names. Ask the person which one they mean with " +
                "ask_user.)"
        )
    }

    // Whether [task] writes the whole name of [target], two words or more, as no other of [alike] has them all: "my
    // session with hannah lee" is Hannah Lee, though many notes write her name. A name of one word, "the budget" of
    // two, is no such name.
    private fun isWhollyNamed(target: RelativePath, alike: List<NoteEntry>, task: String): Boolean {
        val written = FrameWords.of(text = task) + FrameWords.shortOf(task)
        val name = wordsOf(target)
        if (name.size < 2) return false

        val isWritten = name.all { FrameWords.holds(written, it) }

        val isShared = alike
            .map { it.file.path }
            .filter { it != target }
            .any { other -> wordsOf(other).containsAll(name) }

        return isWritten && !isShared
    }

    // The one note the changes act on; null when they act on several, or write a new one.
    private fun targetOf(state: TurnState): RelativePath? {
        val changes = state.turn.work.changes
        if (changes.any { it.kind !in CHANGING }) return null

        return changes
            .flatMap { ChangeChecks.namedOf(it) }
            .map { state.turn.noteNamed(it) }
            .distinct()
            .singleOrNull()
    }

    // The notes whose names write the request's words as the target's does, the target among them.
    private fun alikeOf(target: RelativePath, state: TurnState): List<NoteEntry> {
        val words = FrameWords.of(state.task.text)

        val shared = wordsOf(target).filter { FrameWords.holds(words, it) }

        if (shared.isEmpty()) return emptyList()

        return state
            .turn
            .notes
            .filter { it.file.path.isMarkdown }
            .filter { entry ->
                val own = wordsOf(entry.file.path)

                shared.all { FrameWords.holds(own, it) }
            }
    }

    // Those of [alike] the request could be about, marked by the model; none when its words name the target alone.
    private suspend fun notesOf(
        alike: List<NoteEntry>,
        frame: TaskFrame,
        state: TurnState
    ): List<FrameCandidates.Candidate> {
        if (alike.size !in 2..MOST_NOTES) return emptyList()

        val texts = vaultGuide.textsOf(state.turn.vaultPath, alike)

        val group = FrameCandidates
            .of(
                task = state.task.text,
                paths = alike.map { it.file.path },
                texts = texts
            ).map { it.copy(lines = it.entries.take(SHOWN)) }

        // The words for the thing name the target alone: "my lab budget" for Lab/Budget.
        val isNamed = FrameGroups.settledOf(
            task = frame.words.orEmpty(),
            group = group
        ) != null

        if (isNamed) return emptyList()

        return asking.markedNotesOf(state.task.text, group, state.memory).orEmpty()
    }

    // The entries the request could be about, marked by the model: those of the changed line's section, or, when
    // something is added to the note, those that write the request's words for its thing. A changed line goes on
    // only when it is the one marked: the model marking none of them, or another, says the request does not name it.
    // [alike] is null when the task names the target whole: then only its own text is looked in.
    private suspend fun entriesOf(
        target: RelativePath,
        frame: TaskFrame,
        state: TurnState,
        alike: List<NoteEntry>?
    ): Look {
        val changes = state.turn.work.changes

        val paths = listOf(target) + alike.orEmpty().map { it.file.path }

        val texts = textsOf(paths, frame, state).filterKeys {
            alike != null || it == target
        }

        val line = lineOf(changes)

        val isAdded = changes.all {
            it.kind in ADDING
        }

        val cover = line?.let { RequestCover.of(state.task.text, it, target, texts, paths) }

        val entries = when {
            cover != null -> {
                cover.entries.map { it.optionFor(target) }
            }

            isAdded -> {
                FrameCandidates.touchedOf(
                    FrameWords.of(text = frame.words.orEmpty()) - wordsOf(target),
                    texts[target].orEmpty()
                )
            }

            else -> {
                emptyList()
            }
        }

        val isShort = entries.size <= MOST_SHOWN

        if (entries.size < 2) return Look.Settled

        // Several cover more of the request than the line chosen: it is not the one, and which is, the person says.
        val isAnother = isShort && cover?.isBetter == true
        if (isAnother) return Look.Open(entries)

        val chosen = cover?.chosen?.optionFor(target)

        // The line changed is always among those marked, or a right change past the first ones is held as unnamed.
        val first = entries.take(FramePrompts.MOST_MARKED)
        val isPast = chosen != null && chosen !in first
        val shown = if (isPast) first.dropLast(n = 1) + listOfNotNull(chosen) else first

        val note = FrameCandidates.Candidate(target, "", shown)

        val marked = asking.markedEntriesOf(state.task.text, note, state.memory) ?: return Look.Settled

        return when {
            // Two marked say it is open; the one meant may be one not marked: a short list goes whole.
            marked.size >= 2 -> Look.Open(if (isShort) entries else marked)

            chosen == null || chosen in marked -> Look.Settled

            isShort -> Look.Open(entries)

            marked.isEmpty() -> Look.Unnamed(chosen)

            else -> Look.Open(marked + chosen)
        }
    }

    // The note changed, those the turn read and those the frame was shown: where the thing meant may be written.
    private suspend fun textsOf(
        first: List<RelativePath>,
        frame: TaskFrame,
        state: TurnState
    ): Map<RelativePath, String> {
        val paths = (first + state.turn.reads.read + frame.candidates).distinct()

        return vaultGuide.textsOf(
            state.turn.vaultPath,
            state.turn.notes.filter {
                it.file.path in paths
            }
        )
    }

    // The one line changed or task completed; null when the changes touch several, or none.
    private fun lineOf(changes: List<PlannedStep>): String? = changes
        .mapNotNull {
            when (it.kind) {
                ActionKind.CHANGE_LINE, ActionKind.REMOVE_LINE -> it[ActionField.LINE]
                ActionKind.COMPLETE_TASK -> it[ActionField.TEXT]
                else -> null
            }
        }.distinct()
        .singleOrNull()
        ?.takeIf { changes.size == 1 }

    private fun wordsOf(path: RelativePath): Set<String> = FrameWords.of(path.nameWithoutExtension)

    private companion object {
        const val MOST_NOTES = 6
        const val SHOWN = 8
        const val MOST_SHOWN = 4

        val ADDING = setOf(
            ActionKind.APPEND_TEXT,
            ActionKind.ADD_TASK
        )

        val CHANGING = setOf(
            ActionKind.APPEND_TEXT,
            ActionKind.SET_PROPERTY,
            ActionKind.ADD_TAG,
            ActionKind.ADD_TASK,
            ActionKind.COMPLETE_TASK,
            ActionKind.CHANGE_LINE,
            ActionKind.REMOVE_LINE,
            ActionKind.REWRITE_NOTE,
            ActionKind.RENAME,
            ActionKind.MOVE,
            ActionKind.TRASH
        )
    }
}
