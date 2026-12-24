package app.notekea.chat.domain.frame

import app.notekea.chat.domain.model.ModelJson
import app.notekea.chat.domain.turn.TaskPart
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
        val asked = reply.copy(isItem = reply.isItem && isChange)
        val chosen = chosenOf(task, candidates)

        val (targets, reason) = when {
            chosen != null -> {
                listOf(targetOf(task, asked, chosen, days)) to FrameReason.NAMES
            }

            reply.count == FrameCount.ONE -> {
                // Only a change: a question about one note's content, another note open, is no "that note".
                val talked = candidates.filter {
                    it.isTalkedAbout && isChange
                }

                oneOf(task, asked, candidates, talked, memory, days)
            }

            reply.count == FrameCount.SEVERAL -> {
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
            if (chosen != null) FrameCount.ONE else reply.count,
            candidates.map { it.path },
            reply.words,
            reply.which,
            reason,
            candidates.associate {
                it.path to FrameCandidates.optionOf(it)
            }
        )
    }

    // The note of the option the person clicked when asked which, whatever else the task's words name now: a note, or
    // an entry one note alone holds. The newest choice wins.
    private fun chosenOf(
        task: String,
        candidates: List<FrameCandidates.Candidate>
    ): FrameCandidates.Candidate? {
        val answers = TaskPart.newestAnswersIn(task).asReversed()

        return answers.firstNotNullOfOrNull { answer ->
            candidates.firstOrNull { FrameCandidates.optionOf(it) == answer }
                ?: candidates.filter { answer in it.entries }.singleOrNull()
        }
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
    ): Pair<List<FrameTarget>, FrameReason> {
        val group = groupMeant(task, reply, candidates, talked)

        val (fits, reason) = group
            ?.let { FrameSettlers.meantOf(asking, task, it, memory, reply, days) }
            ?: (emptyList<FrameCandidates.Candidate>() to FrameReason.PICK)

        if (fits.isNotEmpty()) return meantOf(task, reply, fits, days) to reason

        // The one note the task's words fit alone, in another form: "the related note" is Related notes, whatever is
        // open. Not when it only points at its note: "that note" is no name.
        val alike = if (isOfTalked(reply, talked)) {
            null
        } else {
            FrameGroups.alikeOf(reply.words, candidates, !reply.isNew)
        }

        // Words that name no note ("that note") are asked first of the notes the chat is on, which the model may
        // say it is none of: with every note shown, the E4B took Reading list for "tag that note" after Deep Work.
        val isUnnamed = group == null
        val isTalkedAsked = isUnnamed && talked.isNotEmpty()
        val near = if (isTalkedAsked) asking.pickOf(task, talked, memory, days.today) else null
        if (near != null) return listOf(targetOf(task, reply, near, days)) to FrameReason.PICK

        // The same question is not asked twice when every note was talked about.
        val isAskedOfAll = isTalkedAsked && talked.size == candidates.size
        val picked = if (isAskedOfAll) null else asking.pickOf(task, group ?: candidates, memory, days.today)
        if (picked == null) return emptyList<FrameTarget>() to FrameReason.PICK

        val namesakes = if (group == null) namesakesOf(task, picked, candidates) else emptyList()

        if (namesakes.size > 1) {
            val (settled, by) = FrameSettlers.meantOf(asking, task, namesakes, memory, reply, days)
            return meantOf(task, reply, settled, days) to by
        }

        // The model's own pick: a guess, whatever settles its entries, unless the task's words fit that note alone too.
        val isGuessed = picked != alike || group == null
        return listOf(targetOf(task, reply, picked, days).copy(isGuessed = isGuessed)) to FrameReason.PICK
    }

    // The set the task's own words for its thing make, not every word it writes: in "a property budget on the garden
    // plan", budget names the property, not the note. None for a request that only points at its note ("that note"
    // found "Related notes"): the notes the chat is on are asked. "La nota de Fernández" still names Fernández.
    private fun groupMeant(
        task: String,
        reply: FrameCountReply,
        candidates: List<FrameCandidates.Candidate>,
        talked: List<FrameCandidates.Candidate>
    ): List<FrameCandidates.Candidate>? {
        if (isOfTalked(reply, talked)) return null

        val words = reply.words.ifBlank { task }
        return groupOf(words, "$words ${reply.which}", reply, candidates)
    }

    private fun isOfTalked(reply: FrameCountReply, talked: List<FrameCandidates.Candidate>): Boolean =
        reply.isPointed && talked.isNotEmpty()

    // The one note of [fits] with its entries, or all of them open.
    private fun meantOf(
        task: String,
        reply: FrameCountReply,
        fits: List<FrameCandidates.Candidate>,
        days: AskedDays
    ): List<FrameTarget> = fits
        .singleOrNull()
        ?.let { listOf(targetOf(task, reply, it, days)) }
        ?: targetsOf(fits)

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

    // The note meant, with the entries a change could be about when its thing is an item inside it. The one the person
    // chose is it, however the task reads with the answer; one chosen for an earlier message goes on being it
    // while the newest says no other thing ([FrameSettlers.isOfEarlier]): "the haircut", in no entry, is not it.
    private fun targetOf(
        task: String,
        reply: FrameCountReply,
        note: FrameCandidates.Candidate,
        days: AskedDays
    ): FrameTarget {
        val chosen = TaskPart.newestAnswersIn(task).lastOrNull { it in note.entries }
        if (chosen != null) return FrameTarget(note.path, listOf(chosen))
        if (!reply.isItem) return FrameTarget(note.path)

        val entries = FrameEntries.meantOf("${reply.words} ${reply.which}", note, days)
        val isOfEarlier = FrameSettlers.isOfEarlier(task, reply)
        val before = TaskPart.answersIn(task).lastOrNull { isOfEarlier && it in entries }
        return FrameTarget(note.path, before?.let { listOf(it) } ?: entries)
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
