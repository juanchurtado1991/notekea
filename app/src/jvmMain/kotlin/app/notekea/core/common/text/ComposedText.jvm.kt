package app.notekea.core.common.text

import java.text.Normalizer

internal actual fun normalizedNfc(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFC)

internal actual fun decomposed(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFD)
