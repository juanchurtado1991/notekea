package app.notekea.chat.domain.frame

/**
 * The set of shown notes a task's words fit alike: those whose names, not folders, write every word of the task any
 * shown name writes (two Budget 2026, two Lauras). Found by the vault's own names, never a list of words; a set the
 * names tell apart is settled by them ([oneNamedBy]), and the person chooses among the rest.
 *
 * A name writes a word as it is or in another form of the same word, and one only alike is no word of it. While it is
 * not known which of the two it is ([SameWords]), it puts its note in the set and settles none.
 */
internal object FrameGroups {
    /**
     * The set, or null when there is none. Notes sharing one word of several the names write are no set: "the food in
     * the Azores" is not open between Food bank shifts and Vocabulary - Food. One name writing them all, among others
     * writing some, is a set of one: that note.
     */
    fun of(
        task: String,
        candidates: List<FrameCandidates.Candidate>,
        isAloneSet: Boolean = true,
        isItem: Boolean = false,
        same: SameWords = SameWords.UNKNOWN,
        isChange: Boolean = false
    ): List<FrameCandidates.Candidate>? {
        val fit = fitOf(task, candidates, same)

        // One name writing them all among others writing some is that note, as its name settles a set; so is the one
        // note whose name writes the task's words, alone: "the retreat" is Blue Mountains Retreat, not the Bookings
        // the model picked. Not a person's name: many notes are about her, as "Dr. Abernathy's letter" is in the
        // recommendation letters, not Ruth Abernathy.
        // Alone it writes all that is said, its folder's words with it: of "focus time vs meetings", Templates/Meeting
        // writes a word among others. Those said for a line in it ([isItem]) are the line's as well, and a line to
        // change ([isChange]) is in the note that writes it.
        val said = FrameWords.of(task)
        val isWhole = isItem || fit.holding.any { one -> said.all { mayWrite(titleOf(one), it, same) } }
        val isSet = fit.holding.size >= 2 || (isAloneSet && !fit.isOfName && isWhole)

        val isLineChange = isItem && isChange
        val isOpen = isDoubted(fit, candidates, same) || (isLineChange && isOfAnother(said, fit, candidates, same))
        return fit.notes.takeIf { isSet && it.isNotEmpty() && !isOpen }
    }

    /**
     * The one note whose name writes every word of the task that any name writes, one as it is, though [of] makes no
     * set of it as the task says more. Picked by the model, the task's words bear it out; none do when they hold a
     * name, nor when they say a line to change ([isLineChange]) that is another note's.
     */
    fun aloneOf(
        task: String,
        candidates: List<FrameCandidates.Candidate>,
        same: SameWords = SameWords.UNKNOWN,
        isLineChange: Boolean = false
    ): FrameCandidates.Candidate? {
        val isOfName = FrameWords.namesOf(task).any { name -> name.any { it.isLetter() } }
        val fit = fitOf(task, candidates, same)
        val said = FrameWords.of(task)
        val isOpen = isDoubted(fit, candidates, same) || (isLineChange && isOfAnother(said, fit, candidates, same))
        return fit.notes.singleOrNull()?.takeUnless { isOfName || isOpen }
    }

    // The notes whose names write every one of the [words] of the task that any name writes, of those [holding] one;
    // [isOfName] when the words are names.
    private class Fit(
        val words: List<String>,
        val isOfName: Boolean,
        val holding: List<FrameCandidates.Candidate>,
        val notes: List<FrameCandidates.Candidate>
    )

    private fun fitOf(task: String, candidates: List<FrameCandidates.Candidate>, same: SameWords): Fit {
        // A name the task writes names its set alone: in "Chris's note", note is a word of Meeting Notes too, and
        // asked of every note the two Chris would be no set.
        // One written alike is in the set too: "Rechnung" is of Rechnungen 2026 as of Rechnung Strom.
        val names = writtenOf(FrameWords.namesOf(task), candidates, same)
        val words = names.ifEmpty { writtenOf(FrameWords.of(task), candidates, same) }

        val holding = candidates.filter { candidate -> words.any { isNamed(candidate, it, same) } }
        val notes = holding.filter { candidate -> words.all { isNamed(candidate, it, same) } }
        return Fit(words, names.isNotEmpty(), holding, notes)
    }

    // One note told from the others by no word its name writes, itself or one said to be the [same], is for the model
    // to pick: "planta" for "plan".
    private fun isDoubted(fit: Fit, candidates: List<FrameCandidates.Candidate>, same: SameWords): Boolean {
        val one = fit.notes.singleOrNull() ?: return false
        val sure = fit.words.filter { said -> nameOf(one).any { same.isSame(said, it) } }
        return sure.isEmpty() || candidates.any { other -> other != one && sure.all { isNamed(other, it, same) } }
    }

    // Whether the words [said] of a line that the one note does not write are all in a line of another: "the 'book the
    // flights' task" is in the trip's note, and not in the one called Tasks.
    private fun isOfAnother(
        said: Set<String>,
        fit: Fit,
        candidates: List<FrameCandidates.Candidate>,
        same: SameWords
    ): Boolean {
        val one = fit.notes.singleOrNull() ?: return false
        val own = titleOf(one) + one.body.flatMap { FrameWords.of(it) }
        val rest = said.filterNot { mayWrite(own, it, same) }

        return rest.isNotEmpty() &&
            candidates.any { other -> other != one && other.body.any { FrameWords.of(it).containsAll(rest) } }
    }

    /** The words of [said] with those only alike them in the names, the folders and the titles of [candidates]. */
    fun alikeWords(said: String, candidates: List<FrameCandidates.Candidate>): Set<Pair<String, String>> {
        val words = FrameWords.of(said)
        return candidates.flatMap { SameWords.alikeIn(words, titleOf(it)) }.toSet()
    }

    /**
     * The notes of [group] whose name has a word the others' names do not and the task writes ("Laura Castro's
     * email", "the work budget" for Work/Budget 2026).
     */
    fun namedApart(
        task: String,
        group: List<FrameCandidates.Candidate>,
        same: SameWords = SameWords.UNKNOWN
    ): List<FrameCandidates.Candidate> {
        val words = numberedOf(task)

        return group.filter { candidate ->
            val own = titleOf(candidate)
            val others = group.filter { it != candidate }.flatMap { titleOf(it) }.toSet()

            // A word another's name may write too, in another form, is not its own: "Renovación de lotes" beside "Lote
            // El Higuerón" is not settled for "el lote".
            words.any { said -> own.any { same.isSame(said, it) } && !mayWrite(others, said, same) }
        }
    }

    // A number of a name is a word of it too: "sprint 47"; and one of three letters: "my lab budget" is Lab/Budget.
    private fun numberedOf(task: String): Set<String> =
        FrameWords.of(text = task) + FrameWords.numbersOf(task) + FrameWords.shortOf(task)

    /**
     * The one note of [group] the task names apart from the others ([namedApart]), else the one whose whole name the
     * task writes ("Declan Moran" beside "Transcript - Declan Moran"); null when the names tell none apart.
     */
    fun oneNamedBy(
        task: String,
        group: List<FrameCandidates.Candidate>,
        same: SameWords = SameWords.UNKNOWN
    ): FrameCandidates.Candidate? {
        val words = numberedOf(task)
        val named = namedApart(task, group, same)

        // A note named by the task's words alone is the thing; the others are about it: "pon Jaén 9 como reservado"
        // is Pisos/Jaén 9, not Visitas/Visitas Jaén 9.
        // One whose whole name is written only alike may be it as well: "Rechnungen" beside "Rechnung".
        val whole = group
            .filter { candidate ->
                val own = wholeNameOf(candidate)
                own.isNotEmpty() && own.all { its -> words.any { same.mayBeSame(it, its) } }
            }.singleOrNull()
            ?.takeIf { one -> wholeNameOf(one).all { its -> words.any { same.isSame(it, its) } } }

        return named.singleOrNull() ?: whole
    }

    /**
     * The notes of [group] another of it is a rival of: two things of one kind, which a vault keeps in one folder or
     * gives one name. A meeting with Marco and the person Marco are no rivals, also side by side at the vault's root,
     * where no folder tells the kinds apart: there a note whose name writes another's whole and more is about it.
     */
    fun rivalsOf(group: List<FrameCandidates.Candidate>): List<FrameCandidates.Candidate> =
        group.filter { rivalsOf(it, group).size > 1 }

    /** [one] with its rivals in [group]: two meetings with Marco are, beside him or not. */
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

    /** [group] with the [others] whose names write every word of [said] that all of its own write. */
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

    // Whether the name of [one] writes the whole name of [other] and more: "2026-10-28 Marco Brandt" is about
    // "Marco Brandt".
    private fun isAbout(one: FrameCandidates.Candidate, other: FrameCandidates.Candidate): Boolean {
        val named = wholeNameOf(other)
        val own = wholeNameOf(one)
        return named.isNotEmpty() && own.size > named.size && own.containsAll(named)
    }

    /** Those of [candidates] whose names write any word of [said]: they may fit. */
    fun writingAnyOf(said: String, candidates: List<FrameCandidates.Candidate>): List<FrameCandidates.Candidate> {
        val words = FrameWords.of(said)
        return candidates.filter { candidate -> words.any { isNamed(candidate, it) } }
    }

    /**
     * Those of [all] that [said], asked on [today], names and not [one]: they write a word of it, or the day it tells,
     * that [one] does not.
     */
    fun othersOf(
        said: String,
        one: FrameCandidates.Candidate,
        all: List<FrameCandidates.Candidate>,
        today: String?
    ): List<FrameCandidates.Candidate> {
        val own = wordsOf(one)
        val words = FrameWords.everyOf(said).filterNot { FrameWords.holds(own, it) }
        val days = AskedDays(said, today)
        val isOfDay = { note: FrameCandidates.Candidate -> days.isWrittenIn("${note.path.bare()}\n${note.title}") }

        return all.filter { it != one }.filter { other ->
            val isNamed = wordsOf(other).let { its -> words.any { FrameWords.holds(its, it) } }
            isNamed || (isOfDay(other) && !isOfDay(one))
        }
    }

    // The words that say [candidate] in place of another note: those that tell it apart ([oneNamedBy]), its initials,
    // and every one of a name with short ones alone ("TV"). Not the "la" of a longer name, which says nothing.
    private fun wordsOf(candidate: FrameCandidates.Candidate): Set<String> =
        titleOf(candidate) + nameOf(candidate).ifEmpty { FrameWords.everyOf(candidate.path.nameWithoutExtension) }

    // The words and numbers of a note's name.
    private fun wholeNameOf(candidate: FrameCandidates.Candidate): Set<String> {
        val name = candidate.path.nameWithoutExtension
        return FrameWords.of(text = name) + FrameWords.numbersOf(name)
    }

    // The [words] a name of [candidates] writes.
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

    // The words of a note's name: what a set is made by. A folder's words would make "the books budget" a set of
    // every note in Books.
    private fun nameOf(candidate: FrameCandidates.Candidate): Set<String> {
        val name = candidate.path.nameWithoutExtension
        return FrameWords.of(text = name) + FrameWords.initialsOf(name)
    }

    /**
     * The words and numbers of the path of [candidate], its name and its folders, which tell Home/Budget from
     * Work/Budget, those of three letters too, as the app makes folders in lowercase: "lab". And the words of its
     * title, where one so short is "and" or "the".
     */
    fun titleOf(candidate: FrameCandidates.Candidate): Set<String> {
        val title = candidate.path.bare()

        return FrameWords.of(text = title) +
            FrameWords.numbersOf(title) +
            FrameWords.shortOf(candidate.path.folder.value) +
            FrameWords.of(candidate.title)
    }
}
