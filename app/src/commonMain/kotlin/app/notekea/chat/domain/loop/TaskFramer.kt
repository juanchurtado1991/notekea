package app.notekea.chat.domain.loop

import app.notekea.chat.domain.tool.ModelJson
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.memory.domain.MemoryLine

/**
 * The first step of every turn on notes (`docs/agent-frame.md`). The code finds the sets of notes the task's words
 * fit alike and settles those their names or the memory tell apart; the model marks each of the rest yes or no, and
 * the code counts. Then the same for the entries of an item. Null when nothing is shown or a reply is unread.
 */
class TaskFramer(
    llmEngine: LlmEngine,
    modelJson: ModelJson
) {
    private val asking = FrameQuestions(
        llmEngine = llmEngine,
        modelJson = modelJson
    )

    internal suspend fun frameOf(
        task: String,
        candidates: List<FrameCandidates.Candidate>,
        memory: List<MemoryLine>,
        isChange: Boolean = false,
        today: String? = null
    ): TaskFrame? {
        if (candidates.isEmpty()) return null

        val reply = asking.countOf(
            task = task,
            memory = memory
        ) ?: return null

        val (targets, reason) = when (reply.count) {
            FrameCount.ONE -> {
                val asked = reply.copy(isItem = reply.isItem && isChange)
                oneOf(task, asked, candidates, memory, today)
            }

            FrameCount.SEVERAL ->
                asking
                    .severalOf(task, candidates, memory)
                    ?.let { several ->
                        targetsOf(several) to FrameReason.NONE
                    }

            else -> emptyList<FrameTarget>() to FrameReason.NONE
        } ?: return null

        return TaskFrame(
            targets = targets,
            count = reply.count,
            candidates = candidates.map { it.path },
            words = reply.words,
            which = reply.which,
            reason = reason,
            labels = candidates.associate {
                it.path to FrameCandidates.optionOf(candidate = it)
            }
        )
    }

    // The one note the task means, or the notes it could mean when several fit; then, for an item inside the note,
    // the entries it could be about. With what settled it, or left it open.
    private suspend fun oneOf(
        task: String,
        reply: FrameCountReply,
        candidates: List<FrameCandidates.Candidate>,
        memory: List<MemoryLine>,
        today: String?
    ): Pair<List<FrameTarget>, FrameReason>? {
        // The set is made by the task's own words for its thing, not every word it writes: in "a property budget on
        // the garden plan", budget names the property, not the note (the loop's run of 2026-11-17).
        val words = reply.words.ifBlank { task }

        // What tells it from another of its kind is no word of its name: "Rita, the one from the book club".
        val told = "$words ${reply.which}"

        val group = groupOf(words, told, reply, candidates)

        // A thing to add is told apart by the names its request writes, never by what is added, which no note writes
        // yet: "add a task to chase Lars about his unpaid invoice" picked the Lars whose note writes invoice (the 12B's
        // blind pool, seed 11, 2026-11-29).
        val telling =
            if (reply.isNew) FrameWords.namesOf(text = told).joinToString(separator = " ") else told

        val apart = if (reply.isNew) "" else reply.which

        val (fits, reason) = group
            ?.let {
                fitsOf(task, telling, apart, it, memory) ?: return null
            }
            ?: (emptyList<FrameCandidates.Candidate>() to FrameReason.PICK)

        // None marked is no answer either: the 4B marks every one "no" when it cannot tell them apart (the frame
        // alone, 2026-11-18), so the set stays open, as when several are marked.
        val open = group
            ?.takeIf {
                fits.size != 1
            }
            ?.let {
                fits.ifEmpty { it }
            }
            .orEmpty()

        // The thing of the notes the task names, when it is another kind's: the designs that link to the Jonas.
        val owned = FrameGroups.ownedOf(
            words = words,
            owners = if (fits.size == 1) fits else open,
            candidates = candidates
        )

        if (owned.size > 1) return targetsOf(owned) to reason

        val rivals = FrameGroups.rivalsOf(group = open)
        val isRivals = owned.isEmpty() && rivals.isNotEmpty()
        if (isRivals) return targetsOf(rivals) to reason

        // Notes of other kinds that share a word are told apart by what the task is about: the model picks one.
        val picked = owned.singleOrNull()
            ?: fits.singleOrNull()
            ?: asking.pickOf(task, open.ifEmpty { candidates }, memory, today)
            ?: return emptyList<FrameTarget>() to FrameReason.PICK

        // The note picked has namesakes the task's words did not find, in another language ("el presupuesto" for two
        // Budget 2026): the same question, which of them the task could mean. So has a note picked that a name the
        // task writes names, in the notes of its kind that name names (a meeting with Marco is no rival of Marco).
        val named = namedGroupOf(task, candidates)
            ?.let { FrameGroups.rivalsOf(group = it) }
            ?.takeIf {
                picked in it
            }

        val namesakes = named ?: candidates.filter {
            it
                .path
                .nameWithoutExtension
                .equals(
                    other = picked.path.nameWithoutExtension,
                    ignoreCase = true
                )
        }

        val (meant, by) = if (group == null && namesakes.size > 1) {
            val (fitting, said) = fitsOf(task, telling, apart, namesakes, memory) ?: return null
            if (fitting.size != 1) return targetsOf(fitting.ifEmpty { namesakes }) to said

            fitting.single() to said
        } else {
            picked to if (fits.size == 1) reason else FrameReason.PICK
        }

        return entriesOf(task, reply, meant, memory, by, today)
    }

    // The entries of the note meant a change could be about, when its thing is an item and the note has several
    // (a question about "the budget" sums its rows: marking them asked on 26 of 319 tasks, the frame alone):
    // one fits, that entry; several, open between them; none, the whole note.
    private suspend fun entriesOf(
        task: String,
        reply: FrameCountReply,
        meant: FrameCandidates.Candidate,
        memory: List<MemoryLine>,
        reason: FrameReason,
        today: String?
    ): Pair<List<FrameTarget>, FrameReason>? {
        // None marked is the whole note: leaving them open made the 4B ask on 99 of 319 tasks that need no
        // question (the frame alone, 2026-11-18), as it marks every entry "no" for a question about the note. A change
        // to an item of a note of dated records, though, names none of them: they stay open ("move the pickup to
        // Friday", the 12B's blind pool, seed 11, 2026-11-29); an item is only ever a change's.
        // A property the note has, named by the task, is a change to the note, none of its entries: "set the status
        // of T-1052" opened two of its tasks (the 12B's blind pool, seed 13, 2026-11-29).
        val isProperty = FrameWords.of(text = task).any { word ->
            meant.properties.any {
                FrameWords.isSame(
                    one = it,
                    other = word
                )
            }
        }

        val isEntries =
            reply.isItem &&
                !isProperty &&
                meant.entries.size > 1

        val entries = if (isEntries) {
            val marked = asking.markedEntriesOf(task, meant, memory) ?: return null
            val name = meant.path.nameWithoutExtension

            // None marked: the code tells the records apart itself, by the task's words and dates, with no rivals.
            val open = when {
                marked.isEmpty() -> EntryRivals.unmarkedOf(task, name, meant.entries)
                marked.size == 1 -> EntryRivals.of(task, name, marked.single(), meant.entries)
                else -> marked
            }

            ToldEntries.of(task, open, today)
        } else {
            emptyList()
        }

        val target = FrameTarget(
            note = meant.path,
            entries = entries
        )

        return listOf(target) to if (entries.isEmpty()) reason else FrameReason.ENTRY
    }

    // The set the task's words for its thing make, else the one what tells it apart makes; none when neither does.
    // Words that make no set leave it to what tells the thing apart: "add a task to give Anna back her ladder" gave
    // the task as its words and Anna as which (the 12B's blind pool, seed 10, 2026-11-28). A set its words make is
    // dropped when they name another note's thing (the fuel log's diésel). A thing to add is named by what is added
    // ("a task"), which names no note: the one note whose name writes it, Secretary tasks, is no set.
    private fun groupOf(
        words: String,
        told: String,
        reply: FrameCountReply,
        candidates: List<FrameCandidates.Candidate>
    ): List<FrameCandidates.Candidate>? {
        val named = FrameGroups
            .of(
                task = words,
                candidates = candidates,
                isAloneSet = !reply.isNew
            )
            .firstOrNull()

        return if (named == null) {
            FrameGroups
                .of(
                    task = told,
                    candidates = candidates
                )
                .firstOrNull()
        } else {
            named.takeUnless {
                FrameGroups.isElsewhere(
                    task = words,
                    group = it,
                    candidates = candidates
                )
            }
        }
    }

    // The set of notes a name the task writes names: "add to Callum's note that he came to office hours" gave office
    // hours as its words, and the one Callum picked was settled of two (the 12B's blind pool, seed 12, 2026-11-29).
    // Only for a note picked in it: "Jayden Price's DBQ" is in a lesson's note, not his. Two notes or more.
    private fun namedGroupOf(
        task: String,
        candidates: List<FrameCandidates.Candidate>
    ): List<FrameCandidates.Candidate>? {
        val names = FrameWords
            .namesOf(text = task)
            .filter { name ->
                name.any { it.isLetter() }
            }

        if (names.isEmpty()) return null

        return FrameGroups
            .of(
                task = names.joinToString(separator = " "),
                candidates = candidates,
                isAloneSet = false
            )
            .firstOrNull()
    }

    // Which of a set the task could mean: its own words first ("Laura Castro's email"), then the memory ("Laura" is
    // [[Laura Castro]]), both by the code; only then the model's marks. Null when the marks cannot be read.
    private suspend fun fitsOf(
        task: String,
        words: String,
        which: String,
        group: List<FrameCandidates.Candidate>,
        memory: List<MemoryLine>
    ): Pair<List<FrameCandidates.Candidate>, FrameReason>? {
        FrameGroups.settledOf(task, group)?.let {
            return listOf(it) to FrameReason.NAMES
        }

        FrameMemory.settledOf(task, group, memory)?.let {
            return listOf(it) to FrameReason.MEMORY
        }

        FrameGroups.fullNamedOf(task, group)?.let {
            return listOf(it) to FrameReason.WORDS
        }

        // Then the words only one note writes, by the code; none is nothing to tell them apart by. Only when
        // several notes write words of their own is the model asked: the 4B marked one note of two Lauras "yes"
        // with nothing to tell them apart (the frame alone, 2026-11-18). Only the task's words for its thing tell
        // them apart: "call him about the March trip" told one of two Toms by a note that writes March.
        val told = FrameGroups.toldOf(words, which, group)
        if (told.size < 2) return told.ifEmpty { group } to FrameReason.WORDS

        return asking.markedNotesOf(task, told, memory)?.let {
            it to FrameReason.MARKS
        }
    }

    private fun targetsOf(group: List<FrameCandidates.Candidate>): List<FrameTarget> =
        group.map { FrameTarget(note = it.path) }
}
