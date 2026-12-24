package com.example.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Recycling
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.media.CivicMediaHelper
import com.example.model.BroadcastPriority
import com.example.model.CommunityPost
import com.example.model.CommunityTag
import com.example.model.NeighborhoodZone
import com.example.model.WardBroadcast
import com.example.ui.SmallButtonDefaults
import com.example.ui.UiState
import com.example.ui.i18n.lStr
import com.example.ui.longPressHelp

@Composable
fun SupervisorAccessDeniedScreen(
    email: String,
    onSwitchCitizen: () -> Unit,
    onSwitchRole: () -> Unit = {},
    onSignInAnotherAccount: () -> Unit = {},
    onContinueLocalMode: () -> Unit = {},
    onSignOut: () -> Unit
) {
    Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AdminPanelSettings,
                    contentDescription = null,
                    tint = AdminCrimsonUrgent,
                    modifier = Modifier.size(60.dp)
                )
                Text(
                    text = lStr(R.string.supervisor_access_denied_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = lStr(R.string.supervisor_access_denied_sub, email.ifBlank { "—" }),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onSignInAnotherAccount,
                    contentPadding = SmallButtonDefaults.ContentPadding,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AdminNavyPrimary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = SmallButtonDefaults.MinHeight)
                        .testTag("supervisor_denied_switch_account_button")
                ) {
                    Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(SmallButtonDefaults.IconSize))
                    Spacer(modifier = Modifier.width(SmallButtonDefaults.IconSpacing))
                    Text(
                        text = lStr(R.string.action_switch_google_account),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        textAlign = TextAlign.Center
                    )
                }
                Button(
                    onClick = onContinueLocalMode,
                    contentPadding = SmallButtonDefaults.ContentPadding,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AdminEmeraldOps,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = SmallButtonDefaults.MinHeight)
                        .testTag("supervisor_denied_local_mode_button")
                ) {
                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(SmallButtonDefaults.IconSize))
                    Spacer(modifier = Modifier.width(SmallButtonDefaults.IconSpacing))
                    Text(
                        text = lStr(R.string.action_local_admin_mode),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        textAlign = TextAlign.Center
                    )
                }
                OutlinedButton(
                    onClick = onSwitchCitizen,
                    contentPadding = SmallButtonDefaults.ContentPadding,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = SmallButtonDefaults.MinHeight)
                        .testTag("supervisor_denied_citizen_button")
                ) {
                    Icon(Icons.Rounded.Recycling, contentDescription = null, modifier = Modifier.size(SmallButtonDefaults.IconSize))
                    Spacer(modifier = Modifier.width(SmallButtonDefaults.IconSpacing))
                    Text(
                        text = lStr(R.string.action_switch_citizen_app),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        textAlign = TextAlign.Center
                    )
                }
                OutlinedButton(
                    onClick = onSwitchRole,
                    contentPadding = SmallButtonDefaults.ContentPadding,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = SmallButtonDefaults.MinHeight)
                        .testTag("supervisor_denied_switch_role_button")
                ) {
                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(SmallButtonDefaults.IconSize))
                    Spacer(modifier = Modifier.width(SmallButtonDefaults.IconSpacing))
                    Text(
                        text = lStr(R.string.action_switch_role),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 2,
                        textAlign = TextAlign.Center
                    )
                }
                OutlinedButton(
                    onClick = onSignOut,
                    contentPadding = SmallButtonDefaults.ContentPadding,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = SmallButtonDefaults.MinHeight)
                        .testTag("supervisor_denied_signout_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(SmallButtonDefaults.IconSize))
                    Spacer(modifier = Modifier.width(SmallButtonDefaults.IconSpacing))
                    Text(
                        text = lStr(R.string.action_sign_out),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 2,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminAlertSheet(
    defaultZone: NeighborhoodZone,
    broadcastsState: UiState<List<WardBroadcast>>,
    onPublishBroadcast: (NeighborhoodZone, String, String, BroadcastPriority, () -> Unit) -> Unit,
    onDeleteBroadcast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    var priority by rememberSaveable { mutableStateOf(BroadcastPriority.INFO) }
    val broadcasts = (broadcastsState as? UiState.Success)?.data.orEmpty()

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
                Icon(Icons.Rounded.Campaign, contentDescription = null, tint = AdminAmberAlert)
                Column {
                    Text(
                        text = lStr(R.string.admin_broadcast_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = lStr(R.string.admin_broadcast_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = AdminAmberAlert.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = AdminAmberAlert,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = lStr(R.string.admin_broadcast_sound_badge),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BroadcastPriority.entries.forEach { prio ->
                    FilterChip(
                        selected = priority == prio,
                        onClick = { priority = prio },
                        label = { Text(lStr(prio.labelRes)) }
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(80) },
                label = { Text(lStr(R.string.admin_broadcast_title_hint)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_broadcast_title_input")
            )

            OutlinedTextField(
                value = message,
                onValueChange = { message = it.take(300) },
                label = { Text(lStr(R.string.admin_broadcast_msg_hint)) },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_broadcast_msg_input")
            )

            Button(
                onClick = {
                    if (title.trim().length >= 3 && message.trim().length >= 5) {
                        onPublishBroadcast(
                            defaultZone,
                            title.trim(),
                            message.trim(),
                            priority
                        ) {
                            title = ""
                            message = ""
                            onDismiss()
                        }
                    }
                },
                enabled = title.trim().length >= 3 && message.trim().length >= 5,
                contentPadding = SmallButtonDefaults.ContentPadding,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AdminNavyPrimary,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .heightIn(min = SmallButtonDefaults.MinHeight)
                    .longPressHelp(lStr(R.string.toast_action_admin_publish_alert))
                    .testTag("admin_broadcast_send_button")
            ) {
                Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(SmallButtonDefaults.IconSize))
                Spacer(modifier = Modifier.width(SmallButtonDefaults.IconSpacing))
                Text(
                    text = lStr(R.string.admin_broadcast_send),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }

            if (broadcasts.isNotEmpty()) {
                HorizontalDivider()
                Text(
                    text = lStr(R.string.admin_broadcast_history_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                broadcasts.take(5).forEach { alert ->
                    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = alert.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = alert.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { onDeleteBroadcast(alert.id) },
                                modifier = Modifier.longPressHelp(lStr(R.string.toast_action_admin_delete_alert))
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = lStr(R.string.admin_action_delete_alert)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminCommunityModerationSheet(
    postsState: UiState<List<CommunityPost>>,
    onDeletePost: (String) -> Unit,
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Forum, contentDescription = null, tint = AdminNavyPrimary)
                Text(
                    text = lStr(R.string.supervisor_moderate_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            when (postsState) {
                is UiState.Loading -> CircularProgressIndicator()
                is UiState.Error -> Text(postsState.message, color = MaterialTheme.colorScheme.error)
                is UiState.Success -> {
                    if (postsState.data.isEmpty()) {
                        Text(
                            text = lStr(R.string.community_empty_feed),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        postsState.data.forEach { post ->
                            val tag = CommunityTag.fromRaw(post.tag)
                            val photoModel = remember(post.photoData) {
                                CivicMediaHelper.decodePhotoModel(post.photoData, "")
                            }
                            OutlinedCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("supervisor_mod_post_${post.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = post.authorName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${post.wardOrStreet} • ${tag.labelEn}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeletePost(post.id) },
                                            modifier = Modifier.testTag("supervisor_delete_post_${post.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = lStr(R.string.supervisor_delete_post),
                                                tint = AdminCrimsonUrgent
                                            )
                                        }
                                    }
                                    if (photoModel != null) {
                                        AsyncImage(
                                            model = photoModel,
                                            contentDescription = post.caption,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(120.dp)
                                                .clip(MaterialTheme.shapes.small)
                                        )
                                    }
                                    Text(
                                        text = post.caption,
                                        style = MaterialTheme.typography.bodyMedium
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
