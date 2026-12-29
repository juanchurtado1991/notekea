package app.notekea.clips.data.browser

import java.io.IOException

/** The browser did not do as it was asked, or is gone. */
internal class DevToolsFailure(message: String) : IOException(message)
