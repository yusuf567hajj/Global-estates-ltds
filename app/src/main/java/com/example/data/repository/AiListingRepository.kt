package com.example.data.repository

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

private const val TAG = "AiListingRepo"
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

enum class DescriptionStyle(val label: String, val guidance: String) {
    SHORT("Short", "2–3 crisp, compelling sentences (around 45–65 words)."),
    STANDARD("Standard", "2 cohesive, editorial paragraphs (around 100–140 words)."),
    DETAILED("Detailed", "3 structured paragraphs with a concise bullet list of supplied highlights (around 170–220 words).")
}

data class ListingFactsInput(
    val title: String,
    val propertyType: String,
    val category: String,
    val country: String,
    val city: String,
    val location: String,
    val bedrooms: Long,
    val bathrooms: Long,
    val guests: Long,
    val size: Double,
    val sizeUnit: String,
    val price: Double,
    val currency: String,
    val amenities: List<String>,
    val ownerNotes: String,
    val existingDescription: String = ""
)

class AiListingRepository {

    private val strictFactInstruction = content {
        text(
            "You are the luxury real estate copywriter for Global Estates. " +
                "STRICT GROUNDING RULE: Use ONLY the exact facts supplied by the listing owner. " +
                "NEVER invent, guess, or embellish bedrooms, bathrooms, guest capacity, amenities, " +
                "distances, transport times, ocean/mountain views, facilities, prices, or legal/title status " +
                "that were not explicitly provided in the input. Write refined, trustworthy, accurate copy."
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = strictFactInstruction
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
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
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun generateDescriptionStream(
        facts: ListingFactsInput,
        style: DescriptionStyle
    ): Flow<String> = streamPrompt(buildGeneratePrompt(facts, style))

    fun improveDescriptionStream(
        facts: ListingFactsInput
    ): Flow<String> = streamPrompt(buildImprovePrompt(facts))

    fun translateDescriptionStream(
        textToTranslate: String,
        targetLanguage: String
    ): Flow<String> = streamPrompt(
        "Translate the following property listing description accurately into $targetLanguage. " +
            "Preserve all numbers, amenities, and facts exactly without adding or removing facts:\n\n" +
            textToTranslate
    )

    private fun streamPrompt(prompt: String): Flow<String> = flow {
        val result = runWithFallback { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                }
            }
            accumulated.toString()
        }
        if (result.isBlank()) {
            throw IllegalStateException("AI returned an empty description. Please try again.")
        }
        emit(result.trim())
    }

    private fun buildGeneratePrompt(facts: ListingFactsInput, style: DescriptionStyle): String = """
        Write a ${style.label} property listing description following these instructions: ${style.guidance}
        
        Supplied Facts (DO NOT invent anything outside this list):
        - Title: ${facts.title.ifBlank { "Not specified" }}
        - Property Type: ${facts.propertyType}
        - Category: ${facts.category}
        - Location: ${listOf(facts.location, facts.city, facts.country).filter { it.isNotBlank() }.joinToString(", ")}
        - Bedrooms: ${facts.bedrooms}
        - Bathrooms: ${facts.bathrooms}
        - Max Guests: ${facts.guests}
        - Size: ${if (facts.size > 0) "${facts.size} ${facts.sizeUnit}" else "Not specified"}
        - Listed Price: ${if (facts.price > 0) "${facts.currency} ${facts.price}" else "Not specified"}
        - Verified Amenities: ${if (facts.amenities.isEmpty()) "None specified" else facts.amenities.joinToString(", ")}
        - Owner Notes: ${facts.ownerNotes.ifBlank { "None provided" }}
    """.trimIndent()

    private fun buildImprovePrompt(facts: ListingFactsInput): String = """
        Rewrite and polish the owner's existing listing description for clarity, warmth, and luxury presentation.
        Do NOT add any new amenities, views, distances, or claims not present in the supplied facts or original description.
        
        Supplied Facts:
        - Property Type: ${facts.propertyType} (${facts.category})
        - Location: ${listOf(facts.location, facts.city, facts.country).filter { it.isNotBlank() }.joinToString(", ")}
        - Bedrooms: ${facts.bedrooms}, Bathrooms: ${facts.bathrooms}, Guests: ${facts.guests}
        - Amenities: ${facts.amenities.joinToString(", ").ifBlank { "None specified" }}
        
        Existing Description to Improve:
        ${facts.existingDescription}
    """.trimIndent()
}
