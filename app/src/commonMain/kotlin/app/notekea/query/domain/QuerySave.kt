package app.notekea.query.domain

import app.notekea.core.notes.domain.links.NoteRewrite

sealed interface QuerySave {
    data class Written(val rewrite: NoteRewrite) : QuerySave

    data object AlreadyThere : QuerySave

    data object Failed : QuerySave
}
