package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.DeviceCategory
import com.example.data.model.SmartDevice
import com.example.data.model.TuyaCloudConfig
import com.example.data.model.TuyaRegion
import com.example.ui.components.CircleActionButton
import com.example.ui.components.DeviceProductIllustration
import com.example.ui.components.SmartDeviceCard
import com.example.ui.components.TuyaStatusChip
import com.example.ui.components.UserAvatarCircle
import com.example.ui.theme.AiOrbBlue
import com.example.ui.theme.AiOrbPurple
import com.example.ui.theme.AmberTemp
import com.example.ui.theme.AppMeshGradientBrush
import com.example.ui.theme.EmeraldEnergy
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.GlassBubbleWhite
import com.example.ui.theme.GlassShadowPurple
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AllDevicesScreen(
    devices: List<SmartDevice>,
    tuyaConfig: TuyaCloudConfig?,
    onToggleDevice: (SmartDevice) -> Unit,
    onSelectDevice: (SmartDevice) -> Unit,
    onOpenAddDevice: () -> Unit,
    onRefreshTuyaSync: () -> Unit,
    onOpenTuyaSetup: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedSegment by remember { mutableStateOf("All device") }
    val segments = remember(devices) {
        val rooms = devices.map { it.room.trim() }.filter { it.isNotBlank() }.distinct()
        if (rooms.isEmpty()) listOf("All device", "Living Room", "Bedroom", "Entrance")
        else listOf("All device") + rooms
    }

    val filteredDevices = remember(devices, searchQuery, selectedSegment) {
        devices.filter { device ->
            val matchesQuery = searchQuery.isBlank() ||
                device.name.contains(searchQuery, ignoreCase = true) ||
                device.room.contains(searchQuery, ignoreCase = true)
            val matchesRoom = selectedSegment == "All device" ||
                device.room.equals(selectedSegment, ignoreCase = true)
            matchesQuery && matchesRoom
        }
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
                    Surface(
                        modifier = Modifier
                            .size(44.dp)
                            .shadow(elevation = 8.dp, shape = CircleShape, spotColor = GlassShadowPurple)
                            .testTag("devices_add_button"),
                        shape = CircleShape,
                        color = Color.Transparent,
                        onClick = onOpenAddDevice
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.linearGradient(listOf(AiOrbBlue, AiOrbPurple))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Add Tuya Device",
                                tint = PureWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (tuyaConfig?.linked == true) {
                            CircleActionButton(
                                icon = Icons.Rounded.Sync,
                                contentDescription = "Sync Live Tuya Devices",
                                onClick = onRefreshTuyaSync
                            )
                        }
                        CircleActionButton(
                            icon = Icons.Outlined.Home,
                            contentDescription = "Tuya Quick Setup",
                            badgeColor = if (tuyaConfig?.linked == true) EmeraldEnergy else AiOrbBlue,
                            onClick = onOpenTuyaSetup
                        )
                        CircleActionButton(
                            icon = Icons.Outlined.Settings,
                            contentDescription = "Settings",
                            onClick = onOpenSettings
                        )
                    }
                }
            }

            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .shadow(elevation = 8.dp, shape = RoundedCornerShape(50), spotColor = GlassShadowPurple)
                        .border(1.dp, GlassBorderLight, RoundedCornerShape(50)),
                    shape = RoundedCornerShape(50),
                    color = GlassBubbleWhite
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Search devices",
                            tint = TextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.search_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMuted
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("devices_search_input")
                            )
                        }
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
                            .horizontalScroll(rememberScrollState())
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        segments.forEach { segment ->
                            val selected = selectedSegment == segment
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.Transparent,
                                onClick = { selectedSegment = segment }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .then(
                                            if (selected) {
                                                Modifier.background(
                                                    Brush.horizontalGradient(listOf(AiOrbBlue, AiOrbPurple))
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                ) {
                                    Text(
                                        text = segment,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                            fontSize = 12.5.sp
                                        ),
                                        color = if (selected) PureWhite else TextSecondary,
                                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (filteredDevices.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = GlassBubbleWhite,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, GlassBorderLight, RoundedCornerShape(24.dp))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (searchQuery.isNotBlank()) "No devices match \"$searchQuery\"" else "No Smart Devices Yet",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "Sync live devices from Tuya Cloud or register a new device.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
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
                val chunked = filteredDevices.chunked(2)
                items(chunked.size) { idx ->
                    val pair = chunked[idx]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { device ->
                            SmartDeviceCard(
                                device = device,
                                onTogglePower = { onToggleDevice(device) },
                                onCardClick = { onSelectDevice(device) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TuyaQuickSetupScreen(
    existingConfig: TuyaCloudConfig?,
    isBusy: Boolean,
    onConnectAndSync: (
        region: TuyaRegion,
        accessId: String,
        accessSecret: String,
        tuyaUid: String,
        homeName: String,
        city: String,
        connectLiveTuya: Boolean
    ) -> Unit
) {
    var selectedRegion by remember(existingConfig) {
        mutableStateOf(
            TuyaRegion.fromDisplayName(existingConfig?.regionName ?: TuyaRegion.SINGAPORE.displayName)
        )
    }
    var accessId by remember(existingConfig) { mutableStateOf(existingConfig?.accessId.orEmpty()) }
    var accessSecret by remember(existingConfig) { mutableStateOf(existingConfig?.accessSecret.orEmpty()) }
    var tuyaUid by remember(existingConfig) { mutableStateOf(existingConfig?.tuyaUid.orEmpty()) }
    var homeName by remember(existingConfig) {
        mutableStateOf(existingConfig?.homeName?.ifBlank { "My Smart Home" } ?: "My Smart Home")
    }
    var city by remember(existingConfig) {
        mutableStateOf(existingConfig?.city?.ifBlank { "Jakarta, Indonesia" } ?: "Jakarta, Indonesia")
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppMeshGradientBrush),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .windowInsetsPadding(WindowInsets.statusBars)
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.tuya_quick_connect),
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Text(
                text = stringResource(R.string.tuya_quick_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = GlassBubbleWhite,
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(elevation = 10.dp, shape = RoundedCornerShape(24.dp), spotColor = GlassShadowPurple)
                    .border(1.dp, GlassBorderLight, RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (existingConfig?.linked == true) {
                                        Brush.linearGradient(listOf(Color(0xFF10B981), EmeraldEnergy))
                                    } else {
                                        Brush.linearGradient(listOf(AiOrbBlue, AiOrbPurple))
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (existingConfig?.linked == true) Icons.Rounded.CloudDone else Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = PureWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Tuya OpenAPI v2.0 Direct Auth",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = if (existingConfig?.linked == true) {
                                    "Connected • ${existingConfig.regionName}"
                                } else {
                                    "Automated HMAC-SHA256 Token (grant_type=1) • No OAuth redirect"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }

                    Text(
                        text = "Tuya Data Center Region",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TuyaRegion.entries.forEach { region ->
                            FilterChip(
                                selected = selectedRegion == region,
                                onClick = { selectedRegion = region },
                                label = { Text(region.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AiOrbBlue,
                                    selectedLabelColor = PureWhite
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = homeName,
                        onValueChange = { homeName = it },
                        label = { Text("Home Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("City / Location (Live Weather)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = accessId,
                        onValueChange = {
                            accessId = it
                            validationError = null
                        },
                        label = { Text("Tuya Access ID (Client ID)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tuya_access_id_input")
                    )

                    OutlinedTextField(
                        value = accessSecret,
                        onValueChange = {
                            accessSecret = it
                            validationError = null
                        },
                        label = { Text("Tuya Access Secret") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tuya_access_secret_input")
                    )

                    OutlinedTextField(
                        value = tuyaUid,
                        onValueChange = { tuyaUid = it },
                        label = { Text("Tuya Smart App UID (Optional)") },
                        placeholder = { Text("Auto-resolved from token if blank") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (validationError != null) {
                        Text(
                            text = validationError.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFB91C1C)
                        )
                    }

                    Button(
                        onClick = {
                            if (accessId.isBlank() || accessSecret.isBlank()) {
                                validationError = "Enter your Tuya IoT Access ID and Access Secret to connect."
                            } else {
                                validationError = null
                                onConnectAndSync(
                                    selectedRegion,
                                    accessId,
                                    accessSecret,
                                    tuyaUid,
                                    homeName,
                                    city,
                                    true
                                )
                            }
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = AiOrbBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("tuya_connect_submit_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = PureWhite,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.tuya_connect_action),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            validationError = null
                            onConnectAndSync(
                                selectedRegion,
                                accessId,
                                accessSecret,
                                tuyaUid,
                                homeName,
                                city,
                                false
                            )
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = "Save Home & Weather City Only",
                            style = MaterialTheme.typography.labelLarge,
                            color = AiOrbBlue
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileSettingsScreen(
    userName: String,
    userEmail: String,
    userPhotoUrl: String?,
    tuyaConfig: TuyaCloudConfig?,
    onOpenTuyaSetup: () -> Unit,
    onSignOut: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppMeshGradientBrush),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Account & Backend",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = GlassBubbleWhite,
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(elevation = 8.dp, shape = RoundedCornerShape(24.dp), spotColor = GlassShadowPurple)
                    .border(1.dp, GlassBorderLight, RoundedCornerShape(24.dp))
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UserAvatarCircle(
                        photoUrl = userPhotoUrl,
                        displayName = userName,
                        size = 58.dp
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = userName.ifBlank { "Google User" },
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = userEmail.ifBlank { "Signed in with Google Auth" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = GlassBubbleWhite,
                onClick = onOpenTuyaSetup,
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(elevation = 8.dp, shape = RoundedCornerShape(24.dp), spotColor = GlassShadowPurple)
                    .border(1.dp, GlassBorderLight, RoundedCornerShape(24.dp))
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Tuya Cloud Integration",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = if (tuyaConfig?.linked == true) {
                                "Connected • ${tuyaConfig.regionName}"
                            } else {
                                "Not linked yet • Tap to connect Tuya API"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    }
                    TuyaStatusChip(
                        linked = tuyaConfig?.linked == true,
                        regionName = tuyaConfig?.regionName?.substringBefore(" ") ?: "Setup",
                        onClick = onOpenTuyaSetup
                    )
                }
            }

            Button(
                onClick = onSignOut,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFEE2E2),
                    contentColor = Color(0xFFB91C1C)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.sign_out),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceControlBottomSheet(
    device: SmartDevice,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onSave: (powerOn: Boolean, brightness: Int, targetTemp: Int, favorite: Boolean) -> Unit
) {
    var powerOn by remember(device) { mutableStateOf(device.powerOn) }
    var brightness by remember(device) { mutableIntStateOf(device.brightness.toInt()) }
    var targetTemp by remember(device) { mutableIntStateOf(device.targetTemp.toInt()) }
    var favorite by remember(device) { mutableStateOf(device.favorite) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DeviceProductIllustration(
                        categoryKey = device.category,
                        powerOn = powerOn,
                        size = 56.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(device.name, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text(device.room, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                    }
                }
                Switch(
                    checked = powerOn,
                    onCheckedChange = { powerOn = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = AiOrbBlue)
                )
            }

            Column {
                Text("Intensity / Brightness: $brightness%", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = brightness.toFloat(),
                    onValueChange = { brightness = it.toInt() },
                    valueRange = 0f..100f,
                    colors = SliderDefaults.colors(thumbColor = AiOrbBlue, activeTrackColor = AiOrbBlue)
                )
            }

            Column {
                Text("Target Temperature: $targetTemp°C", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = targetTemp.toFloat(),
                    onValueChange = { targetTemp = it.toInt() },
                    valueRange = 16f..32f,
                    colors = SliderDefaults.colors(thumbColor = AmberTemp, activeTrackColor = AmberTemp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Pin to Dashboard Favorites", style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = favorite,
                    onCheckedChange = { favorite = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = AiOrbPurple)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onDelete()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.height(50.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete ${device.name}",
                        tint = Color(0xFFB91C1C),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Remove", color = Color(0xFFB91C1C))
                }
                Button(
                    onClick = {
                        onSave(powerOn, brightness, targetTemp, favorite)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = AiOrbBlue),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text("Apply to Tuya Device")
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDeviceBottomSheet(
    onDismiss: () -> Unit,
    onAdd: (name: String, category: DeviceCategory, room: String, tuyaDeviceId: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var room by remember { mutableStateOf("Living Room") }
    var tuyaDeviceId by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(DeviceCategory.LAMP) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Add Smart Device", style = MaterialTheme.typography.titleLarge, color = TextPrimary)

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Device Name (e.g., Smart Lamp)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = room,
                onValueChange = { room = it },
                label = { Text("Room (Living Room, Bedroom, Entrance)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = tuyaDeviceId,
                onValueChange = { tuyaDeviceId = it },
                label = { Text("Tuya Device ID (Optional)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DeviceCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.displayLabel) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AiOrbBlue,
                            selectedLabelColor = PureWhite
                        )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onAdd(name, selectedCategory, room, tuyaDeviceId)
                            onDismiss()
                        }
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = AiOrbBlue)
                ) {
                    Text("Save Device")
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
