package com.example.whatsapp.data.ai

import android.util.Log
import com.example.whatsapp.models.Message
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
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
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiAiService"

// Split 60s budget across primary and fallback models per Firebase AI Logic guidance.
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

const val GEMINI_PRIMARY_MODEL = "gemini-4-hydrogen"
const val GEMINI_FALLBACK_MODEL = "gemini-3.5-flash-lite"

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

/**
 * Gemini AI client backed by Firebase AI Logic (`Firebase.ai`) and App Check.
 * Requires NO client-side API key.
 *
 * Uses `gemini-4-hydrogen` (`ThinkingLevel.LOW`) as primary and fails over
 * automatically to `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`) ONLY on
 * transient availability failures (timeout, HTTP 429, 503, 504).
 */
object GeminiAiService {

    private fun buildModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstruction: String? = null
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = systemInstruction?.let { instruction ->
            content { text(instruction) }
        }
    )

    private val chatSystemPrompt =
        "You are Digital Chat AI, a helpful, concise, and friendly messaging assistant. " +
            "Reply naturally in the same language the user writes (Arabic, English, or any other language)."

    // Lazy initialization prevents Firebase.ai evaluation before App Check is installed.
    private val primaryChatModel by lazy {
        buildModel(
            modelName = GEMINI_PRIMARY_MODEL,
            level = ThinkingLevel.LOW,
            systemInstruction = chatSystemPrompt
        )
    }

    private val fallbackChatModel by lazy {
        buildModel(
            modelName = GEMINI_FALLBACK_MODEL,
            level = ThinkingLevel.MINIMAL,
            systemInstruction = chatSystemPrompt
        )
    }

    private val primaryUtilityModel by lazy {
        buildModel(
            modelName = GEMINI_PRIMARY_MODEL,
            level = ThinkingLevel.LOW
        )
    }

    private val fallbackUtilityModel by lazy {
        buildModel(
            modelName = GEMINI_FALLBACK_MODEL,
            level = ThinkingLevel.MINIMAL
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

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; failing back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun buildHistory(conversationHistory: List<Pair<String, Message>>): List<Content> {
        return conversationHistory
            .filter { (_, msg) -> msg.message.isNotBlank() && !msg.isDeletedForEveryone }
            .takeLast(16)
            .map { (_, msg) ->
                val role = if (msg.senderPhoneNumber == "user") "user" else "model"
                content(role) { text(msg.message) }
            }
    }

    /**
     * Streams a multi-turn reply token-by-token, invoking [onDelta] with the
     * accumulated reply text as non-empty text chunks arrive.
     */
    suspend fun streamChat(
        userMessage: String,
        conversationHistory: List<Pair<String, Message>>,
        onDelta: (String) -> Unit
    ): Result<String> {
        return try {
            val history = buildHistory(conversationHistory)
            val fullText = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
                val chat = model.startChat(history = history)
                val accumulated = StringBuilder()
                chat.sendMessageStream(userMessage).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        onDelta(accumulated.toString())
                    }
                }
                accumulated.toString().trim()
            }
            if (fullText.isNotBlank()) {
                Result.success(fullText)
            } else {
                Result.failure(Exception("Model returned an empty response."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Streaming chat timed out after fallback attempt", e)
            Result.failure(Exception("Request timed out. Please try again.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini streaming chat failed", e)
            Result.failure(e)
        }
    }

    suspend fun translateText(
        text: String,
        targetLanguageName: String
    ): Result<String> {
        val prompt =
            "You are a precise translator. Translate the message below naturally into $targetLanguageName. " +
                "Return ONLY the translated text without quotes, notes, or explanations.\n\n$text"
        return generateSingleText(prompt)
    }

    suspend fun summarizeMessages(
        formattedConversation: String,
        targetLanguageName: String
    ): Result<String> {
        val prompt =
            "Summarize the chat messages below concisely in $targetLanguageName using 2 to 4 short bullet points.\n\n" +
                formattedConversation
        return generateSingleText(prompt)
    }

    private suspend fun generateSingleText(prompt: String): Result<String> {
        return try {
            val fullText = runWithFallback(primaryUtilityModel, fallbackUtilityModel) { model ->
                val accumulated = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                    }
                }
                accumulated.toString().trim()
            }
            if (fullText.isNotBlank()) {
                Result.success(fullText)
            } else {
                Result.failure(Exception("Model returned an empty response."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini utility call timed out after fallback", e)
            Result.failure(Exception("Request timed out. Please try again.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini utility call failed", e)
            Result.failure(e)
        }
    }
}
