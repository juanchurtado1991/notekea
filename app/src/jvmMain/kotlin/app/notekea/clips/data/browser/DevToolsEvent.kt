package app.notekea.clips.data.browser

/** Something the browser tells on its own: its [name], [data], and the [session] of the page it is of, if any. */
internal class DevToolsEvent(
    val name: String,
    val data: DevToolsData,
    val session: String?
)
