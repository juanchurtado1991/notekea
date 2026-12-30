package app.notekea.templates.presentation

import app.notekea.core.notes.domain.RelativePath

sealed interface TemplatePickerEffect {
    data class TemplateChosen(val template: RelativePath, val target: TemplateTarget) : TemplatePickerEffect

    data object Dismissed : TemplatePickerEffect
}
