import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import java.io.File
import java.util.zip.ZipFile

/** Writes the licences of all an installer carries, and fails when it has no text for one of them. */
@DisableCachingByDefault(because = "Its libraries are named by their path on this computer")
abstract class LicensesTask : DefaultTask() {
    @get:Input
    abstract val libraries: ListProperty<ShippedLibrary>

    /** Notekea's own, the Apache License 2.0, which most libraries share. */
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val license: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val notice: RegularFileProperty

    /** The texts no jar carries: `libraries/<group>.txt`, `bundled/<name>.txt` and `downloaded.txt`. */
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val writtenTexts: DirectoryProperty

    @get:OutputFile
    abstract val file: RegularFileProperty

    @TaskAction
    fun write() {
        val shipped = libraries.get().sortedBy { it.module }
        checkStoredTexts(shipped)
        val texts = shipped.associateWith(::textsOf)
        checkEveryLicense(shipped.filter { !it.isApache && texts.getValue(it).none(Text::isLicense) })

        file.get().asFile.writeText(
            listOf(
                notice.text(),
                section("Libraries in this installer", shipped.joinToString("\n", transform = ::lineOf)),
                section("Downloaded only when you use what needs them", written(DOWNLOADED).readText()),
                section("Apache License 2.0", license.text()),
                bundledTexts(),
                libraryTexts(texts)
            ).joinToString("\n\n") { it.trim() } + "\n"
        )
    }

    private fun checkEveryLicense(unknown: List<ShippedLibrary>) {
        if (unknown.isEmpty()) return
        val named = unknown.joinToString("\n") {
            "- ${it.module}:${it.version} (${it.licenses.joinToString().ifEmpty { "its POM names no licence" }})"
        }

        throw GradleException(
            "These libraries ship with no licence text in their jar:\n$named\n" +
                "Add the text of the project's own page as ${written(LIBRARIES)}/<group>.txt."
        )
    }

    private fun checkStoredTexts(shipped: List<ShippedLibrary>) {
        val groups = shipped.map { it.group }.toSet()
        val unused = textFilesOf(LIBRARIES).filter { it.nameWithoutExtension !in groups }
        if (unused.isNotEmpty()) {
            throw GradleException("These licences are of libraries that no longer ship: ${unused.joinToString()}")
        }
    }

    private fun textsOf(library: ShippedLibrary): List<Text> {
        val stored = written("$LIBRARIES/${library.group}$TEXT").takeIf(File::exists)
        return library.jars.flatMap(::textsIn) + listOfNotNull(stored?.let { Text(it.readText(), isLicense = true) })
    }

    private fun textsIn(jar: File): List<Text> = ZipFile(jar).use { zip ->
        zip
            .entries()
            .asSequence()
            .filter { !it.isDirectory && !OTHER_FILE.matches(it.name) }
            .filter { LICENSE_FILE.matches(it.name) || NOTICE_FILE.matches(it.name) }
            .sortedBy { it.name }
            .map { file ->
                Text(zip.getInputStream(file).reader().use { it.readText() }, LICENSE_FILE.matches(file.name))
            }.toList()
    }

    private fun lineOf(library: ShippedLibrary): String =
        "- ${library.module} ${library.version}: ${library.licenses.joinToString(" or ").ifEmpty { "see its text" }}"

    private fun bundledTexts(): String =
        textFilesOf(BUNDLED).joinToString("\n\n") { section(it.nameWithoutExtension, it.readText()) }

    /** A text several libraries carry is written once, under the names of all of them. */
    private fun libraryTexts(texts: Map<ShippedLibrary, List<Text>>): String = texts
        .flatMap { (library, own) -> own.map { it.content to library.module } }
        .groupBy { (text, _) -> text.replace(WHITESPACE, " ").trim() }
        .values
        .groupBy { same -> same.map { (_, module) -> module }.distinct() }
        .map { (modules, own) -> section(modules.joinToString(), own.joinToString("\n\n") { it.first().first.trim() }) }
        .joinToString("\n\n")

    private fun section(title: String, text: String): String = "$RULE\n$title\n$RULE\n\n${text.trim()}"

    private fun written(path: String): File = File(writtenTexts.get().asFile, path)

    private fun textFilesOf(folder: String): List<File> = written(folder).listFiles().orEmpty().sortedBy { it.name }

    private fun RegularFileProperty.text(): String = get().asFile.readText()

    private val ShippedLibrary.isApache: Boolean
        get() = licenses.any(APACHE::containsMatchIn)

    /** A notice is written too, but only a licence says how the library may be used. */
    private class Text(val content: String, val isLicense: Boolean)

    private companion object {
        const val LIBRARIES = "libraries"
        const val BUNDLED = "bundled"
        const val DOWNLOADED = "downloaded.txt"
        const val TEXT = ".txt"
        val RULE = "=".repeat(80)
        val APACHE = Regex("apache.*2", RegexOption.IGNORE_CASE)
        val WHITESPACE = Regex("\\s+")
        val OTHER_FILE = Regex(".*\\.(class|csv|html|java|kt|sha256)")

        val LICENSE_FILE = Regex("(.*/)?[^/]*(licen[cs]e|copying|AL2\\.0|LGPL)[^/]*", RegexOption.IGNORE_CASE)
        val NOTICE_FILE =
            Regex("META-INF/third-party/.*|(.*/)?[^/]*(notice|third-?party)[^/]*", RegexOption.IGNORE_CASE)
    }
}
