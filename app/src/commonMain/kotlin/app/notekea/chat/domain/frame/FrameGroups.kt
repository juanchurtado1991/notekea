package app.notekea.chat.domain.frame

/**
 * The set of shown notes a task's words fit alike: those whose names, not folders, write every word of the task any
 * shown name writes (two Budget 2026, two Lauras). Found by the vault's own names, never a list of words; a set the
 * names tell apart is settled by them ([settledOf]), and the person chooses among the rest.
 */
internal object FrameGroups {
    /**
     * The one set, or none. Notes sharing one word of several the names write are no set: "the food in the Azores"
     * is not open between Food bank shifts and Vocabulary - Food. One name writing them all, among others writing
     * some, is a set of one: that note.
     */
    fun of(
        task: String,
        candidates: List<FrameCandidates.Candidate>,
        isAloneSet: Boolean = true
    ): List<List<FrameCandidates.Candidate>> =
        listOfNotNull(fitOf(task, candidates, isAloneSet)?.takeIf { !isAlikeAlone(it) }?.notes)

    /**
     * The one note whose name the task writes only alike: "my recipe note" for Recipes, but "plan" for "planta" too. No
     * set, as whether it is the one meant is for the model to say; picked, the task's words settle it as well.
     */
    fun alikeOf(
        task: String,
        candidates: List<FrameCandidates.Candidate>,
        isAloneSet: Boolean = true
    ): FrameCandidates.Candidate? = fitOf(task, candidates, isAloneSet)
        ?.takeIf { isAlikeAlone(it) }
        ?.notes
        ?.single()

    // The notes whose names write every one of the words of the task that any name writes.
    private class Fit(val notes: List<FrameCandidates.Candidate>, val words: List<String>)

    private fun isAlikeAlone(fit: Fit): Boolean {
        val alone = fit.notes.singleOrNull() ?: return false
        return fit.words.any { !writes(alone, it) }
    }

    private fun fitOf(
        task: String,
        candidates: List<FrameCandidates.Candidate>,
        isAloneSet: Boolean
    ): Fit? {
        // A name the task writes names its set alone: in "Chris's note", note is a word of Meeting Notes too, and
        // asked of every note the two Chris would be no set.
        val names = namedOf(FrameWords.namesOf(task), candidates, ::writes)
        val isNamed = if (names.isEmpty()) ::writesAlike else ::writes
        val named = names.ifEmpty { namedOf(FrameWords.of(task), candidates, isNamed) }

        val holding = candidates.filter { candidate ->
            named.any { isNamed(candidate, it) }
        }

        val full = holding.filter { candidate ->
            named.all { isNamed(candidate, it) }
        }

        // One name writing them all among others writing some is that note, as its name settles a set; so is the one
        // note whose name writes the task's words, alone: "the retreat" is Blue Mountains Retreat, not the Bookings
        // the model picked. Not a person's name: many notes are about her, as "Dr. Abernathy's letter" is in the
        // recommendation letters, not Ruth Abernathy.
        val isSet = holding.size >= 2 || (isAloneSet && names.isEmpty())

        return if (isSet && full.isNotEmpty()) Fit(full, named) else null
    }

    /**
     * The one note of [group] whose name has a word the others' names do not and the task writes ("Laura Castro's
     * email", "the work budget" for Work/Budget 2026), else the one whose whole name the task writes ("Declan Moran"
     * beside "Transcript - Declan Moran"); null when the names tell none apart.
     */
    fun settledOf(
        task: String,
        group: List<FrameCandidates.Candidate>
    ): FrameCandidates.Candidate? {
        // A number of a name is a word of it too: "sprint 47";
        // and one of three letters: "my lab budget" is Lab/Budget.
        val words = FrameWords.of(text = task) +
            FrameWords.numbersOf(task) +
            FrameWords.shortOf(task)

        val named = group.filter { candidate ->
            val others = group
                .filter { it != candidate }
                .flatMap { titleOf(it) }
                .toSet()

            // A word of another's name in another form is no word of its own: "Renovación de lotes" beside "Lote El
            // Higuerón" is not settled for "el lote".
            val ownWords = titleOf(candidate = candidate).filterNot { FrameWords.holds(others, it) }

            ownWords.any { it in words }
        }

        // A note named by the task's words alone is the thing; the others are about it: "pon Jaén 9 como reservado"
        // is Pisos/Jaén 9, not Visitas/Visitas Jaén 9.
        val whole = group.filter { candidate ->
            val own = wholeNameOf(candidate)

            own.isNotEmpty() && own.all { it in words }
        }

        return named.singleOrNull() ?: whole.singleOrNull()
    }

    /**
     * The notes of [group] another of it is a rival of: two things of one kind, which a vault keeps in one folder or
     * gives one name. A meeting with Marco and the person Marco are no rivals, also side by side at the vault's root,
     * where no folder tells the kinds apart: there a note whose name writes another's whole and more is about it.
     */
    fun rivalsOf(group: List<FrameCandidates.Candidate>): List<FrameCandidates.Candidate> {
        val about = group.filter { one -> one.path.folder.isRoot && group.any { isAbout(one, it) } }.toSet()

        return group.filter { one ->
            group.any { other ->
                val isBeside =
                    one.path.folder == other.path.folder &&
                        one !in about &&
                        other !in about

                other != one && (isBeside || FrameWords.isNamesake(one.path, other.path))
            }
        }
    }

    // Whether the name of [one] writes the whole name of [other] and more: "2026-10-28 Marco Brandt" is about
    // "Marco Brandt".
    private fun isAbout(one: FrameCandidates.Candidate, other: FrameCandidates.Candidate): Boolean {
        val named = wholeNameOf(other)
        val own = wholeNameOf(one)
        return named.isNotEmpty() && own.size > named.size && own.containsAll(named)
    }

    // The words and numbers of a note's name.
    private fun wholeNameOf(candidate: FrameCandidates.Candidate): Set<String> {
        val name = candidate.path.nameWithoutExtension
        return FrameWords.of(text = name) + FrameWords.numbersOf(name)
    }

    // The [words] a name of [candidates] writes, by [isNamed].
    private fun namedOf(
        words: Set<String>,
        candidates: List<FrameCandidates.Candidate>,
        isNamed: (FrameCandidates.Candidate, String) -> Boolean
    ): List<String> = words.filter { word ->
        word.any { it.isLetter() } && candidates.any { isNamed(it, word) }
    }

    private fun writes(candidate: FrameCandidates.Candidate, word: String): Boolean = word in nameOf(candidate)

    private fun writesAlike(candidate: FrameCandidates.Candidate, word: String): Boolean =
        FrameWords.holds(nameOf(candidate), word)

    // The words of a note's name: what a set is made by. A folder's words would make "the books budget" a set of
    // every note in Books.
    private fun nameOf(candidate: FrameCandidates.Candidate): Set<String> {
        val name = candidate.path.nameWithoutExtension
        return FrameWords.of(text = name) + FrameWords.initialsOf(name)
    }

    // The words and numbers of a note's path: its name and its folders, which tell Home/Budget from Work/Budget, those
    // of three letters too, as the app makes folders in lowercase: "lab". In a title such a word is "and" or "the".
    private fun titleOf(candidate: FrameCandidates.Candidate): Set<String> {
        val title = candidate.path.bare()

        return FrameWords.of(text = title) +
            FrameWords.numbersOf(title) +
            FrameWords.shortOf(candidate.path.folder.value) +
            FrameWords.of(candidate.title)
    }
}
