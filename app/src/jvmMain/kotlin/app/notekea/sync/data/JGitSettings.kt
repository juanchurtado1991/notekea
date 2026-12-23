package app.notekea.sync.data

import org.eclipse.jgit.lib.Config
import org.eclipse.jgit.storage.file.FileBasedConfig
import org.eclipse.jgit.util.FS
import org.eclipse.jgit.util.SystemReader

/**
 * What a sync needs of the computer's Git settings, the person's and the system's: who they are, how a remote is
 * reached and which files are never shared. The rest is meant for their own Git, and JGit fails on what it does not
 * know (a conflict style, a signature) or lets it stop a sync (`merge.ff`, hooks), so JGit never sees it.
 */
internal class JGitSettings private constructor(computer: SystemReader) : SystemReader.Delegate(computer) {
    override fun openUserConfig(parent: Config?, fs: FS): FileBasedConfig =
        NeededConfig(listOf(super.openUserConfig(null, fs)), fs, parent)

    // JGit's own file, where it keeps what it measured of the disk, is read with the system's: JGit also writes it, so
    // it is opened as it is.
    override fun openSystemConfig(parent: Config?, fs: FS): FileBasedConfig =
        NeededConfig(listOfNotNull(parent as? FileBasedConfig, super.openSystemConfig(null, fs)), fs)

    /** What is needed of [sources], the last one winning, over [base]. Only read. */
    private class NeededConfig(
        private val sources: List<FileBasedConfig>,
        fs: FS,
        base: Config? = null
    ) : FileBasedConfig(base, sources.last().file, fs) {
        override fun load() {
            sources.forEach { it.load() }
            clear()

            for (source in sources) {
                NEEDED_SECTIONS.forEach { section ->
                    (source.getSubsections(section) + null).forEach { copy(source, section, it, isNeeded = { true }) }
                }

                copy(source, CORE, null) { it.equals(EXCLUDES_FILE, true) }
            }

            setString(CORE, null, HOOKS_PATH, NO_HOOKS)
        }

        override fun isOutdated(): Boolean = sources.any { it.isOutdated }

        override fun save() = Unit

        private fun copy(source: Config, section: String, subsection: String?, isNeeded: (String) -> Boolean) {
            // Inherited ones too: ~/.config/git/config is what JGit's ~/.gitconfig inherits from.
            source.getNames(section, subsection, true).filter(isNeeded).forEach { name ->
                setStringList(section, subsection, name, source.getStringList(section, subsection, name).toList())
            }
        }
    }

    companion object {
        private const val CORE = "core"
        private const val EXCLUDES_FILE = "excludesFile"
        private const val HOOKS_PATH = "hooksPath"

        // A folder that is on no computer, as Git's own manual turns hooks off.
        private const val NO_HOOKS = "/dev/null"

        // "filesystem" is JGit's own: how fine the disk's times are.
        private val NEEDED_SECTIONS = listOf("user", "http", "url", "filesystem")

        /** Has JGit, whose settings are one for the whole process, read the computer's this way from now on. */
        fun use() {
            val current = SystemReader.getInstance()
            if (current !is JGitSettings) SystemReader.setInstance(JGitSettings(current))
        }
    }
}
