package app.notekea.feature.meetings.data.macos

/** The numbers macOS names its sound properties with, which are four letters. */
internal object MacCode {
    fun of(letters: String): Int = letters.fold(0) { code, letter -> code shl Byte.SIZE_BITS or letter.code }
}
