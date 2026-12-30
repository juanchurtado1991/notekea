package app.notekea.core.documents.data

import org.apache.pdfbox.pdmodel.font.FontInfo
import org.apache.pdfbox.pdmodel.font.FontMappers
import org.apache.pdfbox.pdmodel.font.FontProvider

/**
 * Without system fonts: scanning them takes tens of seconds on Windows and macOS and writes a cache in the home folder.
 */
object PdfFonts {
    private var isSet = false

    @Synchronized
    fun useBundledOnly() {
        if (isSet) return

        // The mapper's class is not public but setProvider is; set before any lookup, nothing is scanned.
        val mapper = FontMappers.instance()

        mapper
            .javaClass
            .getMethod(SET_PROVIDER, FontProvider::class.java)
            .apply { isAccessible = true }
            .invoke(mapper, NoSystemFonts)

        isSet = true
    }

    internal object NoSystemFonts : FontProvider() {
        override fun toDebugString(): String = DEBUG

        override fun getFontInfo(): List<FontInfo> = emptyList()
    }

    private const val SET_PROVIDER = "setProvider"
    private const val DEBUG = "No system fonts (Notekea)"
}
