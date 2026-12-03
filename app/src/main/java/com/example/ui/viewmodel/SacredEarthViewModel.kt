package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.ContemplationStreamEvent
import com.example.ai.SpiritualWisdomEngine
import com.example.audio.SacredAudioEngine
import com.example.data.SanctuaryRepository
import com.example.model.DailyWisdom
import com.example.model.GuidedChant
import com.example.model.JournalEntry
import com.example.model.MeditationLog
import com.example.model.SacredCatalog
import com.example.model.SacredDirection
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val TAG = "SacredEarthVM"
private const val STOP_TIMEOUT_MILLIS = 5000L

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface ContemplationUiState {
    data object Idle : ContemplationUiState
    data object Loading : ContemplationUiState
    data class Streaming(val prompt: String, val text: String) : ContemplationUiState
    data class Success(val prompt: String, val text: String) : ContemplationUiState
    data class Error(val message: String) : ContemplationUiState
}

data class ChantPlayerState(
    val activeChant: GuidedChant = SacredCatalog.guidedChants.first(),
    val selectedDurationMinutes: Int = SacredCatalog.guidedChants.first().defaultMinutes,
    val remainingSeconds: Int = SacredCatalog.guidedChants.first().defaultMinutes * 60,
    val isPlaying: Boolean = false,
    val currentVerseIndex: Int = 0,
    val drumEnabled: Boolean = true,
    val droneEnabled: Boolean = true,
    val sessionCompleted: Boolean = false,
)

class SacredEarthViewModel(
    private val repository: SanctuaryRepository,
    private val wisdomEngine: SpiritualWisdomEngine,
    private val currentUserId: String,
    private val defaultDisplayName: String,
) : ViewModel() {

    private val audioEngine = SacredAudioEngine(viewModelScope)
    private var timerJob: Job? = null
    private var contemplationJob: Job? = null

    val beatPulse: StateFlow<Long> = audioEngine.beatPulse

    val todaysWisdom: DailyWisdom = SacredCatalog.wisdomForToday()
    val allWisdoms: List<DailyWisdom> = SacredCatalog.dailyWisdoms
    val allChants: List<GuidedChant> = SacredCatalog.guidedChants

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing profile", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load sanctuary profile"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val journalState: StateFlow<UiState<List<JournalEntry>>> =
        repository.observeJournalEntries(currentUserId)
            .map<List<JournalEntry>, UiState<List<JournalEntry>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing journal entries", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load reflection journal"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val logsState: StateFlow<UiState<List<MeditationLog>>> =
        repository.observeMeditationLogs(currentUserId)
            .map<List<MeditationLog>, UiState<List<MeditationLog>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing meditation logs", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load meditation history"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    private val _contemplationState = MutableStateFlow<ContemplationUiState>(ContemplationUiState.Idle)
    val contemplationState: StateFlow<ContemplationUiState> = _contemplationState.asStateFlow()

    private val _playerState = MutableStateFlow(ChantPlayerState())
    val playerState: StateFlow<ChantPlayerState> = _playerState.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _deepeningEntryId = MutableStateFlow<String?>(null)
    val deepeningEntryId: StateFlow<String?> = _deepeningEntryId.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(defaultDisplayName)
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun selectChant(chant: GuidedChant, autoPlay: Boolean = false) {
        stopPlaybackInternal()
        _playerState.update {
            it.copy(
                activeChant = chant,
                selectedDurationMinutes = chant.defaultMinutes,
                remainingSeconds = chant.defaultMinutes * 60,
                isPlaying = false,
                currentVerseIndex = 0,
                sessionCompleted = false,
            )
        }
        if (autoPlay) {
            startPlaybackInternal()
        }
    }

    fun selectDuration(minutes: Int) {
        val clamped = minutes.coerceIn(1, 30)
        val wasPlaying = _playerState.value.isPlaying
        stopPlaybackInternal()
        _playerState.update {
            it.copy(
                selectedDurationMinutes = clamped,
                remainingSeconds = clamped * 60,
                currentVerseIndex = 0,
                sessionCompleted = false,
            )
        }
        if (wasPlaying) {
            startPlaybackInternal()
        }
    }

    fun togglePlayPause() {
        if (_playerState.value.isPlaying) {
            pausePlaybackInternal()
        } else {
            if (_playerState.value.remainingSeconds <= 0) {
                val mins = _playerState.value.selectedDurationMinutes
                _playerState.update {
                    it.copy(
                        remainingSeconds = mins * 60,
                        currentVerseIndex = 0,
                        sessionCompleted = false,
                    )
                }
            }
            startPlaybackInternal()
        }
    }

    fun toggleDrum() {
        val next = !_playerState.value.drumEnabled
        audioEngine.setDrumEnabled(next)
        _playerState.update { it.copy(drumEnabled = next) }
    }

    fun toggleDrone() {
        val next = !_playerState.value.droneEnabled
        audioEngine.setDroneEnabled(next)
        _playerState.update { it.copy(droneEnabled = next) }
    }

    fun stepVerse(delta: Int) {
        val verses = _playerState.value.activeChant.verses
        if (verses.isEmpty()) return
        val nextIdx = ((_playerState.value.currentVerseIndex + delta) % verses.size + verses.size) % verses.size
        _playerState.update { it.copy(currentVerseIndex = nextIdx) }
    }

    fun completeSessionNow() {
        val state = _playerState.value
        val elapsedSeconds = (state.selectedDurationMinutes * 60) - state.remainingSeconds
        val minutesToLog = if (elapsedSeconds >= 60) {
            (elapsedSeconds / 60).coerceAtLeast(1)
        } else {
            state.selectedDurationMinutes.coerceAtLeast(1)
        }
        finishSessionAndLog(state.activeChant, minutesToLog)
    }

    private fun startPlaybackInternal() {
        val state = _playerState.value
        val chant = state.activeChant
        audioEngine.setDrumEnabled(state.drumEnabled)
        audioEngine.setDroneEnabled(state.droneEnabled)
        audioEngine.start(
            bpm = chant.drumBpm,
            doubleHeartbeat = chant.doubleHeartbeat,
            droneHz = chant.droneHz,
        )
        _playerState.update { it.copy(isPlaying = true, sessionCompleted = false) }

        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive && _playerState.value.isPlaying) {
                delay(1000L)
                val current = _playerState.value
                if (!current.isPlaying) break
                val nextRemaining = current.remainingSeconds - 1
                if (nextRemaining <= 0) {
                    finishSessionAndLog(current.activeChant, current.selectedDurationMinutes)
                    break
                } else {
                    val totalSecs = (current.selectedDurationMinutes * 60).coerceAtLeast(1)
                    val elapsed = totalSecs - nextRemaining
                    val versesCount = current.activeChant.verses.size.coerceAtLeast(1)
                    val verseSegment = (totalSecs / versesCount).coerceAtLeast(15)
                    val autoVerseIndex = (elapsed / verseSegment).coerceAtMost(versesCount - 1)
                    _playerState.update {
                        it.copy(
                            remainingSeconds = nextRemaining,
                            currentVerseIndex = autoVerseIndex,
                        )
                    }
                }
            }
        }
    }

    private fun pausePlaybackInternal() {
        timerJob?.cancel()
        timerJob = null
        audioEngine.stop()
        _playerState.update { it.copy(isPlaying = false) }
    }

    private fun stopPlaybackInternal() {
        timerJob?.cancel()
        timerJob = null
        audioEngine.stop()
    }

    private fun finishSessionAndLog(chant: GuidedChant, minutes: Int) {
        stopPlaybackInternal()
        _playerState.update {
            it.copy(
                isPlaying = false,
                remainingSeconds = 0,
                sessionCompleted = true,
            )
        }
        viewModelScope.launch {
            val result = repository.recordMeditationCompletion(
                chantId = chant.id,
                chantTitle = chant.title,
                durationMinutes = minutes,
                direction = chant.direction,
            )
            result.onSuccess {
                _statusMessage.value = "Completed ${chant.title} ($minutes min). Gratitude offered."
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Could not save meditation session."
            }
        }
    }

    fun toggleFavoriteChant(chantId: String) {
        val currentFavs = (profileState.value as? UiState.Success)?.data?.favoriteChantIds ?: emptyList()
        viewModelScope.launch {
            val res = repository.toggleFavoriteChant(currentFavs, chantId)
            res.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Could not update favorite."
            }
        }
    }

    fun updateProfileFocus(displayName: String, spiritFocus: String) {
        viewModelScope.launch {
            val res = repository.updateProfileFocus(displayName, spiritFocus)
            res.onSuccess {
                _statusMessage.value = "Sanctuary intention updated."
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Could not update intention."
            }
        }
    }

    fun saveJournalEntry(
        entryId: String?,
        title: String,
        reflectionText: String,
        direction: SacredDirection,
        wisdomPrompt: String? = null,
        aiInsight: String? = null,
        chantId: String? = null,
        onSaved: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val res = repository.saveJournalEntry(
                entryId = entryId,
                title = title,
                reflectionText = reflectionText,
                direction = direction,
                wisdomPrompt = wisdomPrompt,
                aiInsight = aiInsight,
                chantId = chantId,
            )
            res.onSuccess {
                _statusMessage.value = if (entryId == null) "Reflection saved to your journal." else "Reflection updated."
                onSaved()
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to save reflection."
            }
        }
    }

    fun deleteJournalEntry(entryId: String) {
        viewModelScope.launch {
            val res = repository.deleteJournalEntry(entryId)
            res.onSuccess {
                _statusMessage.value = "Reflection removed."
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Could not remove reflection."
            }
        }
    }

    fun askDeepContemplation(question: String, directionContext: SacredDirection? = null) {
        val trimmed = question.trim()
        if (trimmed.isEmpty()) return
        contemplationJob?.cancel()
        contemplationJob = viewModelScope.launch {
            _contemplationState.value = ContemplationUiState.Loading
            val contextualPrompt = buildString {
                if (directionContext != null) {
                    append("Directional lens: ${directionContext.displayName} (${directionContext.element} — ${directionContext.gift}).\n\n")
                }
                append("Seeker's contemplation question:\n$trimmed")
            }
            try {
                wisdomEngine.contemplateStream(contextualPrompt).collect { event ->
                    when (event) {
                        is ContemplationStreamEvent.Chunk -> {
                            _contemplationState.value = ContemplationUiState.Streaming(trimmed, event.accumulatedText)
                        }
                        is ContemplationStreamEvent.Completed -> {
                            _contemplationState.value = ContemplationUiState.Success(trimmed, event.fullText)
                        }
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Contemplation timed out", e)
                _contemplationState.value = ContemplationUiState.Error(
                    "Deep contemplation took too long to respond. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Contemplation failed", e)
                _contemplationState.value = ContemplationUiState.Error(
                    e.localizedMessage ?: "Unable to complete contemplation right now."
                )
            }
        }
    }

    fun resetContemplation() {
        contemplationJob?.cancel()
        _contemplationState.value = ContemplationUiState.Idle
    }

    fun saveContemplationToJournal(question: String, insightText: String, direction: SacredDirection) {
        val title = question.trim().take(60).ifBlank { "Deep Spiritual Contemplation" }
        saveJournalEntry(
            entryId = null,
            title = title,
            reflectionText = "Contemplation inquiry:\n$question",
            direction = direction,
            wisdomPrompt = todaysWisdom.quote,
            aiInsight = insightText,
        )
    }

    fun deepenJournalEntryWithAi(entry: JournalEntry) {
        if (_deepeningEntryId.value != null) return
        _deepeningEntryId.value = entry.id
        viewModelScope.launch {
            try {
                val prompt = """
                    A seeker wrote the following personal spiritual reflection aligned with the ${entry.sacredDirection().displayName} direction (${entry.sacredDirection().gift}):
                    Title: ${entry.title}
                    Reflection: ${entry.reflectionText}
                    ${entry.wisdomPrompt?.let { "Inspired by: $it" } ?: ""}

                    Offer a compassionate, deeply thoughtful spiritual reflection and one gentle breath or mindfulness practice to carry forward.
                """.trimIndent()
                var finalInsight = ""
                wisdomEngine.contemplateStream(prompt).collect { event ->
                    if (event is ContemplationStreamEvent.Completed) {
                        finalInsight = event.fullText
                    }
                }
                if (finalInsight.isNotBlank()) {
                    val res = repository.attachAiInsight(entry.id, finalInsight)
                    res.onSuccess {
                        _statusMessage.value = "Deep reflection added to '${entry.title}'."
                    }.onFailure { err ->
                        _statusMessage.value = err.localizedMessage ?: "Failed to attach reflection."
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to deepen journal entry", e)
                _statusMessage.value = e.localizedMessage ?: "Could not generate deep reflection."
            } finally {
                _deepeningEntryId.value = null
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopPlaybackInternal()
    }
}
