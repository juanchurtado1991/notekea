package app.notekea.core.notes.domain.links

import app.notekea.core.notes.domain.RelativePath

/** The [rewrites] a rename asks for, and the notes [unread]: there, but whose links nobody could look at. */
data class LinkUpdatePlan(
    val rewrites: List<NoteRewrite>,
    val unread: List<RelativePath>
)
