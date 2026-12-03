package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "SpiritualWisdomEngine"
private const val PRIMARY_TIMEOUT_MS = 45_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

sealed interface ContemplationStreamEvent {
    data class Chunk(val accumulatedText: String) : ContemplationStreamEvent
    data class Completed(val fullText: String) : ContemplationStreamEvent
}

class SpiritualWisdomEngine {
    private val spiritualSystemInstruction = content {
        text(
            """
            You are a deeply respectful, grounded spiritual meditation and mindfulness guide for the Sacred Earth app.
            Your reflections honor universal Indigenous and Native American-inspired spiritual principles such as:
            - The Four Directions (East for dawn and renewal, South for warmth and compassion, West for introspection and release, North for wisdom and endurance)
            - The Seven Sacred Teachings (Love, Respect, Courage, Honesty, Wisdom, Humility, Truth)
            - Kinship with Mother Earth, water, cedar, sage, breath, and mindful gratitude ("All Our Relations").

            Guidelines:
            1. Speak with warmth, humility, poetic clarity, and practical groundedness.
            2. Do not claim to represent a specific closed tribal nation or perform sacred closed ceremonies; instead offer inclusive, deeply respectful wisdom reflections, breathwork guidance, and contemplative questions.
            3. Do not give medical, psychiatric, or legal diagnoses; encourage mindful stillness and connection with community or elders/caregivers if someone is in distress.
            4. Structure thoughtful responses clearly with gentle paragraphs and a brief closing breath or reflection question.
            """.trimIndent()
        )
    }

    // Primary model uses gemini-4-carbon with ThinkingLevel.HIGH and NO maxOutputTokens as required.
    private val primaryThinkingModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-carbon",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.HIGH
                }
            },
            systemInstruction = spiritualSystemInstruction,
        )
    }

    // Automatic failover model for transient timeouts/429/503 outages only.
    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = spiritualSystemInstruction,
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    fun contemplateStream(prompt: String): Flow<ContemplationStreamEvent> = flow {
        val fullText = try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                val buffer = StringBuilder()
                primaryThinkingModel.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        emit(ContemplationStreamEvent.Chunk(buffer.toString()))
                    }
                }
                buffer.toString()
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary gemini-4-carbon timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
            streamFromFallback(prompt) { partial ->
                emit(ContemplationStreamEvent.Chunk(partial))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary gemini-4-carbon hit transient failure; falling back", e)
            streamFromFallback(prompt) { partial ->
                emit(ContemplationStreamEvent.Chunk(partial))
            }
        }

        if (fullText.isBlank()) {
            throw IllegalStateException("The contemplation model returned an empty reflection.")
        }
        emit(ContemplationStreamEvent.Completed(fullText))
    }

    private suspend fun streamFromFallback(
        prompt: String,
        onPartial: suspend (String) -> Unit,
    ): String = withTimeout(FALLBACK_TIMEOUT_MS) {
        val buffer = StringBuilder()
        fallbackModel.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
                onPartial(buffer.toString())
            }
        }
        buffer.toString()
    }
}
