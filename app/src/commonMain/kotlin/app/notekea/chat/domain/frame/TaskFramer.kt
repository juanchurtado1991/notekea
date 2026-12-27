package app.notekea.chat.domain.frame

import app.notekea.chat.domain.model.ModelJson
import app.notekea.chat.domain.turn.TurnTask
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
                listOf(MeantEntries(task, asked, chosen, candidates, today).target()) to FrameReason.NAMES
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
            reply.which,
            reason,
            seen.associate {
                it.path to FrameCandidates.optionOf(it)
            },
            isOfLine = asked.isItem && isChange,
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
        val (fits, reason) = group?.let { settledOf(task, reply, it, memory, today) } ?: NOTHING
        if (fits.isNotEmpty()) return meantOf(task, reply, fits, reason, candidates, today) to reason

        // Words that name no note ("that note") are asked first of the notes the chat is on, which the model may
        // say it is none of: with every note shown, the E4B took Reading list for "tag that note" after Deep Work.
        // Those whose names write some of the words go with them: "my shopping list" is Shopping, not the open Recipes.
        val isTalkedAsked = group == null && talked.isNotEmpty()
        val named = FrameGroups.writingAnyOf("${reply.name} ${reply.which}", shown - talked.toSet())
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
            ?.let { settledOf(task, reply, it, memory, today) }
            ?.takeIf { (settled, _) -> settled.isNotEmpty() }
            ?: (listOf(picked) to if (isBorneOut(picked, reply, shown)) FrameReason.NAMES else FrameReason.PICK)

        return meantOf(task, reply, settled, by, candidates, today) to by
    }

    // Whether the words for the thing fit the note picked alone: "my recipes, please" are Recipes.
    private fun isBorneOut(
        picked: FrameCandidates.Candidate,
        reply: FrameCountReply,
        shown: List<FrameCandidates.Candidate>
    ): Boolean {
        val isNamed = !reply.isNew && !reply.isPointed
        return isNamed && picked == FrameGroups.aloneOf(reply.name, shown)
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
        memory: List<MemoryLine>,
        today: String?
    ): Pair<List<FrameCandidates.Candidate>, FrameReason> {
        val settled = FrameSettlers.meantOf(task, group, memory, reply, today)
        val (open, reason) = settled
        val isOpen = reason == FrameReason.NONE

        val names = if (isOpen) FrameSettlers.rememberedOf(task, reply, open, memory, today) else emptyList()
        val remembered = asking.namedOf(task.text, names)
        if (remembered != null) return listOf(remembered) to FrameReason.MEMORY

        val hinted = if (isOpen) FrameSettlers.hintedOf(task, reply, open, today) else null
        val offered = FrameOffer.of(open, today, ::nameOf)
        if (hinted == null || hinted !in offered) return settled

        val picked = asking.pickOf(task.text, offered, memory, today)
        val isBacked = picked != null && (picked == hinted || picked.isTalkedAbout)
        return if (isBacked) listOfNotNull(picked) to FrameReason.PICK else settled
    }

    // The set the task's own words for its thing make, not every word it writes: in "a property budget on the garden
    // plan", budget names the property, not the note. None when only the word for a note finds one ("that note" and
    // Related notes): the notes the chat is on are asked. Words that make no set are read without that one: "the garden
    // shed note" is Shed for the garden, though Meeting notes writes "note" too.
    // The set is made of the notes shown, then holds every note it is of, those past them too.
    private fun groupMeant(
        task: TurnTask,
        reply: FrameCountReply,
        candidates: List<FrameCandidates.Candidate>
    ): List<FrameCandidates.Candidate>? {
        if (reply.isPointed) return null

        val shown = shownOf(candidates)
        val byName = groupOf(reply.name.ifBlank { task.own }, reply, shown) ?: return null
        val words = reply.words.ifBlank { task.own }
        val group = groupOf(words, reply, shown) ?: byName
        return FrameGroups.wholeOf("$words ${reply.which}", group, candidates - shown.toSet())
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
            val target = MeantEntries(task, reply, one, candidates, today).target()
            return listOf(target.copy(isGuessed = reason == FrameReason.PICK))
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

    // The set the task's words for its thing make, else the one what tells it apart makes; none when neither does:
    // "add a task to give Anna back her ladder" gives the task as its words and Anna as which. A thing to add is named
    // by what is added ("a task"), which names no note: the one note whose name writes it, Secretary tasks, is no set.
    private fun groupOf(
        words: String,
        reply: FrameCountReply,
        candidates: List<FrameCandidates.Candidate>
    ): List<FrameCandidates.Candidate>? = FrameGroups
        .of(words, candidates, !reply.isNew, reply.isItem)
        .ifEmpty { FrameGroups.of("$words ${reply.which}", candidates, isItem = reply.isItem) }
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
