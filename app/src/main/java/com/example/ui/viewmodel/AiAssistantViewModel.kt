package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdModelType
import com.example.data.model.Advertisement
import com.example.data.model.ProductCondition
import com.example.data.model.UserProfile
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiAssistantVM"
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

data class AssistantChatTurn(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false
)

sealed interface AssistantUiState {
    data object Idle : AssistantUiState
    data object Loading : AssistantUiState
    data class Streaming(val text: String) : AssistantUiState
    data class Success(val text: String) : AssistantUiState
    data class Error(val message: String) : AssistantUiState
}

data class AiAdDraft(
    val modelType: AdModelType,
    val condition: ProductCondition,
    val title: String,
    val category: String,
    val priceInr: Double,
    val description: String
)

class AiAssistantViewModel : ViewModel() {

    private val chatSystemInstruction = content {
        text(
            "You are the concise, helpful voice & chat concierge for DEAL FIX, India's unified marketplace combining Classifieds (buy/sell new & used products), Local Business Directory, and Home/Industrial Repair Services. Give clear, scannable responses tailored to Indian cities and INR (₹) pricing. If active listings are supplied in context, reference matching ones accurately. Keep responses crisp and practical for mobile users."
        )
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = chatSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryChatModel by lazy {
        createChatModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val draftSchema = Schema.obj(
        properties = mapOf(
            "modelType" to Schema.enumeration(
                values = listOf("PRODUCT", "BUSINESS", "SERVICE"),
                description = "Marketplace model category"
            ),
            "condition" to Schema.enumeration(
                values = listOf("NEW", "USED", "NA"),
                description = "Condition for PRODUCT, otherwise NA"
            ),
            "title" to Schema.string(description = "Concise listing title (3 to 80 chars)"),
            "category" to Schema.string(description = "Best matching category name"),
            "estimatedPriceInr" to Schema.double(description = "Price or starting quote in INR (>= 0)"),
            "description" to Schema.string(description = "Clear 2-3 sentence listing description")
        )
    )

    private fun draftConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = draftSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryDraftModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = draftConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackDraftModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = draftConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val history = mutableListOf<Content>()

    private val _chatTurns = MutableStateFlow<List<AssistantChatTurn>>(emptyList())
    val chatTurns: StateFlow<List<AssistantChatTurn>> = _chatTurns.asStateFlow()

    private val _uiState = MutableStateFlow<AssistantUiState>(AssistantUiState.Idle)
    val uiState: StateFlow<AssistantUiState> = _uiState.asStateFlow()

    private val _adDraftState = MutableStateFlow<AiAdDraft?>(null)
    val adDraftState: StateFlow<AiAdDraft?> = _adDraftState.asStateFlow()

    private val _draftError = MutableStateFlow<String?>(null)
    val draftError: StateFlow<String?> = _draftError.asStateFlow()

    private val _isDraftingAd = MutableStateFlow(false)
    val isDraftingAd: StateFlow<Boolean> = _isDraftingAd.asStateFlow()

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
        primary: GenerativeModel = primaryChatModel,
        fallback: GenerativeModel = fallbackChatModel,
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
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun askMarketplaceAssistant(
        userQuery: String,
        profile: UserProfile?,
        activeAds: List<Advertisement>,
        activeModel: AdModelType? = null
    ) {
        val cleanQuery = userQuery.trim()
        if (cleanQuery.isEmpty()) return

        val userTurnId = "u_${System.currentTimeMillis()}"
        val botTurnId = "b_${System.currentTimeMillis() + 1}"
        _chatTurns.value = _chatTurns.value + AssistantChatTurn(
            id = userTurnId,
            isUser = true,
            text = cleanQuery
        )

        val contextSummary = buildString {
            profile?.let {
                append("Member: ${it.displayName}, City: ${it.city}, State: ${it.state}, Plan: ${it.resolvedPlan().label}. ")
            }
            activeModel?.let {
                append("Current Tab: ${it.label}. ")
            }
            val topAds = activeAds.take(8).joinToString("; ") { ad ->
                "${ad.title} (${ad.resolvedModelType().name}, ${ad.category}, ${ad.priceLabel}, ${ad.city})"
            }
            if (topAds.isNotBlank()) {
                append("Live listings sample: $topAds.")
            } else {
                append("No live listings loaded in feed yet.")
            }
        }

        val groundedPrompt = "Context: [$contextSummary]\nUser Request: $cleanQuery"

        viewModelScope.launch {
            _uiState.value = AssistantUiState.Loading
            try {
                val replyText = runWithFallback { model ->
                    val chat = model.startChat(history = history.toList())
                    val accumulated = StringBuilder()
                    chat.sendMessageStream(groundedPrompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulated.append(delta)
                            val partial = accumulated.toString()
                            _uiState.value = AssistantUiState.Streaming(partial)
                            upsertBotTurn(botTurnId, partial, isStreaming = true)
                        }
                    }
                    accumulated.toString()
                }
                if (replyText.isNotBlank()) {
                    history.add(content("user") { text(groundedPrompt) })
                    history.add(content("model") { text(replyText) })
                    upsertBotTurn(botTurnId, replyText, isStreaming = false)
                    _uiState.value = AssistantUiState.Success(replyText)
                } else {
                    _uiState.value = AssistantUiState.Error("Assistant returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Assistant timed out after fallback", e)
                _uiState.value = AssistantUiState.Error("Assistant timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Assistant call failed", e)
                _uiState.value = AssistantUiState.Error(e.localizedMessage ?: "Assistant request failed.")
            }
        }
    }

    fun draftAdFromPrompt(spokenOrTypedPrompt: String, availableCategories: List<String>) {
        val clean = spokenOrTypedPrompt.trim()
        if (clean.length < 4) {
            _draftError.value = "Describe what you want to post in a few words first."
            return
        }
        viewModelScope.launch {
            _isDraftingAd.value = true
            _draftError.value = null
            try {
                val prompt = "Create a DEAL FIX listing draft from this user prompt: \"$clean\". " +
                    "Prefer one of these categories if applicable: ${availableCategories.take(25).joinToString(", ")}."
                val jsonString = runWithFallback(
                    primary = primaryDraftModel,
                    fallback = fallbackDraftModel
                ) { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        buffer.append(chunk.text.orEmpty())
                    }
                    buffer.toString()
                }
                if (jsonString.isBlank()) {
                    _draftError.value = "Could not draft listing. Try adding more detail."
                    return@launch
                }
                val json = JSONObject(jsonString)
                val modelEnum = when (json.optString("modelType").uppercase()) {
                    "BUSINESS" -> AdModelType.BUSINESS
                    "SERVICE" -> AdModelType.SERVICE
                    else -> AdModelType.PRODUCT
                }
                val condEnum = when (json.optString("condition").uppercase()) {
                    "NEW" -> ProductCondition.NEW
                    "USED" -> ProductCondition.USED
                    else -> if (modelEnum == AdModelType.PRODUCT) ProductCondition.USED else ProductCondition.NA
                }
                _adDraftState.value = AiAdDraft(
                    modelType = modelEnum,
                    condition = condEnum,
                    title = json.optString("title").trim().take(80),
                    category = json.optString("category").trim(),
                    priceInr = json.optDouble("estimatedPriceInr", 0.0).coerceAtLeast(0.0),
                    description = json.optString("description").trim()
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Ad draft timed out", e)
                _draftError.value = "Smart draft timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Ad draft failed", e)
                _draftError.value = e.localizedMessage ?: "Failed to generate listing draft."
            } finally {
                _isDraftingAd.value = false
            }
        }
    }

    fun consumeAdDraft() {
        _adDraftState.value = null
    }

    fun clearConversation() {
        history.clear()
        _chatTurns.value = emptyList()
        _uiState.value = AssistantUiState.Idle
    }

    private fun upsertBotTurn(turnId: String, text: String, isStreaming: Boolean) {
        val current = _chatTurns.value.toMutableList()
        val idx = current.indexOfFirst { it.id == turnId }
        val turn = AssistantChatTurn(id = turnId, isUser = false, text = text, isStreaming = isStreaming)
        if (idx >= 0) current[idx] = turn else current.add(turn)
        _chatTurns.value = current
    }
}
