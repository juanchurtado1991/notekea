package app.notekea.feature.chat.presentation.viewmodel

import app.notekea.core.common.Outcome
import app.notekea.core.common.toggled
import app.notekea.core.memory.domain.MemorySection
import app.notekea.core.memory.domain.SiteLine
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionRunner
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.skill.VaultGuide
import app.notekea.feature.chat.presentation.model.ChatIntent

internal class ChatRemembering(
    private val vaultPath: String,
    private val actionRunner: ActionRunner,
    private val context: ChatContext,
    private val host: ChatHost,
    private val asking: ChatAsking
) {
    fun on(intent: ChatIntent.MemoryIntent) {
        when (intent) {
            is ChatIntent.OnRemember -> write(ActionKind.REMEMBER, intent.line)

            is ChatIntent.OnMemoryForget -> write(ActionKind.FORGET, intent.line)

            is ChatIntent.OnSourceTrust -> write(
                ActionKind.REMEMBER,
                SiteLine.of(intent.domain, intent.isTrusted),
                MemorySection.SOURCES
            )

            is ChatIntent.OnSourceToggle -> host.update(intent.id) {
                it.copy(pickedSources = it.pickedSources.toggled(intent.url))
            }

            is ChatIntent.OnSourcesRead -> read(intent.id)
        }
    }

    private fun write(
        kind: ActionKind,
        line: String,
        section: MemorySection = MemorySection.PEOPLE
    ) {
        val step = ActionStep(
            kind,
            listOf(VaultGuide.MEMORY),
            text = line,
            property = section.heading,
            value = "${context.today()}, chat: you chose"
        )

        host.launch {
            host.changing {
                val done = actionRunner.run(vaultPath, listOf(step), host.notes)
                if (done is Outcome.Failure) host.logger.w { "$NOT_KEPT_MESSAGE: ${done.error}" }
            }
        }
    }

    private fun read(id: Long) {
        val entry = host.state.value.entryOf(id) ?: return

        val (picked, unticked) = entry.foundSources.partition {
            it.result.url in entry.pickedSources
        }

        if (picked.isEmpty()) return

        asking.askAfter(
            entry,
            entry.task.reading(picked.map { it.result.url }),
            entry.question,
            unticked = unticked
        )
    }

    private companion object {
        const val NOT_KEPT_MESSAGE = "The chat's memory was not changed"
    }
}
