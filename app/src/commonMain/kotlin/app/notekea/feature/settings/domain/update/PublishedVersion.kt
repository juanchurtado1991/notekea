package app.notekea.feature.settings.domain.update

data class PublishedVersion(val major: Int, val minor: Int, val patch: Int) : Comparable<PublishedVersion> {
    override fun compareTo(other: PublishedVersion): Int = ORDER.compare(this, other)

    override fun toString(): String = "$major.$minor.$patch"

    companion object {
        private val ORDER = compareBy(PublishedVersion::major, PublishedVersion::minor, PublishedVersion::patch)
        private val WRITTEN = Regex("""v?(\d{1,9})\.(\d{1,9})\.(\d{1,9})""")

        /** Null for what is no published version: a candidate (`m5-rc1`) or a development build. */
        fun of(
            text: String
        ): PublishedVersion? = WRITTEN.matchEntire(text)?.destructured?.let { (major, minor, patch) ->
            PublishedVersion(major.toInt(), minor.toInt(), patch.toInt())
        }
    }
}
