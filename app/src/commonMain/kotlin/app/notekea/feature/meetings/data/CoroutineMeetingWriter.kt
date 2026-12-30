package app.notekea.feature.meetings.data

import app.notekea.core.common.AppDispatchers
import app.notekea.feature.meetings.domain.Meeting
import app.notekea.feature.meetings.domain.MeetingWords
import app.notekea.feature.meetings.domain.MeetingWriter
import app.notekea.feature.meetings.domain.WriteMeetingUseCase
import app.notekea.feature.meetings.domain.WritingStep
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class CoroutineMeetingWriter(
    private val writeMeeting: WriteMeetingUseCase,
    dispatchers: AppDispatchers
) : MeetingWriter {
    private val scope = CoroutineScope(SupervisorJob() + dispatchers.io)
    private val current = MutableStateFlow(emptyMap<String, WritingStep>())
    private val turn = Mutex()
    private val jobs = mutableMapOf<String, Job>()

    override val steps: StateFlow<Map<String, WritingStep>> = current.asStateFlow()

    override fun write(meeting: Meeting, words: MeetingWords) {
        if (jobs[meeting.id]?.isActive == true) return
        current.update { it + (meeting.id to WritingStep.Writing(0, 0)) }

        jobs[meeting.id] = scope.launch {
            turn.withLock {
                writeMeeting(meeting, words).collect { step ->
                    currentCoroutineContext().ensureActive()
                    current.update { it + (meeting.id to step) }
                }
            }
        }
    }

    override fun cancel(id: String) {
        jobs.remove(id)?.cancel()
        current.update { it - id }
    }

    fun close() = scope.cancel()
}
