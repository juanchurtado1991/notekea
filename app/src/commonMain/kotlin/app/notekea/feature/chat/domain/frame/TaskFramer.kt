package app.notekea.feature.chat.domain.frame

import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.feature.chat.domain.model.ModelJson
import app.notekea.feature.chat.domain.turn.TurnTask

class TaskFramer(llmEngine: LlmEngine, modelJson: ModelJson) {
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

        val choice = task.newest.choices
            .firstOrNull()
            ?.chosen

        val chosen = candidates.firstOrNull { it.path == choice?.note }

        val isAsName =
            chosen != null ||
                counted.count != FrameCount.ONE ||
                (!counted.isNew && NoteNames(candidates, memory).isNamed(counted.words))

        val reply = if (isAsName) counted else counted.copy(named = asking.calledOf(task.text, counted.words))
        val asked = reply.copy(isChange = isChange)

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

        val isGone =
            chosen == null &&
                reason != FrameReason.MEMORY &&
                isChoiceGone(task, asked, candidates)

        val meant = targets.map { it.note }
        val seen = candidates.filter { it.isShown || it.path in meant }

        val beside = candidates
            .singleOrNull { it.path == meant.singleOrNull() }
            ?.let { FrameGroups.othersOf(task.own, it, candidates, today, task.spoken) }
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

    private fun isChoiceGone(
        task: TurnTask,
        reply: FrameCountReply,
        candidates: List<FrameCandidates.Candidate>
    ): Boolean {
        val chosen = task.choices.firstOrNull()?.chosen ?: return false
        return FrameSettlers.isOfEarlier(task, reply) && candidates.none { it.path == chosen.note }
    }

    private suspend fun oneOf(
        task: TurnTask,
        counted: FrameCountReply,
        candidates: List<FrameCandidates.Candidate>,
        talked: List<FrameCandidates.Candidate>,
        memory: List<MemoryLine>,
        today: String?
    ): Pair<List<FrameTarget>, FrameReason> {
        // A note chosen earlier wins before names are searched: once renamed, only other notes still write its words.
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

        val isTalkedAsked = group == null && talked.isNotEmpty()
        val named = FrameGroups.writingAnyOf("${reply.name} ${reply.which}", shown - talked.toSet())
        val nearest = talked + named
        val near = if (isTalkedAsked) asking.pickOf(task.text, nearest, memory, today) else null

        val isAskedOfAll = isTalkedAsked && nearest.size == shown.size
        val asked = group?.let { FrameOffer.of(it, today, textOf = ::nameOf) } ?: shown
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
            asking.sameWordsOf(pairs.toList(), Wording(said, task.own, task.spoken), names)
        }
    }

    private fun isPick(reason: FrameReason): Boolean = reason == FrameReason.PICK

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

        val others = FrameGroups.othersOf(task.newest.own, before, shown, today, task.spoken)
        val among = FrameOffer.of(listOf(before) + others, today, textOf = ::nameOf)
        val picked = if (others.isEmpty()) before else asking.pickOf(task.text, among, memory, today)

        val reason = when (picked) {
            null -> FrameReason.NONE
            before -> FrameReason.NAMES
            else -> FrameReason.PICK
        }

        val fits = listOfNotNull(picked).ifEmpty { among }
        return targetsOf(task, reply, fits, isPick(reason), candidates, today) to reason
    }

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
        val offered = FrameOffer.of(open, today, textOf = ::nameOf)
        if (hinted == null || hinted !in offered) return settled

        val picked = asking.pickOf(task.text, offered, memory, today)
        val isBacked = picked != null && (picked == hinted || picked.isTalkedAbout)
        return if (isBacked) listOfNotNull(picked) to FrameReason.PICK else settled
    }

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

        val offered = FrameOffer.of(fits, today, textOf = ::nameOf)
        return offered.map { FrameTarget(it.path, isCut = offered.size < fits.size) }
    }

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

    private fun groupOf(
        words: String,
        reply: FrameCountReply,
        candidates: List<FrameCandidates.Candidate>
    ): List<FrameCandidates.Candidate>? = FrameGroups
        .of(words, candidates, reply.isOfNote, reply.isItem, reply.same, reply.isChange)
        ?: FrameGroups.of("$words ${reply.which}", candidates, reply.isOfNote, reply.isItem, reply.same, reply.isChange)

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
        val NOTHING = emptyList<FrameCandidates.Candidate>() to FrameReason.PICK
    }
}
