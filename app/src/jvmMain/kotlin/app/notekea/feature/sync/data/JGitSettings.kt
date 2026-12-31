package app.notekea.feature.sync.data

import org.eclipse.jgit.lib.Config
import org.eclipse.jgit.storage.file.FileBasedConfig
import org.eclipse.jgit.util.FS
import org.eclipse.jgit.util.SystemReader

/** JGit fails on settings it does not know or lets them stop a sync, so it only sees what a sync needs. */
internal class JGitSettings private constructor(computer: SystemReader) : SystemReader.Delegate(computer) {
    override fun openUserConfig(parent: Config?, fs: FS): FileBasedConfig =
        NeededConfig(listOf(super.openUserConfig(null, fs)), fs, parent)

    // JGit's own file is opened as it is, since JGit also writes it.
    override fun openSystemConfig(parent: Config?, fs: FS): FileBasedConfig =
        NeededConfig(listOfNotNull(parent as? FileBasedConfig, super.openSystemConfig(null, fs)), fs)

    /**
     * JGit gives the same one to the sync and to threads of its own, and any of them may load it again. Nobody waits for
     * it, as whoever asks may hold a lock of JGit's that the loading needs: what it holds changes at once, and it is
     * outdated until it holds something.
     */
    private class NeededConfig(
        private val sources: List<FileBasedConfig>,
        fs: FS,
        base: Config? = null
    ) : FileBasedConfig(base, sources.last().file, fs) {
        @Volatile
        private var isLoaded = false

        override fun load() {
            sources.forEach { it.load() }

            // Another thread may load them meanwhile, and what was copied before must not stay over it.
            do {
                val text = settledText()
                fromText(text)
            } while (text != settledText())

            isLoaded = true
        }

        override fun isOutdated(): Boolean = !isLoaded || sources.any { it.isOutdated }

        // The same twice, so never half of what a source held and half of what it holds.
        private fun settledText(): String = generateSequence { copied().toText() }
            .zipWithNext()
            .first { (before, now) -> before == now }
            .second

        private fun copied(): Config {
            val needed = Config()

            for (source in sources) {
                NEEDED_SECTIONS.forEach { section ->
                    (source.getSubsections(section) + null).forEach { needed.copy(source, section, it) { true } }
                }

                needed.copy(source, CORE, null) { it.lowercase() in NEEDED_OF_CORE }
            }

            return needed
        }

        override fun save() = Unit

        private fun Config.copy(
            source: Config,
            section: String,
            subsection: String?,
            isNeeded: (String) -> Boolean
        ) {
            // Inherited too: ~/.config/git/config is inherited by JGit's ~/.gitconfig.
            source.getNames(section, subsection, true).filter(isNeeded).forEach { name ->
                setStringList(section, subsection, name, source.getStringList(section, subsection, name).toList())
            }
        }
    }

    companion object {
        private const val CORE = "core"
        private val NEEDED_OF_CORE = setOf("excludesfile", "attributesfile", "hookspath")

        private val NEEDED_SECTIONS = listOf("user", "http", "url", "filter", "filesystem")

        fun use() {
            val current = SystemReader.getInstance()
            if (current !is JGitSettings) SystemReader.setInstance(JGitSettings(current))
        }
    }
}
