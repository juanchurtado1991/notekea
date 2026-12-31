package app.notekea.feature.chat.presentation.view

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import app.notekea.core.designsystem.components.NotekeaButton
import app.notekea.core.designsystem.components.NotekeaButtonStyle
import app.notekea.core.designsystem.components.NotekeaMutedText
import app.notekea.core.designsystem.components.layout.NotekeaLazyScrollArea
import app.notekea.core.designsystem.theme.LocalReduceMotion
import app.notekea.core.designsystem.theme.NotekeaDimensions
import app.notekea.core.designsystem.theme.NotekeaIcons
import app.notekea.core.designsystem.theme.motionTween
import app.notekea.feature.chat.domain.ChatError
import app.notekea.feature.chat.domain.TurnOutcome
import app.notekea.feature.chat.domain.answer.AnswerSource
import app.notekea.feature.chat.domain.prompt.AnswerPrompt
import app.notekea.feature.chat.presentation.model.ChatEntry
import app.notekea.feature.chat.presentation.model.ChatIntent
import app.notekea.feature.chat.presentation.model.ChatStep
import app.notekea.feature.chat.presentation.viewmodel.EntryFeedback
import app.notekea.feature.chat.presentation.viewmodel.SavedAnswer
import app.notekea.resources.Res
import app.notekea.resources.chat_answer_cut
import app.notekea.resources.chat_answer_save_request
import app.notekea.resources.chat_do_it_for_me
import app.notekea.resources.chat_failed
import app.notekea.resources.chat_failed_search
import app.notekea.resources.chat_figures_assumed
import app.notekea.resources.chat_figures_unbacked
import app.notekea.resources.chat_guide_cut
import app.notekea.resources.chat_not_found
import app.notekea.resources.chat_page_offline
import app.notekea.resources.chat_read_in_part
import app.notekea.resources.chat_retry
import app.notekea.resources.chat_stopped

private const val RISE_DP = 12f
private const val ENTRY = "entry"

@Composable
internal fun ChatMessages(
    entries: List<ChatEntry>,
    onIntent: (ChatIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val list = rememberLazyListState()

    FollowNewest(list, entries)

    NotekeaLazyScrollArea(list, modifier.fillMaxSize()) {
        LazyColumn(
            state = list,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(NotekeaDimensions.SpacingM),
            verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingL)
        ) {
            itemsIndexed(
                entries,
                { _, entry -> entry.id },
                { _, _ -> ENTRY }
            ) { index, entry ->
                if (index > 0) TurnDivider()

                ChatEntryView(entry, onIntent)

                if (index == entries.lastIndex) {
                    ChatFollowUps(
                        entry,
                        { onIntent(ChatIntent.OnFollowUp(entry.id, it)) },
                        Modifier.padding(top = NotekeaDimensions.SpacingS)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatEntryView(entry: ChatEntry, onIntent: (ChatIntent) -> Unit) {
    val reduceMotion = LocalReduceMotion.current

    var hasRisen by rememberSaveable { mutableStateOf(!entry.isAnswering || reduceMotion) }
    val rise = remember { Animatable(if (hasRisen) 1f else 0f) }
    val spec = motionTween<Float>(NotekeaDimensions.MOTION_PANEL_MILLIS)

    LaunchedEffect(Unit) {
        hasRisen = true
        rise.animateTo(1f, spec)
    }

    Column(
        Modifier.fillMaxWidth().graphicsLayer {
            alpha = rise.value
            translationY = (1f - rise.value) * RISE_DP * density
        },
        Arrangement.spacedBy(NotekeaDimensions.SpacingS)
    ) {
        QuestionBubble(entry.question)

        CompositionLocalProvider(LocalReplyLanguage provides entry.language) {
            Answer(entry, onIntent)
        }
    }
}

@Composable
private fun QuestionBubble(text: String) {
    Box(Modifier.fillMaxWidth().padding(start = NotekeaDimensions.SpacingXl), Alignment.CenterEnd) {
        Text(
            text,
            Modifier
                .background(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.medium
                ).padding(NotekeaDimensions.SpacingM, NotekeaDimensions.SpacingS),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun Answer(entry: ChatEntry, onIntent: (ChatIntent) -> Unit) {
    val isWriting = entry.step == ChatStep.WRITING && entry.isAnswering

    Column(verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS)) {
        ChatTasks(entry, { onIntent(ChatIntent.OnMemoryForget(it)) })

        AnswerContent(entry, isWriting, onIntent)

        if (EntryFeedback.isJudged(entry)) {
            val isSavable = SavedAnswer.isSavable(entry)
            val request = replyString(Res.string.chat_answer_save_request)

            ChatFeedback(
                feedback = entry.feedback,
                onRate = { onIntent(ChatIntent.OnFeedback(entry.id, it)) },
                onExpected = {
                    onIntent(ChatIntent.OnFeedbackExpected(entry.id, it))
                },
                onSave = {
                    onIntent(ChatIntent.OnAnswerSave(entry.id, request))
                }.takeIf { isSavable }
            )
        }

        if (entry.foundSources.isNotEmpty()) {
            ChatFoundSources(entry, onIntent)
        }
    }
}

@Composable
private fun AnswerContent(
    entry: ChatEntry,
    isWriting: Boolean,
    onIntent: (ChatIntent) -> Unit
) {
    val action = entry.action

    when {
        action != null &&
            !entry.isAnswering &&
            entry.outcome != TurnOutcome.ANSWERED -> {
            AnswerBeside(entry, onIntent)
            ChatWebLines(entry)
            ChatActionView(entry.id, action, onIntent)
        }

        entry.outcome == TurnOutcome.ACTED -> {
            AnswerBeside(entry, onIntent)
            ChatWebLines(entry)

            NotekeaMutedText(replyString(actedOf(entry.proposal?.outcome)), style = MaterialTheme.typography.bodyMedium)
        }

        entry.isAnswering &&
            !isWriting &&
            entry.progress != null -> {
            ChatClipProgress(entry.progress)
        }

        entry.isAnswering && !isWriting -> {}

        entry.outcome == TurnOutcome.NOT_FOUND -> {
            AnswerBeside(entry, onIntent)
            ChatNotFound(entry, onIntent)
        }

        entry.outcome == TurnOutcome.STOPPED && entry.sitePages != null -> {
            ChatStoppedClip(entry, onIntent)
        }

        entry.outcome == TurnOutcome.FAILED -> {
            ChatFailed(entry.error, { onIntent(ChatIntent.OnRetry(entry.id)) })
        }

        entry.sectionAsked != null -> {
            AnswerBeside(entry, onIntent)

            ChatSectionQuestion(
                entry.sectionAsked,
                { isWhole, isEvery, depth ->
                    onIntent(
                        ChatIntent.OnSectionChoose(
                            entry.id,
                            isWhole,
                            isEvery,
                            depth
                        )
                    )
                }
            )
        }

        else -> {
            Written(entry, isWriting, onIntent)
        }
    }
}

@Composable
private fun AnswerBeside(entry: ChatEntry, onIntent: (ChatIntent) -> Unit) {
    when {
        !entry.isAnswered -> {}

        AnswerPrompt.isNotFoundReply(entry.answer) -> {
            NotekeaMutedText(replyString(Res.string.chat_not_found))
        }

        else -> {
            ChatAnswerText(
                entry.answer,
                entry.sources,
                false,
                { onIntent(ChatIntent.OnSourceClick(it)) }
            )
        }
    }

    ToldUnder(entry)
    if (entry.outcome != TurnOutcome.NOT_FOUND) ReadInPart(entry)
}

@Composable
private fun ToldUnder(entry: ChatEntry) {
    if (entry.isCut) ChatWarningLine(replyString(Res.string.chat_answer_cut))

    if (entry.unbacked.isNotEmpty()) {
        ChatWarningLine(replyString(Res.string.chat_figures_unbacked, entry.unbacked.joinToString()))
    }

    if (entry.assumed.isNotEmpty()) {
        ChatWarningLine(replyString(Res.string.chat_figures_assumed, entry.assumed.joinToString()))
    }
}

@Composable
internal fun ReadInPart(entry: ChatEntry) {
    if (entry.readInPart.isNotEmpty()) {
        NotekeaMutedText(replyString(Res.string.chat_read_in_part, entry.readInPart.joinToString()))
    }
}

@Composable
private fun Written(
    entry: ChatEntry,
    isWriting: Boolean,
    onIntent: (ChatIntent) -> Unit
) {
    val onSourceClick = { source: AnswerSource -> onIntent(ChatIntent.OnSourceClick(source)) }
    val isDone = !entry.isAnswering && (entry.sources.isNotEmpty() || entry.pages.isNotEmpty())

    val isWebOffered =
        !entry.isAnswering &&
            entry.canSearchWeb &&
            entry.answer.isNotBlank()

    val isOffered = !entry.isAnswering && entry.offered != null

    Column(verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS)) {
        ChatAnswerText(
            entry.answer,
            entry.sources,
            isWriting,
            onSourceClick
        )

        ToldUnder(entry)
        ReadInPart(entry)

        if (!entry.isAnswering) {
            entry.action?.let { ChatActionView(entry.id, it, onIntent) }
        }

        if (entry.outcome == TurnOutcome.STOPPED) {
            NotekeaMutedText(replyString(Res.string.chat_stopped), style = MaterialTheme.typography.bodyMedium)
        }

        if (entry.options.isNotEmpty()) {
            ChatAskedOptions(
                entry.options,
                remembering = entry.remembering,
                choices = entry.choices,
                onChoose = { onIntent(ChatIntent.OnFollowUp(entry.id, it)) },
                onRemember = { onIntent(ChatIntent.OnRemember(it)) }
            )
        }

        if (isOffered) {
            NotekeaButton(
                replyString(Res.string.chat_do_it_for_me),
                { onIntent(ChatIntent.OnOfferedClick(entry.id)) },
                style = NotekeaButtonStyle.TEXT
            )
        }

        AnimatedVisibility(
            isDone,
            enter = fadeIn(animationSpec = motionTween(NotekeaDimensions.MOTION_PANEL_MILLIS)) +
                expandVertically(motionTween(NotekeaDimensions.MOTION_PANEL_MILLIS))
        ) {
            ChatSources(entry.sources, entry.pages, onSourceClick)
        }

        ChatWebLines(entry)

        if (entry.guideCut.isNotEmpty()) {
            ChatWarningLine(replyString(Res.string.chat_guide_cut, entry.guideCut.joinToString()))
        }

        if (isWebOffered) {
            ChatWebOffer(
                entry.question,
                { onIntent(ChatIntent.OnWebSearch(entry.id, it)) },
                entry.webTopic ?: entry.question
            )
        }

        val isSaveOffered =
            entry.isSaveOffered &&
                !entry.isAnswering &&
                entry.outcome == TurnOutcome.ANSWERED

        if (isSaveOffered) {
            ChatWebSave(
                entry.question,
                entry.pages,
                { onIntent(ChatIntent.OnWebSave(entry.id, it)) },
                { onIntent(ChatIntent.OnWebSaveClose(entry.id)) }
            )
        }
    }
}

@Composable
internal fun ChatFailed(error: ChatError?, onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingXs)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                NotekeaIcons.ChatError,
                null,
                Modifier.size(NotekeaDimensions.IconSize),
                MaterialTheme.colorScheme.error
            )

            val failed = when (error) {
                ChatError.Search -> Res.string.chat_failed_search
                ChatError.Clip -> Res.string.chat_page_offline
                is ChatError.Model, null -> Res.string.chat_failed
            }

            Text(
                replyString(failed),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        NotekeaButton(
            replyString(Res.string.chat_retry),
            onRetry,
            style = NotekeaButtonStyle.TEXT
        )
    }
}

@Composable
private fun TurnDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(bottom = NotekeaDimensions.SpacingL)
            .height(height = NotekeaDimensions.BorderWidth)
            .background(MaterialTheme.colorScheme.outlineVariant)
    )
}
