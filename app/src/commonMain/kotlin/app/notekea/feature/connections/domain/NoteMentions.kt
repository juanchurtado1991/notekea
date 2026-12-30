package app.notekea.feature.connections.domain

import app.notekea.core.notes.domain.mentions.NoteMention

data class NoteMentions(val linked: List<NoteMention>, val unlinked: List<NoteMention>) {
    companion object {
        val NONE = NoteMentions(emptyList(), emptyList())
    }
}
