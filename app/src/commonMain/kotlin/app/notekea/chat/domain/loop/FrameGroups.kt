package app.notekea.chat.domain.loop

/**
 * The set of shown notes a task's words fit alike (`docs/agent-frame.md`): those whose names, not folders, write
 * every word of the task any shown name writes (two Budget 2026, two Lauras). Found by the vault's own names, never a
 * list of words; a set the names tell apart is settled by them ([settledOf]), the model is asked of the rest.
 */
internal object FrameGroups {
    /**
     * The one set, or none. Notes sharing one word of several the names write are no set: "the food in the Azores"
     * was open between Food bank shifts and Vocabulary - Food while it meant the Azores trip (the frame alone,
     * 2026-11-18). One name writing them all, among others writing some, is a set of one: that note.
     */
    fun of(
        task: String,
        candidates: List<FrameCandidates.Candidate>,
        isAloneSet: Boolean = true
    ): List<List<FrameCandidates.Candidate>> {
        // A name the task writes names its set alone: in "Chris's note", note is a word of Meeting Notes too, and
        // asked of every note the two Chris were no set (the 12B's blind pool, seed 10, 2026-11-28).
        val names = namedOf(FrameWords.namesOf(text = task), candidates)
        val named = names.ifEmpty { namedOf(FrameWords.of(text = task), candidates) }

        val holding = candidates.filter { candidate ->
            named.any { isNamed(candidate, it) }
        }

        val full = holding.filter { candidate ->
            named.all { isNamed(candidate, it) }
        }

        // One name writing them all among others writing some is that note, as its name settles a set; so is the one
        // note whose name writes the task's words, alone: "the retreat" is Blue Mountains Retreat, not the Bookings
        // the model picked. Not a person's name: many notes are about her, as "Dr. Abernathy's letter" is in the
        // recommendation letters, not Ruth Abernathy (the 12B's blind pool, seed 10, 2026-11-28).
        val isSet = holding.size >= 2 || (isAloneSet && names.isEmpty())

        return listOf(full).filter {
            isSet && it.size in 1..MOST
        }
    }

    /**
     * The one note of [group] whose name has a word the others' names do not and the task writes ("Laura Castro's
     * email", "the work budget" for Work/Budget 2026), else the one whose whole name the task writes ("Declan Moran"
     * beside "Transcript - Declan Moran"); null when the names leave it to what the notes say.
     */
    fun settledOf(
        task: String,
        group: List<FrameCandidates.Candidate>
    ): FrameCandidates.Candidate? {
        // A number of a name is a word of it too: "ADR-015", "sprint 47", "chapter 2" (the frame alone, 2026-11-18);
        // and one of three letters: "my lab budget" is Lab/Budget.
        val words = FrameWords.of(text = task) +
            FrameWords.numbersOf(text = task) +
            FrameWords.shortOf(text = task)

        val named = group.filter { candidate ->
            val others = group
                .filter {
                    it != candidate
                }
                .flatMap { titleOf(candidate = it) }
                .toSet()

            (titleOf(candidate = candidate) - others).any { own ->
                words.any {
                    FrameWords.isSame(
                        one = it,
                        other = own
                    )
                }
            }
        }

        // A note named by the task's words alone is the thing; the others are about it (the frame alone, 2026-11-18:
        // "pon Jaén 9 como reservado" was open between Pisos/Jaén 9 and Visitas/Visitas Jaén 9).
        val whole = group.filter { candidate ->
            val name = candidate.path.nameWithoutExtension
            val own = FrameWords.of(text = name) + FrameWords.numbersOf(text = name)

            own.isNotEmpty() && own.all { word ->
                words.any {
                    FrameWords.isSame(
                        one = it,
                        other = word
                    )
                }
            }
        }

        return named.singleOrNull() ?: whole.singleOrNull()
    }

    /**
     * The one note of [group] that writes every word of a full name [task] writes ("Isabella Cruz … the gradebook"),
     * when no other does. Two words with capitals, not one: "the March trip" told two Toms apart wrongly (2026-11-18).
     */
    fun fullNamedOf(
        task: String,
        group: List<FrameCandidates.Candidate>
    ): FrameCandidates.Candidate? = FrameWords
        .fullNamesOf(text = task)
        .firstNotNullOfOrNull { name ->
            group
                .filter { candidate ->
                    name.all {
                        writes(
                            candidate = candidate,
                            word = it
                        )
                    }
                }
                .singleOrNull()
        }

    /**
     * Whether a word of [task] none of [group] writes is written by another of [candidates]: the set its name makes is
     * not what the task is about. "diésel en octubre" made a set of Entregas/Octubre and Pagos/Octubre, while the
     * fuel log writes diésel (the 12B's blind pool, seed 10, 2026-11-28).
     */
    fun isElsewhere(
        task: String,
        group: List<FrameCandidates.Candidate>,
        candidates: List<FrameCandidates.Candidate>
    ): Boolean {
        val others = candidates.filter {
            it !in group
        }

        // A word a note's name writes is no such word: "note" in "Chris's note" is one of Meeting Notes, and
        // dropped the set of the two Chris.
        val named = candidates.flatMap { titleOf(candidate = it) }

        return FrameWords.of(text = task).any { word ->
            val isInGroup = group.any {
                writes(
                    candidate = it,
                    word = word
                )
            }

            val isName = named.any {
                FrameWords.isSame(
                    one = it,
                    other = word
                )
            }

            !isInGroup &&
                !isName &&
                others.any {
                    writes(
                        candidate = it,
                        word = word
                    )
                }
        }
    }

    // Whether [candidate] writes [word], in its text or its path.
    private fun writes(
        candidate: FrameCandidates.Candidate,
        word: String
    ): Boolean = wordsOf(candidate = candidate).any {
        FrameWords.isSame(
            one = it,
            other = word
        )
    }

    /**
     * The notes of [group] that write a word of [task] no other note of the group writes (`docs/loop-goal-plan.md`,
     * step 2.2): "Tomás from the chess club" for the Tomás whose note says chess. One is the note meant, none says
     * nothing tells them apart, several leave it to the model.
     */
    fun toldOf(
        task: String,
        which: String,
        group: List<FrameCandidates.Candidate>
    ): List<FrameCandidates.Candidate> {
        // What the task quotes is what it writes, not what it is about: "add 'get a first-aid certificate' to my
        // 2027 goals" was told apart by the Goals 2027 that writes certificate (the loop, 2026-11-18).
        val unquoted = task.replace(
            regex = QUOTED,
            replacement = " "
        )

        // A word of three letters [which] writes, what the task says tells it apart, does too: "the jonas with the
        // koi" (the 12B's blind pool, seed 10, 2026-11-28). Not every word of the task: "del" told one of two
        // Presupuesto apart in "sube el arriendo del presupuesto".
        val words = FrameWords.of(text = unquoted) + FrameWords.shortOf(text = which)

        return group.filter { candidate ->
            val others = group
                .filter {
                    it != candidate
                }
                .flatMap { wordsOf(candidate = it) }

            words.any { word ->
                val isOwn = wordsOf(candidate = candidate).any {
                    FrameWords.isSame(
                        one = it,
                        other = word
                    )
                }

                isOwn && others.none {
                    FrameWords.isSame(
                        one = it,
                        other = word
                    )
                }
            }
        }
    }

    /**
     * The notes of another folder that link to one of [owners] alone and whose folder or name writes a word of [words]
     * not of the owners' names: "the jonas design" is the Designs note that links to a Jonas, not the Jonas (the 12B's
     * blind pool, seed 10, 2026-11-29).
     */
    fun ownedOf(
        words: String,
        owners: List<FrameCandidates.Candidate>,
        candidates: List<FrameCandidates.Candidate>
    ): List<FrameCandidates.Candidate> {
        val names = owners.map {
            it
                .path
                .nameWithoutExtension
                .lowercase()
        }

        val named = owners.flatMap { FrameWords.of(text = it.path.nameWithoutExtension) }

        val thing = FrameWords.of(text = words).filterNot { word ->
            named.any {
                FrameWords.isSame(
                    one = it,
                    other = word
                )
            }
        }

        val isNone = names.isEmpty() || thing.isEmpty()
        if (isNone) return emptyList()

        return candidates.filter { candidate ->
            val path = FrameWords.of(text = candidate.path.bare())

            val isThing = thing.any { word ->
                path.any {
                    FrameWords.isSame(
                        one = it,
                        other = word
                    )
                }
            }

            // Of another kind, in no owner's folder: the Field Trip budget is no thing of the trip beside it; and one
            // owner's: Meeting Notes that link to both Chris are neither's (the blind pool, seeds 10 and 12).
            val isOther = owners.none {
                it.path.parent == candidate.path.parent
            }

            val isOwn = names.count {
                it in candidate.links
            } == 1

            isThing &&
                isOther &&
                isOwn
        }
    }

    /**
     * The notes of [group] another of it is a rival of: two things of one kind, which a vault keeps in one folder or
     * gives one name. A meeting with Marco and the person Marco are no rivals, nor an experiment and a paper.
     */
    fun rivalsOf(group: List<FrameCandidates.Candidate>): List<FrameCandidates.Candidate> =
        group.filter { one ->
            group.any {
                it != one && isRival(one, it)
            }
        }

    private fun isRival(
        one: FrameCandidates.Candidate,
        other: FrameCandidates.Candidate
    ): Boolean {
        val isBeside = one.path.parent == other.path.parent

        return isBeside || one.path.nameWithoutExtension.equals(
            other = other.path.nameWithoutExtension,
            ignoreCase = true
        )
    }

    // The [words] a name of [candidates] writes.
    private fun namedOf(
        words: Set<String>,
        candidates: List<FrameCandidates.Candidate>
    ): List<String> = words.filter { word ->
        word.any { it.isLetter() } && candidates.any { isNamed(it, word) }
    }

    private fun isNamed(
        candidate: FrameCandidates.Candidate,
        word: String
    ): Boolean = nameOf(candidate = candidate).any {
        FrameWords.isSame(
            one = it,
            other = word
        )
    }

    // Every word a note writes, with those of its path.
    private fun wordsOf(candidate: FrameCandidates.Candidate): Set<String> =
        candidate.words + titleOf(candidate)

    // The words of a note's name: what a set is made by. A folder's words made "the books budget" a set of every note
    // in Books (the loop's run of 2026-11-17).
    private fun nameOf(candidate: FrameCandidates.Candidate): Set<String> {
        val name = candidate.path.nameWithoutExtension

        return FrameWords.of(text = name) + FrameWords.initialsOf(text = name)
    }

    // The words and numbers of a note's path: its name and its folders, which tell Home/Budget from Work/Budget.
    private fun titleOf(candidate: FrameCandidates.Candidate): Set<String> {
        val title = candidate
            .path
            .bare()

        return FrameWords.of(text = title) +
            FrameWords.numbersOf(text = title) +
            FrameWords.of(text = candidate.title)
    }

    private const val MOST = 6

    // A quote opens where no letter is before it, so "Laura's" opens none.
    private val QUOTED =
        Regex(pattern = "(?<!\\p{L})'[^']*'(?!\\p{L})|\"[^\"]*\"|‘[^’]*’|“[^”]*”|«[^»]*»")
}
