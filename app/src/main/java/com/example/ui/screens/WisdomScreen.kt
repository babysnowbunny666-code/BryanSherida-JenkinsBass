package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DailyWisdom
import com.example.model.SacredDirection
import com.example.ui.components.DirectionPill
import com.example.ui.viewmodel.ContemplationUiState

private val suggestedPrompts = listOf(
    "How can I find stillness and humility during a difficult transition?",
    "Guide me through a Four Directions reflection to release lingering anxiety.",
    "How do the Seven Sacred Teachings help heal strained relationships?",
    "Create a gentle evening gratitude meditation honoring water and breath.",
)

@Composable
fun WisdomScreen(
    todaysWisdom: DailyWisdom,
    allWisdoms: List<DailyWisdom>,
    contemplationState: ContemplationUiState,
    initialPromptFromHome: String?,
    onConsumeInitialPrompt: () -> Unit,
    onAskContemplation: (String, SacredDirection) -> Unit,
    onResetContemplation: () -> Unit,
    onSaveContemplationToJournal: (String, String, SacredDirection) -> Unit,
    onReflectWisdomInJournal: (DailyWisdom) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedDirection by remember { mutableStateOf(todaysWisdom.direction) }
    var queryInput by remember { mutableStateOf("") }

    LaunchedEffect(initialPromptFromHome) {
        if (!initialPromptFromHome.isNullOrBlank()) {
            queryInput = initialPromptFromHome
            onAskContemplation(initialPromptFromHome, selectedDirection)
            onConsumeInitialPrompt()
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.wisdom_screen_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = stringResource(R.string.wisdom_screen_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Deep Contemplation (High Thinking Mode) Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = stringResource(R.string.deep_contemplation_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = stringResource(R.string.deep_contemplation_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(SacredDirection.entries) { dir ->
                                FilterChip(
                                    selected = selectedDirection == dir,
                                    onClick = { selectedDirection = dir },
                                    label = { Text(dir.displayName) },
                                    modifier = Modifier.testTag("wisdom_dir_${dir.name.lowercase()}"),
                                )
                            }
                        }

                        OutlinedTextField(
                            value = queryInput,
                            onValueChange = { queryInput = it },
                            label = { Text(stringResource(R.string.contemplation_input_label)) },
                            placeholder = { Text(stringResource(R.string.contemplation_input_placeholder)) },
                            minLines = 2,
                            maxLines = 5,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("contemplation_query_input"),
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(suggestedPrompts) { prompt ->
                                SuggestionChip(
                                    onClick = {
                                        queryInput = prompt
                                        onAskContemplation(prompt, selectedDirection)
                                    },
                                    label = {
                                        Text(
                                            text = prompt.take(36) + "…",
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    },
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = { onAskContemplation(queryInput, selectedDirection) },
                                enabled = queryInput.isNotBlank() &&
                                    contemplationState !is ContemplationUiState.Loading &&
                                    contemplationState !is ContemplationUiState.Streaming,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("contemplation_submit_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Send,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.action_seek_wisdom))
                            }
                            if (contemplationState !is ContemplationUiState.Idle) {
                                OutlinedButton(
                                    onClick = {
                                        queryInput = ""
                                        onResetContemplation()
                                    },
                                    modifier = Modifier.testTag("contemplation_clear_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = contemplationState !is ContemplationUiState.Idle) {
                            ContemplationResultPanel(
                                state = contemplationState,
                                onSaveToJournal = { prompt, text ->
                                    onSaveContemplationToJournal(prompt, text, selectedDirection)
                                },
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = stringResource(R.string.daily_teachings_deck_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            items(allWisdoms, key = { it.id }) { wisdom ->
                val isToday = wisdom.id == todaysWisdom.id
                WisdomTeachingCard(
                    wisdom = wisdom,
                    isToday = isToday,
                    onReflectInJournal = { onReflectWisdomInJournal(wisdom) },
                    onContemplate = {
                        selectedDirection = wisdom.direction
                        val q = "Help me deeply reflect on '${wisdom.title}': ${wisdom.contemplationPrompt}"
                        queryInput = q
                        onAskContemplation(q, wisdom.direction)
                    },
                )
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ContemplationResultPanel(
    state: ContemplationUiState,
    onSaveToJournal: (String, String) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (state) {
                ContemplationUiState.Idle -> Unit
                ContemplationUiState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        Text(
                            text = stringResource(R.string.contemplation_thinking_status),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                is ContemplationUiState.Streaming -> {
                    Text(
                        text = state.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                is ContemplationUiState.Success -> {
                    Text(
                        text = state.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    FilledTonalButton(
                        onClick = { onSaveToJournal(state.prompt, state.text) },
                        modifier = Modifier.testTag("save_contemplation_to_journal"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.action_save_to_journal))
                    }
                }
                is ContemplationUiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WisdomTeachingCard(
    wisdom: DailyWisdom,
    isToday: Boolean,
    onReflectInJournal: () -> Unit,
    onContemplate: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wisdom_card_${wisdom.id}"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isToday) 1.5.dp else 1.dp,
            color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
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
                Text(
                    text = if (isToday) "Today • ${wisdom.teachingPrinciple}" else wisdom.teachingPrinciple,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                DirectionPill(direction = wisdom.direction)
            }
            Text(
                text = wisdom.title,
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = "“${wisdom.quote}”",
                style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = wisdom.reflectionBody,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Prompt: ${wisdom.contemplationPrompt}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(12.dp),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FilledTonalButton(
                    onClick = onReflectInJournal,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_journal))
                }
                OutlinedButton(
                    onClick = onContemplate,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_contemplate))
                }
            }
        }
    }
}
