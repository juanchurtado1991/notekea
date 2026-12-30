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
    private val hearAgain: HearAgainUseCase,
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
    ): Outcome<List<TurnWords>, MeetingError> {
        val energies = when (val found = store.energies(id)) {
            is Outcome.Failure -> return found
            is Outcome.Success -> found.value
        }

        val read = mutableListOf<TurnWords>()
        val voices = READING_ORDER.filter { it in energies }

        voices.forEachIndexed { index, voice ->
            val turns = planTurns(energies, voice, read.filter { it.text.isEmpty() }.map { it.turn })
            val after = voices.drop(index + 1).flatMap { planTurns(energies, it) }
            val total = lengthOf(read.map { it.turn } + turns + after)
            val outcome = read(id, turns, total, read)
            if (outcome is Outcome.Failure) return outcome

            val ofVoice = read.filter { it.turn.voice == voice }

            when (val heard = hearAgain(id, energies.getValue(voice), ofVoice) { send(stepOf(read, total, it)) }) {
                is Outcome.Failure -> {
                    return heard
                }

                is Outcome.Success -> {
                    read -= ofVoice.toSet()
                    read += heard.value
                }
            }
        }

        val said = read.filter { it.text.isNotEmpty() || it.isDoubtful }.sortedBy { it.turn.frames.first }
        return if (said.isEmpty()) Outcome.Failure(MeetingError.NoSpeech) else Outcome.Success(said)
    }

    /** Adds to [read] what is said in each of [turns]. */
    private suspend fun ProducerScope<WritingStep>.read(
        id: String,
        turns: List<SpeechTurn>,
        total: Int,
        read: MutableList<TurnWords>
    ): Outcome<Unit, MeetingError> {
        if (turns.isEmpty()) return Outcome.Success(Unit)

        return speechReader.read(
            turns.size,
            { store.soundOf(id, turns[it]) },
            { send(stepOf(read, total, true)) }
        ) { index, text ->
            read += TurnWords(turns[index], if (SaidAgain.lettersOf(text).isEmpty()) "" else text.trim())
            send(stepOf(read, total, false))
        }
    }

    private fun stepOf(read: List<TurnWords>, total: Int, isPaused: Boolean) = WritingStep.Writing(
        lengthOf(read.map { it.turn }) / SoundFrames.FRAMES_PER_SECOND,
        total / SoundFrames.FRAMES_PER_SECOND,
        isPaused
    )

    private fun lengthOf(turns: List<SpeechTurn>): Int = turns.sumOf { it.length }

    private suspend fun noteOf(
        meeting: Meeting,
        words: MeetingWords,
        said: List<TurnWords>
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
