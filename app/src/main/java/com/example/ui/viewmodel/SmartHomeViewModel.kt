package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.GeminiSmartHomeAssistant
import com.example.data.model.AssistantActivity
import com.example.data.model.ChatMessage
import com.example.data.model.DeviceCategory
import com.example.data.model.HomeTelemetryCard
import com.example.data.model.SmartDevice
import com.example.data.model.SmartScene
import com.example.data.model.TuyaCloudConfig
import com.example.data.model.TuyaRegion
import com.example.data.model.UiState
import com.example.data.repository.SmartHomeRepository
import com.example.data.weather.LiveWeatherTelemetry
import com.example.data.weather.WeatherTelemetryClient
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private const val TAG = "SmartHomeVM"
private const val STOP_TIMEOUT_MILLIS = 5000L

class SmartHomeViewModel(
    private val repository: SmartHomeRepository,
    private val aiAssistant: GeminiSmartHomeAssistant,
    private val weatherClient: WeatherTelemetryClient,
    private val currentUserId: String
) : ViewModel() {

    val tuyaConfigState: StateFlow<UiState<TuyaCloudConfig?>> = repository.observeTuyaConfig(currentUserId)
        .map<TuyaCloudConfig?, UiState<TuyaCloudConfig?>> { UiState.Success(it) }
        .catch { error -> emit(unwrapError(error, "Failed to load Tuya configuration")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val devicesState: StateFlow<UiState<List<SmartDevice>>> = repository.observeDevices(currentUserId)
        .map<List<SmartDevice>, UiState<List<SmartDevice>>> { UiState.Success(it) }
        .catch { error -> emit(unwrapError(error, "Failed to observe devices")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val scenesState: StateFlow<UiState<List<SmartScene>>> = repository.observeScenes(currentUserId)
        .map<List<SmartScene>, UiState<List<SmartScene>>> { UiState.Success(it) }
        .catch { error -> emit(unwrapError(error, "Failed to observe scenes")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val activitiesState: StateFlow<UiState<List<AssistantActivity>>> = repository.observeActivities(currentUserId)
        .map<List<AssistantActivity>, UiState<List<AssistantActivity>>> { UiState.Success(it) }
        .catch { error -> emit(unwrapError(error, "Failed to observe assistant activity")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    private val _weatherState = MutableStateFlow<LiveWeatherTelemetry?>(null)
    val weatherState: StateFlow<LiveWeatherTelemetry?> = _weatherState.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isAiThinking = MutableStateFlow(false)
    val isAiThinking: StateFlow<Boolean> = _isAiThinking.asStateFlow()

    private val _tuyaSyncBusy = MutableStateFlow(false)
    val tuyaSyncBusy: StateFlow<Boolean> = _tuyaSyncBusy.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _lastSpokenReply = MutableStateFlow<String?>(null)
    val lastSpokenReply: StateFlow<String?> = _lastSpokenReply.asStateFlow()

    private val _sleepTimerMinutes = MutableStateFlow<Int?>(null)
    val sleepTimerMinutes: StateFlow<Int?> = _sleepTimerMinutes.asStateFlow()
    private var sleepTimerJob: Job? = null

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureWorkspaceInitialized(currentUserId)
                .onFailure { e ->
                    Log.e(TAG, "Workspace init failed", e)
                    _statusBanner.value = e.localizedMessage ?: "Failed to initialize smart home"
                }
        }
        viewModelScope.launch(Dispatchers.IO) {
            tuyaConfigState
                .map { state -> (state as? UiState.Success)?.data?.city?.ifBlank { "Jakarta, Indonesia" } ?: "Jakarta, Indonesia" }
                .distinctUntilChanged()
                .collectLatest { city ->
                    weatherClient.fetchForCity(city).onSuccess { live ->
                        _weatherState.value = live
                    }
                }
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun showNotice(message: String) {
        _statusBanner.value = message
    }

    fun clearSpokenReply() {
        _lastSpokenReply.value = null
    }

    fun refreshTelemetryAndTuya() {
        val config = (tuyaConfigState.value as? UiState.Success)?.data
        val devices = (devicesState.value as? UiState.Success)?.data.orEmpty()
        val city = config?.city?.ifBlank { "Jakarta, Indonesia" } ?: "Jakarta, Indonesia"

        viewModelScope.launch {
            _tuyaSyncBusy.value = true
            weatherClient.fetchForCity(city).onSuccess { live ->
                _weatherState.value = live
            }
            if (config != null && config.linked) {
                repository.refreshTuyaLiveStates(config, devices)
                    .onSuccess { count ->
                        _statusBanner.value = "Synced $count Tuya device(s) & live weather"
                    }
                    .onFailure { e ->
                        _statusBanner.value = e.localizedMessage ?: "Tuya live sync failed"
                    }
            } else {
                _statusBanner.value = "Live weather updated for $city"
            }
            _tuyaSyncBusy.value = false
        }
    }

    fun toggleDevice(device: SmartDevice) {
        viewModelScope.launch {
            val config = (tuyaConfigState.value as? UiState.Success)?.data
            repository.toggleDevice(device, config)
                .onFailure { e ->
                    _statusBanner.value = e.localizedMessage ?: "Failed to update ${device.name}"
                }
        }
    }

    fun updateDeviceControls(
        device: SmartDevice,
        powerOn: Boolean,
        brightness: Int,
        targetTemp: Int,
        favorite: Boolean
    ) {
        viewModelScope.launch {
            val config = (tuyaConfigState.value as? UiState.Success)?.data
            repository.updateDeviceControls(device, config, powerOn, brightness, targetTemp, favorite)
                .onSuccess {
                    _statusBanner.value = "${device.name} updated"
                }
                .onFailure { e ->
                    _statusBanner.value = e.localizedMessage ?: "Failed to update ${device.name}"
                }
        }
    }

    fun addDevice(name: String, category: DeviceCategory, room: String, tuyaDeviceId: String) {
        viewModelScope.launch {
            repository.addDevice(name, category, room, tuyaDeviceId)
                .onSuccess {
                    _statusBanner.value = "$name added to $room"
                }
                .onFailure { e ->
                    _statusBanner.value = e.localizedMessage ?: "Could not add device"
                }
        }
    }

    fun deleteDevice(device: SmartDevice) {
        viewModelScope.launch {
            repository.deleteDevice(device.id)
                .onSuccess {
                    _statusBanner.value = "${device.name} removed"
                }
                .onFailure { e ->
                    _statusBanner.value = e.localizedMessage ?: "Could not remove device"
                }
        }
    }

    fun triggerScene(scene: SmartScene) {
        viewModelScope.launch {
            val devices = (devicesState.value as? UiState.Success)?.data.orEmpty()
            val config = (tuyaConfigState.value as? UiState.Success)?.data
            repository.triggerScene(scene, devices, config)
                .onSuccess {
                    _statusBanner.value = "${scene.title} ${if (!scene.active) "activated" else "paused"}"
                }
                .onFailure { e ->
                    _statusBanner.value = e.localizedMessage ?: "Scene trigger failed"
                }
        }
    }

    fun quickAction(actionType: String) {
        val devices = (devicesState.value as? UiState.Success)?.data.orEmpty()
        val config = (tuyaConfigState.value as? UiState.Success)?.data
        val scenes = (scenesState.value as? UiState.Success)?.data.orEmpty()
        when (actionType) {
            "timer" -> {
                if (sleepTimerJob?.isActive == true) {
                    sleepTimerJob?.cancel()
                    sleepTimerJob = null
                    _sleepTimerMinutes.value = null
                    _statusBanner.value = "Sleep timer cancelled"
                } else {
                    sleepTimerJob = viewModelScope.launch {
                        for (remaining in 30 downTo 1) {
                            _sleepTimerMinutes.value = remaining
                            delay(60_000L)
                        }
                        _sleepTimerMinutes.value = null
                        val currentDevices = (devicesState.value as? UiState.Success)?.data.orEmpty()
                        val currentConfig = (tuyaConfigState.value as? UiState.Success)?.data
                        val currentScenes = (scenesState.value as? UiState.Success)?.data.orEmpty()
                        val nightScene = currentScenes.firstOrNull { it.iconType == "night" }
                        if (nightScene != null && !nightScene.active) {
                            repository.triggerScene(nightScene, currentDevices, currentConfig)
                        } else {
                            currentDevices.filter {
                                it.powerOn && (it.category == DeviceCategory.LAMP.key || it.category == DeviceCategory.LIGHT.key)
                            }.forEach { lamp ->
                                repository.toggleDevice(lamp, currentConfig, false)
                            }
                        }
                        _statusBanner.value = "Sleep timer completed: lights turned off"
                    }
                    _statusBanner.value = "Sleep timer started (30 min)"
                }
            }
            "sleep" -> {
                viewModelScope.launch {
                    val nightScene = scenes.firstOrNull { it.iconType == "night" }
                    if (nightScene != null) {
                        repository.triggerScene(nightScene, devices, config)
                        _statusBanner.value = "${nightScene.title} ${if (!nightScene.active) "activated" else "paused"}"
                    } else {
                        _statusBanner.value = "No night routine configured"
                    }
                }
            }
            "brightness" -> {
                viewModelScope.launch {
                    val lamp = devices.firstOrNull {
                        it.category == DeviceCategory.LAMP.key || it.category == DeviceCategory.LIGHT.key
                    }
                    if (lamp != null) {
                        val nextBright = if (lamp.brightness >= 90L) 50 else 100
                        repository.updateDeviceControls(
                            lamp,
                            config,
                            true,
                            nextBright,
                            lamp.targetTemp.toInt(),
                            lamp.favorite
                        )
                        _statusBanner.value = "${lamp.name} brightness set to $nextBright%"
                    } else {
                        _statusBanner.value = "Add a Smart Lamp or Light first"
                    }
                }
            }
            "fan" -> {
                viewModelScope.launch {
                    val air = devices.firstOrNull {
                        it.category == DeviceCategory.AIR_PURIFIER.key || it.category == DeviceCategory.THERMOSTAT.key
                    }
                    if (air != null) {
                        repository.toggleDevice(air, config)
                        _statusBanner.value = "${air.name} toggled"
                    } else {
                        _statusBanner.value = "Add an Air Purifier or Climate AC first"
                    }
                }
            }
        }
    }

    fun saveAndSyncTuya(
        region: TuyaRegion,
        accessId: String,
        accessSecret: String,
        tuyaUid: String,
        homeName: String,
        city: String,
        connectLiveTuya: Boolean,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _tuyaSyncBusy.value = true
            repository.saveAndSyncTuyaConfig(
                region = region,
                accessId = accessId,
                accessSecret = accessSecret,
                tuyaUid = tuyaUid,
                homeName = homeName,
                city = city,
                connectLiveTuya = connectLiveTuya
            ).onSuccess { msg ->
                _statusBanner.value = msg
                onComplete()
            }.onFailure { e ->
                _statusBanner.value = e.localizedMessage ?: "Tuya Cloud connection failed"
            }
            _tuyaSyncBusy.value = false
        }
    }

    fun voteMessage(messageId: String, vote: Int) {
        _chatMessages.value = _chatMessages.value.map { msg ->
            if (msg.id == messageId) {
                val nextVote = if (msg.feedbackVote == vote) 0 else vote
                msg.copy(feedbackVote = nextVote)
            } else msg
        }
        val notice = when (vote) {
            1 -> "Marked helpful"
            -1 -> "Feedback recorded"
            else -> null
        }
        if (notice != null) _statusBanner.value = notice
    }

    fun sendAiPrompt(prompt: String, source: String = "chat", speakReply: Boolean = false) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isBlank() || _isAiThinking.value) return

        val timeLabel = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = cleanPrompt,
            timestampLabel = timeLabel
        )
        val streamingId = UUID.randomUUID().toString()
        val thinkingMsg = ChatMessage(
            id = streamingId,
            isUser = false,
            text = "Thinking…",
            timestampLabel = timeLabel,
            isStreaming = true
        )
        _chatMessages.value = _chatMessages.value + userMsg + thinkingMsg
        _isAiThinking.value = true

        viewModelScope.launch {
            val devices = (devicesState.value as? UiState.Success)?.data.orEmpty()
            val scenes = (scenesState.value as? UiState.Success)?.data.orEmpty()
            val config = (tuyaConfigState.value as? UiState.Success)?.data
            val liveWeather = _weatherState.value

            val indoorTemp = devices.firstOrNull {
                it.category == DeviceCategory.THERMOSTAT.key || it.category == DeviceCategory.AIR_PURIFIER.key
            }?.targetTemp?.toInt() ?: liveWeather?.tempCelsius ?: 24
            val liveHumidity = liveWeather?.humidityPercent ?: 60
            val energyKwh = devices.filter { it.powerOn }.sumOf { it.powerWatts } * 0.12

            val result = aiAssistant.processCommand(
                userMessage = cleanPrompt,
                devices = devices,
                scenes = scenes,
                tuyaConfig = config,
                temperatureCelsius = indoorTemp,
                humidityPercent = liveHumidity,
                energyKwh = energyKwh
            )

            result.onSuccess { plan ->
                var actionTaken = ""

                when (plan.intentType) {
                    "control_device" -> {
                        val matched = resolveTargetDevices(devices, plan.targetDeviceName, plan.targetRoom)
                        val names = mutableListOf<String>()
                        for (device in matched) {
                            val nextPower = when (plan.desiredPower) {
                                "on" -> true
                                "off" -> false
                                "toggle" -> !device.powerOn
                                else -> device.powerOn
                            }
                            val nextBrightness = if (plan.desiredBrightness in 0..100) {
                                plan.desiredBrightness
                            } else {
                                device.brightness.toInt()
                            }
                            val nextTemp = if (plan.desiredTemp in 16..32) {
                                plan.desiredTemp
                            } else {
                                device.targetTemp.toInt()
                            }
                            repository.updateDeviceControls(
                                device = device,
                                tuyaConfig = config,
                                powerOn = nextPower,
                                brightness = nextBrightness,
                                targetTemp = nextTemp,
                                favorite = device.favorite
                            )
                            names.add("${device.name} (${if (nextPower) "ON" else "OFF"})")
                        }
                        if (names.isNotEmpty()) {
                            actionTaken = names.joinToString(", ")
                        }
                    }

                    "activate_scene" -> {
                        val matchedScene = scenes.firstOrNull {
                            it.title.equals(plan.sceneName, ignoreCase = true) ||
                                it.title.contains(plan.sceneName, ignoreCase = true)
                        }
                        if (matchedScene != null) {
                            repository.triggerScene(matchedScene, devices, config)
                            actionTaken = "Scene: ${matchedScene.title}"
                        }
                    }
                }

                val updatedDevices = devices.map { d ->
                    if (actionTaken.contains(d.name)) {
                        val nextPower = when (plan.desiredPower) {
                            "on" -> true
                            "off" -> false
                            "toggle" -> !d.powerOn
                            else -> d.powerOn
                        }
                        d.copy(powerOn = nextPower)
                    } else d
                }

                val updatedEnergy = updatedDevices.filter { it.powerOn }.sumOf { it.powerWatts } * 0.12
                val telemetry = if (plan.showTelemetryCard) {
                    HomeTelemetryCard(
                        city = liveWeather?.cityDisplay ?: config?.city ?: "Jakarta, Indonesia",
                        tempCelsius = liveWeather?.tempCelsius ?: indoorTemp,
                        humidityPercent = liveHumidity,
                        aqi = liveWeather?.aqi ?: 0,
                        conditionLabel = liveWeather?.conditionLabel ?: "Live Telemetry",
                        energyKwh = updatedEnergy,
                        activeDevicesCount = updatedDevices.count { it.powerOn },
                        totalDevicesCount = updatedDevices.size
                    )
                } else null

                repository.logAssistantActivity(
                    prompt = cleanPrompt,
                    response = plan.replyText,
                    source = source,
                    executedAction = actionTaken.ifBlank { "AI Assistant Reply" }
                )

                _chatMessages.value = _chatMessages.value.map { msg ->
                    if (msg.id == streamingId) {
                        msg.copy(
                            text = plan.replyText,
                            executedAction = actionTaken.ifBlank { null },
                            telemetryCard = telemetry,
                            isStreaming = false
                        )
                    } else msg
                }

                if (speakReply) {
                    _lastSpokenReply.value = plan.replyText
                }
            }.onFailure { error ->
                val msg = error.localizedMessage ?: "Unable to reach Gemini AI."
                _chatMessages.value = _chatMessages.value.map { item ->
                    if (item.id == streamingId) {
                        item.copy(
                            text = "Error: $msg",
                            isStreaming = false
                        )
                    } else item
                }
                _statusBanner.value = msg
            }

            _isAiThinking.value = false
        }
    }

    private fun resolveTargetDevices(
        devices: List<SmartDevice>,
        targetName: String,
        targetRoom: String
    ): List<SmartDevice> {
        if (targetRoom.equals("all", ignoreCase = true) ||
            targetName.contains("all", ignoreCase = true) ||
            targetName.contains("semua", ignoreCase = true)
        ) {
            return devices
        }
        val byName = if (targetName.isNotBlank()) {
            devices.filter {
                it.name.contains(targetName, ignoreCase = true) ||
                    targetName.contains(it.name, ignoreCase = true) ||
                    it.category.contains(targetName, ignoreCase = true)
            }
        } else emptyList()
        if (byName.isNotEmpty()) return byName

        if (targetRoom.isNotBlank()) {
            val byRoom = devices.filter { it.room.contains(targetRoom, ignoreCase = true) }
            if (byRoom.isNotEmpty()) return byRoom
        }
        return emptyList()
    }

    private fun unwrapError(error: Throwable, fallback: String): UiState.Error {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, fallback, rootError)
        return UiState.Error(rootError.message ?: fallback)
    }

    override fun onCleared() {
        super.onCleared()
        sleepTimerJob?.cancel()
    }
}
