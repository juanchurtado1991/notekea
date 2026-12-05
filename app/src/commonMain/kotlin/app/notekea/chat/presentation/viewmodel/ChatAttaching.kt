package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.context.AttachedFile
import app.notekea.chat.presentation.model.AttachProblem
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.core.documents.domain.DocumentFormat
import app.notekea.core.documents.domain.DocumentReader
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath

/**
 * A file dropped on the chat (a PDF, Word, Excel, PowerPoint, a text): read with the documents' reader and shown
 * above the field, its text carried by the next request ([onAsk] for one of its actions). With no reader, as in a
 * test, nothing is taken.
 */
internal class ChatAttaching(
    private val host: ChatHost,
    private val onAsk: (request: String) -> Unit,
    private val documentReader: DocumentReader?
) {
    fun on(intent: ChatIntent.AttachIntent) {
        when (intent) {
            is ChatIntent.OnFilesDrop -> {
                host.reduce { it.copy(isDropping = false) }
                host.launch { take(paths = intent.paths) }
            }

            is ChatIntent.OnDropOver -> {
                host.reduce { it.copy(isDropping = intent.isOver) }
            }

            ChatIntent.OnAttachedRemove -> {
                host.reduce { it.copy(attached = null, attachProblem = null) }
            }

            is ChatIntent.OnAttachedAsk -> {
                if (host.state.value.attached != null) onAsk(intent.request)
            }
        }
    }

    // The first file of a kind Notekea reads, read whole; its folder stands for the vault the reader reads from.
    private suspend fun take(paths: List<String>) {
        val reader = documentReader ?: return

        val file = paths
            .map { RelativePath(value = it.replace(oldValue = "\\", newValue = "/")) }
            .firstOrNull { path ->
                formatOf(path = path) != null
            }
            ?: return host.reduce { it.copy(attachProblem = AttachProblem.UNSUPPORTED) }

        val folder = file.value.substringBeforeLast(delimiter = '/', missingDelimiterValue = "")
        val name = RelativePath(value = file.name)

        val format = formatOf(path = file)
        val read = reader.read(vaultPath = folder, path = name, format = format)

        val attached = when (read) {
            is Outcome.Success -> AttachedFile.of(name = file.name, read = read.value.text)
            is Outcome.Failure -> null
        }

        host.reduce {
            it.copy(
                attached = attached,
                attachProblem = if (attached == null) AttachProblem.UNREADABLE else null
            )
        }
    }

    // A note dropped from elsewhere is read as the plain text it is.
    private fun formatOf(path: RelativePath): DocumentFormat? =
        DocumentFormat.of(path = path) ?: DocumentFormat.TEXT.takeIf { path.isMarkdown }
}
