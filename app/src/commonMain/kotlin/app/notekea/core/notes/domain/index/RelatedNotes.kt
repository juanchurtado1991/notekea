package app.notekea.core.notes.domain.index

import app.notekea.core.notes.domain.RelativePath

data class RelatedNotes(val related: List<RelatedNote>, val linked: List<RelativePath>)
