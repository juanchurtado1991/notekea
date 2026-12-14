package app.notekea.chat.eval

import app.notekea.chat.domain.answer.VaultFindings
import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.data.JvmLocalCalendar
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.data.JetBrainsMarkdownMentionFinder
import app.notekea.core.notes.data.ObsidianVaultSettingsReader
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.suggestions.domain.FindSuggestionsUseCase
import okio.FileSystem
import kotlin.time.Clock

/** What the app finds to mend in a probed vault, as the app wires it: the vault's own settings, today's date. */
internal object ProbeFindings {
    fun of(cache: NoteTextCache): VaultFindings = VaultFindings(
        findSuggestions = FindSuggestionsUseCase(
            linkFinder = JetBrainsMarkdownLinkFinder(),
            mentionFinder = JetBrainsMarkdownMentionFinder()
        ),
        noteTextCache = cache,
        vaultSettingsReader = ObsidianVaultSettingsReader(FileSystem.SYSTEM, JvmAppDispatchers()),
        localCalendar = JvmLocalCalendar(),
        clock = Clock.System
    )
}
