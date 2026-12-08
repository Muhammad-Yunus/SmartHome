package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ai.GeminiSmartHomeAssistant
import com.example.data.auth.attemptAutoSignIn
import com.example.data.auth.signOutUser
import com.example.data.model.DeviceCategory
import com.example.data.model.HomeTelemetryCard
import com.example.data.model.SmartDevice
import com.example.data.model.UiState
import com.example.data.repository.SmartHomeRepository
import com.example.data.weather.WeatherTelemetryClient
import com.example.firebase.configureAppCheck
import com.example.firebase.isFirebaseConfigured
import com.example.ui.components.FloatingBottomNavPill
import com.example.ui.components.MainNavTab
import com.example.ui.screens.AddDeviceBottomSheet
import com.example.ui.screens.AllDevicesScreen
import com.example.ui.screens.AssistantChatScreen
import com.example.ui.screens.AssistantHubScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DeviceControlBottomSheet
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.TuyaQuickSetupScreen
import com.example.ui.screens.VoiceListeningScreen
import com.example.ui.theme.AiOrbBlue
import com.example.ui.theme.AppMeshGradientBrush
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SmartHomeTheme
import com.example.ui.viewmodel.SmartHomeViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            SmartHomeTheme {
                AppContent()
            }
        }
    }
}

private enum class AssistantSubMode {
    HUB,
    VOICE,
    CHAT
}

@Composable
private fun AppContent() {
    val context = LocalContext.current
    val windowInfo = LocalWindowInfo.current
    val scope = rememberCoroutineScope()
    val credentialManagerLazy = remember(context) { lazy { CredentialManager.create(context) } }

    var authResolved by remember { mutableStateOf(false) }
    var firebaseReady by remember { mutableStateOf(false) }
    var currentUser by remember { mutableStateOf<FirebaseUser?>(null) }

    LaunchedEffect(Unit) {
        // Yield Frame 1 completely so SurfaceSyncGroup finishes without main-thread SDK init contention
        withFrameNanos { }
        val (isFirebaseReady, resolvedUser) = withContext(Dispatchers.IO) {
            val ready = isFirebaseConfigured(context)
            val user = if (ready) {
                val authUser = Firebase.auth.currentUser
                if (authUser != null) {
                    val databaseId = context.applicationContext.getString(R.string.firestore_database_id)
                    FirebaseFirestore.getInstance(databaseId)
                }
                authUser
            } else {
                null
            }
            ready to user
        }
        firebaseReady = isFirebaseReady
        currentUser = resolvedUser
        authResolved = true

        if (isFirebaseReady && resolvedUser == null) {
            // Wait until window focus & initial SurfaceSyncGroup transaction finish before CredentialManager IPC
            snapshotFlow { windowInfo.isWindowFocused }.first { it }
            delay(650)
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManagerLazy.value,
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    if (authResolved && firebaseReady) {
        DisposableEffect(Unit) {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                currentUser = auth.currentUser
            }
            Firebase.auth.addAuthStateListener(listener)
            onDispose { Firebase.auth.removeAuthStateListener(listener) }
        }
    }

    if (!authResolved) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AppMeshGradientBrush),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(32.dp),
                color = AiOrbBlue,
                strokeWidth = 3.dp
            )
        }
    } else if (currentUser == null) {
        AuthScreen(
            initialErrorMessage = if (!firebaseReady) {
                stringResource(R.string.firebase_not_configured_error)
            } else {
                null
            },
            onAuthSuccess = {
                if (isFirebaseConfigured(context)) {
                    currentUser = Firebase.auth.currentUser
                }
            }
        )
    } else {
        val user = currentUser!!
        val uid = user.uid
        key(uid) {
            val viewModel: SmartHomeViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        val repo = SmartHomeRepository(db = db)
                        SmartHomeViewModel(
                            repository = repo,
                            aiAssistant = GeminiSmartHomeAssistant(),
                            weatherClient = WeatherTelemetryClient(),
                            currentUserId = uid
                        )
                    }
                }
            )

            SmartHomeMainContainer(
                userDisplayName = user.displayName.orEmpty(),
                userEmail = user.email.orEmpty(),
                userPhotoUrl = user.photoUrl?.toString(),
                viewModel = viewModel,
                onSignOut = {
                    signOutUser(credentialManagerLazy.value, scope) {
                        currentUser = null
                    }
                }
            )
        }
    }
}

@Composable
private fun SmartHomeMainContainer(
    userDisplayName: String,
    userEmail: String,
    userPhotoUrl: String?,
    viewModel: SmartHomeViewModel,
    onSignOut: () -> Unit
) {
    val tuyaConfigState by viewModel.tuyaConfigState.collectAsStateWithLifecycle()
    val devicesState by viewModel.devicesState.collectAsStateWithLifecycle()
    val scenesState by viewModel.scenesState.collectAsStateWithLifecycle()
    val activitiesState by viewModel.activitiesState.collectAsStateWithLifecycle()
    val weatherState by viewModel.weatherState.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isAiThinking by viewModel.isAiThinking.collectAsStateWithLifecycle()
    val tuyaSyncBusy by viewModel.tuyaSyncBusy.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val lastSpokenReply by viewModel.lastSpokenReply.collectAsStateWithLifecycle()
    val sleepTimerMinutes by viewModel.sleepTimerMinutes.collectAsStateWithLifecycle()

    val tuyaConfig = (tuyaConfigState as? UiState.Success)?.data
    val devices = (devicesState as? UiState.Success)?.data.orEmpty()
    val scenes = (scenesState as? UiState.Success)?.data.orEmpty()
    val activities = (activitiesState as? UiState.Success)?.data.orEmpty()

    val liveTelemetryCard = remember(weatherState, tuyaConfig, devices) {
        val activeDevices = devices.filter { it.powerOn }
        val indoorTemp = devices.firstOrNull {
            it.category == DeviceCategory.THERMOSTAT.key || it.category == DeviceCategory.AIR_PURIFIER.key
        }?.targetTemp?.toInt() ?: weatherState?.tempCelsius
        if (weatherState == null && indoorTemp == null && devices.isEmpty()) {
            null
        } else {
            HomeTelemetryCard(
                city = weatherState?.cityDisplay ?: tuyaConfig?.city?.ifBlank { "Jakarta, Indonesia" } ?: "Jakarta, Indonesia",
                tempCelsius = indoorTemp ?: 24,
                humidityPercent = weatherState?.humidityPercent ?: 60,
                aqi = weatherState?.aqi ?: 0,
                conditionLabel = weatherState?.conditionLabel ?: "Live Telemetry",
                energyKwh = activeDevices.sumOf { it.powerWatts } * 0.12,
                activeDevicesCount = activeDevices.size,
                totalDevicesCount = devices.size
            )
        }
    }

    var activeTab by remember { mutableStateOf(MainNavTab.HOME) }
    var assistantMode by remember { mutableStateOf(AssistantSubMode.HUB) }
    var selectedDeviceForControl by remember { mutableStateOf<SmartDevice?>(null) }
    var showAddDeviceSheet by remember { mutableStateOf(false) }

    val firstName = remember(userDisplayName) {
        userDisplayName.trim().substringBefore(" ").ifBlank { "Friend" }
    }

    LaunchedEffect(statusBanner) {
        if (statusBanner != null) {
            delay(3200)
            viewModel.clearBanner()
        }
    }

    if (activeTab != MainNavTab.HOME && assistantMode == AssistantSubMode.HUB) {
        BackHandler {
            activeTab = MainNavTab.HOME
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            activeTab == MainNavTab.ASSISTANT && assistantMode == AssistantSubMode.VOICE -> {
                VoiceListeningScreen(
                    onClose = { assistantMode = AssistantSubMode.HUB },
                    onSwitchToTextChat = { assistantMode = AssistantSubMode.CHAT },
                    onSubmitTranscript = { spoken ->
                        assistantMode = AssistantSubMode.CHAT
                        viewModel.sendAiPrompt(spoken, source = "voice", speakReply = true)
                    }
                )
            }

            activeTab == MainNavTab.ASSISTANT && assistantMode == AssistantSubMode.CHAT -> {
                AssistantChatScreen(
                    messages = chatMessages,
                    liveTelemetryCard = liveTelemetryCard,
                    isThinking = isAiThinking,
                    userDisplayName = userDisplayName,
                    userPhotoUrl = userPhotoUrl,
                    lastSpokenReply = lastSpokenReply,
                    onClearSpokenReply = viewModel::clearSpokenReply,
                    onBack = { assistantMode = AssistantSubMode.HUB },
                    onOpenDashboard = {
                        assistantMode = AssistantSubMode.HUB
                        activeTab = MainNavTab.HOME
                    },
                    onOpenVoiceListening = { assistantMode = AssistantSubMode.VOICE },
                    onSendPrompt = { prompt, speak ->
                        viewModel.sendAiPrompt(prompt, source = "chat", speakReply = speak)
                    },
                    onVoteMessage = viewModel::voteMessage,
                    onShowFeedback = viewModel::showNotice
                )
            }

            else -> {
                when (activeTab) {
                    MainNavTab.HOME -> {
                        HomeDashboardScreen(
                            userDisplayName = userDisplayName,
                            userPhotoUrl = userPhotoUrl,
                            tuyaConfig = tuyaConfig,
                            weather = weatherState,
                            devices = devices,
                            scenes = scenes,
                            sleepTimerMinutes = sleepTimerMinutes,
                            onToggleDevice = viewModel::toggleDevice,
                            onSelectDevice = { selectedDeviceForControl = it },
                            onTriggerScene = viewModel::triggerScene,
                            onQuickAction = viewModel::quickAction,
                            onRefreshTelemetryAndTuya = viewModel::refreshTelemetryAndTuya,
                            onOpenTuyaSetup = { activeTab = MainNavTab.TUYA },
                            onOpenSettings = { activeTab = MainNavTab.PROFILE },
                            onOpenAddDevice = { showAddDeviceSheet = true }
                        )
                    }

                    MainNavTab.DEVICES -> {
                        AllDevicesScreen(
                            devices = devices,
                            tuyaConfig = tuyaConfig,
                            onToggleDevice = viewModel::toggleDevice,
                            onSelectDevice = { selectedDeviceForControl = it },
                            onOpenAddDevice = { showAddDeviceSheet = true },
                            onRefreshTuyaSync = viewModel::refreshTelemetryAndTuya,
                            onOpenTuyaSetup = { activeTab = MainNavTab.TUYA },
                            onOpenSettings = { activeTab = MainNavTab.PROFILE }
                        )
                    }

                    MainNavTab.ASSISTANT -> {
                        AssistantHubScreen(
                            firstName = firstName,
                            userPhotoUrl = userPhotoUrl,
                            scenes = scenes,
                            activities = activities,
                            sleepTimerMinutes = sleepTimerMinutes,
                            onBackToSmartHome = { activeTab = MainNavTab.HOME },
                            onOpenProfile = { activeTab = MainNavTab.PROFILE },
                            onOpenVoiceListening = { assistantMode = AssistantSubMode.VOICE },
                            onOpenGeminiChat = { assistantMode = AssistantSubMode.CHAT },
                            onQuickPrompt = { prompt ->
                                assistantMode = AssistantSubMode.CHAT
                                viewModel.sendAiPrompt(prompt, source = "chat", speakReply = false)
                            },
                            onCancelSleepTimer = { viewModel.quickAction("timer") },
                            onTriggerScene = viewModel::triggerScene
                        )
                    }

                    MainNavTab.TUYA -> {
                        TuyaQuickSetupScreen(
                            existingConfig = tuyaConfig,
                            isBusy = tuyaSyncBusy,
                            onConnectAndSync = { region, id, secret, tuyaUid, home, city, connectLiveTuya ->
                                viewModel.saveAndSyncTuya(
                                    region = region,
                                    accessId = id,
                                    accessSecret = secret,
                                    tuyaUid = tuyaUid,
                                    homeName = home,
                                    city = city,
                                    connectLiveTuya = connectLiveTuya,
                                    onComplete = { activeTab = MainNavTab.HOME }
                                )
                            }
                        )
                    }

                    MainNavTab.PROFILE -> {
                        ProfileSettingsScreen(
                            userName = userDisplayName,
                            userEmail = userEmail,
                            userPhotoUrl = userPhotoUrl,
                            tuyaConfig = tuyaConfig,
                            onOpenTuyaSetup = { activeTab = MainNavTab.TUYA },
                            onSignOut = onSignOut
                        )
                    }
                }

                FloatingBottomNavPill(
                    activeTab = activeTab,
                    useDarkPillAccent = true,
                    onSelectTab = { nextTab ->
                        assistantMode = AssistantSubMode.HUB
                        activeTab = nextTab
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }

        // Non-intrusive top status toast banner
        AnimatedVisibility(
            visible = statusBanner != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 8.dp, start = 20.dp, end = 20.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFF111827).copy(alpha = 0.92f),
                shadowElevation = 8.dp
            ) {
                Text(
                    text = statusBanner.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = PureWhite,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }

        if (selectedDeviceForControl != null) {
            DeviceControlBottomSheet(
                device = selectedDeviceForControl!!,
                onDismiss = { selectedDeviceForControl = null },
                onDelete = { viewModel.deleteDevice(selectedDeviceForControl!!) },
                onSave = { power, brightness, temp, fav ->
                    viewModel.updateDeviceControls(
                        device = selectedDeviceForControl!!,
                        powerOn = power,
                        brightness = brightness,
                        targetTemp = temp,
                        favorite = fav
                    )
                }
            )
        }

        if (showAddDeviceSheet) {
            AddDeviceBottomSheet(
                onDismiss = { showAddDeviceSheet = false },
                onAdd = { name, category, room, tuyaId ->
                    viewModel.addDevice(name, category, room, tuyaId)
                }
            )
        }
    }
}
