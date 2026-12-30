package app.notekea.sync.domain

import app.notekea.core.notes.domain.RelativePath

data class UnfinishedSync(val changedHere: List<RelativePath>)
