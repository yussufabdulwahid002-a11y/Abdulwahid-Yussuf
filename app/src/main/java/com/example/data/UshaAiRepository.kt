package com.example.data

import android.util.Log
import com.example.model.AiRole
import com.example.model.UshaAiMessage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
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
import org.json.JSONObject

private const val TAG = "UshaAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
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
    "deadline exceeded"
)

data class StudioIdeaResult(
    val hook: String,
    val caption: String,
    val hashtags: List<String>,
    val shotPlan: List<String>
)

class UshaAiRepository {

    private val systemPrompt = content {
        text(
            "You are USHA AI, the smart creative and social assistant inside USHA, a modern black-and-purple social media platform. " +
                "Help creators write punchy captions, viral Reel hooks, 24-hour Story prompts, USHA Live talking points, and friendly replies. " +
                "Keep answers crisp, energetic, and practical."
        )
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt
        )

    private val primaryChatModel by lazy {
        createChatModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val studioIdeaSchema = Schema.obj(
        properties = mapOf(
            "hook" to Schema.string(description = "Attention-grabbing opening line for a Reel or Post"),
            "caption" to Schema.string(description = "Ready-to-publish social media caption"),
            "hashtags" to Schema.array(items = Schema.string(), description = "3 to 5 relevant hashtags"),
            "shotPlan" to Schema.array(items = Schema.string(), description = "3 quick visual or camera steps")
        )
    )

    private fun createStudioModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = studioIdeaSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt
        )

    private val primaryStudioModel by lazy {
        createStudioModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackStudioModel by lazy {
        createStudioModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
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
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamChatReply(
        historyMessages: List<UshaAiMessage>,
        userPrompt: String,
        onChunk: (String) -> Unit
    ): String {
        val history: List<Content> = historyMessages.takeLast(12).map { msg ->
            val role = if (msg.resolvedRole == AiRole.USER) "user" else "model"
            content(role) { text(msg.text) }
        }
        return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = history)
            val buffer = StringBuilder()
            chat.sendMessageStream(userPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun generateStudioIdea(topic: String, mediaTypeLabel: String): StudioIdeaResult {
        val prompt = "Create a creative USHA $mediaTypeLabel concept about: $topic"
        val jsonString = runWithFallback(primaryStudioModel, fallbackStudioModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        require(jsonString.isNotBlank()) { "USHA AI returned an empty Studio blueprint." }
        val json = JSONObject(jsonString)
        val hashtagsArr = json.getJSONArray("hashtags")
        val hashtags = (0 until hashtagsArr.length()).map { hashtagsArr.getString(it) }
        val shotsArr = json.getJSONArray("shotPlan")
        val shotPlan = (0 until shotsArr.length()).map { shotsArr.getString(it) }
        return StudioIdeaResult(
            hook = json.getString("hook"),
            caption = json.getString("caption"),
            hashtags = hashtags,
            shotPlan = shotPlan
        )
    }
}
