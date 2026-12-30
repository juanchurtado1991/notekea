package app.notekea.feature.chat.presentation.viewmodel

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.documents.domain.DocumentFormat
import app.notekea.core.documents.domain.DocumentReader
import app.notekea.feature.chat.domain.context.AttachedFile
import app.notekea.feature.chat.presentation.model.AttachProblem
import app.notekea.feature.chat.presentation.model.ChatIntent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job

internal class ChatAttaching(
    private val host: ChatHost,
    private val onAsk: (request: String) -> Unit,
    private val documentReader: DocumentReader
) {
    private var reading: Job? = null

    fun on(intent: ChatIntent.AttachIntent) {
        when (intent) {
            is ChatIntent.OnFilesDrop -> {
                drop(intent.paths)
            }

            is ChatIntent.OnDropOver -> {
                host.reduce { it.copy(isDropping = intent.isOver) }
            }

            ChatIntent.OnAttachedRemove -> {
                if (host.state.value.isReading) stopReading() else taken()
            }

            is ChatIntent.OnAttachedAsk -> {
                if (host.state.value.attached != null) onAsk(intent.request)
            }
        }
    }

    fun taken() {
        stopReading()
        host.reduce { it.copy(attached = null) }
    }

    private fun stopReading() {
        reading?.cancel()
        host.reduce { it.copy(attachProblem = null, isReading = false) }
    }

    private fun drop(paths: List<String>) {
        stopReading()
        host.reduce { it.copy(isDropping = false, isReading = true) }
        reading = host.launch { take(paths) }
    }

    private suspend fun take(paths: List<String>) {
        val files = paths
            .map { RelativePath(it.replace("\\", "/")) }
            .filter { path ->
                formatOf(path = path) != null
            }

        val file = files.firstOrNull() ?: return unsupported()
        val folder = file.value.dropLast(file.name.length)
        val name = RelativePath(file.name)
        val format = formatOf(file)

        val attached = when (val read = readOrNull { documentReader.read(folder, name, format) }) {
            is Outcome.Success -> AttachedFile.of(file.name, read.value.text)
            is Outcome.Failure, null -> null
        }

        val problem = when {
            attached == null -> AttachProblem.UNREADABLE
            files.size > 1 -> AttachProblem.ONE_AT_A_TIME
            else -> null
        }

        host.reduce { it.copy(attached = attached ?: it.attached, attachProblem = problem, isReading = false) }
    }

    // A parser may throw an Error; it must not leave the chat waiting.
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

    private fun formatOf(path: RelativePath): DocumentFormat? =
        DocumentFormat.of(path) ?: DocumentFormat.TEXT.takeIf { path.isMarkdown }
}
