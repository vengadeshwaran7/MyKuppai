package com.example.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import android.content.Intent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.auth.GoogleSignInButton
import com.example.location.GpsFetchResult
import com.example.location.LocationHelper
import com.example.model.NeighborhoodZone
import com.example.model.UserProfile
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.lStr
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ZoneProfileSheet(
    profile: UserProfile?,
    fallbackAddress: String,
    userEmail: String?,
    isSupervisor: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (
        displayName: String,
        zone: NeighborhoodZone,
        streetAddress: String,
        remindersEnabled: Boolean
    ) -> Unit,
    onAuthSuccess: () -> Unit = {},
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var authError by remember { mutableStateOf<String?>(null) }

    var displayName by remember(profile) {
        mutableStateOf(profile?.displayName?.takeIf { it.isNotBlank() } ?: "NammaKuppai Resident")
    }
    var streetAddress by remember(profile, fallbackAddress) {
        mutableStateOf(
            profile?.streetAddress?.takeIf { it.isNotBlank() } ?: fallbackAddress
        )
    }
    var remindersEnabled by remember(profile) {
        mutableStateOf(profile?.remindersEnabled ?: true)
    }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = lStr(R.string.action_zone_settings),
                style = MaterialTheme.typography.headlineSmall
            )

            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it.take(80) },
                label = { Text(lStr(R.string.label_display_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
            )

            DoorAddressInputSection(
                address = streetAddress,
                onAddressChange = { streetAddress = it },
                labelText = lStr(R.string.label_gps_or_address),
                textFieldTestTag = "profile_address_input"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = lStr(R.string.label_reminders_title),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = lStr(R.string.label_reminders_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = remindersEnabled,
                    onCheckedChange = { remindersEnabled = it }
                )
            }

            HorizontalDivider()
            if (!userEmail.isNullOrBlank()) {
                Text(
                    text = "${lStr(R.string.drawer_cloud_synced)}: $userEmail",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Text(
                    text = lStr(R.string.drawer_local_mode),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (authError != null) {
                    Text(
                        text = authError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                GoogleSignInButton(
                    onAuthSuccess = {
                        authError = null
                        onAuthSuccess()
                    },
                    onAuthError = { msg ->
                        authError = msg
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        onSave(
                            displayName.ifBlank { "NammaKuppai Resident" },
                            NeighborhoodZone.CHENNAI_CENTRAL,
                            streetAddress.trim(),
                            remindersEnabled
                        )
                    },
                    contentPadding = SmallButtonDefaults.ContentPadding,
                    modifier = Modifier
                        .heightIn(min = SmallButtonDefaults.MinHeight)
                        .testTag("save_zone_settings_button")
                ) {
                    Text(
                        text = lStr(R.string.action_save_zone_prefs),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }

                if (isSupervisor) {
                    FilledTonalButton(
                        onClick = {
                            onDismiss()
                            context.startActivity(
                                Intent(context, com.example.admin.AdminActivity::class.java)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        },
                        contentPadding = SmallButtonDefaults.ContentPadding,
                        modifier = Modifier
                            .heightIn(min = SmallButtonDefaults.MinHeight)
                            .testTag("profile_open_admin_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            modifier = Modifier.size(SmallButtonDefaults.IconSize)
                        )
                        Spacer(modifier = Modifier.width(SmallButtonDefaults.IconSpacing))
                        Text(
                            text = lStr(R.string.action_open_admin_app),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }

                if (!userEmail.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = onSignOut,
                        contentPadding = SmallButtonDefaults.ContentPadding,
                        modifier = Modifier
                            .heightIn(min = SmallButtonDefaults.MinHeight)
                            .testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(SmallButtonDefaults.IconSize)
                        )
                        Spacer(modifier = Modifier.width(SmallButtonDefaults.IconSpacing))
                        Text(
                            text = lStr(R.string.action_sign_out),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
