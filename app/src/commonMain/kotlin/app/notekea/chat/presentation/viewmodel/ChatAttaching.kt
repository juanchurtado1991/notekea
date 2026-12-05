package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.context.AttachedFile
import app.notekea.chat.presentation.model.AttachProblem
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.core.documents.domain.DocumentFormat
import app.notekea.core.documents.domain.DocumentReader
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job

/**
 * A file dropped on the chat: read with the documents' reader into a card above the field, its text carried by the
 * next message only ([onAsk] for one of its actions); a chat reopened later keeps the message, not the file's text.
 */
internal class ChatAttaching(
    private val host: ChatHost,
    private val onAsk: (request: String) -> Unit,
    private val documentReader: DocumentReader?
) {
    private var reading: Job? = null

    fun on(intent: ChatIntent.AttachIntent) {
        when (intent) {
            is ChatIntent.OnFilesDrop -> {
                drop(paths = intent.paths)
            }

            is ChatIntent.OnDropOver -> {
                host.reduce { it.copy(isDropping = intent.isOver) }
            }

            ChatIntent.OnAttachedRemove -> {
                taken()
            }

            is ChatIntent.OnAttachedAsk -> {
                if (host.state.value.attached != null) onAsk(intent.request)
            }
        }
    }

    /** The file is done with: sent with a message, or taken off; a read still under way stops. */
    fun taken() {
        reading?.cancel()
        host.reduce { it.copy(attached = null, attachProblem = null, isReading = false) }
    }

    // A new drop takes the place of the last, even of one still being read.
    private fun drop(paths: List<String>) {
        val reader = documentReader ?: return
        taken()
        host.reduce { it.copy(isDropping = false, isReading = true) }
        reading = host.launch { take(paths = paths, reader = reader) }
    }

    // The first file of a kind Notekea reads, read whole from its own folder; only one goes with a message, and the
    // others are neither said nor tried, even when it fails.
    private suspend fun take(paths: List<String>, reader: DocumentReader) {
        val files = paths
            .map { RelativePath(value = it.replace(oldValue = "\\", newValue = "/")) }
            .filter { path ->
                formatOf(path = path) != null
            }

        val file = files.firstOrNull() ?: return unsupported()
        val folder = file.value.dropLast(n = file.name.length)
        val name = RelativePath(value = file.name)
        val format = formatOf(path = file)

        val attached = when (val read = readOrNull { reader.read(folder, name, format) }) {
            is Outcome.Success -> AttachedFile.of(name = file.name, read = read.value.text)
            is Outcome.Failure, null -> null
        }

        val problem = when {
            attached == null -> AttachProblem.UNREADABLE
            files.size > 1 -> AttachProblem.ONE_AT_A_TIME
            else -> null
        }

        host.reduce { it.copy(attached = attached, attachProblem = problem, isReading = false) }
    }

    // A reader that breaks (an Error a parser throws) leaves the file unread, never the chat waiting on it.
    private suspend fun <T> readOrNull(read: suspend () -> T): T? = try {
        read()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (broken: Throwable) {
        null
    }

    private fun unsupported() {
        host.reduce { it.copy(isReading = false, attachProblem = AttachProblem.UNSUPPORTED) }
    }

    // A note dropped from elsewhere is read as the plain text it is.
    private fun formatOf(path: RelativePath): DocumentFormat? =
        DocumentFormat.of(path = path) ?: DocumentFormat.TEXT.takeIf { path.isMarkdown }
}
