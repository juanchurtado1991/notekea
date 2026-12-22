package app.notekea.chat.presentation.view

import org.jetbrains.compose.resources.StringResource

/** What the attached file's card offers: its [label], and the [request] it asks the chat. */
internal data class AttachedAction(
    val label: StringResource,
    val request: StringResource
)
