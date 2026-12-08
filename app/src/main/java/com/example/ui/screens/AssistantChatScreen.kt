package com.example.ui.screens

import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ChatMessage
import com.example.data.model.HomeTelemetryCard
import com.example.ui.components.FourDotAssistantBadge
import com.example.ui.components.UserAvatarCircle
import com.example.ui.theme.AiOrbBlue
import com.example.ui.theme.AiOrbPurple
import com.example.ui.theme.AmberTemp
import com.example.ui.theme.AppMeshGradientBrush
import com.example.ui.theme.EmeraldEnergy
import com.example.ui.theme.GlassBubbleWhite
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UserBubbleBg
import java.util.Locale

@Composable
fun AssistantChatScreen(
    messages: List<ChatMessage>,
    liveTelemetryCard: HomeTelemetryCard?,
    isThinking: Boolean,
    userDisplayName: String,
    userPhotoUrl: String?,
    lastSpokenReply: String?,
    onClearSpokenReply: () -> Unit,
    onBack: () -> Unit,
    onOpenDashboard: () -> Unit,
    onOpenVoiceListening: () -> Unit,
    onSendPrompt: (String, Boolean) -> Unit,
    onVoteMessage: (String, Int) -> Unit,
    onShowFeedback: (String) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var inputText by remember { mutableStateOf("") }
    var showPresets by remember { mutableStateOf(false) }
    var ttsEnabled by remember { mutableStateOf(true) }

    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(context) {
        val engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.getDefault()
            }
        }
        tts = engine
        onDispose {
            engine.stop()
            engine.shutdown()
        }
    }

    LaunchedEffect(lastSpokenReply, ttsEnabled) {
        if (!lastSpokenReply.isNullOrBlank() && ttsEnabled) {
            tts?.speak(lastSpokenReply, TextToSpeech.QUEUE_FLUSH, null, "gemini_reply")
            onClearSpokenReply()
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppMeshGradientBrush)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
        ) {
            // Top Bar (Screenshot 2 Right Phone: Down Chevron, "Gemini" sparkle, Speaker TTS Toggle)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("chat_back_button"),
                    shape = CircleShape,
                    color = PureWhite.copy(alpha = 0.85f),
                    shadowElevation = 3.dp,
                    onClick = onBack
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Back",
                            tint = TextPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = AiOrbBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.gemini_title),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 15.5.sp
                        ),
                        color = TextPrimary
                    )
                }

                Surface(
                    modifier = Modifier.size(44.dp),
                    shape = CircleShape,
                    color = PureWhite.copy(alpha = 0.85f),
                    shadowElevation = 3.dp,
                    onClick = {
                        ttsEnabled = !ttsEnabled
                        if (!ttsEnabled) tts?.stop()
                    }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (ttsEnabled) {
                                Icons.AutoMirrored.Rounded.VolumeUp
                            } else {
                                Icons.AutoMirrored.Rounded.VolumeOff
                            },
                            contentDescription = "Toggle voice readback",
                            tint = TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Chat Messages Thread (or Live Telemetry Welcome when empty)
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = GlassBubbleWhite,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        FourDotAssistantBadge(size = 20.dp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Gemini Smart Home Assistant",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = TextPrimary
                                        )
                                    }
                                    Text(
                                        text = "Ask me in Indonesian or English to control your Tuya devices, activate scenes, or inspect live home telemetry.",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, lineHeight = 20.sp),
                                        color = TextSecondary
                                    )
                                }
                            }
                            if (liveTelemetryCard != null) {
                                EmbeddedWeatherTelemetryCard(
                                    card = liveTelemetryCard,
                                    onOpenDashboard = onOpenDashboard
                                )
                            }
                        }
                    }
                } else {
                    items(messages, key = { it.id }) { message ->
                        if (message.isUser) {
                            UserMessageBubble(
                                message = message,
                                userDisplayName = userDisplayName,
                                userPhotoUrl = userPhotoUrl
                            )
                        } else {
                            AssistantMessageBubble(
                                message = message,
                                onOpenDashboard = onOpenDashboard,
                                onCopy = {
                                    clipboard.setText(AnnotatedString(message.text))
                                    onShowFeedback("Copied response")
                                },
                                onRegenerate = {
                                    val prevUser = messages.lastOrNull { it.isUser }?.text
                                    if (!prevUser.isNullOrBlank()) {
                                        onSendPrompt(prevUser, ttsEnabled)
                                    }
                                },
                                onThumbUp = { onVoteMessage(message.id, 1) },
                                onThumbDown = { onVoteMessage(message.id, -1) }
                            )
                        }
                    }
                }
            }

            // Optional Quick Preset Bar when '+' is tapped
            if (showPresets) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "Nyalakan Smart Lamp",
                        "Matikan semua lampu",
                        "Aktifkan mode Good night",
                        "Cek suhu & energi rumah"
                    ).forEach { preset ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = PureWhite.copy(alpha = 0.9f),
                            onClick = {
                                showPresets = false
                                onSendPrompt(preset, ttsEnabled)
                            }
                        ) {
                            Text(
                                text = preset,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Glowing Glassmorphic Bottom Input Bar (Screenshot 2 Right Phone)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .shadow(
                        elevation = 12.dp,
                        shape = RoundedCornerShape(28.dp),
                        spotColor = AiOrbPurple.copy(alpha = 0.25f)
                    )
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(
                            listOf(PureWhite, AiOrbBlue.copy(alpha = 0.35f), AiOrbPurple.copy(alpha = 0.35f))
                        ),
                        shape = RoundedCornerShape(28.dp)
                    ),
                shape = RoundedCornerShape(28.dp),
                color = PureWhite.copy(alpha = 0.94f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        if (inputText.isEmpty()) {
                            Text(
                                text = stringResource(R.string.assistant_input_hint),
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextMuted
                            )
                        }
                        BasicTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            maxLines = 3,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chat_input_field")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier.size(38.dp),
                            shape = CircleShape,
                            color = Color(0xFFF3F4F8),
                            onClick = { showPresets = !showPresets }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Quick Tuya presets",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                modifier = Modifier.size(38.dp),
                                shape = CircleShape,
                                color = Color(0xFFF3F4F8),
                                onClick = onOpenVoiceListening
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = "Open voice assistant",
                                        tint = TextPrimary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }

                            Surface(
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("chat_send_button"),
                                shape = CircleShape,
                                color = Color.Transparent,
                                onClick = {
                                    if (inputText.isNotBlank() && !isThinking) {
                                        val msg = inputText
                                        inputText = ""
                                        onSendPrompt(msg, ttsEnabled)
                                    } else if (inputText.isBlank()) {
                                        onOpenVoiceListening()
                                    }
                                }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(listOf(AiOrbBlue, AiOrbPurple))
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isThinking) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = PureWhite,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.GraphicEq,
                                            contentDescription = "Send prompt",
                                            tint = PureWhite,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UserMessageBubble(
    message: ChatMessage,
    userDisplayName: String,
    userPhotoUrl: String?
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End
    ) {
        Row(
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = UserBubbleBg,
                modifier = Modifier.widthIn(max = 260.dp)
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                    color = TextPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            UserAvatarCircle(
                photoUrl = userPhotoUrl,
                displayName = userDisplayName,
                size = 34.dp
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = message.timestampLabel,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = TextMuted,
            modifier = Modifier.padding(end = 44.dp)
        )
    }
}

@Composable
private fun AssistantMessageBubble(
    message: ChatMessage,
    onOpenDashboard: () -> Unit,
    onCopy: () -> Unit,
    onRegenerate: () -> Unit,
    onThumbUp: () -> Unit,
    onThumbDown: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.Start
        ) {
            Surface(
                modifier = Modifier.size(34.dp),
                shape = CircleShape,
                color = PureWhite,
                shadowElevation = 2.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    FourDotAssistantBadge(size = 18.dp)
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = GlassBubbleWhite
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp
                            ),
                            color = TextPrimary
                        )
                        if (!message.executedAction.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = EmeraldEnergy.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bolt,
                                        contentDescription = null,
                                        tint = Color(0xFF0B8A3A),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Tuya Executed: ${message.executedAction}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = Color(0xFF0B8A3A)
                                    )
                                }
                            }
                        }
                    }
                }

                // Rich Blue Gradient Weather & Home Telemetry Card (Screenshot 2 Right Phone)
                if (message.telemetryCard != null) {
                    EmbeddedWeatherTelemetryCard(
                        card = message.telemetryCard,
                        onOpenDashboard = onOpenDashboard
                    )
                }

                // Feedback Actions Row
                if (!message.isStreaming) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MiniActionCircle(
                                icon = if (message.feedbackVote == 1) Icons.Rounded.ThumbUp else Icons.Outlined.ThumbUp,
                                description = "Helpful",
                                isActive = message.feedbackVote == 1,
                                onClick = onThumbUp
                            )
                            MiniActionCircle(
                                icon = if (message.feedbackVote == -1) Icons.Rounded.ThumbDown else Icons.Outlined.ThumbDown,
                                description = "Not helpful",
                                isActive = message.feedbackVote == -1,
                                onClick = onThumbDown
                            )
                            MiniActionCircle(
                                icon = Icons.Rounded.Refresh,
                                description = "Regenerate",
                                onClick = onRegenerate
                            )
                        }
                        MiniActionCircle(
                            icon = Icons.Outlined.ContentCopy,
                            description = "Copy reply",
                            onClick = onCopy
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmbeddedWeatherTelemetryCard(
    card: HomeTelemetryCard,
    onOpenDashboard: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(24.dp), spotColor = RoyalBlue.copy(alpha = 0.25f)),
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF2563EB),
                            Color(0xFF5D9DF9),
                            Color(0xFFD2E1F8)
                        )
                    )
                )
                .padding(14.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
            ) {
                drawArc(
                    color = Color.White.copy(alpha = 0.45f),
                    startAngle = 195f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(size.width * 0.14f, size.height * 0.15f),
                    size = androidx.compose.ui.geometry.Size(size.width * 0.72f, size.height * 1.1f),
                    style = Stroke(
                        width = 2.5f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(AmberTemp.copy(alpha = 0.9f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WbSunny,
                            contentDescription = null,
                            tint = PureWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = PureWhite,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = card.city,
                            style = MaterialTheme.typography.labelMedium,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(PureWhite.copy(alpha = 0.25f))
                            .clickable(onClick = onOpenDashboard),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowOutward,
                            contentDescription = "Open Smart Home Dashboard",
                            tint = PureWhite,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = "${card.tempCelsius}°C",
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontSize = 30.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = PureWhite
                        )
                        Text(
                            text = card.conditionLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite.copy(alpha = 0.9f)
                        )
                    }
                    Text(
                        text = "Humidity ${card.humidityPercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = PureWhite.copy(alpha = 0.9f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TelemetryMiniCard(
                        title = "Energy",
                        value = String.format("%.1f kWh", card.energyKwh),
                        sublabel = if (card.aqi > 0) "AQI ${card.aqi}" else "Live",
                        progress = (card.energyKwh / 5.0).toFloat().coerceIn(0.08f, 1f),
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryMiniCard(
                        title = "Active Devices",
                        value = "${card.activeDevicesCount}/${card.totalDevicesCount}",
                        sublabel = "Tuya Live",
                        progress = if (card.totalDevicesCount == 0) 0f else {
                            (card.activeDevicesCount.toFloat() / card.totalDevicesCount).coerceIn(0.08f, 1f)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryMiniCard(
    title: String,
    value: String,
    sublabel: String,
    progress: Float,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = PureWhite.copy(alpha = 0.94f)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = TextSecondary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = sublabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = TextMuted
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFE5E7EB))
                ) {
                    if (progress > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .height(5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Brush.horizontalGradient(listOf(AiOrbBlue, AiOrbPurple)))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniActionCircle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    isActive: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.size(30.dp),
        shape = CircleShape,
        color = if (isActive) AiOrbBlue.copy(alpha = 0.16f) else PureWhite.copy(alpha = 0.85f),
        onClick = onClick
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = description,
                tint = if (isActive) AiOrbBlue else TextSecondary,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}
