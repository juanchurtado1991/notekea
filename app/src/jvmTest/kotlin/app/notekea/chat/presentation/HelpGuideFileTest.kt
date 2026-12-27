package app.notekea.chat.presentation

import app.notekea.chat.domain.replies.HelpGuide
import app.notekea.chat.presentation.viewmodel.HelpShortcuts
import app.notekea.core.platform.domain.FakeSystemEnvironment
import app.notekea.core.platform.domain.ResolvePlatformConventionsUseCase
import app.notekea.core.settings.domain.SettingsTopic
import app.notekea.shell.data.chat.SettingsHelpFromGuide
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The guide shipped with the app (`files/guide/guide.md`): every shortcut it names exists, every topic has a title to
 * be found by, and each section of Settings has the topic it opens.
 */
class HelpGuideFileTest {
    private val text = File("src/commonMain/composeResources/files/guide/guide.md").readText()
    private val guide = HelpGuide.of(text)

    @Test
    fun `every shortcut the guide names is one of the app's, written as each system writes it`() {
        val (linux, macOs) = listOf("Linux", "Mac OS X").map { name ->
            val conventions = ResolvePlatformConventionsUseCase(
                FakeSystemEnvironment(
                    name,
                    "/home/ana"
                )
            ).invoke()

            HelpShortcuts.of(conventions)
        }

        // A `{name}` the app has no shortcut for is left as written.
        val unknown = Regex("\\{([a-zA-Z]+)\\}")
            .findAll(HelpGuide.filled(guide.topics.joinToString { it.text }, linux))
            .map { it.groupValues[1] }
            .toSet()

        assertEquals(
            emptySet<String>() to listOf("Ctrl+N", "⌘N"),
            unknown to listOf(linux, macOs).map {
                it["newNote"]
            }
        )
    }

    @Test
    fun `every topic has a title and text, and the titles differ`() {
        val incomplete = guide.topics.filter {
            it.text.isBlank() || it.title.isBlank()
        }

        assertEquals(
            emptyList<String>() to guide.topics.size,
            incomplete.map { it.title } to guide.topics
                .map { it.title }
                .distinct()
                .size
        )
    }

    // The model picks a topic by the titles alone: "Settings: General" did not say the language is there.
    @Test
    fun `a title of Settings says what is set there`() {
        val titles = guide.topics.map { it.title }.filter { it.startsWith("Settings") }

        val untold = listOf("language", "text size", "attachments", "templates", "shortcuts", "country", "statuses")
            .filter { set -> titles.none { set in it } }

        assertEquals(emptyList<String>(), untold)
    }

    // The conversations of 2026-12-27: asked whether it changes notes without approval, the chat did not know.
    @Test
    fun `each topic on what the chat does says that a change waits for Do it, and one says so in its title`() {
        val topics = listOf("What the chat can do", "What the chat cannot do", "How the chat works")
            .map { title -> guide.topics.single { it.title.startsWith(title) } }

        assertEquals(
            topics to topics.takeLast(1),
            topics.filter { "Do it" in it.text } to topics.filter { "approval" in it.title }
        )
    }

    @Test
    fun `the topic each section of Settings reads is one of the guide's`() {
        val titles = guide.topics.map { it.title }

        val missing = SettingsTopic.entries
            .mapNotNull { SettingsHelpFromGuide.titleOf(it) }
            .filterNot { it in titles }

        assertEquals(emptyList<String>(), missing)
    }
}
