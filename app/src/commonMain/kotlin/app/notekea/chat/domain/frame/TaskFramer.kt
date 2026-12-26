package app.notekea.chat.domain.frame

import app.notekea.chat.domain.model.ModelJson
import app.notekea.chat.domain.turn.TaskPart
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.writing.LinePlace
import app.notekea.core.domain.markdown.LineMarks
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
        task: TurnTask,
        candidates: List<FrameCandidates.Candidate>,
        memory: List<MemoryLine>,
        isChange: Boolean = false,
        today: String? = null
    ): TaskFrame? {
        if (candidates.isEmpty()) return null

        val reply = asking.countOf(task.text, memory) ?: return null
        val asked = reply.copy(isChange = isChange)

        // What the person clicked when asked which, whatever else the task's words name now.
        val chosen = task.newest.choices
            .firstOrNull()
            ?.chosen
            ?.let { choice -> candidates.firstOrNull { it.path == choice.note } }

        val (targets, reason) = when {
            chosen != null -> {
                listOf(targetOf(task, asked, chosen, candidates, today)) to FrameReason.NAMES
            }

            reply.count == FrameCount.ONE -> {
                // A question about one note's content, another note open, is no "that note" unless it says so.
                val talked = candidates.filter {
                    it.isTalkedAbout && (isChange || reply.isPointed)
                }

                oneOf(task, asked, candidates, talked, memory, today)
            }

            reply.count == FrameCount.SEVERAL -> {
                asking
                    .severalOf(task.text, shownOf(candidates), memory)
                    ?.let { several ->
                        several.map { FrameTarget(it.path) } to FrameReason.NONE
                    }
            }

            else -> {
                emptyList<FrameTarget>() to FrameReason.NONE
            }
        } ?: return null

        val meant = targets.map { it.note }
        val seen = candidates.filter { it.isShown || it.path in meant }

        val beside = candidates
            .singleOrNull { it.path == meant.singleOrNull() }
            ?.let { FrameGroups.othersOf(task.own, it, candidates, today) }
            .orEmpty()

        return TaskFrame(
            targets,
            if (chosen != null) FrameCount.ONE else reply.count,
            seen.map { it.path },
            reply.words,
            reason,
            seen.associate {
                it.path to FrameCandidates.optionOf(it)
            },
            named = beside.map { it.path }.toSet()
        )
    }

    // The one note the task means, or the notes it could mean when several fit; then, for an item inside the note,
    // the entries it could be about. With what settled it. The stages, in order:
    // 1. the set of notes the task's words for its thing name: settled by the code, or open for the person to choose;
    // 2. with no set, or one of several kinds, the model picks the note the task is about;
    // 3. a picked note with others of its kind is a set too, and goes as one; 4. the note's entries.
    private suspend fun oneOf(
        task: TurnTask,
        reply: FrameCountReply,
        candidates: List<FrameCandidates.Candidate>,
        talked: List<FrameCandidates.Candidate>,
        memory: List<MemoryLine>,
        today: String?
    ): Pair<List<FrameTarget>, FrameReason> {
        // A note chosen for an earlier message is it before any word of that message is looked for in the names: once
        // renamed, only the others still write them. The newest message alone may name another.
        val last = task.choices.firstOrNull()
        val chosen = last?.chosen?.takeIf { FrameSettlers.isOfEarlier(task, reply) }
        val before = candidates.firstOrNull { it.path == chosen?.note }
        if (before != null) return goingOnWith(before, chosen?.entry == null, task, reply, candidates, memory, today)

        val shown = shownOf(candidates)
        val group = groupMeant(task, reply, candidates)
        val (fits, reason) = group?.let { settledOf(task, reply, it, candidates, memory, today) } ?: NOTHING
        if (fits.isNotEmpty()) return meantOf(task, reply, fits, reason, candidates, today) to reason

        // Words that name no note ("that note") are asked first of the notes the chat is on, which the model may
        // say it is none of: with every note shown, the E4B took Reading list for "tag that note" after Deep Work.
        // Those whose names write some of the words go with them: "my shopping list" is Shopping, not the open Recipes.
        val isTalkedAsked = group == null && talked.isNotEmpty()
        val said = if (reply.isPointed) "" else "${reply.words} ${reply.which}"
        val named = FrameGroups.writingAnyOf(said, shown - talked.toSet())
        val nearest = talked + named
        val near = if (isTalkedAsked) asking.pickOf(task.text, nearest, memory, today) else null
        val isTalked = near != null && near in talked
        if (isTalked) return meantOf(task, reply, listOf(near), FrameReason.NONE, candidates, today) to FrameReason.PICK

        // The same question is not asked twice when every note was talked about.
        val isAskedOfAll = isTalkedAsked && nearest.size == shown.size
        val asked = group?.let { FrameOffer.of(it, today, ::nameOf) } ?: shown
        val picked = near ?: if (isAskedOfAll) null else asking.pickOf(task.text, asked, memory, today)
        if (picked == null) return emptyList<FrameTarget>() to FrameReason.PICK

        val alike = group?.let { FrameGroups.rivalsOf(picked, it) } ?: namesakesOf(task, picked, candidates)

        val (settled, by) = alike
            .takeIf { it.size > 1 }
            ?.let { settledOf(task, reply, it, candidates, memory, today) }
            ?.takeIf { (settled, _) -> settled.isNotEmpty() }
            ?: (listOf(picked) to if (isBorneOut(picked, reply, shown)) FrameReason.NAMES else FrameReason.PICK)

        return meantOf(task, reply, settled, by, candidates, today) to by
    }

    // Whether the words for the thing fit the note picked alone: "my recipe note" is Recipes, by the model and by them.
    private fun isBorneOut(
        picked: FrameCandidates.Candidate,
        reply: FrameCountReply,
        shown: List<FrameCandidates.Candidate>
    ): Boolean {
        val isNamed = !reply.isNew && !reply.isPointed
        return isNamed && picked == FrameGroups.aloneOf(reply.words, shown)
    }

    // The note [before]; or the one the model picks among it and those the newest message may name, open when it picks
    // none. A line's note, not chosen [isWhole], is that line's: the message is of it.
    private suspend fun goingOnWith(
        before: FrameCandidates.Candidate,
        isWhole: Boolean,
        task: TurnTask,
        reply: FrameCountReply,
        candidates: List<FrameCandidates.Candidate>,
        memory: List<MemoryLine>,
        today: String?
    ): Pair<List<FrameTarget>, FrameReason> {
        val shown = if (isWhole) shownOf(candidates) else emptyList()

        val others = FrameGroups.othersOf(task.newest.own, before, shown, today)
        val among = FrameOffer.of(listOf(before) + others, today, ::nameOf)
        val picked = if (others.isEmpty()) before else asking.pickOf(task.text, among, memory, today)

        val reason = when (picked) {
            null -> FrameReason.NONE
            before -> FrameReason.NAMES
            else -> FrameReason.PICK
        }

        return meantOf(task, reply, picked?.let { listOf(it) } ?: among, reason, candidates, today) to reason
    }

    // Which of [group] the code settles; of those left open, the one a name of the memory means, as the model says.
    // Else the one the rest of the request names when the model picks it too, or the one the chat is on when it picks
    // that: neither is the code's to assume.
    private suspend fun settledOf(
        task: TurnTask,
        reply: FrameCountReply,
        group: List<FrameCandidates.Candidate>,
        candidates: List<FrameCandidates.Candidate>,
        memory: List<MemoryLine>,
        today: String?
    ): Pair<List<FrameCandidates.Candidate>, FrameReason> {
        val settled = FrameSettlers.meantOf(task, group, candidates, memory, reply, today)
        val (open, reason) = settled
        val isOpen = reason == FrameReason.NONE

        val names = if (isOpen) FrameSettlers.rememberedOf(task, reply, open, memory, today) else emptyList()
        val remembered = asking.namedOf(task.text, names)
        if (remembered != null) return listOf(remembered) to FrameReason.MEMORY

        val hinted = if (isOpen) FrameSettlers.hintedOf(task, reply, open, candidates, today) else null
        val offered = FrameOffer.of(open, today, ::nameOf)
        if (hinted == null || hinted !in offered) return settled

        val picked = asking.pickOf(task.text, offered, memory, today)
        val isBacked = picked != null && (picked == hinted || picked.isTalkedAbout)
        return if (isBacked) listOfNotNull(picked) to FrameReason.PICK else settled
    }

    // The set the task's own words for its thing make, not every word it writes: in "a property budget on the garden
    // plan", budget names the property, not the note. None for a request that only points at its note ("that note"
    // found "Related notes"): the notes the chat is on are asked.
    // The set is made of the notes shown, then holds every note it is of, those past them too.
    private fun groupMeant(
        task: TurnTask,
        reply: FrameCountReply,
        candidates: List<FrameCandidates.Candidate>
    ): List<FrameCandidates.Candidate>? {
        if (reply.isPointed) return null

        val words = reply.words.ifBlank { task.own }
        val told = "$words ${reply.which}"
        val shown = shownOf(candidates)
        return groupOf(words, told, reply, shown)?.let { FrameGroups.wholeOf(told, it, candidates - shown.toSet()) }
    }

    private fun shownOf(candidates: List<FrameCandidates.Candidate>) = candidates.filter { it.isShown }

    private fun nameOf(candidate: FrameCandidates.Candidate): String = candidate.path.nameWithoutExtension

    // The one note of [fits] with its entries, a guess when the model picked it; or those open, as many as can be
    // offered.
    private fun meantOf(
        task: TurnTask,
        reply: FrameCountReply,
        fits: List<FrameCandidates.Candidate>,
        reason: FrameReason,
        candidates: List<FrameCandidates.Candidate>,
        today: String?
    ): List<FrameTarget> {
        val one = fits.singleOrNull()

        if (one != null) {
            return listOf(targetOf(task, reply, one, candidates, today).copy(isGuessed = reason == FrameReason.PICK))
        }

        val offered = FrameOffer.of(fits, today, ::nameOf)
        return offered.map { FrameTarget(it.path, isCut = offered.size < fits.size) }
    }

    // The picked note's namesakes the task's words did not find, in another language ("el presupuesto" for two
    // Budget 2026). So has a note picked that a name the task writes names, in the notes of its kind that name names
    // (a meeting with Marco is no rival of Marco).
    private fun namesakesOf(
        task: TurnTask,
        picked: FrameCandidates.Candidate,
        candidates: List<FrameCandidates.Candidate>
    ): List<FrameCandidates.Candidate> {
        val named = namedGroupOf(task, shownOf(candidates))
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
        task: TurnTask,
        reply: FrameCountReply,
        note: FrameCandidates.Candidate,
        candidates: List<FrameCandidates.Candidate>,
        today: String?
    ): FrameTarget {
        val clicked = task.newest.choiceIn(note.path)?.let { LinePlace.now(note.body, it) }
        val chosen = clicked ?: answeredIn(note, task.newest)
        val said = "${reply.words} ${reply.which}"
        val own = task.newest.own

        if (chosen != null) {
            val answers = task.newest.choices.mapNotNull { it.chosen?.takeIf { one -> one.note == note.path }?.entry }
            val asked = AskedLine.of(said, own, note, candidates, today, answers.toSet() + chosen)
            return FrameTarget(note.path, listOf(chosen), asked = asked)
        }

        if (!reply.isItem || !reply.isChange) return FrameTarget(note.path)

        // After a choice only the newest message names another line, by the words for its thing when it says them, else
        // by any: those of the one before are of a line changed since.
        val earlier = task.choiceIn(note.path)?.takeIf { FrameSettlers.isOfEarlier(task, reply) }
        val before = earlier?.let { LinePlace.now(note.body, it) }

        if (before != null) {
            val thing = if (own.contains(reply.words.trim(), true)) said else own
            val asked = AskedLine.of(thing, own, note, candidates, today, setOf(before))
            return openOf(note, listOf(before) + asked.sayingMore(listOf(before)), asked, today)
        }

        val thing = (listOf(if (earlier == null) said else own) + task.newest.typedReplies).joinToString(" ")

        // What was typed in place of one of the lines asked about is of them, in their order: "the second one".
        val typed = task.newest.typedReply
        val lines = typed?.let { linesAsked(note, it).values.toList() }.orEmpty()
        val asked = AskedLine.of(thing, own, note, candidates, today)
        val fits = asked.fitting()
        val whole = fits.singleOrNull()?.takeIf { asked.isWhole(it) }

        val open = when {
            whole != null -> listOf(whole)
            lines.isNotEmpty() -> lines
            fits.size > 1 -> fits
            else -> note.entries.takeIf { it.size > 1 }.orEmpty()
        }

        return openOf(note, open, asked, today)
    }

    private fun openOf(
        note: FrameCandidates.Candidate,
        open: List<FrameEntry>,
        asked: AskedLine,
        today: String?
    ): FrameTarget {
        val offered = FrameOffer.of(open, today) { it.line }
        return FrameTarget(note.path, open, offered, isCut = offered.size < open.size, asked = asked)
    }

    // The entry of [note] the person answered with as it was offered, when the model asked and not the code.
    private fun answeredIn(note: FrameCandidates.Candidate, task: TurnTask): FrameEntry? = task.after
        .filterIsInstance<TaskPart.Answered>()
        .filter { it.chosen == null }
        .firstNotNullOfOrNull { linesAsked(note, it)[it.answer] }

    // The lines of [note] the model's question offered, by its options that write one as the note does; none unless two
    // are: "To what?" offers no line, though the note writes one of its options.
    private fun linesAsked(note: FrameCandidates.Candidate, asked: TaskPart.Answered): Map<String, FrameEntry> {
        val written = NoteEntries.placedIn(note.body).filterNot { LineMarks.of(it.line).isSectionHeading }

        val lines = asked.options.associateWith { option ->
            written.singleOrNull { option == it.line || option == it.label }
        }

        val found = lines.mapNotNull { (option, line) -> line?.let { option to it } }.toMap()
        return if (found.size > 1) found else emptyMap()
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
        .of(words, candidates, !reply.isNew, reply.isItem)
        .ifEmpty { FrameGroups.of(told, candidates, isItem = reply.isItem) }
        .firstOrNull()

    // The set of notes a name the task writes names: "add to Callum's note that he came to office hours" gives
    // office hours as its words, yet the set is the two notes named Callum.
    // Only for a note picked in it: "Jayden Price's DBQ" is in a lesson's note, not his. Two notes or more.
    private fun namedGroupOf(
        task: TurnTask,
        candidates: List<FrameCandidates.Candidate>
    ): List<FrameCandidates.Candidate>? {
        val names = FrameWords
            .writtenNamesOf(text = task.own)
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

    private companion object {
        // No set the code finds: the model picks.
        val NOTHING = emptyList<FrameCandidates.Candidate>() to FrameReason.PICK
    }
}
