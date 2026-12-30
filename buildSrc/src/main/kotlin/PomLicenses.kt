import org.gradle.api.Project
import org.gradle.api.artifacts.result.ResolvedArtifactResult
import org.gradle.maven.MavenModule
import org.gradle.maven.MavenPomArtifact
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** The licences a library's POM names, or those of the nearest parent that names one. */
internal class PomLicenses(private val project: Project) {
    fun of(group: String, name: String, version: String): List<String> {
        val pom = pomOf(group, name, version) ?: return emptyList()
        val licenses = pom
            .child(LICENSES)
            ?.children(LICENSE)
            .orEmpty()
            .map(::describe)
        if (licenses.isNotEmpty()) return licenses
        val parent = pom.child(PARENT) ?: return emptyList()
        return of(parent.text(GROUP), parent.text(ARTIFACT), parent.text(VERSION))
    }

    private fun pomOf(group: String, name: String, version: String): Element? = project.dependencies
        .createArtifactResolutionQuery()
        .forModule(group, name, version)
        .withArtifacts(MavenModule::class.java, MavenPomArtifact::class.java)
        .execute()
        .resolvedComponents
        .flatMap { it.getArtifacts(MavenPomArtifact::class.java) }
        .filterIsInstance<ResolvedArtifactResult>()
        .firstOrNull()
        ?.let { parse(it.file) }

    private fun parse(pom: File): Element =
        DocumentBuilderFactory
            .newInstance()
            .newDocumentBuilder()
            .parse(pom)
            .documentElement

    private fun describe(license: Element): String =
        listOf(license.text(NAME), license.text(URL)).filter { it.isNotEmpty() }.joinToString(", ")

    private fun Element.children(tag: String): List<Element> =
        (0 until childNodes.length).map(childNodes::item).filterIsInstance<Element>().filter { it.tagName == tag }

    private fun Element.child(tag: String): Element? = children(tag).firstOrNull()

    private fun Element.text(tag: String): String = child(tag)
        ?.textContent
        .orEmpty()
        .trim()
        .replace(WHITESPACE, " ")

    private companion object {
        const val LICENSES = "licenses"
        const val LICENSE = "license"
        const val PARENT = "parent"
        const val GROUP = "groupId"
        const val ARTIFACT = "artifactId"
        const val VERSION = "version"
        const val NAME = "name"
        const val URL = "url"
        val WHITESPACE = Regex("\\s+")
    }
}
