package io.github.rahilanw4r.momo.ui.assistant

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.rahilanw4r.momo.core.designsystem.components.DestinationChip
import io.github.rahilanw4r.momo.core.designsystem.components.EmptyState
import io.github.rahilanw4r.momo.core.designsystem.components.ErrorState
import io.github.rahilanw4r.momo.core.designsystem.components.MomoMascot
import io.github.rahilanw4r.momo.core.designsystem.theme.MomoMonoStyle
import io.github.rahilanw4r.momo.core.designsystem.theme.MomoSpacing
import io.github.rahilanw4r.momo.core.model.ChatMessage
import io.github.rahilanw4r.momo.core.model.DestinationType
import io.github.rahilanw4r.momo.core.model.MascotState
import io.github.rahilanw4r.momo.core.model.MessageRole
import io.github.rahilanw4r.momo.core.model.MessageStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssistantScreen(
    onOpenProviders: () -> Unit,
    viewModel: AssistantViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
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
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MomoSpacing.sm),
                ) {
                    MomoMascot(state = state.mascotState, size = 32.dp)
                    Column {
                        Text(
                            text = "Momo",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        val selected = state.selectedProvider
                        if (selected != null) {
                            Text(
                                text = selected.modelId,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            },
            actions = {
                val selected = state.selectedProvider
                DestinationChip(
                    destinationType = selected?.destinationType() ?: DestinationType.CLOUD,
                    label = selected?.displayName ?: "No model",
                    onClick = { showModelSheet = true },
                )
                IconButton(onClick = { showHistorySheet = true }) {
                    Icon(Icons.Outlined.History, contentDescription = "Conversation history")
                }
                IconButton(onClick = viewModel::startNewConversation) {
                    Icon(Icons.Outlined.AddComment, contentDescription = "New conversation")
                }
            },
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (state.messages.isEmpty()) {
                val noProvider = state.selectedProvider == null
                EmptyState(
                    mascotState = if (noProvider) MascotState.CURIOUS else state.mascotState,
                    title = if (noProvider) {
                        "Add a model to start"
                    } else {
                        "Hi, I'm Momo. What can I help with?"
                    },
                    message = if (noProvider) {
                        "Connect OpenAI or Gemini with your own API key in Settings. Your key stays encrypted on this device."
                    } else {
                        "Ask a question, draft text, or talk through an idea. Device automation arrives in later milestones."
                    },
                    actionLabel = if (noProvider) "Add provider" else null,
                    onAction = if (noProvider) onOpenProviders else null,
                    modifier = Modifier.align(Alignment.Center),
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        horizontal = MomoSpacing.lg,
                        vertical = MomoSpacing.md,
                    ),
                    verticalArrangement = Arrangement.spacedBy(MomoSpacing.md),
                ) {
                    items(state.messages, key = { it.id }) { msg ->
                        MessageItem(message = msg)
                    }
                }
            }
        }

        if (state.lastError != null) {
            ErrorState(
                title = "Could not complete reply",
                message = state.lastError.orEmpty(),
                actionLabel = "Dismiss",
                onAction = viewModel::clearError,
                modifier = Modifier.padding(horizontal = MomoSpacing.lg, vertical = MomoSpacing.sm),
            )
        }

        ComposerBar(
            draft = state.draft,
            isGenerating = state.isGenerating,
            enabled = state.selectedProvider != null,
            onDraftChange = viewModel::onDraftChange,
            onSend = { viewModel.sendMessage() },
            onStop = viewModel::stopGeneration,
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
                Spacer(Modifier.height(MomoSpacing.sm))
                if (state.providers.isEmpty()) {
                    Text(
                        text = "No providers configured yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    state.providers.forEach { provider ->
                        val selected = provider.id == state.selectedProvider?.id
                        ListItem(
                            headlineContent = { Text(provider.displayName) },
                            supportingContent = { Text("${provider.modelId} · ${provider.destinationLabel()}") },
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
private fun MessageItem(message: ChatMessage) {
    val clipboard = LocalClipboardManager.current
    if (message.role == MessageRole.USER) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            Surface(
                shape = MaterialTheme.shapes.large,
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
                Text(
                    text = "Thinking…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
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
                Text(
                    text = "Failed: ${message.errorSummary}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = MomoSpacing.xs),
                )
            }
            if (message.content.isNotBlank() && message.status != MessageStatus.STREAMING) {
                Row(modifier = Modifier.padding(top = MomoSpacing.xs)) {
                    IconButton(
                        onClick = { clipboard.setText(AnnotatedString(message.content)) },
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            Icons.Outlined.ContentCopy,
                            contentDescription = "Copy reply",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Lightweight renderer separating plain prose and fenced code blocks without heavy dependencies.
 */
@Composable
private fun RichMessageText(text: String) {
    val segments = remember(text) { splitCodeBlocks(text) }
    Column(verticalArrangement = Arrangement.spacedBy(MomoSpacing.sm)) {
        segments.forEach { (isCode, content) ->
            if (isCode) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = content,
                        style = MomoMonoStyle,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(MomoSpacing.md),
                    )
                }
            } else if (content.isNotBlank()) {
                Text(
                    text = content.trim(),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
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
    onStop: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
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
                    Text(if (enabled) "Message Momo…" else "Add a provider in Settings first")
                },
                maxLines = 5,
                shape = MaterialTheme.shapes.large,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { if (!isGenerating) onSend() }),
            )
            if (isGenerating) {
                FilledIconButton(
                    onClick = onStop,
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
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "Send")
                }
            }
        }
    }
}
