package app.notekea.feature.chat.domain.tools.change

import app.notekea.feature.chat.domain.actions.PlannedStep

internal data class StepPlace(val section: String?, val corrects: PlannedStep? = null)
