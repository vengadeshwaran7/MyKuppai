package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HeadsetMic
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.NeighborhoodZone
import com.example.model.WalkieListenerPresence
import com.example.model.WalkiePresenceStatus
import com.example.model.WalkieSettings
import com.example.ui.i18n.lStr

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateWalkieChannelDialog(
    isAdmin: Boolean,
    defaultZoneId: String,
    existingCount: Int,
    onDismiss: () -> Unit,
    onCreate: (
        name: String,
        description: String,
        zoneId: String,
        channelCode: String,
        isOfficial: Boolean,
        isEmergency: Boolean
    ) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var channelCode by remember { mutableStateOf("CH-%02d".format(existingCount + 1)) }
    var selectedZoneId by remember { mutableStateOf(defaultZoneId.ifBlank { "ALL" }) }
    var isOfficial by remember { mutableStateOf(isAdmin) }
    var isEmergency by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = lStr(R.string.wt_create_channel_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 60) name = it },
                    label = { Text(lStr(R.string.wt_channel_name_label)) },
                    placeholder = { Text(lStr(R.string.wt_channel_name_hint)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wt_new_channel_name_input")
                )
                OutlinedTextField(
                    value = channelCode,
                    onValueChange = { if (it.length <= 12) channelCode = it.uppercase() },
                    label = { Text(lStr(R.string.wt_channel_code_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 160) description = it },
                    label = { Text(lStr(R.string.wt_channel_desc_label)) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = lStr(R.string.wt_channel_zone_label),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = selectedZoneId == "ALL",
                        onClick = { selectedZoneId = "ALL" },
                        label = { Text(lStr(R.string.wt_zone_all), style = MaterialTheme.typography.labelSmall) }
                    )
                    NeighborhoodZone.entries.forEach { z ->
                        FilterChip(
                            selected = selectedZoneId == z.id,
                            onClick = { selectedZoneId = z.id },
                            label = {
                                Text(
                                    text = lStr(z.labelRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
                if (isAdmin) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isOfficial, onCheckedChange = { isOfficial = it })
                        Text(lStr(R.string.wt_channel_official_toggle), style = MaterialTheme.typography.bodySmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isEmergency, onCheckedChange = { isEmergency = it })
                        Text(
                            text = lStr(R.string.wt_channel_emergency_toggle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().length >= 2) {
                        onCreate(
                            name.trim(),
                            description.trim(),
                            selectedZoneId,
                            channelCode.trim(),
                            isAdmin && isOfficial,
                            isAdmin && isEmergency
                        )
                    }
                },
                enabled = name.trim().length >= 2,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("wt_create_channel_confirm")
            ) {
                Text(lStr(R.string.wt_create_channel_btn))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(lStr(R.string.action_cancel))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WalkieSettingsSheet(
    settings: WalkieSettings,
    onUpdate: (WalkieSettings) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = lStr(R.string.wt_settings_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = lStr(R.string.wt_settings_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            SettingsSwitchRow(
                icon = Icons.Rounded.HeadsetMic,
                title = lStr(R.string.wt_set_autoplay_title),
                subtitle = lStr(R.string.wt_set_autoplay_sub),
                checked = settings.autoPlayQueue,
                onCheckedChange = { onUpdate(settings.copy(autoPlayQueue = it)) }
            )
            SettingsSwitchRow(
                icon = Icons.Rounded.VolumeUp,
                title = lStr(R.string.wt_set_speaker_title),
                subtitle = lStr(R.string.wt_set_speaker_sub),
                checked = settings.speakerphoneEnabled,
                onCheckedChange = { onUpdate(settings.copy(speakerphoneEnabled = it)) }
            )
            SettingsSwitchRow(
                icon = Icons.Rounded.TouchApp,
                title = lStr(R.string.wt_set_latch_title),
                subtitle = lStr(R.string.wt_set_latch_sub),
                checked = settings.latchModeEnabled,
                onCheckedChange = { onUpdate(settings.copy(latchModeEnabled = it)) }
            )
            SettingsSwitchRow(
                icon = Icons.Rounded.GraphicEq,
                title = lStr(R.string.wt_set_roger_title),
                subtitle = lStr(R.string.wt_set_roger_sub),
                checked = settings.rogerBeepEnabled,
                onCheckedChange = { onUpdate(settings.copy(rogerBeepEnabled = it)) }
            )
            SettingsSwitchRow(
                icon = Icons.Rounded.Vibration,
                title = lStr(R.string.wt_set_haptics_title),
                subtitle = lStr(R.string.wt_set_haptics_sub),
                checked = settings.hapticsEnabled,
                onCheckedChange = { onUpdate(settings.copy(hapticsEnabled = it)) }
            )
            SettingsSwitchRow(
                icon = Icons.Rounded.LocationOn,
                title = lStr(R.string.wt_set_gps_title),
                subtitle = lStr(R.string.wt_set_gps_sub),
                checked = settings.attachGpsLocation,
                onCheckedChange = { onUpdate(settings.copy(attachGpsLocation = it)) }
            )
            SettingsSwitchRow(
                icon = Icons.Rounded.NotificationsActive,
                title = lStr(R.string.wt_set_urgent_sound_title),
                subtitle = lStr(R.string.wt_set_urgent_sound_sub),
                checked = settings.urgentAlertSound,
                onCheckedChange = { onUpdate(settings.copy(urgentAlertSound = it)) }
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Text(
                text = lStr(R.string.wt_set_speed_label),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                    FilterChip(
                        selected = settings.playbackSpeed == speed,
                        onClick = { onUpdate(settings.copy(playbackSpeed = speed)) },
                        label = { Text(if (speed == 1.0f) "1x" else "${speed}x") }
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalkieListenersSheet(
    channelName: String,
    onlineListeners: List<WalkieListenerPresence>,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.PhoneInTalk, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Text(
                    text = lStr(R.string.wt_listeners_title, onlineListeners.size),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = channelName,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HorizontalDivider()
            if (onlineListeners.isEmpty()) {
                Text(
                    text = lStr(R.string.wt_listeners_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.heightIn(max = 340.dp)
                ) {
                    items(onlineListeners, key = { it.userId.ifBlank { it.id } }) { listener ->
                        val status = WalkiePresenceStatus.fromRaw(listener.status)
                        val dotColor = when (status) {
                            WalkiePresenceStatus.TALKING -> MaterialTheme.colorScheme.error
                            WalkiePresenceStatus.PLAYING -> MaterialTheme.colorScheme.tertiary
                            WalkiePresenceStatus.LISTENING -> Color(0xFF16A34A)
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = if (status == WalkiePresenceStatus.TALKING) {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                            } else null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .background(dotColor, CircleShape)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = listener.displayName.ifBlank { lStr(R.string.wt_role_citizen) },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (listener.isAdmin) {
                                            Icon(
                                                imageVector = Icons.Rounded.Verified,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    if (listener.wardOrStreet.isNotBlank()) {
                                        Text(
                                            text = listener.wardOrStreet,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = dotColor.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = when (status) {
                                            WalkiePresenceStatus.TALKING -> lStr(R.string.wt_status_talking)
                                            WalkiePresenceStatus.PLAYING -> lStr(R.string.wt_status_listening)
                                            WalkiePresenceStatus.LISTENING -> lStr(R.string.wt_status_standby)
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        fontWeight = FontWeight.Bold,
                                        color = dotColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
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

@Composable
fun WalkieBroadcastConfirmDialog(
    channelCount: Int,
    durationSec: Int,
    caption: String,
    isUrgent: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Campaign,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = {
            Text(
                text = lStr(R.string.wt_broadcast_confirm_title),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = lStr(R.string.wt_broadcast_confirm_body, channelCount, durationSec),
                    style = MaterialTheme.typography.bodyMedium
                )
                if (caption.isNotBlank()) {
                    Text(
                        text = "\"$caption\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isUrgent) {
                    Text(
                        text = lStr(R.string.wt_urgent_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = Color.White
                ),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.Campaign, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(lStr(R.string.wt_broadcast_send_btn))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(lStr(R.string.action_cancel))
            }
        }
    )
}
