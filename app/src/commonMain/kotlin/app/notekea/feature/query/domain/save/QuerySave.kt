package app.notekea.feature.query.domain.save

import app.notekea.core.notes.domain.links.NoteRewrite

sealed interface QuerySave {
    data class Written(val rewrite: NoteRewrite) : QuerySave

    data object AlreadyThere : QuerySave

    data object Failed : QuerySave
}
