package io.github.rahilanw4r.momo.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lan
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.rahilanw4r.momo.BuildConfig
import io.github.rahilanw4r.momo.core.designsystem.components.MomoButton
import io.github.rahilanw4r.momo.core.designsystem.components.MomoCard
import io.github.rahilanw4r.momo.core.designsystem.components.MomoMascot
import io.github.rahilanw4r.momo.core.designsystem.components.MomoSectionHeader
import io.github.rahilanw4r.momo.core.designsystem.theme.MomoSpacing
import io.github.rahilanw4r.momo.core.designsystem.theme.MomoTheme
import io.github.rahilanw4r.momo.core.model.DestinationType
import io.github.rahilanw4r.momo.core.model.MascotState
import io.github.rahilanw4r.momo.core.model.ProviderType
import io.github.rahilanw4r.momo.core.model.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsRootScreen(
    viewModel: SettingsViewModel,
    onOpenProviders: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenGeneral: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val providerSummary = when (val count = state.providers.size) {
        0 -> "Not configured yet"
        1 -> "1 provider configured"
        else -> "$count providers configured"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        TopAppBar(
            title = { Text("Settings") },
            windowInsets = WindowInsets(0, 0, 0, 0),
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MomoSpacing.lg, vertical = MomoSpacing.md),
            verticalArrangement = Arrangement.spacedBy(MomoSpacing.md),
        ) {
            SettingsSection(title = "AI & Models") {
                ListItem(
                    headlineContent = { Text("AI providers") },
                    supportingContent = { Text(providerSummary) },
                    leadingContent = { Icon(Icons.Outlined.Cloud, contentDescription = null) },
                    trailingContent = { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null) },
                    modifier = Modifier.clickable(onClick = onOpenProviders),
                )
            }

            SettingsSection(title = "Privacy & Security") {
                ListItem(
                    headlineContent = { Text("Privacy & data") },
                    supportingContent = { Text("Local storage, clearing history and encrypted keys") },
                    leadingContent = { Icon(Icons.Outlined.Security, contentDescription = null) },
                    trailingContent = { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null) },
                    modifier = Modifier.clickable(onClick = onOpenPrivacy),
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                ListItem(
                    headlineContent = { Text("Permissions & limits") },
                    supportingContent = { Text("What this build can and cannot access") },
                    leadingContent = { Icon(Icons.Outlined.Info, contentDescription = null) },
                    trailingContent = { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null) },
                    modifier = Modifier.clickable(onClick = onOpenPermissions),
                )
            }

            SettingsSection(title = "Preferences") {
                ListItem(
                    headlineContent = { Text("Appearance") },
                    supportingContent = { Text("Light, dark, and dynamic colour") },
                    leadingContent = { Icon(Icons.Outlined.Palette, contentDescription = null) },
                    trailingContent = { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null) },
                    modifier = Modifier.clickable(onClick = onOpenGeneral),
                )
            }

            SettingsSection(title = "About") {
                ListItem(
                    headlineContent = { Text("About Momo") },
                    supportingContent = { Text("Version ${BuildConfig.VERSION_NAME} · Apache 2.0") },
                    leadingContent = { Icon(Icons.Outlined.Info, contentDescription = null) },
                    trailingContent = { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null) },
                    modifier = Modifier.clickable(onClick = onOpenAbout),
                )
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MomoSpacing.xs)) {
        MomoSectionHeader(title = title)
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column { content() }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProvidersScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onAddProvider: () -> Unit,
    onEditProvider: (String) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text("AI providers") },
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    viewModel.startNewProvider()
                    onAddProvider()
                },
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Add provider")
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            if (state.providers.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(MomoSpacing.xl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    MomoMascot(state = MascotState.CURIOUS, size = 96.dp)
                    Spacer(Modifier.height(MomoSpacing.md))
                    Text("No providers configured yet", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(MomoSpacing.xs))
                    Text(
                        "Tap + to add OpenAI, Gemini, Anthropic, OpenRouter, or a local Ollama server. API keys are encrypted with Android Keystore.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                state.providers.forEach { provider ->
                    ListItem(
                        headlineContent = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(MomoSpacing.sm),
                            ) {
                                Text(provider.displayName)
                                if (provider.isDefault) {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    ) {
                                        Text(
                                            text = "Default",
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                        },
                        supportingContent = {
                            Text("${provider.modelId} · ${provider.destinationLabel()}")
                        },
                        leadingContent = {
                            Icon(
                                if (provider.destinationType() == DestinationType.LOCAL_NETWORK) {
                                    Icons.Outlined.Lan
                                } else {
                                    Icons.Outlined.Cloud
                                },
                                contentDescription = null,
                            )
                        },
                        trailingContent = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (provider.isDefault) {
                                    Icon(
                                        Icons.Outlined.Check,
                                        contentDescription = "Default",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                IconButton(onClick = { viewModel.deleteProvider(provider.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete")
                                }
                            }
                        },
                        modifier = Modifier.clickable {
                            viewModel.startEditProvider(provider.id)
                            onEditProvider(provider.id)
                        },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProviderConfigScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val editor = state.editor
    var revealKey by remember { mutableStateOf(false) }
    var showAdvancedEndpoint by remember(editor.type) {
        mutableStateOf(editor.type == ProviderType.OLLAMA)
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(if (editor.editingId == null) "Add provider" else "Edit provider") },
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    val editingId = editor.editingId
                    if (editingId != null) {
                        IconButton(
                            onClick = {
                                viewModel.deleteProvider(editingId)
                                onBack()
                            },
                        ) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete provider",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding(),
            ) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = MomoSpacing.lg, vertical = MomoSpacing.md),
                        horizontalArrangement = Arrangement.spacedBy(MomoSpacing.sm),
                    ) {
                        OutlinedButton(
                            onClick = viewModel::testEditorConnection,
                            enabled = !editor.isTesting,
                            modifier = Modifier.weight(1f),
                        ) {
                            if (editor.isTesting) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Text("Test connection")
                            }
                        }
                        MomoButton(
                            onClick = { viewModel.saveEditorProvider(onSaved = onBack) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Save")
                        }
                    }
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MomoSpacing.lg, vertical = MomoSpacing.md),
            verticalArrangement = Arrangement.spacedBy(MomoSpacing.md),
        ) {
            MomoSectionHeader(title = "Provider")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(MomoSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(MomoSpacing.xs),
            ) {
                ProviderType.entries.forEach { type ->
                    FilterChip(
                        selected = editor.type == type,
                        onClick = { viewModel.updateEditorType(type) },
                        label = { Text(type.displayName) },
                    )
                }
            }

            OutlinedTextField(
                value = editor.displayName,
                onValueChange = viewModel::updateEditorDisplayName,
                label = { Text("Display name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = editor.apiKey,
                onValueChange = viewModel::updateEditorApiKey,
                label = {
                    Text(
                        when {
                            !editor.type.requiresApiKey -> "API key (optional)"
                            editor.hasSavedKey -> "API key (blank keeps saved key)"
                            else -> "API key"
                        },
                    )
                },
                supportingText = {
                    Text(editor.type.keyHelpHint)
                },
                singleLine = true,
                visualTransformation = if (revealKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { revealKey = !revealKey }) {
                        Icon(
                            if (revealKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (revealKey) "Hide key" else "Show key",
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = editor.modelId,
                onValueChange = viewModel::updateEditorModelId,
                label = { Text("Model ID") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Column(verticalArrangement = Arrangement.spacedBy(MomoSpacing.xs)) {
                Text(
                    text = "Latest models",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(MomoSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(MomoSpacing.xs),
                ) {
                    editor.type.suggestedModels.forEach { model ->
                        SuggestionChip(
                            onClick = { viewModel.updateEditorModelId(model) },
                            label = { Text(model, style = MaterialTheme.typography.labelMedium) },
                        )
                    }
                }
            }

            // Advanced endpoint section (collapsed by default for cloud providers).
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showAdvancedEndpoint = !showAdvancedEndpoint }
                    .padding(vertical = MomoSpacing.xs),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Advanced endpoint",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Icon(
                    if (showAdvancedEndpoint) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            AnimatedVisibility(visible = showAdvancedEndpoint) {
                Column(verticalArrangement = Arrangement.spacedBy(MomoSpacing.xs)) {
                    OutlinedTextField(
                        value = editor.baseUrl,
                        onValueChange = viewModel::updateEditorBaseUrl,
                        label = { Text("Base URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (editor.baseUrl.trim().startsWith("http://", ignoreCase = true)) {
                        Text(
                            text = "Warning: unencrypted http:// URL. Android blocks cleartext HTTP by default; use HTTPS or a LAN reverse proxy.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MomoTheme.extended.attention,
                        )
                    }
                }
            }

            Text(
                text = "Keys are encrypted at rest with Android Keystore (AES-256-GCM) and never logged.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (editor.testStatusMessage != null) {
                MomoCard(
                    containerColor = if (editor.testIsError) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MomoTheme.extended.successContainer
                    },
                    border = null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = editor.testStatusMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (editor.testIsError) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MomoTheme.extended.onSuccessContainer
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacySettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var confirmClearAll by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text("Privacy & data") },
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(MomoSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(MomoSpacing.md),
        ) {
            Text(
                "Messages are sent only to the provider you select. Backups are disabled in the app manifest.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = viewModel::clearConversations,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Clear all conversations")
            }
            OutlinedButton(
                onClick = { confirmClearAll = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Delete all data and encrypted keys", color = MaterialTheme.colorScheme.error)
            }
            if (state.statusNotice != null) {
                Text(
                    text = state.statusNotice.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }

    if (confirmClearAll) {
        AlertDialog(
            onDismissRequest = { confirmClearAll = false },
            title = { Text("Delete all local data?") },
            text = { Text("This deletes all conversations, provider configurations, preferences, and encrypted API keys.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearAllData()
                        confirmClearAll = false
                    },
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearAll = false }) { Text("Cancel") }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeneralSettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text("Appearance") },
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(MomoSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(MomoSpacing.md),
        ) {
            Text("Theme", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(MomoSpacing.sm)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.preferences.themeMode == mode,
                        onClick = { viewModel.setThemeMode(mode) },
                        label = {
                            Text(
                                when (mode) {
                                    ThemeMode.SYSTEM -> "System"
                                    ThemeMode.LIGHT -> "Light"
                                    ThemeMode.DARK -> "Dark"
                                },
                            )
                        },
                    )
                }
            }
            HorizontalDivider()
            ListItem(
                headlineContent = { Text("Dynamic colour (Android 12+)") },
                supportingContent = { Text("Off by default to keep Momo's warm cream and teal palette") },
                trailingContent = {
                    Switch(
                        checked = state.preferences.useDynamicColor,
                        onCheckedChange = viewModel::setDynamicColor,
                    )
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionsScreen(onBack: () -> Unit) {
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text("Permissions & limits") },
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MomoSpacing.lg, vertical = MomoSpacing.md),
            verticalArrangement = Arrangement.spacedBy(MomoSpacing.md),
        ) {
            SettingsSection(title = "Active in this build") {
                ListItem(
                    headlineContent = { Text("Internet access") },
                    supportingContent = { Text("Required to connect to the AI provider endpoint you configure.") },
                    trailingContent = {
                        Text("Granted", style = MaterialTheme.typography.labelMedium, color = MomoTheme.extended.success)
                    },
                )
            }
            SettingsSection(title = "Not requested in this build") {
                ListItem(
                    headlineContent = { Text("Microphone") },
                    supportingContent = { Text("Reserved for future voice input (Milestone 4).") },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                ListItem(
                    headlineContent = { Text("Notifications") },
                    supportingContent = { Text("Reserved for future task progress and approval alerts.") },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                ListItem(
                    headlineContent = { Text("Accessibility service") },
                    supportingContent = { Text("Not declared or enabled. Momo never claims to be an accessibility tool.") },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(onBack: () -> Unit) {
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text("About Momo") },
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(MomoSpacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(MomoSpacing.md),
        ) {
            MomoMascot(state = MascotState.HAPPY, size = 128.dp)
            Text("Momo", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Your little AI companion.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text("Version ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelMedium)
            Text(
                "Open-source under the Apache License 2.0.\nSee THIRD_PARTY_NOTICES.md for open-source attributions.\nhttps://github.com/rahilanw4r/Momo",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
