package app.notekea.feature.sync.domain

import app.notekea.core.common.files.RelativePath

data class UnfinishedSync(val changedHere: List<RelativePath>)
