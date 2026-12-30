package app.notekea.feature.meetings.domain

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.notes.domain.files.NoteFileOperations
import app.notekea.core.notes.domain.files.createUnderFreeName
import app.notekea.core.notes.domain.text.createFilled
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow

/** Writes what was said in a meeting as a note of its vault. The sound stays, whatever happens. */
class WriteMeetingUseCase(
    private val store: MeetingStore,
    private val planTurns: PlanTurnsUseCase,
    private val speechReader: SpeechReader,
    private val noteFileOperations: NoteFileOperations,
    private val noteContentStore: NoteContentStore
) {
    operator fun invoke(meeting: Meeting, words: MeetingWords): Flow<WritingStep> = channelFlow {
        send(WritingStep.Writing(0, 0))

        send(
            when (val said = saidIn(meeting.id)) {
                is Outcome.Failure -> WritingStep.Failed(said.error)
                is Outcome.Success -> noteOf(meeting, words, said.value)
            }
        )
    }

    private suspend fun ProducerScope<WritingStep>.saidIn(
        id: String
    ): Outcome<List<Pair<SpeechTurn, String>>, MeetingError> {
        val energies = when (val found = store.energies(id)) {
            is Outcome.Failure -> return found
            is Outcome.Success -> found.value
        }

        val read = mutableListOf<Pair<SpeechTurn, String>>()
        val voices = READING_ORDER.filter { it in energies }

        voices.forEachIndexed { index, voice ->
            val turns = planTurns(energies, voice, read.filter { it.second.isEmpty() }.map { it.first })
            val after = voices.drop(index + 1).flatMap { planTurns(energies, it) }
            val total = lengthOf(read.map { it.first } + turns + after)
            val outcome = read(id, turns, total, read)
            if (outcome is Outcome.Failure) return outcome
        }

        val said = read.filter { it.second.isNotEmpty() }.sortedBy { it.first.frames.first }
        return if (said.isEmpty()) Outcome.Failure(MeetingError.NoSpeech) else Outcome.Success(said)
    }

    /** Adds to [read] what is said in each of [turns]. */
    private suspend fun ProducerScope<WritingStep>.read(
        id: String,
        turns: List<SpeechTurn>,
        total: Int,
        read: MutableList<Pair<SpeechTurn, String>>
    ): Outcome<Unit, MeetingError> {
        if (turns.isEmpty()) return Outcome.Success(Unit)

        fun step(isPaused: Boolean) = WritingStep.Writing(
            lengthOf(read.map { it.first }) / SoundFrames.FRAMES_PER_SECOND,
            total / SoundFrames.FRAMES_PER_SECOND,
            isPaused
        )

        return speechReader.read(
            turns.size,
            { store.soundOf(id, turns[it]) },
            { send(step(true)) }
        ) { index, text ->
            read += turns[index] to text.trim()
            send(step(false))
        }
    }

    private fun lengthOf(turns: List<SpeechTurn>): Int = turns.sumOf { it.length }

    private suspend fun noteOf(
        meeting: Meeting,
        words: MeetingWords,
        said: List<Pair<SpeechTurn, String>>
    ): WritingStep {
        val folder = RelativePath(words.folder)
        noteFileOperations.createFolder(meeting.vaultPath, folder)

        val created = createUnderFreeName(
            noteFileOperations,
            meeting.vaultPath,
            folder,
            words.title,
            RelativePath.MARKDOWN_EXTENSION
        ) { path ->
            createFilled(noteFileOperations, noteContentStore, meeting.vaultPath, path, MeetingText.of(said, words))
        }

        val note = created.valueOrNull() ?: return WritingStep.Failed(MeetingError.NoteNotWritten)
        store.saveNote(meeting.id, note)
        return WritingStep.Done(note)
    }

    private companion object {
        // The microphone hears the room too: once it is read, its noise is known and does not cut what the others say.
        val READING_ORDER = listOf(MeetingVoice.YOU, MeetingVoice.OTHERS)
    }
}
