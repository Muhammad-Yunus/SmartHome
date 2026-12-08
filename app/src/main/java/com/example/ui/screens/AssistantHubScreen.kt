package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AssistantActivity
import com.example.data.model.SmartScene
import com.example.ui.components.CircleActionButton
import com.example.ui.components.FourDotAssistantBadge
import com.example.ui.components.UserAvatarCircle
import com.example.ui.theme.AiOrbBlue
import com.example.ui.theme.AiOrbPurple
import com.example.ui.theme.AppMeshGradientBrush
import com.example.ui.theme.EmeraldEnergy
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.GlassBubbleWhite
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UpcomingBlueBottom
import com.example.ui.theme.UpcomingPeachBottom
import com.example.ui.theme.UpcomingPeachTop
import com.example.ui.theme.UpcomingPinkTop

@Composable
fun AssistantHubScreen(
    firstName: String,
    userPhotoUrl: String?,
    scenes: List<SmartScene>,
    activities: List<AssistantActivity>,
    sleepTimerMinutes: Int?,
    onBackToSmartHome: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenVoiceListening: () -> Unit,
    onOpenGeminiChat: () -> Unit,
    onQuickPrompt: (String) -> Unit,
    onCancelSleepTimer: () -> Unit,
    onTriggerScene: (SmartScene) -> Unit
) {
    val nightScene = scenes.firstOrNull { it.iconType == "night" } ?: scenes.getOrNull(0)
    val morningScene = scenes.firstOrNull { it.iconType == "morning" } ?: scenes.getOrNull(1)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppMeshGradientBrush),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .windowInsetsPadding(WindowInsets.statusBars),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircleActionButton(
                        icon = Icons.Outlined.Menu,
                        contentDescription = "Back to Smart Home",
                        containerColor = GlassBubbleWhite,
                        onClick = onBackToSmartHome
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircleActionButton(
                            icon = Icons.Outlined.Notifications,
                            contentDescription = "Open Voice Assistant",
                            containerColor = GlassBubbleWhite,
                            badgeColor = if (sleepTimerMinutes != null || scenes.any { it.active }) {
                                EmeraldEnergy
                            } else null,
                            onClick = onOpenVoiceListening
                        )
                        UserAvatarCircle(
                            photoUrl = userPhotoUrl,
                            displayName = firstName,
                            size = 44.dp,
                            onClick = onOpenProfile
                        )
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Hello, ${firstName.ifBlank { "Friend" }}",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 28.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = TextPrimary
                    )
                    Text(
                        text = stringResource(R.string.how_can_i_support),
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                        color = TextSecondary
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(62.dp)
                            .shadow(
                                elevation = 10.dp,
                                shape = RoundedCornerShape(50),
                                spotColor = AiOrbPurple.copy(alpha = 0.22f)
                            )
                            .testTag("open_ai_chat_pill"),
                        shape = RoundedCornerShape(50),
                        color = PureWhite.copy(alpha = 0.92f),
                        onClick = onOpenGeminiChat
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(listOf(AiOrbBlue, AiOrbPurple))
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = PureWhite,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Text(
                                    text = stringResource(R.string.ai_assistant),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 15.5.sp
                                    ),
                                    color = TextPrimary
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Open Chat",
                                tint = TextPrimary,
                                modifier = Modifier
                                    .padding(end = 10.dp)
                                    .size(20.dp)
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(62.dp)
                            .shadow(
                                elevation = 10.dp,
                                shape = CircleShape,
                                spotColor = AiOrbPurple.copy(alpha = 0.28f)
                            )
                            .testTag("open_voice_listening_button"),
                        shape = CircleShape,
                        color = Color.Transparent,
                        onClick = onOpenVoiceListening
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(listOf(AiOrbBlue, AiOrbPurple))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = "Start Voice Assistant",
                                tint = PureWhite,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.your_upcoming),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 16.sp
                            ),
                            color = TextPrimary
                        )
                        Text(
                            text = stringResource(R.string.see_all),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier.clickable(onClick = onOpenGeminiChat)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (sleepTimerMinutes != null) {
                            Surface(
                                modifier = Modifier
                                    .width(240.dp)
                                    .height(166.dp),
                                shape = RoundedCornerShape(24.dp),
                                color = Color.Transparent,
                                onClick = onCancelSleepTimer
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(listOf(UpcomingBlueBottom, UpcomingPinkTop))
                                        )
                                        .padding(16.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .background(PureWhite.copy(alpha = 0.85f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Timer,
                                                    contentDescription = null,
                                                    tint = AiOrbBlue,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Sleep Timer Active",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = TextPrimary
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = "${sleepTimerMinutes} min remaining",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = AiOrbBlue
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Tap to cancel auto-off",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (nightScene != null) {
                            Surface(
                                modifier = Modifier
                                    .width(254.dp)
                                    .height(166.dp),
                                shape = RoundedCornerShape(24.dp),
                                color = Color.Transparent,
                                onClick = { onTriggerScene(nightScene) }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(
                                                listOf(UpcomingPinkTop, UpcomingBlueBottom)
                                            )
                                        )
                                        .padding(16.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(PureWhite.copy(alpha = 0.85f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.NightsStay,
                                                    contentDescription = null,
                                                    tint = AiOrbPurple,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = nightScene.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.Bottom
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (nightScene.active) "Active Routine" else "Tap to Run",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (nightScene.active) AiOrbBlue else TextSecondary
                                                )
                                                Text(
                                                    text = nightScene.scheduleTime,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = TextSecondary
                                                )
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = nightScene.subtitle,
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontWeight = FontWeight.Medium
                                                    ),
                                                    color = TextPrimary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Image(
                                                painter = painterResource(R.drawable.img_upcoming_ring),
                                                contentDescription = "Routine emblem",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(64.dp)
                                                    .clip(CircleShape)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (morningScene != null) {
                            Surface(
                                modifier = Modifier
                                    .width(206.dp)
                                    .height(166.dp),
                                shape = RoundedCornerShape(24.dp),
                                color = Color.Transparent,
                                onClick = { onTriggerScene(morningScene) }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(
                                                listOf(UpcomingPeachTop, UpcomingPeachBottom)
                                            )
                                        )
                                        .padding(16.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(PureWhite.copy(alpha = 0.8f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.WbSunny,
                                                contentDescription = null,
                                                tint = Color(0xFFF59E0B),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = morningScene.title,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = TextPrimary
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "${morningScene.scheduleTime} • ${if (morningScene.active) "Active" else "Ready"}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = TextSecondary
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = morningScene.subtitle,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextPrimary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.recent_activity),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 16.sp
                        ),
                        color = TextPrimary
                    )

                    if (activities.isEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StarterSuggestionCard(
                                title = "Check Home Status",
                                prompt = "Cek suhu, cuaca, dan energi rumah saat ini",
                                tag = "Try AI",
                                modifier = Modifier.weight(1f),
                                onClick = { onQuickPrompt("Cek suhu, cuaca, dan energi rumah saat ini") }
                            )
                            StarterSuggestionCard(
                                title = "Night Routine",
                                prompt = "Aktifkan mode Good night dan matikan lampu",
                                tag = "Try Voice",
                                modifier = Modifier.weight(1f),
                                onClick = { onQuickPrompt("Aktifkan mode Good night dan matikan lampu") }
                            )
                        }
                    } else {
                        val previewItems = activities.take(4)
                        val pairs = previewItems.chunked(2)
                        pairs.forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                row.forEach { activity ->
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(148.dp)
                                            .border(1.dp, GlassBorderLight, RoundedCornerShape(22.dp)),
                                        shape = RoundedCornerShape(22.dp),
                                        color = GlassBubbleWhite,
                                        onClick = onOpenGeminiChat
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(14.dp),
                                            verticalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                FourDotAssistantBadge(size = 18.dp)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = activity.executedAction.ifBlank { "Gemini AI" },
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = FontWeight.SemiBold
                                                    ),
                                                    color = TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            Text(
                                                text = activity.prompt,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontSize = 12.sp,
                                                    lineHeight = 17.sp
                                                ),
                                                color = TextSecondary,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis
                                            )

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = activity.source.uppercase(),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = TextMuted
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = Color(0xFFF1F5F9)
                                                ) {
                                                    Text(
                                                        text = activity.dayTag,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                        color = TextSecondary,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                if (row.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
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
private fun StarterSuggestionCard(
    title: String,
    prompt: String,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(148.dp)
            .border(1.dp, GlassBorderLight, RoundedCornerShape(22.dp)),
        shape = RoundedCornerShape(22.dp),
        color = GlassBubbleWhite,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FourDotAssistantBadge(size = 18.dp)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = prompt,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp, lineHeight = 17.sp),
                color = TextSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = AiOrbBlue.copy(alpha = 0.12f)
            ) {
                Text(
                    text = tag,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                    color = AiOrbBlue,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}
