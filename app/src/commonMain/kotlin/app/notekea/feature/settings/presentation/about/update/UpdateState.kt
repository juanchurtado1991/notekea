package app.notekea.feature.settings.presentation.about.update

import app.notekea.feature.settings.domain.update.UpdateCheck
import app.notekea.feature.settings.domain.update.UpdateError

data class UpdateState(
    val isChecking: Boolean = false,
    val check: UpdateCheck? = null,
    val error: UpdateError? = null
)
