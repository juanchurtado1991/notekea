package app.notekea.core.notes.domain.attachments

object YouTubeLinks {
    const val ID_PATTERN = "[A-Za-z0-9_-]{11}"

    private val ADDRESS = Regex(
        "^https?://(?:www\\.|m\\.|music\\.)?(youtube\\.com|youtube-nocookie\\.com|youtu\\.be)/(.*)$",
        RegexOption.IGNORE_CASE
    )
    private val WATCH = Regex("^watch\\?(?:.*&)?v=($ID_PATTERN)(?:[&#].*)?$")
    private val PATH = Regex("^(?:shorts|embed|live|v)/($ID_PATTERN)(?:[?&#/].*)?$")

    // Only youtu.be names a video by id alone; youtube.com/<eleven letters> is a channel or page.
    private val SHORT_PATH = Regex("^($ID_PATTERN)(?:[?&#/].*)?$")
    private const val SHORT_HOST = "youtu.be"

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
