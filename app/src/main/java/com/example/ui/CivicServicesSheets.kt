package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LocalPolice
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BroadcastPriority
import com.example.model.ReportIssueType
import com.example.model.WardBroadcast
import com.example.ui.i18n.lStr
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CivicQuickIssueSheet(
    issueType: ReportIssueType,
    defaultLocation: String,
    onDismiss: () -> Unit,
    onSubmit: (location: String, note: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var location by rememberSaveable(issueType.id) { mutableStateOf(defaultLocation) }
    var note by rememberSaveable(issueType.id) { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }

    val icon = if (issueType == ReportIssueType.STREETLIGHT_ISSUE) {
        Icons.Rounded.Lightbulb
    } else {
        Icons.Rounded.WaterDrop
    }
    val titleRes = if (issueType == ReportIssueType.STREETLIGHT_ISSUE) {
        R.string.civic_svc_streetlight
    } else {
        R.string.civic_svc_water_leak
    }
    val hintRes = if (issueType == ReportIssueType.STREETLIGHT_ISSUE) {
        R.string.civic_streetlight_hint
    } else {
        R.string.civic_water_leak_hint
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Text(
                    text = lStr(titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text(lStr(R.string.civic_location_label)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("civic_issue_location_input")
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(lStr(R.string.civic_note_label)) },
                placeholder = { Text(lStr(hintRes)) },
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("civic_issue_note_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                TextButton(
                    onClick = onDismiss,
                    contentPadding = SmallButtonDefaults.ContentPadding,
                    modifier = Modifier.heightIn(min = SmallButtonDefaults.MinHeight)
                ) {
                    Text(lStr(R.string.action_cancel), maxLines = 1)
                }
                Button(
                    enabled = !isSending,
                    onClick = {
                        isSending = true
                        onSubmit(location, note)
                    },
                    contentPadding = SmallButtonDefaults.ContentPadding,
                    modifier = Modifier
                        .heightIn(min = SmallButtonDefaults.MinHeight)
                        .longPressHelp(lStr(R.string.help_lp_civic_send_alert))
                        .testTag("civic_issue_submit_button")
                ) {
                    Text(
                        text = lStr(R.string.civic_send_alert_btn),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 2,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

private data class EmergencyContactItem(
    val number: String,
    val labelRes: Int,
    val icon: ImageVector,
    val tint: Color
)

@Composable
fun EmergencyContactsDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val contacts = remember {
        listOf(
            EmergencyContactItem("112", R.string.emerg_national, Icons.Rounded.PhoneInTalk, Color(0xFFDC2626)),
            EmergencyContactItem("108", R.string.emerg_ambulance, Icons.Rounded.LocalHospital, Color(0xFFE11D48)),
            EmergencyContactItem("101", R.string.emerg_fire, Icons.Rounded.NotificationsActive, Color(0xFFEA580C)),
            EmergencyContactItem("100", R.string.emerg_police, Icons.Rounded.LocalPolice, Color(0xFF1D4ED8)),
            EmergencyContactItem("1913", R.string.emerg_civic_helpline, Icons.Rounded.Campaign, Color(0xFF15803D)),
            EmergencyContactItem("1916", R.string.emerg_water_sewage, Icons.Rounded.WaterDrop, Color(0xFF0284C7))
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = lStr(R.string.civic_svc_emergency),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                contacts.forEach { contact ->
                    val helpText = lStr(R.string.help_lp_emergency_dial, contact.number)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .longPressHelp(helpText)
                            .clickable {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_DIAL, Uri.parse("tel:${contact.number}"))
                                    )
                                }
                            }
                            .testTag("emergency_dial_${contact.number}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = contact.icon,
                                contentDescription = null,
                                tint = contact.tint,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = lStr(contact.labelRes),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = contact.tint.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Call,
                                        contentDescription = null,
                                        tint = contact.tint,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = contact.number,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = contact.tint
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                contentPadding = SmallButtonDefaults.ContentPadding,
                modifier = Modifier.heightIn(min = SmallButtonDefaults.MinHeight)
            ) {
                Text(lStr(R.string.action_close), maxLines = 1)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WardAlertsSheet(
    broadcastsState: UiState<List<WardBroadcast>>,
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
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Campaign,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = lStr(R.string.civic_svc_ward_alerts),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            when (broadcastsState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    }
                }
                is UiState.Error -> {
                    Text(
                        text = broadcastsState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                is UiState.Success -> {
                    val alerts = broadcastsState.data
                    if (alerts.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = lStr(R.string.civic_ward_alerts_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 380.dp),
                            contentPadding = PaddingValues(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(alerts, key = { it.id }) { alert ->
                                val isUrgent = BroadcastPriority.fromRaw(alert.priority) == BroadcastPriority.URGENT
                                val dateStr = remember(alert.createdAt) {
                                    alert.createdAt?.toDate()?.let {
                                        SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(it)
                                    }.orEmpty()
                                }
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isUrgent) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                                        else MaterialTheme.colorScheme.surface
                                    ),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isUrgent) MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                                        else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = alert.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (isUrgent) {
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = MaterialTheme.colorScheme.error
                                                ) {
                                                    Text(
                                                        text = lStr(R.string.broadcast_priority_urgent),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color.White,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = alert.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (dateStr.isNotBlank()) {
                                            Text(
                                                text = dateStr,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
