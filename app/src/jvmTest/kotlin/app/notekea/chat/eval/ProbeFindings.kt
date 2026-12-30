package app.notekea.chat.eval

import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.data.JetBrainsMarkdownMentionFinder
import app.notekea.core.notes.data.ObsidianVaultSettingsReader
import app.notekea.core.platform.data.JvmAppDispatchers
import app.notekea.core.platform.data.JvmLocalCalendar
import app.notekea.feature.chat.domain.replies.VaultFindings
import app.notekea.feature.suggestions.domain.FindSuggestionsUseCase
import app.notekea.shell.data.chat.SuggestionsForChat
import kotlin.time.Clock
import okio.FileSystem

/** What the app finds to mend in a probed vault, as the app wires it: the vault's own settings, today's date. */
internal object ProbeFindings {
    fun of(): VaultFindings = SuggestionsForChat(
        FindSuggestionsUseCase(
            JetBrainsMarkdownLinkFinder(),
            JetBrainsMarkdownMentionFinder()
        ),
        ObsidianVaultSettingsReader(FileSystem.SYSTEM, JvmAppDispatchers()),
        JvmLocalCalendar(),
        Clock.System,
        JvmAppDispatchers()
    )
}
