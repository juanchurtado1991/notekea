package app.notekea.feature.chat.presentation.view

import app.notekea.feature.chat.domain.conversation.ProposalOutcome
import app.notekea.resources.Res
import app.notekea.resources.chat_acted
import app.notekea.resources.chat_action_cancelled
import app.notekea.resources.chat_action_not_done
import app.notekea.resources.chat_action_part_done
import app.notekea.resources.chat_action_part_undone
import app.notekea.resources.chat_action_unconfirmed
import app.notekea.resources.chat_action_undone
import org.jetbrains.compose.resources.StringResource

internal fun actedOf(outcome: ProposalOutcome?): StringResource = when (outcome) {
    ProposalOutcome.PROPOSED -> Res.string.chat_action_unconfirmed
    ProposalOutcome.CANCELLED -> Res.string.chat_action_cancelled
    ProposalOutcome.UNDONE -> Res.string.chat_action_undone
    ProposalOutcome.PART_DONE -> Res.string.chat_action_part_done
    ProposalOutcome.PART_UNDONE -> Res.string.chat_action_part_undone
    ProposalOutcome.FAILED -> Res.string.chat_action_not_done
    ProposalOutcome.DONE, null -> Res.string.chat_acted
}
