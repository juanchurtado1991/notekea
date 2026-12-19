package app.notekea.chat.presentation.view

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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.chat.domain.ChatError
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.answer.AnswerSource
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.model.ChatPreviewData
import app.notekea.chat.presentation.model.ChatStep
import app.notekea.chat.presentation.viewmodel.EntryFeedback
import app.notekea.chat.presentation.viewmodel.SavedAnswer
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.NotekeaMutedText
import app.notekea.core.presentation.designsystem.components.layout.NotekeaLazyScrollArea
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.LocalReduceMotion
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.presentation.designsystem.theme.motionTween
import app.notekea.resources.Res
import app.notekea.resources.chat_answer_save_request
import app.notekea.resources.chat_do_it_for_me
import app.notekea.resources.chat_failed
import app.notekea.resources.chat_failed_search
import app.notekea.resources.chat_page_offline
import app.notekea.resources.chat_person_withheld
import app.notekea.resources.chat_retry
import app.notekea.resources.chat_stopped

private const val RISE_DP = 12f
private const val ENTRY = "entry"

/**
 * The chat's questions and answers, oldest first, the newest kept in view while it is written.
 */
@Composable
internal fun ChatMessages(
    entries: List<ChatEntry>,
    onIntent: (ChatIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val list = rememberLazyListState()

    FollowNewest(list = list, entries = entries)

    NotekeaLazyScrollArea(
        state = list,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            state = list,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(all = NotekeaDimensions.SpacingM),
            verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingL)
        ) {
            itemsIndexed(
                items = entries,
                key = { _, entry -> entry.id },
                contentType = { _, _ -> ENTRY }
            ) { index, entry ->
                // A thin line between turns, as between a document's sections (7B).
                if (index > 0) TurnDivider()

                ChatEntryView(entry = entry, onIntent = onIntent)

                // What to ask next, under the newest answer only.
                if (index == entries.lastIndex) {
                    ChatFollowUps(
                        entry = entry,
                        onAsk = { onIntent(ChatIntent.OnFollowUp(id = entry.id, text = it)) },
                        modifier = Modifier.padding(top = NotekeaDimensions.SpacingS)
                    )
                }
            }
        }
    }
}

/** One question and its answer, rising into place when it is new. */
@Composable
private fun ChatEntryView(entry: ChatEntry, onIntent: (ChatIntent) -> Unit) {
    val reduceMotion = LocalReduceMotion.current

    // Saved with the list's items: an entry scrolled back to does not rise a second time.
    var hasRisen by rememberSaveable { mutableStateOf(value = !entry.isAnswering || reduceMotion) }
    val rise = remember { Animatable(initialValue = if (hasRisen) 1f else 0f) }
    val spec = motionTween<Float>(durationMillis = NotekeaDimensions.MOTION_PANEL_MILLIS)

    LaunchedEffect(Unit) {
        hasRisen = true
        rise.animateTo(targetValue = 1f, animationSpec = spec)
    }

    Column(
        modifier = Modifier.fillMaxWidth().graphicsLayer {
            alpha = rise.value
            translationY = (1f - rise.value) * RISE_DP * density
        },
        verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS)
    ) {
        QuestionBubble(text = entry.question)

        CompositionLocalProvider(LocalReplyLanguage provides entry.language) {
            Answer(entry = entry, onIntent = onIntent)
        }
    }
}

/**
 * The question in a bubble at the right, the answer under it at the left across the panel: who said what is told at
 * a glance (the developer's request of 2026-11-14; 7B's bold heading over the answer read as one voice).
 */
@Composable
private fun QuestionBubble(text: String) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(start = NotekeaDimensions.SpacingXl),
        contentAlignment = Alignment.CenterEnd
    ) {
        Text(
            text = text,
            modifier = Modifier
                .background(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.medium
                )
                .padding(
                    horizontal = NotekeaDimensions.SpacingM,
                    vertical = NotekeaDimensions.SpacingS
                ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun Answer(entry: ChatEntry, onIntent: (ChatIntent) -> Unit) {
    val onSourceClick = { source: AnswerSource ->
        onIntent(ChatIntent.OnSourceClick(source = source))
    }

    val isWriting = entry.step == ChatStep.WRITING && entry.isAnswering

    // The answer reads as the note's own text under its question (7B).
    Column(verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS)) {
        ChatTasks(
            entry = entry,
            onMemoryForget = { onIntent(ChatIntent.OnMemoryForget(line = it)) }
        )

        AnswerContent(
            entry = entry,
            isWriting = isWriting,
            onIntent = onIntent,
            onSourceClick = onSourceClick
        )

        if (EntryFeedback.isJudged(entry = entry)) {
            // An answer from the notes may be kept as a note; the web's has its own offer.
            val isSavable = SavedAnswer.isSavable(entry = entry)
            val request = replyString(resource = Res.string.chat_answer_save_request)

            ChatFeedback(
                feedback = entry.feedback,
                onRate = { onIntent(ChatIntent.OnFeedback(id = entry.id, isGood = it)) },
                onExpected = {
                    onIntent(ChatIntent.OnFeedbackExpected(id = entry.id, expected = it))
                },
                onSave = {
                    onIntent(ChatIntent.OnAnswerSave(id = entry.id, request = request))
                }.takeIf { isSavable }
            )
        }

        if (entry.foundSources.isNotEmpty()) {
            ChatFoundSources(
                sources = entry.foundSources,
                picked = entry.pickedSources,
                omitted = entry.omittedSources,
                onToggle = {
                    onIntent(
                        ChatIntent.OnSourceToggle(id = entry.id, url = it)
                    )
                },
                onTrust = { domain, isTrusted ->
                    onIntent(ChatIntent.OnSourceTrust(domain, isTrusted))
                },
                onRead = { onIntent(ChatIntent.OnSourcesRead(id = entry.id)) }
            )
        }
    }
}

@Composable
private fun AnswerContent(
    entry: ChatEntry,
    isWriting: Boolean,
    onIntent: (ChatIntent) -> Unit,
    onSourceClick: (AnswerSource) -> Unit
) {
    val action = entry.action

    when {
        action != null && !entry.isAnswering -> {
            ChatActionView(entryId = entry.id, action = action, onIntent = onIntent)
        }

        entry.outcome == TurnOutcome.ACTED -> {
            NotekeaMutedText(
                text = replyString(resource = actedOf(outcome = entry.proposal?.outcome)),
                style = MaterialTheme.typography.bodyMedium
            )
        }

        entry.isAnswering &&
            !isWriting &&
            entry.progress != null -> {
            ChatClipProgress(progress = entry.progress)
        }

        // Its list of tasks, above, says where it stands.
        entry.isAnswering && !isWriting -> {}

        entry.outcome == TurnOutcome.NOT_FOUND -> {
            ChatNotFound(entry = entry, onIntent = onIntent)
        }

        entry.outcome == TurnOutcome.STOPPED && entry.sitePages != null -> {
            ChatStoppedClip(entry = entry, onIntent = onIntent)
        }

        entry.outcome == TurnOutcome.FAILED -> {
            ChatFailed(
                error = entry.error,
                onRetry = { onIntent(ChatIntent.OnRetry(id = entry.id)) }
            )
        }

        entry.sectionAsked != null -> {
            ChatSectionQuestion(
                section = entry.sectionAsked,
                onChoose = { isWhole, isEvery, depth ->
                    onIntent(
                        ChatIntent.OnSectionChoose(
                            id = entry.id,
                            isWhole = isWhole,
                            isEvery = isEvery,
                            depth = depth
                        )
                    )
                }
            )
        }

        else -> {
            Written(
                entry = entry,
                isWriting = isWriting,
                onSourceClick = onSourceClick,
                onOfferedClick = { onIntent(ChatIntent.OnOfferedClick(id = entry.id)) },
                onOptionChoose = { onIntent(ChatIntent.OnFollowUp(id = entry.id, text = it)) },
                onRemember = { onIntent(ChatIntent.OnRemember(line = it)) },
                onWebSave = { onIntent(ChatIntent.OnWebSave(id = entry.id, request = it)) },
                onWebSaveClose = { onIntent(ChatIntent.OnWebSaveClose(id = entry.id)) }
            )
        }
    }
}

@Composable
private fun Written(
    entry: ChatEntry,
    isWriting: Boolean,
    onSourceClick: (AnswerSource) -> Unit,
    onOfferedClick: () -> Unit,
    onOptionChoose: (String) -> Unit,
    onRemember: (String) -> Unit,
    onWebSave: (String) -> Unit,
    onWebSaveClose: () -> Unit
) {
    val isDone = !entry.isAnswering && (entry.sources.isNotEmpty() || entry.pages.isNotEmpty())

    val isWebOffered =
        !entry.isAnswering &&
            entry.canSearchWeb &&
            entry.answer.isNotBlank()

    val isOffered = !entry.isAnswering && entry.offered != null

    Column(verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS)) {
        ChatAnswerText(
            text = entry.answer,
            sources = entry.sources,
            isWriting = isWriting,
            onSourceClick = onSourceClick
        )

        if (entry.outcome == TurnOutcome.STOPPED) {
            NotekeaMutedText(
                text = replyString(resource = Res.string.chat_stopped),
                style = MaterialTheme.typography.bodyMedium
            )
        }

        if (entry.options.isNotEmpty()) {
            ChatAskedOptions(
                options = entry.options,
                remembering = entry.remembering,
                onChoose = onOptionChoose,
                onRemember = onRemember
            )
        }

        if (isOffered) {
            NotekeaButton(
                text = replyString(resource = Res.string.chat_do_it_for_me),
                onClick = onOfferedClick,
                style = NotekeaButtonStyle.TEXT
            )
        }

        AnimatedVisibility(
            visible = isDone,
            enter = fadeIn(animationSpec = motionTween(NotekeaDimensions.MOTION_PANEL_MILLIS)) +
                expandVertically(animationSpec = motionTween(NotekeaDimensions.MOTION_PANEL_MILLIS))
        ) {
            ChatSources(sources = entry.sources, pages = entry.pages, onSourceClick = onSourceClick)
        }

        if (entry.isPersonWithheld) {
            NotekeaMutedText(text = replyString(resource = Res.string.chat_person_withheld))
        }

        if (isWebOffered) {
            ChatWebOffer(
                question = entry.question,
                onSearch = onOptionChoose,
                topic = entry.webTopic ?: entry.question
            )
        }

        // What the web said, offered to keep as a note: every search asks (the goal of 2026-12-08).
        val isSaveOffered =
            entry.isSaveOffered &&
                !entry.isAnswering &&
                entry.outcome == TurnOutcome.ANSWERED

        if (isSaveOffered) {
            ChatWebSave(
                question = entry.question,
                pages = entry.pages,
                onSave = onWebSave,
                onClose = onWebSaveClose
            )
        }
    }
}

/** A turn that ended failed: why, in the person's words, and Retry. */
@Composable
internal fun ChatFailed(error: ChatError?, onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = NotekeaIcons.ChatError,
                contentDescription = null,
                modifier = Modifier.size(size = NotekeaDimensions.IconSize),
                tint = MaterialTheme.colorScheme.error
            )

            val failed = when (error) {
                ChatError.Search -> Res.string.chat_failed_search
                ChatError.Clip -> Res.string.chat_page_offline
                is ChatError.Model, null -> Res.string.chat_failed
            }

            Text(
                text = replyString(resource = failed),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        NotekeaButton(
            text = replyString(resource = Res.string.chat_retry),
            onClick = onRetry,
            style = NotekeaButtonStyle.TEXT
        )
    }
}

@Composable
private fun TurnDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = NotekeaDimensions.SpacingL)
            .height(height = NotekeaDimensions.BorderWidth)
            .background(color = MaterialTheme.colorScheme.outlineVariant)
    )
}

@Preview
@Composable
private fun ChatMessagesPreview() {
    NotekeaPreviewThemes {
        Box(
            modifier = Modifier.size(width = 320.dp, height = 420.dp)
        ) { ChatMessages(entries = ChatPreviewData.state.entries, onIntent = {}) }
    }
}

@Preview
@Composable
private fun ChatFailedPreview() {
    NotekeaPreviewThemes { ChatFailed(error = ChatError.Clip) {} }
}
