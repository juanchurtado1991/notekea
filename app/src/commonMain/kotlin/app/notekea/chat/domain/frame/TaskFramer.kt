package app.notekea.chat.domain.frame

import app.notekea.chat.domain.model.ModelJson
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.memory.domain.MemoryLine

/**
 * The first step of every turn on notes. The code finds the set of notes the task's words name and settles it by their
 * names, the memory or the note the chat is on ([FrameSettlers]); else it is open, and the person chooses. Then the
 * entries of an item. Null when nothing is shown or a reply is unread.
 */
class TaskFramer(
    llmEngine: LlmEngine,
    modelJson: ModelJson
) {
    private val asking = FrameQuestions(llmEngine, modelJson)

    internal suspend fun frameOf(
        task: String,
        candidates: List<FrameCandidates.Candidate>,
        memory: List<MemoryLine>,
        isChange: Boolean = false,
        days: AskedDays = AskedDays(null)
    ): TaskFrame? {
        if (candidates.isEmpty()) return null

        val reply = asking.countOf(task, memory) ?: return null

        val (targets, reason) = when (reply.count) {
            FrameCount.ONE -> {
                val asked = reply.copy(isItem = reply.isItem && isChange)

                // Only a change: a question about one note's content, another note open, is no "that note".
                val talked = candidates.filter {
                    it.isTalkedAbout && isChange
                }

                oneOf(task, asked, candidates, talked, memory, days)
            }

            FrameCount.SEVERAL -> {
                asking
                    .severalOf(task, candidates, memory)
                    ?.let { several ->
                        targetsOf(several) to FrameReason.NONE
                    }
            }

            else -> {
                emptyList<FrameTarget>() to FrameReason.NONE
            }
        } ?: return null

        return TaskFrame(
            targets,
            reply.count,
            candidates.map { it.path },
            reply.words,
            reply.which,
            reason,
            candidates.associate {
                it.path to FrameCandidates.optionOf(it)
            }
        )
    }

    // The one note the task means, or the notes it could mean when several fit; then, for an item inside the note,
    // the entries it could be about. With what settled it. The stages, in order:
    // 1. the set of notes the task's words for its thing name: settled by the code, or open for the person to choose;
    // 2. with no set, or one with no two things of one kind, the model picks the note the task is about;
    // 3. a picked note that names tie to others of its kind is a set too, and goes as one; 4. the note's entries.
    private suspend fun oneOf(
        task: String,
        reply: FrameCountReply,
        candidates: List<FrameCandidates.Candidate>,
        talked: List<FrameCandidates.Candidate>,
        memory: List<MemoryLine>,
        days: AskedDays
    ): Pair<List<FrameTarget>, FrameReason>? {
        val group = groupMeant(task, reply, candidates, talked)

        val (fits, reason) = group
            ?.let { FrameSettlers.meantOf(task, it, memory) }
            ?: (emptyList<FrameCandidates.Candidate>() to FrameReason.PICK)

        if (fits.isNotEmpty()) return meantOf(task, reply, fits, reason, memory, days)

        // Words that name no note ("that note") are asked first of the notes the chat is on, which the model may
        // say it is none of: with every note shown, the E4B took Reading list for "tag that note" after Deep Work.
        val isTalkedAsked = group == null && talked.isNotEmpty()
        val near = if (isTalkedAsked) asking.pickOf(task, talked, memory, days.today) else null
        if (near != null) return meantOf(task, reply, listOf(near), FrameReason.PICK, memory, days)

        // The same question is not asked twice when every note was talked about.
        val isAskedOfAll = isTalkedAsked && talked.size == candidates.size
        val picked = if (isAskedOfAll) null else asking.pickOf(task, group ?: candidates, memory, days.today)
        if (picked == null) return emptyList<FrameTarget>() to FrameReason.PICK

        val namesakes = if (group == null) namesakesOf(task, picked, candidates) else emptyList()

        if (namesakes.size > 1) {
            val (settled, by) = FrameSettlers.meantOf(task, namesakes, memory)
            return meantOf(task, reply, settled, by, memory, days)
        }

        // The model's own pick: a guess, whatever settles its entries.
        return meantOf(task, reply, listOf(picked), FrameReason.PICK, memory, days)?.let { (targets, by) ->
            targets.map { it.copy(isGuessed = true) } to by
        }
    }

    // The set the task's own words for its thing make, not every word it writes: in "a property budget on the garden
    // plan", budget names the property, not the note. One found by the word for a note alone ("that note" found
    // "Related notes") names no note: the notes the chat is on are asked. "La nota de Fernández" still names Fernández.
    private fun groupMeant(
        task: String,
        reply: FrameCountReply,
        candidates: List<FrameCandidates.Candidate>,
        talked: List<FrameCandidates.Candidate>
    ): List<FrameCandidates.Candidate>? {
        val words = reply.words.ifBlank { task }
        val told = "$words ${reply.which}"

        val bare = FrameWords.withoutNoteWord(told)
        val isNoteWordOnly = talked.isNotEmpty() && groupOf(bare, bare, reply, candidates) == null

        return if (isNoteWordOnly) null else groupOf(words, told, reply, candidates)
    }

    // The one note of [fits] with its entries, or all of them open.
    private suspend fun meantOf(
        task: String,
        reply: FrameCountReply,
        fits: List<FrameCandidates.Candidate>,
        reason: FrameReason,
        memory: List<MemoryLine>,
        days: AskedDays
    ): Pair<List<FrameTarget>, FrameReason>? {
        val one = fits.singleOrNull() ?: return targetsOf(fits) to reason
        return entriesOf(task, reply, one, memory, reason, days)
    }

    // The picked note's namesakes the task's words did not find, in another language ("el presupuesto" for two
    // Budget 2026). So has a note picked that a name the task writes names, in the notes of its kind that name names
    // (a meeting with Marco is no rival of Marco).
    private fun namesakesOf(
        task: String,
        picked: FrameCandidates.Candidate,
        candidates: List<FrameCandidates.Candidate>
    ): List<FrameCandidates.Candidate> {
        val named = namedGroupOf(task, candidates)
            ?.let { FrameGroups.rivalsOf(it) }
            ?.takeIf {
                picked in it
            }

        return named ?: candidates.filter { FrameWords.isNamesake(it.path, picked.path) }
    }

    // The entries of the note meant a change could be about, when its thing is an item and the note has several
    // (a question about "the budget" sums its rows, and marking them only makes it ask):
    // one fits, that entry; several, open between them; none, the whole note.
    private suspend fun entriesOf(
        task: String,
        reply: FrameCountReply,
        meant: FrameCandidates.Candidate,
        memory: List<MemoryLine>,
        reason: FrameReason,
        days: AskedDays
    ): Pair<List<FrameTarget>, FrameReason>? {
        // None marked is the whole note: left open, they make a model ask where no question is needed, as it marks
        // every entry "no" for a question about the note. A change to an item of a note of dated records, though,
        // names none of them: they stay open ("move the pickup to Friday"); an item is only ever a change's.
        val isProperty = isPropertyOf(task, meant)

        val isEntries =
            reply.isItem &&
                !isProperty &&
                meant.entries.size > 1

        val entries = if (isEntries) {
            val marked = asking.markedEntriesOf(task, meant, memory) ?: return null
            val name = meant.path.nameWithoutExtension

            // None marked: the code tells the records apart itself, by the task's words and dates, with no rivals.
            val all = meant.entries

            val open = when {
                marked.isEmpty() -> EntryRivals.unmarkedOf(task, name, all)
                marked.size == 1 -> EntryRivals.of(task, name, marked.single(), all, meant.headings)
                else -> marked
            }

            ToldEntries.of(task, open, days, marked)
        } else {
            emptyList()
        }

        val target = FrameTarget(meant.path, entries)

        return listOf(target) to if (entries.isEmpty()) reason else FrameReason.ENTRY
    }

    // A property the note has, named by the task, is a change to the note, none of its entries: "set the status
    // of T-1052" opens none of its tasks. Unless another of its words is written by some entries and not all:
    // "change the date of the dentist appointment" in a note with a date key is its dentist line's; "supplier" of
    // every entry of T-1052 tells none apart.
    private fun isPropertyOf(task: String, meant: FrameCandidates.Candidate): Boolean {
        val said = FrameWords.of(task)

        val keys = said.filter { FrameWords.holds(meant.properties, it) }

        val isNamed = (said - keys.toSet()).any { word ->
            val writing = meant.entries.count { entry ->
                FrameWords.holds(FrameWords.of(entry), word)
            }

            writing in 1 until meant.entries.size
        }

        return keys.isNotEmpty() && !isNamed
    }

    // The set the task's words for its thing make, else the one what tells it apart makes; none when neither does:
    // "add a task to give Anna back her ladder" gives the task as its words and Anna as which. A thing to add is named
    // by what is added ("a task"), which names no note: the one note whose name writes it, Secretary tasks, is no set.
    private fun groupOf(
        words: String,
        told: String,
        reply: FrameCountReply,
        candidates: List<FrameCandidates.Candidate>
    ): List<FrameCandidates.Candidate>? = FrameGroups
        .of(words, candidates, !reply.isNew)
        .ifEmpty { FrameGroups.of(told, candidates) }
        .firstOrNull()

    // The set of notes a name the task writes names: "add to Callum's note that he came to office hours" gives
    // office hours as its words, yet the set is the two notes named Callum.
    // Only for a note picked in it: "Jayden Price's DBQ" is in a lesson's note, not his. Two notes or more.
    private fun namedGroupOf(
        task: String,
        candidates: List<FrameCandidates.Candidate>
    ): List<FrameCandidates.Candidate>? {
        val names = FrameWords
            .writtenNamesOf(text = task)
            .filter { name ->
                name.any { it.isLetter() }
            }

        if (names.isEmpty()) return null

        return FrameGroups
            .of(
                names.joinToString(" "),
                candidates,
                false
            ).firstOrNull()
    }

    private fun targetsOf(group: List<FrameCandidates.Candidate>): List<FrameTarget> =
        group.map { FrameTarget(it.path) }
}
