package com.example.data.ai

import android.util.Log
import com.example.data.model.SmartDevice
import com.example.data.model.SmartScene
import com.example.data.model.TuyaCloudConfig
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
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

private const val TAG = "GeminiSmartHome"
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

data class AssistantCommandPlan(
    val replyText: String,
    val intentType: String,
    val targetDeviceName: String,
    val targetRoom: String,
    val desiredPower: String,
    val desiredBrightness: Int,
    val desiredTemp: Int,
    val sceneName: String,
    val showTelemetryCard: Boolean
)

class GeminiSmartHomeAssistant {

    private val assistantSchema = Schema.obj(
        properties = mapOf(
            "replyText" to Schema.string(
                description = "Friendly, concise natural response in the user's language (Indonesian or English) confirming the smart home action or answering their question."
            ),
            "intentType" to Schema.enumeration(
                values = listOf("control_device", "activate_scene", "query_status", "general_chat"),
                description = "Action intent classified from user prompt"
            ),
            "targetDeviceName" to Schema.string(
                description = "Exact or partial name of the target device from the home device list, or empty string if none or all."
            ),
            "targetRoom" to Schema.string(
                description = "Room name such as Living Room, Bedroom, Entrance, or 'all' for all devices, or empty string."
            ),
            "desiredPower" to Schema.enumeration(
                values = listOf("on", "off", "toggle", "none"),
                description = "Power state change requested by user"
            ),
            "desiredBrightness" to Schema.integer(
                description = "Target brightness 0-100 if user specifies dimming/brightness, otherwise -1"
            ),
            "desiredTemp" to Schema.integer(
                description = "Target temperature 16-32 Celsius if user specifies temperature, otherwise -1"
            ),
            "sceneName" to Schema.string(
                description = "Exact scene name like Good night or Good morning if user asks to activate a scene, else empty string"
            ),
            "showTelemetryCard" to Schema.boolean(
                description = "True when user asks about weather, temperature, energy, humidity, or smart home status"
            )
        )
    )

    private val systemPrompt = content {
        text(
            "You are the Smart Home AI Voice Assistant powered by Gemini and connected to a Tuya Cloud backend. " +
                "Understand Indonesian and English commands naturally (e.g., 'nyalakan lampu', 'matikan semua', 'aktifkan mode good night', 'bagaimana suhu dan energi rumah?'). " +
                "Always match device names and scenes against the live device inventory provided in the prompt. " +
                "Keep replyText helpful, natural, and crisp (1-3 sentences)."
        )
    }

    private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = assistantSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt
        )

    private val primaryModel by lazy {
        buildModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    suspend fun processCommand(
        userMessage: String,
        devices: List<SmartDevice>,
        scenes: List<SmartScene>,
        tuyaConfig: TuyaCloudConfig?,
        temperatureCelsius: Int,
        humidityPercent: Int,
        energyKwh: Double
    ): Result<AssistantCommandPlan> {
        return try {
            val deviceSummary = devices.joinToString("\n") { d ->
                "- ${d.name} (category=${d.category}, room=${d.room}, powerOn=${d.powerOn}, brightness=${d.brightness}%, temp=${d.targetTemp}°C)"
            }
            val sceneSummary = scenes.joinToString(", ") { s -> "${s.title} (active=${s.active})" }
            val tuyaStatus = if (tuyaConfig?.linked == true) {
                "Connected to Tuya Cloud (${tuyaConfig.regionName}, home=${tuyaConfig.homeName}, city=${tuyaConfig.city})"
            } else {
                "Tuya Quick Hub local-cloud sync (${tuyaConfig?.homeName ?: "My Smart Home"}, city=${tuyaConfig?.city ?: "Jakarta, Indonesia"})"
            }

            val contextualPrompt = """
                Live Smart Home State:
                Backend: $tuyaStatus
                Telemetry: Temp=${temperatureCelsius}°C, Humidity=${humidityPercent}%, Energy=${String.format("%.1f", energyKwh)} kWh
                Available Scenes: $sceneSummary
                Devices:
                $deviceSummary

                User Message: "$userMessage"
            """.trimIndent()

            val jsonString = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(contextualPrompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("AI assistant returned an empty response."))
            }

            val json = JSONObject(jsonString)
            Result.success(
                AssistantCommandPlan(
                    replyText = json.optString("replyText", "Done."),
                    intentType = json.optString("intentType", "general_chat"),
                    targetDeviceName = json.optString("targetDeviceName", ""),
                    targetRoom = json.optString("targetRoom", ""),
                    desiredPower = json.optString("desiredPower", "none"),
                    desiredBrightness = json.optInt("desiredBrightness", -1),
                    desiredTemp = json.optInt("desiredTemp", -1),
                    sceneName = json.optString("sceneName", ""),
                    showTelemetryCard = json.optBoolean("showTelemetryCard", false)
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Assistant timed out after fallback", e)
            Result.failure(IllegalStateException("AI response timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Assistant failed", e)
            Result.failure(e)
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

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back to gemini-3.5-flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }
}
