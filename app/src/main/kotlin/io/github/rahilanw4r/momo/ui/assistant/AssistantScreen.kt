package io.github.rahilanw4r.momo.ui.assistant

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Lan
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.rahilanw4r.momo.core.designsystem.components.MomoButton
import io.github.rahilanw4r.momo.core.designsystem.components.MomoLoadingIndicator
import io.github.rahilanw4r.momo.core.designsystem.components.MomoMascot
import io.github.rahilanw4r.momo.core.designsystem.theme.MomoMonoStyle
import io.github.rahilanw4r.momo.core.designsystem.theme.MomoSpacing
import io.github.rahilanw4r.momo.core.designsystem.theme.MomoTheme
import io.github.rahilanw4r.momo.core.model.ChatMessage
import io.github.rahilanw4r.momo.core.model.DestinationType
import io.github.rahilanw4r.momo.core.model.MascotState
import io.github.rahilanw4r.momo.core.model.MessageRole
import io.github.rahilanw4r.momo.core.model.MessageStatus
import kotlinx.coroutines.delay

private val starterPrompts = listOf(
    "Summarize the pros and cons of local AI",
    "Help me plan my week clearly",
    "Explain Kotlin coroutines simply",
    "Draft a polite follow-up message",
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AssistantScreen(
    onOpenProviders: () -> Unit,
    onOpenTask: (String) -> Unit = {},
    viewModel: AssistantViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    var showModelSheet by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(state.messages.size, state.messages.lastOrNull()?.content?.length) {
        if (state.messages.isNotEmpty()) {
            listState.scrollToItem(state.messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        TopAppBar(
            windowInsets = WindowInsets(0, 0, 0, 0),
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MomoSpacing.sm),
                ) {
                    MomoMascot(
                        state = state.mascotState,
                        size = 36.dp,
                        contentDescription = state.mascotState.label,
                    )
                    Column {
                        Text(
                            text = "Momo",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                        )
                        val selected = state.selectedProvider
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.clickable { showModelSheet = true },
                        ) {
                            val icon = when (selected?.destinationType()) {
                                DestinationType.ON_DEVICE -> Icons.Outlined.PhoneAndroid
                                DestinationType.LOCAL_NETWORK -> Icons.Outlined.Lan
                                DestinationType.CLOUD, null -> Icons.Outlined.Cloud
                            }
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = selected?.let { "${it.displayName} · ${it.modelId}" }
                                    ?: "Choose a model",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Icon(
                                imageVector = Icons.Outlined.KeyboardArrowDown,
                                contentDescription = "Switch model",
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            },
            actions = {
                IconButton(onClick = { showHistorySheet = true }) {
                    Icon(Icons.Outlined.History, contentDescription = "Conversation history")
                }
                IconButton(onClick = viewModel::startNewConversation) {
                    Icon(Icons.Outlined.AddComment, contentDescription = "New conversation")
                }
            },
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (state.messages.isEmpty()) {
                val noProvider = state.selectedProvider == null
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = MomoSpacing.xl, vertical = MomoSpacing.xl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    MomoMascot(
                        state = if (noProvider) MascotState.CURIOUS else state.mascotState,
                        size = 112.dp,
                    )
                    Spacer(Modifier.height(MomoSpacing.lg))
                    Text(
                        text = if (noProvider) "Connect a model to start" else "Hi, I'm Momo.",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(MomoSpacing.sm))
                    Text(
                        text = if (noProvider) {
                            "Add OpenAI, Gemini, Anthropic, OpenRouter, or a local Ollama endpoint in Settings. Keys stay encrypted on this device."
                        } else {
                            "Ask anything, draft ideas, or work through a question. Device actions are coming in later milestones."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 360.dp),
                    )
                    Spacer(Modifier.height(MomoSpacing.xl))
                    if (noProvider) {
                        MomoButton(onClick = onOpenProviders) {
                            Text("Add AI provider")
                        }
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(MomoSpacing.sm, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(MomoSpacing.xs),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            starterPrompts.forEach { prompt ->
                                AssistChip(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.sendMessage(overrideText = prompt)
                                    },
                                    label = { Text(prompt, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        horizontal = MomoSpacing.lg,
                        vertical = MomoSpacing.lg,
                    ),
                    verticalArrangement = Arrangement.spacedBy(MomoSpacing.lg),
                ) {
                    itemsIndexed(state.messages, key = { _, msg -> msg.id }) { index, msg ->
                        val isLastAssistant = index == state.messages.lastIndex && msg.role == MessageRole.ASSISTANT
                        MessageItem(
                            message = msg,
                            showRegenerate = isLastAssistant && !state.isGenerating,
                            onRetry = viewModel::retryLastUserMessage,
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = state.lastError != null) {
            CompactErrorBanner(
                message = state.lastError.orEmpty(),
                onRetry = if (state.messages.any { it.role == MessageRole.USER }) {
                    viewModel::retryLastUserMessage
                } else {
                    null
                },
                onDismiss = viewModel::clearError,
                modifier = Modifier.padding(horizontal = MomoSpacing.md, vertical = MomoSpacing.xs),
            )
        }

        ComposerBar(
            draft = state.draft,
            isGenerating = state.isGenerating,
            enabled = state.selectedProvider != null,
            onDraftChange = viewModel::onDraftChange,
            onSend = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.sendMessage()
            },
            onRunAsTask = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.submitAgentTask(onCreated = onOpenTask)
            },
            onStop = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.stopGeneration()
            },
        )
    }

    if (showModelSheet) {
        ModalBottomSheet(onDismissRequest = { showModelSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MomoSpacing.lg)
                    .padding(bottom = MomoSpacing.xl),
            ) {
                Text("Choose a model", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(MomoSpacing.xs))
                Text(
                    text = "Requests go only to the selected provider.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(MomoSpacing.md))
                if (state.providers.isEmpty()) {
                    Text(
                        text = "No providers configured yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = MomoSpacing.md),
                    )
                } else {
                    state.providers.forEach { provider ->
                        val selected = provider.id == state.selectedProvider?.id
                        ListItem(
                            headlineContent = { Text(provider.displayName) },
                            supportingContent = { Text("${provider.modelId} · ${provider.destinationLabel()}") },
                            leadingContent = {
                                val icon = when (provider.destinationType()) {
                                    DestinationType.ON_DEVICE -> Icons.Outlined.PhoneAndroid
                                    DestinationType.LOCAL_NETWORK -> Icons.Outlined.Lan
                                    DestinationType.CLOUD -> Icons.Outlined.Cloud
                                }
                                Icon(icon, contentDescription = null)
                            },
                            trailingContent = {
                                if (selected) {
                                    Icon(
                                        Icons.Outlined.Check,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            },
                            modifier = Modifier.clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.selectProvider(provider.id)
                                showModelSheet = false
                            },
                        )
                    }
                }
                Spacer(Modifier.height(MomoSpacing.md))
                OutlinedButton(
                    onClick = {
                        showModelSheet = false
                        onOpenProviders()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Manage providers")
                }
            }
        }
    }

    if (showHistorySheet) {
        ModalBottomSheet(onDismissRequest = { showHistorySheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MomoSpacing.lg)
                    .padding(bottom = MomoSpacing.xl),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Conversations", style = MaterialTheme.typography.titleLarge)
                    TextButton(
                        onClick = {
                            viewModel.startNewConversation()
                            showHistorySheet = false
                        },
                    ) {
                        Text("New chat")
                    }
                }
                if (state.conversations.isEmpty()) {
                    Text(
                        text = "No conversations yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = MomoSpacing.lg),
                    )
                } else {
                    state.conversations.forEach { conv ->
                        ListItem(
                            headlineContent = {
                                Text(conv.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            },
                            supportingContent = conv.activeModelId?.let { { Text(it) } },
                            trailingContent = {
                                IconButton(onClick = { viewModel.deleteConversation(conv.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete conversation")
                                }
                            },
                            modifier = Modifier.clickable {
                                viewModel.selectConversation(conv.id)
                                showHistorySheet = false
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactErrorBanner(
    message: String,
    onRetry: (() -> Unit)?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember(message) { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Row(
            modifier = Modifier.padding(start = MomoSpacing.md, top = MomoSpacing.sm, bottom = MomoSpacing.sm, end = MomoSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MomoSpacing.sm),
        ) {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = if (expanded) 8 else 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (onRetry != null) {
                IconButton(onClick = onRetry, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Retry",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Dismiss error",
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun MessageItem(
    message: ChatMessage,
    showRegenerate: Boolean,
    onRetry: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current
    var copied by remember(message.id) { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1600)
            copied = false
        }
    }

    if (message.role == MessageRole.USER) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.widthIn(max = 320.dp),
            ) {
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = MomoSpacing.lg, vertical = MomoSpacing.md),
                )
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (message.content.isBlank() && message.status == MessageStatus.STREAMING) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MomoSpacing.sm),
                ) {
                    MomoLoadingIndicator()
                    Text(
                        text = "Thinking…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else if (message.content.isNotBlank()) {
                RichMessageText(text = message.content)
            }

            if (message.status == MessageStatus.STOPPED) {
                Text(
                    text = "Stopped",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = MomoSpacing.xs),
                )
            } else if (message.status == MessageStatus.FAILED && !message.errorSummary.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MomoSpacing.xs),
                    modifier = Modifier.padding(top = MomoSpacing.xs),
                ) {
                    Text(
                        text = message.errorSummary.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    TextButton(
                        onClick = onRetry,
                        contentPadding = PaddingValues(horizontal = MomoSpacing.sm, vertical = 0.dp),
                    ) {
                        Text("Retry", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            if (message.content.isNotBlank() && message.status != MessageStatus.STREAMING) {
                Row(
                    modifier = Modifier.padding(top = MomoSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(message.content))
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            copied = true
                        },
                        modifier = Modifier.size(30.dp),
                    ) {
                        Icon(
                            imageVector = if (copied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                            contentDescription = if (copied) "Copied" else "Copy reply",
                            modifier = Modifier.size(15.dp),
                            tint = if (copied) MomoTheme.extended.success else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (showRegenerate && message.status != MessageStatus.FAILED) {
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onRetry()
                            },
                            modifier = Modifier.size(30.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Regenerate reply",
                                modifier = Modifier.size(15.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (!message.modelId.isNullOrBlank()) {
                        Spacer(Modifier.width(MomoSpacing.xs))
                        Text(
                            text = message.modelId.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RichMessageText(text: String) {
    val blocks = remember(text) { parseMarkdownBlocks(text) }
    Column(verticalArrangement = Arrangement.spacedBy(MomoSpacing.sm)) {
        blocks.forEach { block ->
            when (block) {
                is MarkdownBlock.Heading -> Text(
                    text = renderInlineMarkdown(block.text),
                    style = when (block.level) {
                        1 -> MaterialTheme.typography.titleLarge
                        2 -> MaterialTheme.typography.titleMedium
                        else -> MaterialTheme.typography.titleMedium
                    },
                    color = MaterialTheme.colorScheme.onSurface,
                )
                is MarkdownBlock.Paragraph -> Text(
                    text = renderInlineMarkdown(block.text),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                is MarkdownBlock.BulletItem -> Row(
                    horizontalArrangement = Arrangement.spacedBy(MomoSpacing.sm),
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = renderInlineMarkdown(block.text),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                is MarkdownBlock.NumberedItem -> Row(
                    horizontalArrangement = Arrangement.spacedBy(MomoSpacing.sm),
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(
                        text = "${block.index}.",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = renderInlineMarkdown(block.text),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                is MarkdownBlock.Blockquote -> Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(MomoSpacing.sm),
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(2.dp),
                        modifier = Modifier
                            .width(3.dp)
                            .height(22.dp),
                    ) {}
                    Text(
                        text = renderInlineMarkdown(block.text),
                        style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                is MarkdownBlock.HorizontalRule -> HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(vertical = MomoSpacing.xs),
                )
                is MarkdownBlock.Table -> Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(MomoSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(MomoSpacing.xs),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(MomoSpacing.lg)) {
                            block.headers.forEach { h ->
                                Text(
                                    text = h,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.widthIn(min = 72.dp),
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        block.rows.forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(MomoSpacing.lg)) {
                                row.forEach { cell ->
                                    Text(
                                        text = cell,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.widthIn(min = 72.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                is MarkdownBlock.CodeBlock -> SyntaxCodeBlock(
                    language = block.language,
                    code = block.code,
                )
            }
        }
    }
}

@Composable
private fun SyntaxCodeBlock(
    language: String?,
    code: String,
) {
    val clipboard = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current
    var copied by remember(code) { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1500)
            copied = false
        }
    }

    val keywordColor = MaterialTheme.colorScheme.primary
    val stringColor = MomoTheme.extended.success
    val commentColor = MaterialTheme.colorScheme.outline
    val numberColor = MomoTheme.extended.attention
    val plainColor = MaterialTheme.colorScheme.onSurface

    val highlighted = remember(code, language, keywordColor, stringColor, commentColor, numberColor, plainColor) {
        buildAnnotatedString {
            tokenizeCode(code, language).forEach { token ->
                val color = when (token.type) {
                    SyntaxTokenType.KEYWORD -> keywordColor
                    SyntaxTokenType.STRING -> stringColor
                    SyntaxTokenType.COMMENT -> commentColor
                    SyntaxTokenType.NUMBER -> numberColor
                    SyntaxTokenType.PLAIN -> plainColor
                }
                pushStyle(
                    SpanStyle(
                        color = color,
                        fontWeight = if (token.type == SyntaxTokenType.KEYWORD) FontWeight.Medium else FontWeight.Normal,
                    ),
                )
                append(token.text)
                pop()
            }
        }
    }

    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MomoSpacing.md, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = language?.lowercase() ?: "code",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                IconButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(code))
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        copied = true
                    },
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = if (copied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                        contentDescription = if (copied) "Copied code" else "Copy code",
                        modifier = Modifier.size(14.dp),
                        tint = if (copied) MomoTheme.extended.success else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Text(
                text = highlighted,
                style = MomoMonoStyle,
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(MomoSpacing.md),
            )
        }
    }
}

@Composable
private fun renderInlineMarkdown(input: String): AnnotatedString {
    val inlineCodeBg = MaterialTheme.colorScheme.surfaceContainerHigh
    return remember(input, inlineCodeBg) {
        buildAnnotatedString {
            var i = 0
            while (i < input.length) {
                when {
                    input.startsWith("**", i) -> {
                        val end = input.indexOf("**", i + 2)
                        if (end != -1) {
                            pushStyle(SpanStyle(fontWeight = FontWeight.SemiBold))
                            append(input.substring(i + 2, end))
                            pop()
                            i = end + 2
                        } else {
                            append('*')
                            i++
                        }
                    }
                    input[i] == '`' -> {
                        val end = input.indexOf('`', i + 1)
                        if (end != -1) {
                            pushStyle(
                                SpanStyle(
                                    fontFamily = FontFamily.Monospace,
                                    background = inlineCodeBg,
                                ),
                            )
                            append(input.substring(i + 1, end))
                            pop()
                            i = end + 1
                        } else {
                            append('`')
                            i++
                        }
                    }
                    input[i] == '*' -> {
                        val end = input.indexOf('*', i + 1)
                        if (end != -1 && end > i + 1) {
                            pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                            append(input.substring(i + 1, end))
                            pop()
                            i = end + 1
                        } else {
                            append('*')
                            i++
                        }
                    }
                    else -> {
                        append(input[i])
                        i++
                    }
                }
            }
        }
    }
}

internal fun splitCodeBlocks(input: String): List<Pair<Boolean, String>> {
    val result = mutableListOf<Pair<Boolean, String>>()
    val parts = input.split("```")
    parts.forEachIndexed { index, part ->
        val isCode = index % 2 == 1
        val cleaned = if (isCode) {
            val firstNewline = part.indexOf('\n')
            if (firstNewline != -1 && firstNewline < 20 && part.substring(0, firstNewline).all { it.isLetterOrDigit() || it == '-' || it == '_' }) {
                part.substring(firstNewline + 1)
            } else {
                part
            }
        } else {
            part
        }
        if (cleaned.isNotEmpty()) {
            result.add(isCode to cleaned)
        }
    }
    return result
}

@Composable
private fun ComposerBar(
    draft: String,
    isGenerating: Boolean,
    enabled: Boolean,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    onRunAsTask: () -> Unit,
    onStop: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            if (enabled && !isGenerating && draft.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = MomoSpacing.md)
                        .padding(top = MomoSpacing.xs),
                    horizontalArrangement = Arrangement.Start,
                ) {
                    androidx.compose.material3.AssistChip(
                        onClick = onRunAsTask,
                        label = { Text("Run as task", style = MaterialTheme.typography.labelMedium) },
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MomoSpacing.md, vertical = MomoSpacing.sm),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(MomoSpacing.sm),
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = onDraftChange,
                    modifier = Modifier.weight(1f),
                    placeholder = {
                        Text(
                            if (enabled) "Message Momo…" else "Add a provider in Settings first",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    maxLines = 5,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { if (!isGenerating) onSend() }),
                )
                if (isGenerating) {
                    FilledIconButton(
                        onClick = onStop,
                        shape = CircleShape,
                        modifier = Modifier.size(48.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                    ) {
                        Icon(Icons.Outlined.Stop, contentDescription = "Stop")
                    }
                } else {
                    FilledIconButton(
                        onClick = onSend,
                        enabled = enabled && draft.isNotBlank(),
                        shape = CircleShape,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "Send")
                    }
                }
            }
        }
    }
}
