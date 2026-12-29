package app.notekea.chat.domain.frame

import app.notekea.chat.domain.model.ModelJson
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.memory.domain.MemoryLine

/**
 * The first step of every turn on notes: how many things the request means, and which. Of one, its note is the first of
 * these that holds:
 *
 * 1. The note clicked when asked which.
 * 2. The one chosen for an earlier message, when the newest goes on with it. If it writes a word of another's name, the
 *    model picks between them. If it is no more, the person is asked, though its words fit one note alone.
 * 3. Of the set of notes whose names write the words for the thing ([FrameGroups.of]): the only one there is, unless it
 *    lacks a number said; else the one its day or its name tells apart, the memory names, or the chat is on, when its
 *    name writes what is said and no other more exactly ([FrameSettlers.settledByCode]); else the one a name of the
 *    memory means, or the rest of the request hints at, when the model says so too; else the set is open, and the
 *    person chooses.
 * 4. With no set, or one of things of several kinds, the one the model picks, first among those the chat is on.
 *    **Nobody is asked**, and it is a guess ([TaskFrame.isGuessed]) unless the words fit it alone, or the chat is on
 *    it. When there are others of its name or kind, they are a set, as in 3.
 *
 * A name that has a word only alike stands in 3 and 4 by what the model writes as the form of both ([NoteForms]). Then
 * come the entries of an item ([MeantEntries]). There is no frame when nothing is shown or the first reply is unread.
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

        val counted = asking.countOf(task.text, memory) ?: return null

        // What the person clicked when asked which, whatever else the task's words name now.
        val choice = task.newest.choices
            .firstOrNull()
            ?.chosen

        val chosen = candidates.firstOrNull { it.path == choice?.note }

        // Which of its words only say it is a note, asked once and before they are looked for in any name. Of
        // something new always, as they tell "the meeting notes", which are there, from a task to add.
        val isAsName =
            chosen != null ||
                counted.count != FrameCount.ONE ||
                (!counted.isNew && NoteNames(candidates, memory).isNamed(counted.words))

        val reply = if (isAsName) counted else counted.copy(named = asking.calledOf(task.text, counted.words))
        val asked = reply.copy(isChange = isChange)

        // The one of a name chosen for a task of several: it is said in the task, and the others are still to find.
        val isOfMore =
            chosen != null && choice?.entry == null && reply.count == FrameCount.SEVERAL

        val (targets, reason) = when {
            isOfMore -> {
                emptyList<FrameTarget>() to FrameReason.NAMES
            }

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

        // Chosen for an earlier message and gone since: what its words fit now may be another, though it is one alone.
        val isGone =
            chosen == null &&
                reason != FrameReason.MEMORY &&
                isChoiceGone(task, asked, candidates)

        val meant = targets.map { it.note }
        val seen = candidates.filter { it.isShown || it.path in meant }

        val beside = candidates
            .singleOrNull { it.path == meant.singleOrNull() }
            ?.let { FrameGroups.othersOf(task.own, it, candidates, today) }
            .orEmpty()

        return TaskFrame(
            if (isGone) targets.map { FrameTarget(it.note, isCut = it.isCut) } else targets,
            if (chosen != null && !isOfMore) FrameCount.ONE else reply.count,
            seen.map { it.path },
            reply.words,
            reply.which,
            reason,
            seen.associate {
                it.path to FrameCandidates.optionOf(it)
            },
            isOfLine = asked.isItem && isChange,
            isChoiceGone = isGone,
            named = beside.map { it.path }.toSet()
        )
    }

    // Whether the newest message of [task] goes on with a note chosen for an earlier one that is no more, as it was
    // renamed or deleted outside the chat. One chosen comes among the [candidates] whatever its name.
    private fun isChoiceGone(
        task: TurnTask,
        reply: FrameCountReply,
        candidates: List<FrameCandidates.Candidate>
    ): Boolean {
        val chosen = task.choices.firstOrNull()?.chosen ?: return false
        return FrameSettlers.isOfEarlier(task, reply) && candidates.none { it.path == chosen.note }
    }

    // The one note the task means with its entries, or the notes it could mean, from the second of the steps above; and
    // what settled it.
    private suspend fun oneOf(
        task: TurnTask,
        counted: FrameCountReply,
        candidates: List<FrameCandidates.Candidate>,
        talked: List<FrameCandidates.Candidate>,
        memory: List<MemoryLine>,
        today: String?
    ): Pair<List<FrameTarget>, FrameReason> {
        // A note chosen for an earlier message is it before any word of that message is looked for in the names: once
        // renamed, only the others still write them. The newest message alone may name another.
        val last = task.choices.firstOrNull()
        val chosen = last?.chosen?.takeIf { FrameSettlers.isOfEarlier(task, counted) }
        val before = candidates.firstOrNull { it.path == chosen?.note }
        if (before != null) return goingOnWith(before, chosen?.entry == null, task, counted, candidates, memory, today)

        val forms = formsOf(task, counted, candidates)

        val told = forms.toldFor { known ->
            groupMeant(task, known, candidates, today)
                ?.let { it to FrameSettlers.settledByCode(task, it, memory, known, today) }
        }

        val reply = forms.replyWith(told)

        val shown = shownOf(candidates)
        val group = groupMeant(task, reply, candidates, today)
        val (fits, reason) = group?.let { settledWithModel(task, reply, it, memory, today) } ?: NOTHING
        if (fits.isNotEmpty()) return targetsOf(task, reply, fits, isPick(reason), candidates, today) to reason

        // Words that name no note ("that note") are asked first of the notes the chat is on, which the model may
        // say it is none of: with every note shown, the E4B took Reading list for "tag that note" after Deep Work.
        // Those whose names write some of the words go with them: "my shopping list" is Shopping, not the open Recipes.
        val isTalkedAsked = group == null && talked.isNotEmpty()
        val named = FrameGroups.writingAnyOf("${reply.name} ${reply.which}", shown - talked.toSet())
        val nearest = talked + named
        val near = if (isTalkedAsked) asking.pickOf(task.text, nearest, memory, today) else null

        // The same question is not asked twice when every note was talked about.
        val isAskedOfAll = isTalkedAsked && nearest.size == shown.size
        val asked = group?.let { FrameOffer.of(it, today, ::nameOf) } ?: shown
        val picked = near ?: if (isAskedOfAll) null else asking.pickOf(task.text, asked, memory, today)
        if (picked == null) return emptyList<FrameTarget>() to FrameReason.PICK

        val alike = group?.let { FrameGroups.rivalsOf(picked, it) } ?: namesakesOf(task, picked, candidates)

        val toldOfPick = forms.toldFor(told) { known ->
            val settled = FrameSettlers.settledByCode(task, alike, memory, known, today)
            settled to isBorneOut(task, picked, known, shown, today)
        }

        val pickReply = forms.replyWith(toldOfPick)

        val isBorne = isBorneOut(task, picked, pickReply, shown, today)

        val (settled, by) = alike
            .takeIf { it.size > 1 }
            ?.let { settledWithModel(task, pickReply, it, memory, today) }
            ?.takeIf { (settled, _) -> settled.isNotEmpty() }
            ?: (listOf(picked) to if (isBorne) FrameReason.NAMES else FrameReason.PICK)

        // Picked among those the chat is on, before the others were shown, it is no guess.
        val isTalked =
            near != null &&
                near in talked &&
                settled.singleOrNull() == near

        return targetsOf(task, reply, settled, isPick(by) && !isTalked, candidates, today) to by
    }

    private fun formsOf(
        task: TurnTask,
        reply: FrameCountReply,
        candidates: List<FrameCandidates.Candidate>
    ): NoteForms {
        val said = "${reply.words.ifBlank { task.own }} ${reply.which}"
        val names = candidates.joinToString("\n") { "${it.path.bare()}\n${it.title}" }

        return NoteForms(reply, said, candidates) { pairs ->
            asking.sameWordsOf(pairs.toList(), Wording(said, task.own), names)
        }
    }

    private fun isPick(reason: FrameReason): Boolean = reason == FrameReason.PICK

    // Whether the words for the thing fit the note picked alone: "my recipes, please" are Recipes.
    private fun isBorneOut(
        task: TurnTask,
        picked: FrameCandidates.Candidate,
        reply: FrameCountReply,
        shown: List<FrameCandidates.Candidate>,
        today: String?
    ): Boolean {
        val isNamed =
            !reply.isNew &&
                !reply.isPointed &&
                SaidThing(task, reply, today).isNumberedAs(picked)

        val isLineChange = reply.isItem && reply.isChange
        return isNamed && picked == FrameGroups.aloneOf(reply.name, shown, reply.same, isLineChange)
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

        val fits = listOfNotNull(picked).ifEmpty { among }
        return targetsOf(task, reply, fits, isPick(reason), candidates, today) to reason
    }

    // Which of [group] the code settles; of those left open, the one a name of the memory means, as the model says.
    // Else the one the rest of the request names when the model picks it too, or the one the chat is on when it picks
    // that: neither is the code's to assume.
    private suspend fun settledWithModel(
        task: TurnTask,
        reply: FrameCountReply,
        group: List<FrameCandidates.Candidate>,
        memory: List<MemoryLine>,
        today: String?
    ): Pair<List<FrameCandidates.Candidate>, FrameReason> {
        val settled = FrameSettlers.settledByCode(task, group, memory, reply, today)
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
    // The set is made of the notes shown, then holds every note it is of, those past them too. One note alone is none
    // when it lacks a number said.
    private fun groupMeant(
        task: TurnTask,
        reply: FrameCountReply,
        candidates: List<FrameCandidates.Candidate>,
        today: String?
    ): List<FrameCandidates.Candidate>? {
        if (reply.isPointed) return null

        val shown = shownOf(candidates)
        val byName = groupOf(reply.name.ifBlank { task.own }, reply, shown) ?: return null
        val words = reply.words.ifBlank { task.own }
        val group = groupOf(words, reply, shown) ?: byName
        val whole = FrameGroups.wholeOf("$words ${reply.which}", group, candidates - shown.toSet(), reply.same)
        return whole.takeIf { it.size > 1 || SaidThing(task, reply, today).isNumberedAs(it.single()) }
    }

    private fun shownOf(candidates: List<FrameCandidates.Candidate>) = candidates.filter { it.isShown }

    private fun nameOf(candidate: FrameCandidates.Candidate): String = candidate.path.nameWithoutExtension

    // The one note of [fits] with its entries, or those open, as many as can be offered.
    private fun targetsOf(
        task: TurnTask,
        reply: FrameCountReply,
        fits: List<FrameCandidates.Candidate>,
        isGuessed: Boolean,
        candidates: List<FrameCandidates.Candidate>,
        today: String?
    ): List<FrameTarget> {
        val one = fits.singleOrNull()

        if (one != null) {
            val target = MeantEntries(task, reply, one, candidates, today).target()
            return listOf(target.copy(isGuessed = isGuessed))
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
    // by what is added ("a task"), which names no note: the one note whose name writes it, Secretary tasks, is no set
    // unless a note is said ("the shed note").
    private fun groupOf(
        words: String,
        reply: FrameCountReply,
        candidates: List<FrameCandidates.Candidate>
    ): List<FrameCandidates.Candidate>? = FrameGroups
        .of(words, candidates, reply.isOfNote, reply.isItem, reply.same, reply.isChange)
        ?: FrameGroups.of("$words ${reply.which}", candidates, reply.isOfNote, reply.isItem, reply.same, reply.isChange)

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

        return FrameGroups.of(names.joinToString(" "), candidates, isAloneSet = false)
    }

    private companion object {
        // No set the code finds: the model picks.
        val NOTHING = emptyList<FrameCandidates.Candidate>() to FrameReason.PICK
    }
}
