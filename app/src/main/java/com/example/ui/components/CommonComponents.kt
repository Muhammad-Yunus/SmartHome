package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DevicesOther
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.SmartDevice
import com.example.ui.theme.AiOrbBlue
import com.example.ui.theme.AiOrbPurple
import com.example.ui.theme.CharcoalToggleOff
import com.example.ui.theme.EmeraldEnergy
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.GlassBubbleWhite
import com.example.ui.theme.GlassShadowPurple
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

@Composable
fun UserAvatarCircle(
    photoUrl: String?,
    displayName: String,
    size: Dp = 44.dp,
    onClick: (() -> Unit)? = null
) {
    Surface(
        modifier = Modifier
            .size(size)
            .shadow(elevation = 6.dp, shape = CircleShape, spotColor = GlassShadowPurple)
            .clip(CircleShape)
            .border(1.5.dp, GlassBorderLight, CircleShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = CircleShape,
        color = Color(0xFFE6E2FA)
    ) {
        if (!photoUrl.isNullOrBlank()) {
            AsyncImage(
                model = photoUrl,
                contentDescription = "$displayName profile photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = displayName.trim().firstOrNull()?.uppercase() ?: "U",
                    style = MaterialTheme.typography.titleMedium,
                    color = AiOrbBlue,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun CircleActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = GlassBubbleWhite,
    iconTint: Color = TextPrimary,
    size: Dp = 44.dp,
    badgeColor: Color? = null
) {
    Box(modifier = modifier) {
        Surface(
            modifier = Modifier
                .size(size)
                .shadow(elevation = 6.dp, shape = CircleShape, spotColor = GlassShadowPurple)
                .border(1.dp, GlassBorderLight, CircleShape),
            shape = CircleShape,
            color = containerColor,
            onClick = onClick
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        if (badgeColor != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(badgeColor)
                    .border(1.5.dp, PureWhite, CircleShape)
            )
        }
    }
}

@Composable
fun SmartDeviceCard(
    device: SmartDevice,
    onTogglePower: () -> Unit,
    onCardClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val trackBg by animateColorAsState(
        targetValue = if (device.powerOn) Color(0xFFECE9FE) else Color(0xFFEEF1F7),
        label = "trackColor"
    )
    val knobOffset by animateDpAsState(
        targetValue = if (device.powerOn) 0.dp else 14.dp,
        animationSpec = spring(),
        label = "knobOffset"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(172.dp)
            .shadow(elevation = 8.dp, shape = RoundedCornerShape(24.dp), spotColor = GlassShadowPurple)
            .border(1.dp, GlassBorderLight, RoundedCornerShape(24.dp))
            .testTag("device_card_${device.id}"),
        shape = RoundedCornerShape(24.dp),
        color = GlassBubbleWhite,
        onClick = onCardClick
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (device.powerOn) {
                        Modifier.background(
                            Brush.linearGradient(
                                colors = listOf(
                                    AiOrbBlue.copy(alpha = 0.05f),
                                    AiOrbPurple.copy(alpha = 0.06f),
                                    Color.Transparent
                                )
                            )
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(14.dp)
        ) {
            // Vertical Pill Toggle in Top-Right
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .width(30.dp)
                    .height(44.dp)
                    .clip(RoundedCornerShape(50))
                    .background(trackBg)
                    .clickable(onClick = onTogglePower)
                    .testTag("device_toggle_${device.id}"),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .offset(y = knobOffset)
                        .padding(2.dp)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(
                            if (device.powerOn) {
                                Brush.linearGradient(listOf(AiOrbBlue, AiOrbPurple))
                            } else {
                                Brush.linearGradient(listOf(CharcoalToggleOff, CharcoalToggleOff))
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = "Toggle ${device.name}",
                        tint = PureWhite,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            // Center-Left 3D Device Illustration
            DeviceProductIllustration(
                categoryKey = device.category,
                powerOn = device.powerOn,
                size = 78.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 4.dp, start = 4.dp)
            )

            // Bottom-Left Title + Subtitle
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
            ) {
                Text(
                    text = device.name,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp
                    ),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = device.deviceCountLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

enum class MainNavTab(val label: String) {
    HOME("Home"),
    DEVICES("Devices"),
    ASSISTANT("AI"),
    TUYA("Tuya"),
    PROFILE("Profile")
}

@Composable
fun FloatingBottomNavPill(
    activeTab: MainNavTab,
    onSelectTab: (MainNavTab) -> Unit,
    useDarkPillAccent: Boolean = true,
    modifier: Modifier = Modifier
) {
    val activeBg = if (useDarkPillAccent) TextPrimary else AiOrbBlue

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 28.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .shadow(elevation = 14.dp, shape = RoundedCornerShape(50), spotColor = GlassShadowPurple)
                .border(1.dp, GlassBorderLight, RoundedCornerShape(50)),
            shape = RoundedCornerShape(50),
            color = GlassBubbleWhite
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NavPillItem(
                    selected = activeTab == MainNavTab.HOME,
                    activeBg = activeBg,
                    icon = if (activeTab == MainNavTab.HOME) Icons.Rounded.Home else Icons.Outlined.Home,
                    contentDescription = "Home Dashboard",
                    testTag = "nav_home",
                    onClick = { onSelectTab(MainNavTab.HOME) }
                )
                NavPillItem(
                    selected = activeTab == MainNavTab.DEVICES,
                    activeBg = activeBg,
                    icon = if (activeTab == MainNavTab.DEVICES) Icons.Rounded.GridView else Icons.Outlined.GridView,
                    contentDescription = "All Devices",
                    testTag = "nav_devices",
                    onClick = { onSelectTab(MainNavTab.DEVICES) }
                )
                NavPillItem(
                    selected = activeTab == MainNavTab.ASSISTANT,
                    activeBg = activeBg,
                    isAiOrb = true,
                    icon = if (activeTab == MainNavTab.ASSISTANT) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome,
                    contentDescription = "AI Voice Assistant",
                    testTag = "nav_assistant",
                    onClick = { onSelectTab(MainNavTab.ASSISTANT) }
                )
                NavPillItem(
                    selected = activeTab == MainNavTab.TUYA,
                    activeBg = activeBg,
                    icon = if (activeTab == MainNavTab.TUYA) Icons.Rounded.Link else Icons.Outlined.Link,
                    contentDescription = "Tuya Quick Connect",
                    testTag = "nav_tuya",
                    onClick = { onSelectTab(MainNavTab.TUYA) }
                )
                NavPillItem(
                    selected = activeTab == MainNavTab.PROFILE,
                    activeBg = activeBg,
                    icon = if (activeTab == MainNavTab.PROFILE) Icons.Rounded.Person else Icons.Outlined.Person,
                    contentDescription = "Account & Settings",
                    testTag = "nav_profile",
                    onClick = { onSelectTab(MainNavTab.PROFILE) }
                )
            }
        }
    }
}

@Composable
private fun NavPillItem(
    selected: Boolean,
    activeBg: Color,
    icon: ImageVector,
    contentDescription: String,
    testTag: String,
    isAiOrb: Boolean = false,
    onClick: () -> Unit
) {
    val bgModifier = when {
        selected && isAiOrb -> Modifier.background(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF4F6BFF), Color(0xFF8B5CF6))
            ),
            shape = CircleShape
        )
        selected -> Modifier.background(activeBg, CircleShape)
        else -> Modifier.background(Color.Transparent, CircleShape)
    }

    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .then(bgModifier)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (selected) PureWhite else TextPrimary,
            modifier = Modifier.size(21.dp)
        )
    }
}

@Composable
fun TuyaStatusChip(
    linked: Boolean,
    regionName: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (linked) EmeraldEnergy.copy(alpha = 0.16f) else GlassBubbleWhite,
        modifier = Modifier.border(
            1.dp,
            if (linked) EmeraldEnergy.copy(alpha = 0.35f) else GlassBorderLight,
            RoundedCornerShape(50)
        ),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (linked) EmeraldEnergy else AiOrbBlue)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (linked) "Tuya Live • $regionName" else "Tuya Quick Setup",
                style = MaterialTheme.typography.labelMedium,
                color = if (linked) Color(0xFF0B8A3A) else AiOrbBlue,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
