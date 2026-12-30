package app.notekea.core.presentation.platform

import app.notekea.core.platform.domain.OperatingSystem
import app.notekea.core.platform.domain.PlatformConventions

private const val HOME_SYMBOL = "~"
private const val UNIX_SEPARATOR = "/"

fun displayPath(path: String, platformConventions: PlatformConventions): String {
    val home = platformConventions.homeDirectory.removeSuffix(UNIX_SEPARATOR)

    val usesHomeSymbol = platformConventions.operatingSystem != OperatingSystem.WINDOWS && home.isNotEmpty()

    return when {
        !usesHomeSymbol -> {
            path
        }

        path == home -> {
            HOME_SYMBOL
        }

        path.startsWith(home + UNIX_SEPARATOR) -> {
            HOME_SYMBOL +
                path.removePrefix(home)
        }

        else -> {
            path
        }
    }
}
