package com.testbuddy.app

/** Both `\n` and `\r` are escaped, since readers of lines split on `\r` too. */
internal object LineEscape {
    fun escape(text: String): String = text
        .replace("\\", "\\\\")
        .replace("\t", "\\t")
        .replace("\n", "\\n")
        .replace("\r", "\\r")

    fun unescape(text: String): String = buildString {
        var index = 0

        while (index < text.length) {
            val char = text[index]

            if (char == '\\' && index + 1 < text.length) {
                append(
                    when (text[index + 1]) {
                        't' -> '\t'
                        'n' -> '\n'
                        'r' -> '\r'
                        else -> text[index + 1]
                    }
                )

                index += 2
            } else {
                append(char)
                index++
            }
        }
    }
}
