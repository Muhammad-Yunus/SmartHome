package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class TuyaRegion(val displayName: String, val baseUrl: String) {
    SINGAPORE("Singapore (SEA)", "https://openapi.tuyasg.com"),
    WESTERN_AMERICA("US West", "https://openapi.tuyaus.com"),
    EASTERN_AMERICA("US East", "https://openapi-ueaz.tuyaus.com"),
    CENTRAL_EUROPE("Central Europe", "https://openapi.tuyaeu.com"),
    INDIA("India", "https://openapi.tuyain.com"),
    CHINA("China", "https://openapi.tuyacn.com");

    companion object {
        fun fromDisplayName(raw: String): TuyaRegion =
            entries.firstOrNull { it.displayName == raw } ?: SINGAPORE

        fun requireTrustedBaseUrl(raw: String): String {
            val clean = raw.trim().trimEnd('/')
            return entries.firstOrNull { it.baseUrl == clean }?.baseUrl
                ?: throw IllegalArgumentException("Untrusted Tuya Cloud endpoint")
        }
    }
}

enum class DeviceCategory(val key: String, val displayLabel: String) {
    LAMP("lamp", "Smart Lamp"),
    VACUUM("vacuum", "Vacuum Cleaner"),
    CCTV("cctv", "CCTV Camera"),
    SPEAKER("speaker", "Smart Speaker"),
    LIGHT("light", "Light"),
    AIR_PURIFIER("air_purifier", "Air Lamp"),
    THERMOSTAT("thermostat", "Climate AC");

    companion object {
        fun fromKey(raw: String): DeviceCategory =
            entries.firstOrNull { it.key == raw } ?: LAMP
    }
}

@Keep
@IgnoreExtraProperties
data class TuyaCloudConfig(
    @DocumentId val id: String = "",
    val userId: String = "",
    val regionName: String = TuyaRegion.SINGAPORE.displayName,
    val baseUrl: String = TuyaRegion.SINGAPORE.baseUrl,
    val accessId: String = "",
    val accessSecret: String = "",
    val tuyaUid: String = "",
    val connectionMode: String = "quick_sandbox",
    val homeName: String = "My Smart Home",
    val city: String = "Jakarta, Indonesia",
    val linked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SmartDevice(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = DeviceCategory.LAMP.key,
    val room: String = "Living Room",
    val deviceCountLabel: String = "Living Room | 1 Devices",
    val tuyaDeviceId: String = "",
    val powerOn: Boolean = false,
    val favorite: Boolean = false,
    val brightness: Long = 80L,
    val targetTemp: Long = 24L,
    val powerWatts: Long = 18L,
    val online: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SmartScene(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subtitle: String = "",
    val scheduleTime: String = "",
    val iconType: String = "night",
    val active: Boolean = false,
    val tuyaSceneId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AssistantActivity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val prompt: String = "",
    val response: String = "",
    val source: String = "voice",
    val executedAction: String = "",
    val dayTag: String = "Today",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class HomeTelemetryCard(
    val city: String,
    val tempCelsius: Int,
    val humidityPercent: Int,
    val aqi: Int,
    val conditionLabel: String,
    val energyKwh: Double,
    val activeDevicesCount: Int,
    val totalDevicesCount: Int
)

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampLabel: String,
    val executedAction: String? = null,
    val telemetryCard: HomeTelemetryCard? = null,
    val isStreaming: Boolean = false,
    val feedbackVote: Int = 0 // 1 = liked, -1 = disliked, 0 = none
)
