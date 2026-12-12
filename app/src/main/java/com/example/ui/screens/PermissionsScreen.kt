package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocationSearching
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.PermissionStatus
import com.example.ui.components.DndExplanationDialog
import com.example.ui.components.StatusChip
import com.example.ui.theme.AmberVibrate
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.RoseAlert

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionsScreen(
    status: PermissionStatus,
    syncMessage: String?,
    onRefresh: () -> Unit,
    onOpenDndSettings: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showBackgroundRationale by remember { mutableStateOf(false) }
    var showDndDialog by remember { mutableStateOf(false) }

    val foregroundLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onRefresh()
    }

    val backgroundLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onRefresh()
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onRefresh()
    }

    if (showDndDialog) {
        DndExplanationDialog(
            onOpenSettings = {
                showDndDialog = false
                onOpenDndSettings()
            },
            onDismiss = { showDndDialog = false }
        )
    }

    if (showBackgroundRationale) {
        AlertDialog(
            onDismissRequest = { showBackgroundRationale = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.LocationSearching,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text("Why Background Location?") },
            text = {
                Text(
                    "MuteMap uses Android's battery-efficient Geofencing API so your phone switches to Silent or Vibrate even when the app is closed or your screen is off.\n\n" +
                        "On the next screen, please select \"Allow all the time\". Location data never leaves your phone."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBackgroundRationale = false
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            backgroundLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                        } else {
                            onOpenAppSettings()
                        }
                    }
                ) {
                    Text("Continue")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBackgroundRationale = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.permissions_title),
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("permissions_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                syncMessage?.let { msg ->
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp)
                            )
                        }
                    }
                }

                // 1. Foreground Precise Location
                item {
                    PermissionItemCard(
                        icon = Icons.Rounded.MyLocation,
                        title = stringResource(R.string.perm_fine_location),
                        description = "Required to pin your location and register accurate 50m–1000m geofence circles.",
                        isGranted = status.fineLocationGranted,
                        statusLabel = when {
                            status.fineLocationGranted -> "Granted"
                            status.coarseLocationGranted -> "Coarse Only"
                            else -> "Missing"
                        },
                        actionLabel = if (status.fineLocationGranted) "Granted" else "Grant Precise",
                        actionEnabled = !status.fineLocationGranted,
                        onAction = {
                            foregroundLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        },
                        secondaryActionLabel = if (!status.fineLocationGranted) "App Settings" else null,
                        onSecondaryAction = onOpenAppSettings,
                        testTag = "perm_fine_location_btn"
                    )
                }

                // 2. Background Location (Progressive — after foreground is granted)
                item {
                    val bgDescription = if (!status.fineLocationGranted) {
                        "Grant Precise Location first, then enable \"Allow all the time\" so geofences trigger when the app is closed."
                    } else {
                        "Required on Android 10+ so MuteMap detects zone entry and exit while your phone is in your pocket."
                    }
                    PermissionItemCard(
                        icon = Icons.Rounded.LocationSearching,
                        title = stringResource(R.string.perm_background_location),
                        description = bgDescription,
                        isGranted = status.backgroundLocationGranted,
                        statusLabel = if (status.backgroundLocationGranted) "All the time" else "Needed",
                        actionLabel = if (status.backgroundLocationGranted) "Granted" else "Allow Always",
                        actionEnabled = status.fineLocationGranted && !status.backgroundLocationGranted,
                        onAction = { showBackgroundRationale = true },
                        secondaryActionLabel = if (status.fineLocationGranted && !status.backgroundLocationGranted) {
                            "App Settings"
                        } else null,
                        onSecondaryAction = onOpenAppSettings,
                        testTag = "perm_background_location_btn"
                    )
                }

                // 3. Do Not Disturb Access
                item {
                    PermissionItemCard(
                        icon = Icons.Rounded.DoNotDisturbOn,
                        title = stringResource(R.string.perm_dnd_access),
                        description = "Required by Android to switch your phone to Silent mode and restore your previous ringer profile automatically.",
                        isGranted = status.dndAccessGranted,
                        statusLabel = if (status.dndAccessGranted) "Granted" else "Required",
                        actionLabel = if (status.dndAccessGranted) "Granted" else "Grant Access",
                        actionEnabled = !status.dndAccessGranted,
                        onAction = { showDndDialog = true },
                        testTag = "perm_dnd_btn"
                    )
                }

                // 4. Notifications (Android 13+)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    item {
                        PermissionItemCard(
                            icon = Icons.Rounded.NotificationsActive,
                            title = stringResource(R.string.perm_notifications),
                            description = "Optional on Android 13+ to show alerts when MuteMap enters or exits a quiet zone.",
                            isGranted = status.postNotificationsGranted,
                            statusLabel = if (status.postNotificationsGranted) "Enabled" else "Off",
                            actionLabel = if (status.postNotificationsGranted) "Granted" else "Enable",
                            actionEnabled = !status.postNotificationsGranted,
                            onAction = {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            },
                            testTag = "perm_notifications_btn"
                        )
                    }
                }

                // 5. GPS / Location Services
                item {
                    PermissionItemCard(
                        icon = Icons.Rounded.GpsFixed,
                        title = stringResource(R.string.perm_gps_services),
                        description = "Device location services must be switched on for Android geofencing to operate.",
                        isGranted = status.gpsEnabled,
                        statusLabel = if (status.gpsEnabled) "On" else "Turned Off",
                        actionLabel = if (status.gpsEnabled) "Active" else "Turn On GPS",
                        actionEnabled = !status.gpsEnabled,
                        onAction = onOpenLocationSettings,
                        testTag = "perm_gps_btn"
                    )
                }

                // 6. Battery Optimization Guidance
                item {
                    PermissionItemCard(
                        icon = Icons.Rounded.BatterySaver,
                        title = "Battery Optimization",
                        description = "Setting MuteMap to Unrestricted prevents aggressive OEM battery savers from delaying geofence triggers.",
                        isGranted = status.ignoringBatteryOptimizations,
                        statusLabel = if (status.ignoringBatteryOptimizations) "Unrestricted" else "Optimized",
                        actionLabel = "Open Battery Settings",
                        actionEnabled = true,
                        onAction = onOpenBatterySettings,
                        testTag = "perm_battery_btn"
                    )
                }

                // 7. Google Play Services Health
                item {
                    PermissionItemCard(
                        icon = Icons.Rounded.PlayArrow,
                        title = stringResource(R.string.perm_play_services),
                        description = if (status.playServicesAvailable) {
                            "Google Play Services is ready for low-power hardware geofencing."
                        } else {
                            "Google Play Services is unavailable or outdated on this device, which geofencing relies on."
                        },
                        isGranted = status.playServicesAvailable,
                        statusLabel = if (status.playServicesAvailable) "Available" else "Unavailable",
                        actionLabel = if (status.playServicesAvailable) "Ready" else "Unavailable",
                        actionEnabled = false,
                        onAction = {},
                        testTag = "perm_play_services_card"
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }
}

@Composable
private fun PermissionItemCard(
    icon: ImageVector,
    title: String,
    description: String,
    isGranted: Boolean,
    statusLabel: String,
    actionLabel: String,
    actionEnabled: Boolean,
    onAction: () -> Unit,
    testTag: String,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (isGranted) EmeraldActive.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (isGranted) Icons.Rounded.CheckCircle else icon,
                        contentDescription = null,
                        tint = if (isGranted) EmeraldActive else AmberVibrate,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                StatusChip(
                    label = statusLabel,
                    accentColor = if (isGranted) EmeraldActive else RoseAlert
                )
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (actionEnabled || secondaryActionLabel != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (actionEnabled) {
                        Button(
                            onClick = onAction,
                            modifier = Modifier.testTag(testTag),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(actionLabel)
                        }
                    }
                    if (secondaryActionLabel != null && onSecondaryAction != null) {
                        FilledTonalButton(
                            onClick = onSecondaryAction,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(secondaryActionLabel)
                        }
                    }
                }
            }
        }
    }
}
