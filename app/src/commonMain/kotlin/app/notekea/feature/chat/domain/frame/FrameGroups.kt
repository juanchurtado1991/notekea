package app.notekea.feature.chat.domain.frame

import app.notekea.feature.chat.domain.tools.app.DatePhrases

/** Names writing a word only alike put their note in the set but never settle it. */
internal object FrameGroups {
    fun of(
        task: String,
        candidates: List<FrameCandidates.Candidate>,
        isAloneSet: Boolean = true,
        isItem: Boolean = false,
        same: SameWords = SameWords.UNKNOWN,
        isChange: Boolean = false
    ): List<FrameCandidates.Candidate>? {
        val fit = fitOf(task, candidates, same)

        val said = FrameWords.of(task)
        val isWhole = isItem || fit.holding.any { one -> said.all { mayWrite(titleOf(one), it, same) } }
        val isSet = fit.holding.size >= 2 || (isAloneSet && !fit.isOfName && isWhole)

        return fit.notes.takeIf { isSet && it.isNotEmpty() && !isOpen(task, fit, candidates, same, isItem && isChange) }
    }

    fun aloneOf(
        task: String,
        candidates: List<FrameCandidates.Candidate>,
        same: SameWords = SameWords.UNKNOWN,
        isLineChange: Boolean = false
    ): FrameCandidates.Candidate? {
        val isOfName = FrameWords.namesOf(task).any { name -> name.any { it.isLetter() } }
        val fit = fitOf(task, candidates, same)
        return fit.notes.singleOrNull()?.takeUnless { isOfName || isOpen(task, fit, candidates, same, isLineChange) }
    }

    private class Fit(
        val words: List<String>,
        val isOfName: Boolean,
        val holding: List<FrameCandidates.Candidate>,
        val notes: List<FrameCandidates.Candidate>
    )

    private fun fitOf(task: String, candidates: List<FrameCandidates.Candidate>, same: SameWords): Fit {
        // A name the task writes makes its set alone: common words like "note" would stop two Chrises forming one.
        val names = writtenOf(FrameWords.namesOf(task), candidates, same)
        val words = names.ifEmpty { writtenOf(FrameWords.of(task), candidates, same) }

        val holding = candidates.filter { candidate -> words.any { isNamed(candidate, it, same) } }
        val notes = holding.filter { candidate -> words.all { isNamed(candidate, it, same) } }
        return Fit(words, names.isNotEmpty(), holding, notes)
    }

    private fun isOpen(
        task: String,
        fit: Fit,
        candidates: List<FrameCandidates.Candidate>,
        same: SameWords,
        isLineChange: Boolean
    ): Boolean {
        val one = fit.notes.singleOrNull() ?: return false
        val others = candidates.filter { it != one }
        val sure = fit.words.filter { said -> nameOf(one).any { same.isSame(said, it) } }
        val isDoubted = sure.isEmpty() || others.any { other -> sure.all { isNamed(other, it, same) } }
        if (isDoubted || !isLineChange) return isDoubted

        val own = titleOf(one) + one.body.flatMap { FrameWords.of(it) }
        val rest = FrameWords.of(task).filterNot { mayWrite(own, it, same) }
        return rest.isNotEmpty() && others.any { other -> other.body.any { FrameWords.of(it).containsAll(rest) } }
    }

    fun alikeWords(said: String, candidates: List<FrameCandidates.Candidate>): Set<Pair<String, String>> {
        val words = FrameWords.of(said)
        return candidates.flatMap { SameWords.alikeIn(words, titleOf(it)) }.toSet()
    }

    fun namedApart(
        task: String,
        group: List<FrameCandidates.Candidate>,
        same: SameWords = SameWords.UNKNOWN
    ): List<FrameCandidates.Candidate> {
        val words = numberedOf(task)

        return group.filter { candidate ->
            val own = titleOf(candidate)
            val others = group.filter { it != candidate }.flatMap { titleOf(it) }.toSet()

            words.any { said -> own.any { same.isSame(said, it) } && !mayWrite(others, said, same) }
        }
    }

    private fun numberedOf(task: String): Set<String> =
        FrameWords.of(text = task) + FrameWords.numbersOf(task) + FrameWords.shortOf(task)

    fun oneNamedBy(
        task: String,
        group: List<FrameCandidates.Candidate>,
        same: SameWords = SameWords.UNKNOWN
    ): FrameCandidates.Candidate? {
        val words = numberedOf(task)
        val named = namedApart(task, group, same)

        val whole = group
            .filter { candidate ->
                val own = wholeNameOf(candidate)
                own.isNotEmpty() && own.all { its -> words.any { same.mayBeSame(it, its) } }
            }.singleOrNull()
            ?.takeIf { one -> wholeNameOf(one).all { its -> words.any { same.isSame(it, its) } } }

        return named.singleOrNull() ?: whole
    }

    fun rivalsOf(group: List<FrameCandidates.Candidate>): List<FrameCandidates.Candidate> =
        group.filter { rivalsOf(it, group).size > 1 }

    fun rivalsOf(
        one: FrameCandidates.Candidate,
        group: List<FrameCandidates.Candidate>
    ): List<FrameCandidates.Candidate> {
        val about = group.filter { it.path.folder.isRoot && group.any { other -> isAbout(it, other) } }.toSet()

        return group.filter { other ->
            val isBeside = one.path.folder == other.path.folder && (one in about) == (other in about)
            isBeside || FrameWords.isNamesake(one.path, other.path)
        }
    }

    fun wholeOf(
        said: String,
        group: List<FrameCandidates.Candidate>,
        others: List<FrameCandidates.Candidate>,
        same: SameWords
    ): List<FrameCandidates.Candidate> {
        val shared = FrameWords.of(said).filter { word -> group.all { isNamed(it, word, same) } }
        if (shared.isEmpty()) return group
        return group + others.filter { other -> shared.all { isNamed(other, it, same) } }
    }

    private fun isAbout(one: FrameCandidates.Candidate, other: FrameCandidates.Candidate): Boolean {
        val named = wholeNameOf(other)
        val own = wholeNameOf(one)
        return named.isNotEmpty() && own.size > named.size && own.containsAll(named)
    }

    fun writingAnyOf(said: String, candidates: List<FrameCandidates.Candidate>): List<FrameCandidates.Candidate> {
        val words = FrameWords.of(said)
        return candidates.filter { candidate -> words.any { isNamed(candidate, it) } }
    }

    fun othersOf(
        said: String,
        one: FrameCandidates.Candidate,
        all: List<FrameCandidates.Candidate>,
        today: String?,
        language: String?
    ): List<FrameCandidates.Candidate> {
        val own = wordsOf(one)
        val words = FrameWords.everyOf(said).filterNot { FrameWords.holds(own, it) }
        val days = AskedDays(said, DatePhrases.spokenIn(language), today)
        val isOfDay = { note: FrameCandidates.Candidate -> days.isWrittenIn("${note.path.bare()}\n${note.title}") }

        return all.filter { it != one }.filter { other ->
            val isNamed = wordsOf(other).let { its -> words.any { FrameWords.holds(its, it) } }
            isNamed || (isOfDay(other) && !isOfDay(one))
        }
    }

    private fun wordsOf(candidate: FrameCandidates.Candidate): Set<String> =
        titleOf(candidate) + nameOf(candidate).ifEmpty { FrameWords.everyOf(candidate.path.nameWithoutExtension) }

    private fun wholeNameOf(candidate: FrameCandidates.Candidate): Set<String> {
        val name = candidate.path.nameWithoutExtension
        return FrameWords.of(text = name) + FrameWords.numbersOf(name)
    }

    private fun writtenOf(
        words: Set<String>,
        candidates: List<FrameCandidates.Candidate>,
        same: SameWords
    ): List<String> = words.filter { word ->
        word.any { it.isLetter() } && candidates.any { isNamed(it, word, same) }
    }

    private fun isNamed(
        candidate: FrameCandidates.Candidate,
        word: String,
        same: SameWords = SameWords.UNKNOWN
    ): Boolean = mayWrite(nameOf(candidate), word, same)

    private fun mayWrite(written: Set<String>, said: String, same: SameWords): Boolean =
        written.any { same.mayBeSame(said, it) }

    // Only the name makes a set: folder words would make "the books budget" every note in Books.
    private fun nameOf(candidate: FrameCandidates.Candidate): Set<String> {
        val name = candidate.path.nameWithoutExtension
        return FrameWords.of(text = name) + FrameWords.initialsOf(name)
    }

    fun titleOf(candidate: FrameCandidates.Candidate): Set<String> {
        val title = candidate.path.bare()

        return FrameWords.of(text = title) +
            FrameWords.numbersOf(title) +
            FrameWords.shortOf(candidate.path.folder.value) +
            FrameWords.of(candidate.title)
    }
}
