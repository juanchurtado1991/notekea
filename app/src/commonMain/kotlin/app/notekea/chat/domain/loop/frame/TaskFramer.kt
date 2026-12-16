package app.notekea.chat.domain.loop.frame

import app.notekea.chat.domain.tool.ModelJson
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.memory.domain.MemoryLine

/**
 * The first step of every turn on notes (`docs/agent-frame.md`). The code finds the sets of notes the task's words
 * fit alike and settles those their names or the memory tell apart; the model marks each of the rest yes or no, and
 * the code counts. Then the same for the entries of an item. Null when nothing is shown or a reply is unread.
 */
class TaskFramer(
    llmEngine: LlmEngine,
    modelJson: ModelJson
) {
    private val asking = FrameQuestions(llmEngine = llmEngine, modelJson = modelJson)

    internal suspend fun frameOf(
        task: String,
        candidates: List<FrameCandidates.Candidate>,
        memory: List<MemoryLine>,
        isChange: Boolean = false,
        today: String? = null
    ): TaskFrame? {
        if (candidates.isEmpty()) return null

        val reply = asking.countOf(task = task, memory = memory) ?: return null

        val (targets, reason) = when (reply.count) {
            FrameCount.ONE -> {
                val asked = reply.copy(isItem = reply.isItem && isChange)

                // Only a change: a question about one note's content, another note open, is no "that note".
                val talked = candidates.filter {
                    it.isTalkedAbout && isChange
                }

                oneOf(task, asked, candidates, talked, memory, today)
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
            targets = targets,
            count = reply.count,
            candidates = candidates.map { it.path },
            words = reply.words,
            which = reply.which,
            reason = reason,
            labels = candidates.associate {
                it.path to FrameCandidates.optionOf(candidate = it)
            }
        )
    }

    // The one note the task means, or the notes it could mean when several fit; then, for an item inside the note,
    // the entries it could be about. With what settled it, or left it open. The stages, in order:
    // 1. the set of notes the task's words fit alike; 2. which of the set it means, by the code or the model's marks;
    // 3. a set left open with rivals in it stays open; 4. else the model picks one note of what is left;
    // 5. a picked note with namesakes is told apart from them; 6. the entries of the one note meant.
    private suspend fun oneOf(
        task: String,
        reply: FrameCountReply,
        candidates: List<FrameCandidates.Candidate>,
        talked: List<FrameCandidates.Candidate>,
        memory: List<MemoryLine>,
        today: String?
    ): Pair<List<FrameTarget>, FrameReason>? {
        val said = saidOf(task = task, reply = reply)

        // A set found by the word for a note alone ("that note" found "Related notes") names no note: the notes the
        // chat is on are asked first (the user suite, 2026-12-08). "La nota de Fernández" still names Fernández.
        val named = groupOf(said.words, said.told, reply, candidates)
        val bare = FrameWords.withoutNoteWord(text = said.told)
        val isNoteWordOnly = talked.isNotEmpty() && groupOf(bare, bare, reply, candidates) == null
        val group = named.takeUnless { isNoteWordOnly }

        val (fits, reason) = group?.let {
            fitsOf(task, said.telling, said.apart, it, memory) ?: return null
        }
            ?: (emptyList<FrameCandidates.Candidate>() to FrameReason.PICK)

        val open = openOf(fits = fits, group = group)

        val rivals = FrameGroups.rivalsOf(group = open)
        if (rivals.isNotEmpty()) return targetsOf(rivals) to reason

        // Words that name no note ("that note") are asked first of the notes the chat is on, which the model may
        // say it is none of: with every note shown, the E4B took Reading list for "tag that note" after Deep Work.
        val isTalkedAsked =
            group == null &&
                fits.size != 1 &&
                talked.isNotEmpty()

        val near = if (isTalkedAsked) asking.pickOf(task, talked, memory, today) else null
        val isAskedOfAll = isTalkedAsked && talked.size == candidates.size

        // Notes of other kinds that share a word are told apart by what the task is about: the model picks one;
        // the same question is not asked twice when every note was talked about.
        val picked = fits.singleOrNull()
            ?: near
            ?: (
                if (isAskedOfAll) {
                    null
                } else {
                    asking.pickOf(task, open.ifEmpty { candidates }, memory, today)
                }
                )
            ?: return emptyList<FrameTarget>() to FrameReason.PICK

        val pickedBy = if (fits.size == 1) reason else FrameReason.PICK
        // A note picked as the one talked about is that note: its namesakes elsewhere are not asked about.
        val namesakes = if (picked == near) emptyList() else namesakesOf(task, picked, candidates)

        val (meant, by) = if (group == null && namesakes.size > 1) {
            val settled = fitsOf(task, said.telling, said.apart, namesakes, memory) ?: return null
            settled.first.ifEmpty { namesakes } to settled.second
        } else {
            listOf(picked) to pickedBy
        }

        val one = meant.singleOrNull() ?: return targetsOf(meant) to by

        // The model's own pick, which neither the task's words, the memory nor its marks settled (not the note talked
        // about, not one told from its namesakes): a guess, whatever settles its entries.
        val isNamesakesSettled = group == null && namesakes.size > 1

        val isGuessed =
            fits.size != 1 &&
                picked != near &&
                !isNamesakesSettled

        return entriesOf(task, reply, one, memory, by, today)?.let { (targets, reason) ->
            targets.map { it.copy(isGuessed = isGuessed) } to reason
        }
    }

    // What the task says of its thing. Its own words make the set, not every word it writes: in "a property budget
    // on the garden plan", budget names the property, not the note. What tells it from another of its kind is no
    // word of its name: "Rita, the one from the book club".
    private fun saidOf(task: String, reply: FrameCountReply): Said {
        val words = reply.words.ifBlank { task }
        val told = "$words ${reply.which}"

        // A thing to add is told apart by the names its request writes, never by what is added, which no note writes
        // yet: "add a task to chase Lars about his unpaid invoice" does not pick the Lars whose note writes invoice.
        // With their capitals, so "Tom from IBM" tells one Tom from another.
        val telling = if (reply.isNew) {
            FrameWords.writtenNamesOf(text = told).joinToString(separator = " ")
        } else {
            told
        }

        val apart = if (reply.isNew) "" else reply.which

        return Said(words = words, told = told, telling = telling, apart = apart)
    }

    // The notes of the set still open: none marked is no answer either, as a model marks every one "no" when it
    // cannot tell them apart, so the set stays open, as when several are marked.
    private fun openOf(
        fits: List<FrameCandidates.Candidate>,
        group: List<FrameCandidates.Candidate>?
    ): List<FrameCandidates.Candidate> = group
        ?.takeIf { fits.size != 1 }
        ?.let {
            fits.ifEmpty { it }
        }
        .orEmpty()

    // The picked note's namesakes the task's words did not find, in another language ("el presupuesto" for two
    // Budget 2026): the same question, which of them the task could mean. So has a note picked that a name the
    // task writes names, in the notes of its kind that name names (a meeting with Marco is no rival of Marco).
    private fun namesakesOf(
        task: String,
        picked: FrameCandidates.Candidate,
        candidates: List<FrameCandidates.Candidate>
    ): List<FrameCandidates.Candidate> {
        val named = namedGroupOf(task, candidates)
            ?.let { FrameGroups.rivalsOf(group = it) }
            ?.takeIf {
                picked in it
            }

        return named ?: candidates.filter {
            it.path.nameWithoutExtension.equals(
                other = picked.path.nameWithoutExtension,
                ignoreCase = true
            )
        }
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
        today: String?
    ): Pair<List<FrameTarget>, FrameReason>? {
        // None marked is the whole note: left open, they make a model ask where no question is needed, as it marks
        // every entry "no" for a question about the note. A change to an item of a note of dated records, though,
        // names none of them: they stay open ("move the pickup to Friday"); an item is only ever a change's.
        val isProperty = isPropertyOf(task = task, meant = meant)

        val isEntries =
            reply.isItem &&
                !isProperty &&
                meant.entries.size > 1

        val entries = if (isEntries) {
            val marked = asking.markedEntriesOf(task, meant, memory) ?: return null
            val name = meant.path.nameWithoutExtension

            // None marked: the code tells the records apart itself, by the task's words and dates, with no rivals.
            val all = meant.entries

            val isSection = isSectionMeant(words = reply.words, meant = meant)

            val open = when {
                marked.isEmpty() && isSection -> emptyList()
                marked.isEmpty() -> EntryRivals.unmarkedOf(task, name, all)
                marked.size == 1 -> EntryRivals.of(task, name, marked.single(), all, meant.headings)
                else -> marked
            }

            ToldEntries.of(task, open, today, marked)
        } else {
            emptyList()
        }

        val target = FrameTarget(note = meant.path, entries = entries)

        return listOf(target) to if (entries.isEmpty()) reason else FrameReason.ENTRY
    }

    // The thing is a section of several entries by its own name, as something is added to it: "los ingredientes de las
    // arepas" asked which ingredient to add eggs to (practice, 2026-12-18).
    private fun isSectionMeant(words: String, meant: FrameCandidates.Candidate): Boolean {
        val said = pluralsOf(text = words)

        // A table's rows are dated records, told apart as such.
        if (meant.entries.any { it.startsWith(prefix = "|") }) return false

        return meant.headings.values.any { heading ->
            pluralsOf(text = heading).any {
                it in said
            }
        }
    }

    // The plural words of [text] without their ending: "ingredients" and "ingredientes" are one.
    private fun pluralsOf(text: String): Set<String> = FrameWords
        .of(text = text)
        .filter { it.endsWith(char = 's') }
        .map { it.removeSuffix(suffix = "s").removeSuffix(suffix = "e") }
        .toSet()

    // A property the note has, named by the task, is a change to the note, none of its entries: "set the status
    // of T-1052" opens none of its tasks. Unless another of its words is written by some entries and not all:
    // "change the date of the dentist appointment" in a note with a date key is its dentist line's; "supplier" of
    // every entry of T-1052 tells none apart.
    private fun isPropertyOf(task: String, meant: FrameCandidates.Candidate): Boolean {
        val said = FrameWords.of(text = task)

        val keys = said.filter { word ->
            meant.properties.any { FrameWords.isSame(one = it, other = word) }
        }

        val isNamed = (said - keys.toSet()).any { word ->
            val writing = meant.entries.count { entry ->
                FrameWords.of(text = entry).any { FrameWords.isSame(one = it, other = word) }
            }

            writing in 1 until meant.entries.size
        }

        return keys.isNotEmpty() && !isNamed
    }

    // The set the task's words for its thing make, else the one what tells it apart makes; none when neither does.
    // Words that make no set leave it to what tells the thing apart: "add a task to give Anna back her ladder" gives
    // the task as its words and Anna as which. A set its words make is dropped when they name another note's thing
    // (the fuel log's diésel). A thing to add is named by what is added ("a task"), which names no note: the one
    // note whose name writes it, Secretary tasks, is no set.
    private fun groupOf(
        words: String,
        told: String,
        reply: FrameCountReply,
        candidates: List<FrameCandidates.Candidate>
    ): List<FrameCandidates.Candidate>? {
        val named = FrameGroups
            .of(
                task = words,
                candidates = candidates,
                isAloneSet = !reply.isNew
            )
            .firstOrNull()

        return if (named == null) {
            FrameGroups.of(task = told, candidates = candidates).firstOrNull()
        } else {
            named.takeUnless {
                FrameGroups.isElsewhere(task = words, group = it, candidates = candidates)
            }
        }
    }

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
                task = names.joinToString(separator = " "),
                candidates = candidates,
                isAloneSet = false
            )
            .firstOrNull()
    }

    // Which of a set the task could mean: its own words first ("Laura Castro's email"), then the memory ("Laura" is
    // [[Laura Castro]]), both by the code; only then the model's marks. Null when the marks cannot be read.
    private suspend fun fitsOf(
        task: String,
        words: String,
        which: String,
        group: List<FrameCandidates.Candidate>,
        memory: List<MemoryLine>
    ): Pair<List<FrameCandidates.Candidate>, FrameReason>? {
        FrameSettlers.settledOf(task, group, memory)?.let { (note, reason) ->
            return listOf(note) to reason
        }

        // Then the words only one note writes, by the code; none is nothing to tell them apart by. Only when
        // several notes write words of their own is the model asked: with nothing to tell two Lauras apart, a model
        // still marks one "yes". Only the task's words for its thing tell them apart: "call him about the March
        // trip" tells one of two Toms by a note that writes March.
        val told = FrameGroups.toldOf(words, which, group)
        if (told.size < 2) return told.ifEmpty { group } to FrameReason.WORDS

        return asking.markedNotesOf(task, told, memory)?.let {
            it to FrameReason.MARKS
        }
    }

    private fun targetsOf(group: List<FrameCandidates.Candidate>): List<FrameTarget> =
        group.map { FrameTarget(note = it.path) }

    // What a task says of its thing: the [words] that make its set, what [told] it apart, what [telling] settles it
    // by (for a thing to add, only the names it writes) and what tells it [apart] for the model's marks.
    private class Said(
        val words: String,
        val told: String,
        val telling: String,
        val apart: String
    )
}
