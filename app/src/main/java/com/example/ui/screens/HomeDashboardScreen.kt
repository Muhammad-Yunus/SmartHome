package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.DeviceCategory
import com.example.data.model.SmartDevice
import com.example.data.model.SmartScene
import com.example.data.model.TuyaCloudConfig
import com.example.data.weather.LiveWeatherTelemetry
import com.example.ui.components.CircleActionButton
import com.example.ui.components.SmartDeviceCard
import com.example.ui.components.SunCloudIllustration
import com.example.ui.components.TuyaStatusChip
import com.example.ui.components.UserAvatarCircle
import com.example.ui.theme.AiOrbBlue
import com.example.ui.theme.AiOrbPurple
import com.example.ui.theme.AmberTemp
import com.example.ui.theme.AppMeshGradientBrush
import com.example.ui.theme.CharcoalToggleOff
import com.example.ui.theme.EmeraldEnergy
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.GlassBubbleWhite
import com.example.ui.theme.GlassShadowPurple
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HomeDashboardScreen(
    userDisplayName: String,
    userPhotoUrl: String?,
    tuyaConfig: TuyaCloudConfig?,
    weather: LiveWeatherTelemetry?,
    devices: List<SmartDevice>,
    scenes: List<SmartScene>,
    sleepTimerMinutes: Int?,
    onToggleDevice: (SmartDevice) -> Unit,
    onSelectDevice: (SmartDevice) -> Unit,
    onTriggerScene: (SmartScene) -> Unit,
    onQuickAction: (String) -> Unit,
    onRefreshTelemetryAndTuya: () -> Unit,
    onOpenTuyaSetup: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAddDevice: () -> Unit
) {
    val activeDevices = devices.filter { it.powerOn }
    val activeCount = activeDevices.size
    val energyKwh = activeDevices.sumOf { it.powerWatts } * 0.12
    val favorites = devices.filter { it.favorite }.ifEmpty { devices.take(4) }
    val goodNightScene = scenes.firstOrNull { it.iconType == "night" }
    val goodMorningScene = scenes.firstOrNull { it.iconType == "morning" }

    val climateDevice = devices.firstOrNull {
        it.category == DeviceCategory.THERMOSTAT.key || it.category == DeviceCategory.AIR_PURIFIER.key
    }
    val indoorTempText = climateDevice?.let { "${it.targetTemp}°" }
        ?: weather?.let { "${it.tempCelsius}°" }
        ?: "--°"
    val humidityText = weather?.let { "${it.humidityPercent}%" } ?: "--%"
    val outdoorTempText = weather?.let { "${it.tempCelsius}°" } ?: "--°"
    val aqiText = weather?.let { "AQI ${it.aqi}" } ?: "Live"
    val cityText = weather?.cityDisplay ?: tuyaConfig?.city?.ifBlank { "Jakarta, Indonesia" } ?: "Jakarta, Indonesia"

    val hasBrightLamp = devices.any {
        (it.category == DeviceCategory.LAMP.key || it.category == DeviceCategory.LIGHT.key) && it.powerOn
    }
    val hasActiveAir = devices.any {
        (it.category == DeviceCategory.AIR_PURIFIER.key || it.category == DeviceCategory.THERMOSTAT.key) && it.powerOn
    }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        UserAvatarCircle(
                            photoUrl = userPhotoUrl,
                            displayName = userDisplayName,
                            size = 44.dp,
                            onClick = onOpenSettings
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        TuyaStatusChip(
                            linked = tuyaConfig?.linked == true,
                            regionName = tuyaConfig?.regionName?.substringBefore(" ") ?: "Tuya",
                            onClick = onOpenTuyaSetup
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircleActionButton(
                            icon = Icons.Outlined.Home,
                            contentDescription = "Tuya Smart Home Setup",
                            badgeColor = if (tuyaConfig?.linked == true) EmeraldEnergy else AiOrbBlue,
                            onClick = onOpenTuyaSetup,
                            modifier = Modifier.testTag("home_tuya_button")
                        )
                        CircleActionButton(
                            icon = Icons.Outlined.Settings,
                            contentDescription = "Settings",
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("home_settings_button")
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TelemetryStatCard(
                            icon = Icons.Rounded.Thermostat,
                            badgeGradient = listOf(AmberTemp, Color(0xFFF59E0B)),
                            label = stringResource(R.string.temperature),
                            value = indoorTempText
                        )
                        TelemetryStatCard(
                            icon = Icons.Rounded.WaterDrop,
                            badgeGradient = listOf(AiOrbBlue, AiOrbPurple),
                            label = stringResource(R.string.humidity),
                            value = humidityText
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(152.dp)
                            .shadow(
                                elevation = 10.dp,
                                shape = RoundedCornerShape(24.dp),
                                spotColor = GlassShadowPurple
                            )
                            .border(1.dp, PureWhite.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                            .clickable(onClick = onRefreshTelemetryAndTuya)
                            .testTag("home_weather_card"),
                        shape = RoundedCornerShape(24.dp),
                        color = Color.Transparent
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0xFF2B6EF6),
                                            Color(0xFF5D9DF9),
                                            Color(0xFFAEC8FA)
                                        )
                                    )
                                )
                                .padding(14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawArc(
                                    color = Color.White.copy(alpha = 0.4f),
                                    startAngle = 195f,
                                    sweepAngle = 150f,
                                    useCenter = false,
                                    topLeft = Offset(size.width * 0.08f, size.height * 0.16f),
                                    size = Size(size.width * 0.84f, size.height * 0.9f),
                                    style = Stroke(
                                        width = 2.2f,
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 7f), 0f)
                                    )
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                SunCloudIllustration(size = 52.dp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.Top) {
                                    Text(
                                        text = outdoorTempText,
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontSize = 30.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = PureWhite
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column(modifier = Modifier.padding(top = 4.dp)) {
                                        Text(
                                            text = "C",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = PureWhite
                                        )
                                        Text(
                                            text = aqiText,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                            color = PureWhite.copy(alpha = 0.9f)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = cityText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PureWhite.copy(alpha = 0.95f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(0.82f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickCircleIcon(
                                icon = Icons.Outlined.AccessTime,
                                description = if (sleepTimerMinutes != null) "Timer ${sleepTimerMinutes}m" else "Sleep Timer",
                                isActive = sleepTimerMinutes != null,
                                badgeLabel = sleepTimerMinutes?.let { "${it}m" },
                                modifier = Modifier.weight(1f),
                                onClick = { onQuickAction("timer") }
                            )
                            QuickCircleIcon(
                                icon = Icons.Outlined.Bedtime,
                                description = "Sleep Mode",
                                isActive = goodNightScene?.active == true,
                                modifier = Modifier.weight(1f),
                                onClick = { onQuickAction("sleep") }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickCircleIcon(
                                icon = Icons.Outlined.WbSunny,
                                description = "Brightness",
                                isActive = hasBrightLamp,
                                modifier = Modifier.weight(1f),
                                onClick = { onQuickAction("brightness") }
                            )
                            QuickCircleIcon(
                                icon = Icons.Outlined.Air,
                                description = "Air Purifier",
                                isActive = hasActiveAir,
                                modifier = Modifier.weight(1f),
                                onClick = { onQuickAction("fan") }
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1.18f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ScenePillCard(
                            title = goodNightScene?.title ?: "Good night",
                            badgeGradient = listOf(AiOrbPurple, Color(0xFF6D4AFF)),
                            badgeIcon = Icons.Rounded.NightsStay,
                            isActive = goodNightScene?.active == true,
                            onClick = { if (goodNightScene != null) onTriggerScene(goodNightScene) }
                        )
                        ScenePillCard(
                            title = goodMorningScene?.title ?: "Good morning",
                            badgeGradient = listOf(AiOrbBlue, AiOrbPurple),
                            badgeIcon = Icons.Rounded.WbSunny,
                            isActive = goodMorningScene?.active == true,
                            onClick = { if (goodMorningScene != null) onTriggerScene(goodMorningScene) }
                        )
                    }
                }
            }

            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(elevation = 8.dp, shape = RoundedCornerShape(50), spotColor = GlassShadowPurple)
                        .border(1.dp, GlassBorderLight, RoundedCornerShape(50)),
                    shape = RoundedCornerShape(50),
                    color = GlassBubbleWhite
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF10B981), EmeraldEnergy)
                                    )
                                )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(PureWhite.copy(alpha = 0.25f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bolt,
                                        contentDescription = null,
                                        tint = PureWhite,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.energy),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = PureWhite
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.padding(end = 22.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Text(
                                text = String.format("%.1f kWh", energyKwh),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.5.sp
                                ),
                                color = TextPrimary
                            )
                            Text(
                                text = "$activeCount Device turn on",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.favorites),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp
                        ),
                        color = TextPrimary
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = GlassBubbleWhite,
                        modifier = Modifier.border(1.dp, GlassBorderLight, RoundedCornerShape(50)),
                        onClick = onOpenAddDevice
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add Device",
                                tint = AiOrbBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Add Device",
                                style = MaterialTheme.typography.labelMedium,
                                color = AiOrbBlue,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            if (favorites.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(elevation = 8.dp, shape = RoundedCornerShape(24.dp), spotColor = GlassShadowPurple)
                            .border(1.dp, GlassBorderLight, RoundedCornerShape(24.dp)),
                        shape = RoundedCornerShape(24.dp),
                        color = GlassBubbleWhite
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudSync,
                                contentDescription = null,
                                tint = AiOrbBlue,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "Connect Tuya Cloud or Add a Device",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimary
                            )
                            Text(
                                text = "Sync your real Tuya IoT devices with Access ID & Secret—no manual OAuth login required.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onOpenTuyaSetup,
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(containerColor = AiOrbBlue),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Connect Tuya")
                                }
                                OutlinedButton(
                                    onClick = onOpenAddDevice,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Add Device", color = AiOrbBlue)
                                }
                            }
                        }
                    }
                }
            } else {
                val chunked = favorites.chunked(2)
                items(chunked.size) { rowIndex ->
                    val rowDevices = chunked[rowIndex]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowDevices.forEach { device ->
                            SmartDeviceCard(
                                device = device,
                                onTogglePower = { onToggleDevice(device) },
                                onCardClick = { onSelectDevice(device) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowDevices.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryStatCard(
    icon: ImageVector,
    badgeGradient: List<Color>,
    label: String,
    value: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(70.dp)
            .shadow(elevation = 8.dp, shape = RoundedCornerShape(24.dp), spotColor = GlassShadowPurple)
            .border(1.dp, GlassBorderLight, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        color = GlassBubbleWhite
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(badgeGradient)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = PureWhite,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    ),
                    color = TextPrimary
                )
            }
        }
    }
}

@Composable
private fun QuickCircleIcon(
    icon: ImageVector,
    description: String,
    isActive: Boolean,
    badgeLabel: String? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .shadow(elevation = 6.dp, shape = RoundedCornerShape(18.dp), spotColor = GlassShadowPurple)
            .border(
                1.dp,
                if (isActive) AiOrbBlue.copy(alpha = 0.55f) else GlassBorderLight,
                RoundedCornerShape(18.dp)
            ),
        shape = RoundedCornerShape(18.dp),
        color = if (isActive) Color(0xFFECEAFE) else GlassBubbleWhite,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = description,
                tint = if (isActive) AiOrbBlue else TextSecondary,
                modifier = Modifier.size(20.dp)
            )
            if (!badgeLabel.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = badgeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    ),
                    color = AiOrbBlue
                )
            }
        }
    }
}

@Composable
private fun ScenePillCard(
    title: String,
    badgeGradient: List<Color>,
    badgeIcon: ImageVector,
    isActive: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .shadow(elevation = 8.dp, shape = RoundedCornerShape(50), spotColor = GlassShadowPurple)
            .border(1.dp, GlassBorderLight, RoundedCornerShape(50)),
        shape = RoundedCornerShape(50),
        color = GlassBubbleWhite,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(badgeGradient)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = badgeIcon,
                        contentDescription = null,
                        tint = PureWhite,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.5.sp
                    ),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(
                        if (isActive) {
                            Brush.linearGradient(listOf(AiOrbBlue, AiOrbPurple))
                        } else {
                            Brush.linearGradient(listOf(CharcoalToggleOff, CharcoalToggleOff))
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PowerSettingsNew,
                    contentDescription = "Activate $title",
                    tint = PureWhite,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
