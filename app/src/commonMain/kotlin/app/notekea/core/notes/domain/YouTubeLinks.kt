package app.notekea.core.notes.domain

/**
 * A YouTube address in its forms (`watch?v=`, `youtu.be/`, `shorts/`, `embed/`, `live/`, also on `m.` and `music.`).
 */
object YouTubeLinks {
    private val ADDRESS = Regex(
        "^https?://(?:www\\.|m\\.|music\\.)?(youtube\\.com|youtube-nocookie\\.com|youtu\\.be)/(.*)$",
        RegexOption.IGNORE_CASE
    )
    private val WATCH = Regex("^watch\\?(?:.*&)?v=([A-Za-z0-9_-]{11})(?:[&#].*)?$")
    private val PATH = Regex("^(?:shorts|embed|live|v)/([A-Za-z0-9_-]{11})(?:[?&#/].*)?$")

    // Only youtu.be names a video by its id alone: youtube.com/<eleven letters> is a channel or a page.
    private val SHORT_PATH = Regex("^([A-Za-z0-9_-]{11})(?:[?&#/].*)?$")
    private const val SHORT_HOST = "youtu.be"

    /** Null when [url] is not a YouTube video's address. */
    fun idOf(url: String): String? {
        val parts = ADDRESS.matchEntire(url.trim())?.groupValues ?: return null

        val host = parts[1]
        val rest = parts[2]

        val bare = SHORT_PATH.takeIf { host.equals(SHORT_HOST, true) }

        val match = WATCH.matchEntire(rest)
            ?: PATH.matchEntire(rest)
            ?: bare?.matchEntire(rest)

        return match?.groupValues?.get(1)
    }

    fun pageOf(id: String): String = "https://www.youtube.com/watch?v=$id"
}
