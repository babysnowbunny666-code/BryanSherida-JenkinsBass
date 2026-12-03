package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DailyWisdom
import com.example.model.JournalEntry
import com.example.model.MeditationLog
import com.example.model.SacredDirection
import com.example.model.UserProfile
import com.example.ui.components.DirectionPill
import com.example.ui.viewmodel.UiState
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun JournalScreen(
    profileState: UiState<UserProfile?>,
    journalState: UiState<List<JournalEntry>>,
    logsState: UiState<List<MeditationLog>>,
    deepeningEntryId: String?,
    prefilledWisdom: DailyWisdom?,
    onConsumePrefilledWisdom: () -> Unit,
    onSaveEntry: (
        entryId: String?,
        title: String,
        body: String,
        direction: SacredDirection,
        wisdomPrompt: String?,
        onSaved: () -> Unit,
    ) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onDeepenEntry: (JournalEntry) -> Unit,
    onUpdateProfileFocus: (String, String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var editingEntry by remember { mutableStateOf<JournalEntry?>(null) }
    var isEditorOpen by remember { mutableStateOf(false) }
    var pendingWisdomPrompt by remember { mutableStateOf<String?>(null) }
    var pendingDirection by remember { mutableStateOf(SacredDirection.CENTER) }
    var pendingTitle by remember { mutableStateOf("") }
    var showProfileDialog by remember { mutableStateOf(false) }
    var directionFilter by remember { mutableStateOf<SacredDirection?>(null) }

    LaunchedEffect(prefilledWisdom) {
        if (prefilledWisdom != null) {
            editingEntry = null
            pendingTitle = prefilledWisdom.title
            pendingDirection = prefilledWisdom.direction
            pendingWisdomPrompt = prefilledWisdom.contemplationPrompt
            isEditorOpen = true
            onConsumePrefilledWisdom()
        }
    }

    val profile = (profileState as? UiState.Success)?.data
    val logs = (logsState as? UiState.Success)?.data.orEmpty()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                SanctuaryProfilePanel(
                    profile = profile,
                    onEditIntention = { showProfileDialog = true },
                    onSignOut = onSignOut,
                )
            }

            if (logs.isNotEmpty()) {
                item {
                    RecentMeditationsStrip(logs = logs)
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.journal_screen_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = directionFilter == null,
                                onClick = { directionFilter = null },
                                label = { Text("All") },
                                modifier = Modifier.testTag("journal_filter_all"),
                            )
                        }
                        items(SacredDirection.entries) { dir ->
                            FilterChip(
                                selected = directionFilter == dir,
                                onClick = { directionFilter = dir },
                                label = { Text(dir.displayName) },
                                modifier = Modifier.testTag("journal_filter_${dir.name.lowercase()}"),
                            )
                        }
                    }
                }
            }

            when (journalState) {
                UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = journalState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                }
                is UiState.Success -> {
                    val entries = journalState.data.filter {
                        directionFilter == null || it.sacredDirection() == directionFilter
                    }
                    if (entries.isEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(24.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                ),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SelfImprovement,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(36.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.journal_empty_title),
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Text(
                                        text = stringResource(R.string.journal_empty_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    } else {
                        items(entries, key = { it.id }) { entry ->
                            JournalEntryCard(
                                entry = entry,
                                isDeepening = deepeningEntryId == entry.id,
                                onEdit = {
                                    editingEntry = entry
                                    pendingTitle = entry.title
                                    pendingDirection = entry.sacredDirection()
                                    pendingWisdomPrompt = entry.wisdomPrompt
                                    isEditorOpen = true
                                },
                                onDelete = { onDeleteEntry(entry.id) },
                                onDeepen = { onDeepenEntry(entry) },
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }

        FloatingActionButton(
            onClick = {
                editingEntry = null
                pendingTitle = ""
                pendingDirection = SacredDirection.CENTER
                pendingWisdomPrompt = null
                isEditorOpen = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_journal_entry_fab"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.cd_new_reflection),
            )
        }
    }

    if (isEditorOpen) {
        JournalEditorDialog(
            initialEntry = editingEntry,
            initialTitle = pendingTitle,
            initialDirection = pendingDirection,
            wisdomPrompt = pendingWisdomPrompt,
            onDismiss = { isEditorOpen = false },
            onConfirm = { title, body, direction ->
                onSaveEntry(
                    editingEntry?.id,
                    title,
                    body,
                    direction,
                    pendingWisdomPrompt,
                ) {
                    isEditorOpen = false
                }
            },
        )
    }

    if (showProfileDialog && profile != null) {
        ProfileFocusDialog(
            currentName = profile.displayName,
            currentFocus = profile.spiritFocus,
            onDismiss = { showProfileDialog = false },
            onSave = { name, focus ->
                onUpdateProfileFocus(name, focus)
                showProfileDialog = false
            },
        )
    }
}

@Composable
private fun SanctuaryProfilePanel(
    profile: UserProfile?,
    onEditIntention: () -> Unit,
    onSignOut: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.sanctuary_portrait),
                    contentDescription = stringResource(R.string.cd_sanctuary_portrait),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile?.displayName ?: stringResource(R.string.default_seeker_name),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = profile?.spiritFocus?.ifBlank { null }
                            ?: stringResource(R.string.default_spirit_focus),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("sign_out_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = stringResource(R.string.cd_sign_out),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${profile?.totalMeditationMinutes ?: 0} min • ${profile?.sessionsCompleted ?: 0} sessions",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = onEditIntention,
                    enabled = profile != null,
                    modifier = Modifier.testTag("edit_intention_button"),
                ) {
                    Text(stringResource(R.string.action_edit_intention))
                }
            }
        }
    }
}

@Composable
private fun RecentMeditationsStrip(logs: List<MeditationLog>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.recent_chants_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(logs.take(10), key = { it.id }) { log ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = log.chantTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Text(
                            text = "${log.durationMinutes} min • ${log.sacredDirection().displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun JournalEntryCard(
    entry: JournalEntry,
    isDeepening: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDeepen: () -> Unit,
) {
    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }
    val displayTimestamp = entry.updatedAt ?: entry.createdAt ?: Timestamp.now()
    val dateLabel = remember(displayTimestamp) { dateFormat.format(displayTimestamp.toDate()) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("journal_entry_${entry.id}"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DirectionPill(direction = entry.sacredDirection())
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit reflection")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete reflection")
                    }
                }
            }

            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            entry.wisdomPrompt?.takeIf { it.isNotBlank() }?.let { prompt ->
                Text(
                    text = "Prompt: $prompt",
                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Text(
                text = entry.reflectionText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            entry.aiInsight?.takeIf { it.isNotBlank() }?.let { insight ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                            Text(
                                text = stringResource(R.string.journal_ai_insight_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }
                        Text(
                            text = insight,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }
            }

            if (entry.aiInsight.isNullOrBlank()) {
                OutlinedButton(
                    onClick = onDeepen,
                    enabled = !isDeepening,
                    modifier = Modifier.testTag("deepen_entry_${entry.id}"),
                ) {
                    if (isDeepening) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.contemplation_thinking_status))
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_deepen_reflection))
                    }
                }
            }
        }
    }
}

@Composable
private fun JournalEditorDialog(
    initialEntry: JournalEntry?,
    initialTitle: String,
    initialDirection: SacredDirection,
    wisdomPrompt: String?,
    onDismiss: () -> Unit,
    onConfirm: (title: String, body: String, direction: SacredDirection) -> Unit,
) {
    var title by remember(initialEntry, initialTitle) { mutableStateOf(initialEntry?.title ?: initialTitle) }
    var body by remember(initialEntry) { mutableStateOf(initialEntry?.reflectionText.orEmpty()) }
    var direction by remember(initialEntry, initialDirection) {
        mutableStateOf(initialEntry?.sacredDirection() ?: initialDirection)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialEntry == null) {
                    stringResource(R.string.dialog_new_reflection)
                } else {
                    stringResource(R.string.dialog_edit_reflection)
                }
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                wisdomPrompt?.takeIf { it.isNotBlank() }?.let { prompt ->
                    Text(
                        text = prompt,
                        style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(120) },
                    label = { Text(stringResource(R.string.label_reflection_title)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("journal_title_input"),
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it.take(4000) },
                    label = { Text(stringResource(R.string.label_reflection_body)) },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("journal_body_input"),
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(SacredDirection.entries) { dir ->
                        FilterChip(
                            selected = direction == dir,
                            onClick = { direction = dir },
                            label = { Text(dir.displayName) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, body, direction) },
                enabled = title.isNotBlank() && body.isNotBlank(),
                modifier = Modifier.testTag("journal_save_button"),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun ProfileFocusDialog(
    currentName: String,
    currentFocus: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    var name by remember(currentName) { mutableStateOf(currentName) }
    var focus by remember(currentFocus) { mutableStateOf(currentFocus) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_sanctuary_intention)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(80) },
                    label = { Text(stringResource(R.string.label_display_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = focus,
                    onValueChange = { focus = it.take(100) },
                    label = { Text(stringResource(R.string.label_spirit_focus)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, focus) },
                enabled = name.isNotBlank(),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
