package app.notekea.feature.templates.presentation

import app.notekea.core.common.files.RelativePath

sealed interface TemplatePickerEffect {
    data class TemplateChosen(val template: RelativePath, val target: TemplateTarget) : TemplatePickerEffect

    data object Dismissed : TemplatePickerEffect
}
