package com.example.admin

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppPublicSettings
import com.example.model.OfficialContact
import com.example.model.OfficialLevel
import com.example.ui.SmallButtonDefaults
import com.example.ui.UiState
import com.example.ui.i18n.lStr

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminAppSettingsSheet(
    currentSettings: AppPublicSettings,
    onSave: (
        donationUpiId: String,
        donationPayeeName: String,
        privacyContactEmail: String,
        orgName: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var upiId by rememberSaveable(currentSettings.donationUpiId) { mutableStateOf(currentSettings.donationUpiId) }
    var payeeName by rememberSaveable(currentSettings.donationPayeeName) { mutableStateOf(currentSettings.donationPayeeName) }
    var contactEmail by rememberSaveable(currentSettings.privacyContactEmail) { mutableStateOf(currentSettings.privacyContactEmail) }
    var orgName by rememberSaveable(currentSettings.orgName) { mutableStateOf(currentSettings.orgName) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = null, tint = AdminNavyPrimary)
                Text(
                    text = lStr(R.string.admin_settings_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = lStr(R.string.admin_settings_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = upiId,
                onValueChange = { upiId = it },
                label = { Text(lStr(R.string.admin_settings_upi_label)) },
                placeholder = { Text(lStr(R.string.rewards_upi_input_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_settings_upi_input")
            )
            OutlinedTextField(
                value = payeeName,
                onValueChange = { payeeName = it },
                label = { Text(lStr(R.string.admin_settings_payee_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = contactEmail,
                onValueChange = { contactEmail = it },
                label = { Text(lStr(R.string.admin_settings_email_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = orgName,
                onValueChange = { orgName = it },
                label = { Text(lStr(R.string.admin_settings_org_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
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
                    onClick = {
                        onSave(upiId, payeeName, contactEmail, orgName, onDismiss)
                    },
                    contentPadding = SmallButtonDefaults.ContentPadding,
                    modifier = Modifier
                        .heightIn(min = SmallButtonDefaults.MinHeight)
                        .testTag("admin_settings_save_button")
                ) {
                    Text(lStr(R.string.admin_settings_save_btn), maxLines = 1)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminOfficialsModerationSheet(
    officialsState: UiState<List<OfficialContact>>,
    onToggleVerify: (contactId: String, verified: Boolean) -> Unit,
    onDelete: (contactId: String) -> Unit,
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.AccountBalance, contentDescription = null, tint = AdminNavyPrimary)
                Text(
                    text = lStr(R.string.admin_officials_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            when (officialsState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Text(officialsState.message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    if (officialsState.data.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = lStr(R.string.admin_officials_empty),
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                            contentPadding = PaddingValues(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(officialsState.data, key = { it.id }) { contact ->
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "${contact.designation} (${contact.district})",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${lStr(OfficialLevel.fromRaw(contact.level).labelRes)} • ${contact.phone}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (contact.officerName.isNotBlank()) {
                                            Text(contact.officerName, style = MaterialTheme.typography.bodySmall)
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OutlinedButton(
                                                onClick = { onToggleVerify(contact.id, !contact.verified) },
                                                contentPadding = SmallButtonDefaults.CompactPadding,
                                                modifier = Modifier.heightIn(min = SmallButtonDefaults.MinHeight)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Verified,
                                                    contentDescription = null,
                                                    tint = if (contact.verified) Color(0xFF15803D) else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = if (contact.verified) lStr(R.string.admin_official_unverify_btn)
                                                    else lStr(R.string.admin_official_verify_btn),
                                                    maxLines = 1
                                                )
                                            }
                                            IconButton(onClick = { onDelete(contact.id) }) {
                                                Icon(
                                                    Icons.Rounded.Delete,
                                                    contentDescription = lStr(R.string.action_delete),
                                                    tint = AdminCrimsonUrgent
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
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
