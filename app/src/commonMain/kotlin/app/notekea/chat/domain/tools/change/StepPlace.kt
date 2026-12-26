package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.PlannedStep

/**
 * The line of a note a change is of, found by its tool: under [section] when the note writes it elsewhere too, in the
 * place of the change it [corrects]; none when no earlier change is of that line, however alike they read.
 */
internal data class StepPlace(val section: String?, val corrects: PlannedStep? = null)
