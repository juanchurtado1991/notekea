package app.notekea.feature.meetings.domain

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.notes.domain.files.NoteFileOperations
import app.notekea.core.notes.domain.files.createUnderFreeName
import app.notekea.core.notes.domain.text.createFilled
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged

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
            when (val said = saidIn(meeting.id, ::send)) {
                is Outcome.Failure -> WritingStep.Failed(said.error)
                is Outcome.Success -> noteOf(meeting, words, said.value)
            }
        )
    }.distinctUntilChanged()

    private suspend fun saidIn(
        id: String,
        send: suspend (WritingStep) -> Unit
    ): Outcome<List<TurnWords>, MeetingError> {
        val energies = when (val found = store.energies(id)) {
            is Outcome.Failure -> return found
            is Outcome.Success -> found.value
        }

        val read = mutableListOf<TurnWords>()
        var progress = WritingProgress(energies)

        val onStep: suspend ((WritingProgress) -> WritingProgress) -> Unit = { next ->
            progress = next(progress)
            send(progress.step)
        }

        for (voice in READING_ORDER.filter { it in energies }) {
            val turns = planTurns(energies, voice, read.filter { it.text.isEmpty() }.map { it.turn })
            val outcome = read(id, turns, onStep, read)
            if (outcome is Outcome.Failure) return outcome

            val ofVoice = read.filter { it.turn.voice == voice }

            when (val heard = hearAgain(id, energies.getValue(voice), ofVoice, onStep)) {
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
    private suspend fun read(
        id: String,
        turns: List<SpeechTurn>,
        onStep: suspend ((WritingProgress) -> WritingProgress) -> Unit,
        read: MutableList<TurnWords>
    ): Outcome<Unit, MeetingError> {
        if (turns.isEmpty()) return Outcome.Success(Unit)

        return speechReader.read(
            turns.size,
            { store.soundOf(id, turns[it]) },
            { onStep(WritingProgress::waiting) }
        ) { index, text ->
            read += TurnWords(turns[index], if (SaidAgain.lettersOf(text).isEmpty()) "" else text.trim())
            onStep { it.heard(turns[index]) }
        }
    }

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
