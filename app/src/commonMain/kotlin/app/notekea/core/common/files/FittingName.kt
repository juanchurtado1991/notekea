package app.notekea.core.common.files

// What every disk takes, in bytes of UTF-8.
private const val MAX_BYTES = 255
private const val CUT = "~"
private const val HEXADECIMAL = 16

/** One name no disk refuses for its length. A stem that is cut ends in what tells it from another one cut alike. */
fun fittingName(stem: String, suffix: String, extension: String): String {
    val whole = stem + suffix + extension
    if (bytesOf(whole) <= MAX_BYTES) return whole

    val end = CUT + stem.hashCode().toUInt().toString(HEXADECIMAL) + suffix
    val hasRoom = bytesOf(end + extension) < MAX_BYTES
    return if (hasRoom) cut(stem, end + extension) else fittingName(stem + extension, suffix, "")
}

private fun cut(stem: String, end: String): String {
    val room = MAX_BYTES - bytesOf(end)
    val length = (stem.length downTo 0).first { !isInsideCharacter(stem, it) && bytesOf(stem.take(it)) <= room }
    return stem.take(length) + end
}

private fun isInsideCharacter(text: String, place: Int): Boolean =
    place in 1..<text.length && text[place].isLowSurrogate()

private fun bytesOf(text: String): Int = text.encodeToByteArray().size
