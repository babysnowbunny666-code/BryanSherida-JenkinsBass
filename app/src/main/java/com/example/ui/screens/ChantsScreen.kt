package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.GuidedChant
import com.example.model.SacredDirection
import com.example.ui.components.DirectionPill
import com.example.ui.components.MedicineWheelBreathingCanvas
import com.example.ui.viewmodel.ChantPlayerState
import java.util.Locale

private enum class ChantFilter(val label: String) {
    ALL("All"),
    FAVORITES("Favorites"),
    EAST("East"),
    SOUTH("South"),
    WEST("West"),
    NORTH("North"),
    CENTER("Center"),
}

@Composable
fun ChantsScreen(
    allChants: List<GuidedChant>,
    favoriteChantIds: List<String>,
    playerState: ChantPlayerState,
    beatPulse: Long,
    isPlayerExpanded: Boolean,
    onOpenPlayer: (GuidedChant) -> Unit,
    onClosePlayer: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSelectDuration: (Int) -> Unit,
    onToggleDrum: () -> Unit,
    onToggleDrone: () -> Unit,
    onStepVerse: (Int) -> Unit,
    onCompleteSession: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedFilter by remember { mutableStateOf(ChantFilter.ALL) }

    val filteredChants = remember(allChants, favoriteChantIds, selectedFilter) {
        when (selectedFilter) {
            ChantFilter.ALL -> allChants
            ChantFilter.FAVORITES -> allChants.filter { it.id in favoriteChantIds }
            ChantFilter.EAST -> allChants.filter { it.direction == SacredDirection.EAST }
            ChantFilter.SOUTH -> allChants.filter { it.direction == SacredDirection.SOUTH }
            ChantFilter.WEST -> allChants.filter { it.direction == SacredDirection.WEST }
            ChantFilter.NORTH -> allChants.filter { it.direction == SacredDirection.NORTH }
            ChantFilter.CENTER -> allChants.filter { it.direction == SacredDirection.CENTER }
        }
    }

    if (isPlayerExpanded) {
        BackHandler { onClosePlayer() }
        ChantPlayerView(
            playerState = playerState,
            beatPulse = beatPulse,
            isFavorite = playerState.activeChant.id in favoriteChantIds,
            onBack = onClosePlayer,
            onToggleFavorite = { onToggleFavorite(playerState.activeChant.id) },
            onTogglePlayPause = onTogglePlayPause,
            onSelectDuration = onSelectDuration,
            onToggleDrum = onToggleDrum,
            onToggleDrone = onToggleDrone,
            onStepVerse = onStepVerse,
            onCompleteSession = onCompleteSession,
            modifier = modifier,
        )
        return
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.chants_screen_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = stringResource(R.string.chants_screen_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ChantFilter.entries) { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text(filter.label) },
                            modifier = Modifier.testTag("chant_filter_${filter.name.lowercase()}"),
                        )
                    }
                }
            }

            if (filteredChants.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FavoriteBorder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp),
                            )
                            Text(
                                text = stringResource(R.string.no_favorite_chants),
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            } else {
                items(filteredChants, key = { it.id }) { chant ->
                    val isFav = chant.id in favoriteChantIds
                    val isCurrentlyActive = playerState.activeChant.id == chant.id && playerState.isPlaying
                    GuidedChantCard(
                        chant = chant,
                        isFavorite = isFav,
                        isActivePlaying = isCurrentlyActive,
                        onClick = { onOpenPlayer(chant) },
                        onToggleFavorite = { onToggleFavorite(chant.id) },
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun GuidedChantCard(
    chant: GuidedChant,
    isFavorite: Boolean,
    isActivePlaying: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable { onClick() }
            .testTag("chant_card_${chant.id}"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isActivePlaying) 2.dp else 1.dp,
            color = if (isActivePlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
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
                DirectionPill(direction = chant.direction)
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("favorite_chant_${chant.id}"),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isFavorite) "Remove from favorites" else "Save to favorites",
                        tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Text(
                text = chant.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = chant.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = chant.traditionContext,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${chant.defaultMinutes} min • ${chant.drumBpm} BPM",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (isActivePlaying) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (isActivePlaying) "Chanting" else "Enter Circle",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChantPlayerView(
    playerState: ChantPlayerState,
    beatPulse: Long,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSelectDuration: (Int) -> Unit,
    onToggleDrum: () -> Unit,
    onToggleDrone: () -> Unit,
    onStepVerse: (Int) -> Unit,
    onCompleteSession: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chant = playerState.activeChant
    val verse = chant.verses.getOrElse(playerState.currentVerseIndex) { chant.verses.first() }
    val mins = playerState.remainingSeconds / 60
    val secs = playerState.remainingSeconds % 60
    val timerText = String.format(Locale.US, "%02d:%02d", mins, secs)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("player_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back_to_chants),
                    )
                }
                DirectionPill(direction = chant.direction)
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("player_favorite_button"),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isFavorite) "Remove favorite" else "Favorite chant",
                        tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Text(
                text = chant.title,
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
            )
            Text(
                text = chant.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Box(
                modifier = Modifier.size(220.dp),
                contentAlignment = Alignment.Center,
            ) {
                MedicineWheelBreathingCanvas(
                    activeDirection = chant.direction,
                    isPlaying = playerState.isPlaying,
                    beatPulse = beatPulse,
                    modifier = Modifier.fillMaxSize(),
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                ) {
                    Text(
                        text = timerText,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                    )
                }
            }

            // Guided Chant Verse Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Verse ${playerState.currentVerseIndex + 1} of ${chant.verses.size} • ${verse.breathCue}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = verse.vocable,
                        style = MaterialTheme.typography.titleLarge.copy(fontStyle = FontStyle.Italic),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = verse.guidance,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = { onStepVerse(-1) },
                            modifier = Modifier.testTag("player_prev_verse"),
                        ) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous verse")
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .clickable { onTogglePlayPause() }
                                .testTag("player_play_pause_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (playerState.isPlaying) "Pause chant" else "Play chant",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(32.dp),
                                )
                            }
                        }
                        IconButton(
                            onClick = { onStepVerse(1) },
                            modifier = Modifier.testTag("player_next_verse"),
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Next verse")
                        }
                    }
                }
            }

            // Soundscape & Duration Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FilterChip(
                    selected = playerState.drumEnabled,
                    onClick = onToggleDrum,
                    leadingIcon = { Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text("Heartbeat Drum") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("player_toggle_drum"),
                )
                FilterChip(
                    selected = playerState.droneEnabled,
                    onClick = onToggleDrone,
                    leadingIcon = { Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text("Cedar Drone") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("player_toggle_drone"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(3, 5, 7, 10, 15).forEach { minsOption ->
                    FilterChip(
                        selected = playerState.selectedDurationMinutes == minsOption,
                        onClick = { onSelectDuration(minsOption) },
                        label = { Text("${minsOption}m") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("player_duration_$minsOption"),
                    )
                }
            }

            AnimatedVisibility(visible = playerState.sessionCompleted) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                        Text(
                            text = chant.closingBlessing,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }
            }

            if (!playerState.sessionCompleted) {
                OutlinedButton(
                    onClick = onCompleteSession,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("player_complete_button"),
                ) {
                    Text(stringResource(R.string.action_complete_chant))
                }
            } else {
                Button(
                    onClick = onBack,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.action_return_to_circle))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
