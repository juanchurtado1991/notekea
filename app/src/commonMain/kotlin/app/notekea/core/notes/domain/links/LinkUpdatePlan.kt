package app.notekea.core.notes.domain.links

import app.notekea.core.common.files.RelativePath

data class LinkUpdatePlan(val rewrites: List<NoteRewrite>, val unread: List<RelativePath>)
