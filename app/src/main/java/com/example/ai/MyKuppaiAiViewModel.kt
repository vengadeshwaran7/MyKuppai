package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.VoiceNoteUtils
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "NammaKuppaiAiVM"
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
    "deadline exceeded",
)

sealed interface AiHelperUiState {
    data object Idle : AiHelperUiState
    data object Loading : AiHelperUiState
    data class Streaming(val text: String) : AiHelperUiState
    data class Success(val text: String) : AiHelperUiState
    data class Error(val message: String) : AiHelperUiState
}

object AiTextFormatter {
    private val LEADING_GREETING_REGEX = Regex(
        """^\s*(?:\*{0,2})?(?:vanakkam|வணக்கம்|hello|hi|namaste)[!,.\s—\-:]*(?:\*{0,2})?\s*""",
        RegexOption.IGNORE_CASE
    )
    private val THERMOCOL_TYPO_REGEX = Regex("""\b(?:theracol|thermacol|termocol|thermocal)\b""", RegexOption.IGNORE_CASE)
    private val STRAY_TRAILING_REGEX = Regex("""\s+\b(?:atha|athaa|attha)\b[.!?\s]*$""", RegexOption.IGNORE_CASE)
    private val BOLD_SPAN_REGEX = Regex("""\*\*(.+?)\*\*""", RegexOption.DOT_MATCHES_ALL)

    fun sanitize(raw: String): String {
        var cleaned = raw.trim()
        cleaned = cleaned.replace(LEADING_GREETING_REGEX, "")
        cleaned = cleaned.replace(THERMOCOL_TYPO_REGEX, "Thermocol")
        cleaned = cleaned.replace(STRAY_TRAILING_REGEX, ".")
        cleaned = cleaned.replace(Regex("""\n{3,}"""), "\n\n")
        return cleaned.trim()
    }

    fun parseBoldMarkdown(raw: String): AnnotatedString {
        val cleaned = sanitize(raw)
        return buildAnnotatedString {
            var cursor = 0
            for (match in BOLD_SPAN_REGEX.findAll(cleaned)) {
                if (match.range.first > cursor) {
                    append(cleaned.substring(cursor, match.range.first).replace("*", ""))
                }
                val boldText = match.groupValues[1].replace("*", "")
                pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                append(boldText)
                pop()
                cursor = match.range.last + 1
            }
            if (cursor < cleaned.length) {
                append(cleaned.substring(cursor).replace("*", ""))
            }
        }
    }
}

class NammaKuppaiAiViewModel : ViewModel() {

    private val sharedSystemInstruction = content {
        text(
            "You are NammaKuppai AI Helper for households in Tamil Nadu. " +
                "STRICT RULES: Do NOT start with any greeting (never say Vanakkam, வணக்கம், Hello, or Hi). " +
                "Do NOT add filler or stray words at the end. Proofread spelling carefully (always spell 'Thermocol' correctly, never 'Theracol'). " +
                "Keep answers VERY short (max 2 concise lines) in clear, accurate Tamil and English. " +
                "For waste bin questions or photos, start immediately with ONE bin: " +
                "Green Bin (ஈரக் குப்பை), Blue Bin (காய்ந்த குப்பை), Red Bin (ஆபத்தான குப்பை), or E-Waste (மின்-கழிவு), followed by a 1-line practical tip."
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
                maxOutputTokens = 1024
            },
            systemInstruction = sharedSystemInstruction
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen requires ThinkingLevel.LOW (MINIMAL throws HTTP 400).
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val _uiState = MutableStateFlow<AiHelperUiState>(AiHelperUiState.Idle)
    val uiState: StateFlow<AiHelperUiState> = _uiState.asStateFlow()

    fun reset() {
        _uiState.value = AiHelperUiState.Idle
    }

    fun analyzeWastePhoto(bitmap: Bitmap) {
        val prompt = content {
            image(bitmap)
            text(
                "Identify this waste item. Reply in 2 short bilingual lines (Tamil + English): " +
                    "Line 1: Which bin (Green Bin ஈரக் குப்பை / Blue Bin காய்ந்த குப்பை / Red Bin ஆபத்தான குப்பை / E-Waste மின்-கழிவு). " +
                    "Line 2: 1 short practical disposal tip."
            )
        }
        streamPrompt(prompt)
    }

    fun askTextQuestion(question: String) {
        val trimmed = question.trim()
        if (trimmed.isBlank()) return
        val prompt = content {
            text(
                "Citizen question: $trimmed\n" +
                    "Reply in 2 short, clear lines combining simple Tamil and English so anyone can understand easily."
            )
        }
        streamPrompt(prompt)
    }

    fun askVoiceQuestion(voiceNoteData: String) {
        val audioBytes = VoiceNoteUtils.decodeAudioBytes(voiceNoteData)
        if (audioBytes == null || audioBytes.isEmpty()) {
            _uiState.value = AiHelperUiState.Error("Could not read voice recording.")
            return
        }
        val prompt = content {
            inlineData(audioBytes, "audio/mp4")
            text(
                "Listen to the citizen's Tamil or English voice question about waste sorting or disposal. " +
                    "Reply in 2 short, friendly lines in simple Tamil and English naming the right bin (Green/Blue/Red/E-Waste) and a 1-line tip."
            )
        }
        streamPrompt(prompt)
    }

    private fun streamPrompt(prompt: Content) {
        viewModelScope.launch {
            _uiState.value = AiHelperUiState.Loading
            try {
                val fullText = runWithFallback { model ->
                    _uiState.value = AiHelperUiState.Loading
                    val accumulatedText = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulatedText.append(delta)
                            _uiState.value = AiHelperUiState.Streaming(
                                AiTextFormatter.sanitize(accumulatedText.toString())
                            )
                        }
                    }
                    AiTextFormatter.sanitize(accumulatedText.toString())
                }
                if (fullText.isNotBlank()) {
                    _uiState.value = AiHelperUiState.Success(fullText)
                } else {
                    _uiState.value = AiHelperUiState.Error("AI returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI streaming timed out after fallback attempt", e)
                _uiState.value = AiHelperUiState.Error("AI request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI inference failed", e)
                _uiState.value = AiHelperUiState.Error(
                    e.localizedMessage ?: "AI helper could not complete this request."
                )
            }
        }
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

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }
}
