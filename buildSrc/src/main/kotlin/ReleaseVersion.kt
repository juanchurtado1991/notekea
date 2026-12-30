/** What a tag says of a version: `v1.2.3` is a release, `m5-rc1` a candidate tried before the first one. */
data class ReleaseVersion(val shown: String, private val numbers: List<Int>, private val isCandidate: Boolean) {
    // Installers take plain numbers only, and a candidate's stay under 1.0.0 so the release installs over it. macOS
    // refuses a first number of 0 and replaces the app whatever its number is.
    fun packageNumber(isMac: Boolean): String =
        if (isMac && isCandidate) FIRST_RELEASE else numbers.joinToString(NUMBER_SEPARATOR)

    companion object {
        const val FIRST_RELEASE = "1.0.0"
        private const val NUMBER_SEPARATOR = "."
        private const val CANDIDATE_MAJOR = 0
        private val RELEASE = Regex("""v([1-9]\d*)\.(\d+)\.(\d+)""")
        private val CANDIDATE = Regex("""m(\d+)-rc(\d+)""")

        fun of(tag: String): ReleaseVersion {
            RELEASE.matchEntire(tag)?.let { release ->
                val numbers = release.groupValues.drop(1).map { it.toInt() }
                return ReleaseVersion(numbers.joinToString(NUMBER_SEPARATOR), numbers, isCandidate = false)
            }

            val candidate = requireNotNull(CANDIDATE.matchEntire(tag)) {
                "\"$tag\" is neither a release (v1.0.0 or later) nor a milestone's candidate (m5-rc1)"
            }

            val numbers = listOf(CANDIDATE_MAJOR) + candidate.groupValues.drop(1).map { it.toInt() }
            return ReleaseVersion(tag, numbers, isCandidate = true)
        }
    }
}
