package app.notekea.core.presentation.platform

import org.jetbrains.compose.resources.ResourceEnvironment
import org.jetbrains.compose.resources.getSystemResourceEnvironment

// Android is built for the previews alone, which are in the system's language.
internal actual fun resourcesOf(tag: String): ResourceEnvironment = getSystemResourceEnvironment()
