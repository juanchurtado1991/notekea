package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.presentation.model.ChatEntry

/**
 * An answer kept as a note, word for word: its text, and the notes its citations name as links, so "[1]" still leads
 * somewhere ("ok save that" saved nothing, the held-out suite of 2026-12-10).
 */
internal object SavedAnswer {
    /** [request] with [entry]'s answer under it, the lines a new note is made of (`PastedText`). */
    fun requestOf(request: String, entry: ChatEntry): String {
        val sources = entry
            .sources
            .distinctBy { it.number }
            .joinToString(separator = "\n") { "[${it.number}] [[${it.note.nameWithoutExtension}]]" }

        val cited = if (sources.isEmpty()) "" else "\n\n$sources"
        return "$request\n${entry.answer.trim()}$cited"
    }
}
