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
        val turns = when (val energies = store.energies(id)) {
            is Outcome.Failure -> return energies
            is Outcome.Success -> planTurns(energies.value)
        }

        if (turns.isEmpty()) return Outcome.Failure(MeetingError.NoSpeech)

        val total = turns.sumOf { it.length }
        val said = mutableListOf<Pair<SpeechTurn, String>>()
        var done = 0

        fun step(isPaused: Boolean) = WritingStep.Writing(
            done / SoundFrames.FRAMES_PER_SECOND,
            total / SoundFrames.FRAMES_PER_SECOND,
            isPaused
        )

        val read = speechReader.read(
            turns.size,
            { store.soundOf(id, turns[it]) },
            { send(step(true)) }
        ) { index, text ->
            if (text.isNotBlank()) said += turns[index] to text.trim()
            done += turns[index].length
            send(step(false))
        }

        return when {
            read is Outcome.Failure -> read
            said.isEmpty() -> Outcome.Failure(MeetingError.NoSpeech)
            else -> Outcome.Success(said)
        }
    }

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
}
