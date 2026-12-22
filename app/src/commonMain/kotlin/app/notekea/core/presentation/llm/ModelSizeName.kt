package app.notekea.core.presentation.llm

import app.notekea.core.llm.domain.ModelSize
import app.notekea.resources.Res
import app.notekea.resources.models_size_compact
import app.notekea.resources.models_size_large
import app.notekea.resources.models_size_largest
import app.notekea.resources.models_size_standard
import org.jetbrains.compose.resources.StringResource

/** The size's name, as Settings and the chat show it ("Compact"). */
val ModelSize.nameResource: StringResource
    get() = when (this) {
        ModelSize.COMPACT -> Res.string.models_size_compact
        ModelSize.STANDARD -> Res.string.models_size_standard
        ModelSize.LARGE -> Res.string.models_size_large
        ModelSize.LARGEST -> Res.string.models_size_largest
    }
