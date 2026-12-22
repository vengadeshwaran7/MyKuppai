package com.example.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ChatBan
import com.example.model.ChatConstants
import com.example.model.ChatMessage
import com.example.model.ChatMessageType
import com.example.model.ChatReport
import com.example.model.ChatReportStatus
import com.example.model.ChatThread
import com.example.model.ChatThreadType
import com.example.ui.ChatThreadPanel
import com.example.ui.SmallButtonDefaults
import com.example.ui.UiState
import com.example.ui.WalkieTalkieConsole
import com.example.ui.i18n.lStr

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminChatScreen(
    adminUserId: String,
    adminDisplayName: String = "Sanitary Supervisor",
    adminZoneId: String = "ALL",
    threadsState: UiState<List<ChatThread>>,
    reportsState: UiState<List<ChatReport>>,
    bansState: UiState<List<ChatBan>>,
    selectedThreadId: String?,
    selectedMessagesState: UiState<List<ChatMessage>>,
    onSelectThread: (String?) -> Unit,
    onSendAdminMessage: (
        threadId: String,
        threadType: ChatThreadType,
        messageType: ChatMessageType,
        text: String,
        photoData: String,
        voiceNoteData: String,
        voiceNoteDurationSec: Int,
        replyToPreview: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onToggleThreadLock: (threadId: String, locked: Boolean) -> Unit,
    onDeleteMessage: (threadId: String, messageId: String) -> Unit,
    onDeleteThread: (threadId: String) -> Unit,
    onResolveReport: (report: ChatReport, removeMessage: Boolean) -> Unit,
    onSetUserBanned: (userId: String, displayName: String, reason: String, banned: Boolean) -> Unit,
    onStartCall: ((calleeId: String, calleeName: String, callType: com.example.model.CallType) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val threads = (threadsState as? UiState.Success)?.data.orEmpty()
    val reports = (reportsState as? UiState.Success)?.data.orEmpty()
    val bans = (bansState as? UiState.Success)?.data.orEmpty()
    val openReports = reports.filter { ChatReportStatus.fromRaw(it.status) == ChatReportStatus.OPEN }

    if (!selectedThreadId.isNullOrBlank()) {
        BackHandler { onSelectThread(null) }
        val activeThread = threads.firstOrNull { it.id == selectedThreadId }
        val isCommunity = selectedThreadId == ChatConstants.COMMUNITY_THREAD_ID
        val activeType = if (isCommunity) ChatThreadType.COMMUNITY else ChatThreadType.DIRECT
        val isLocked = activeThread?.locked == true
        val ownerId = activeThread?.ownerId.orEmpty()
        val isOwnerBanned = !isCommunity && ownerId.isNotBlank() && bans.any { it.userId == ownerId }

        Column(modifier = modifier.fillMaxSize()) {
            Surface(
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onSelectThread(null) }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = lStr(R.string.action_cancel))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isCommunity) {
                                lStr(R.string.chat_tab_community)
                            } else {
                                activeThread?.ownerName?.ifBlank { lStr(R.string.admin_chat_citizen_label) }
                                    ?: lStr(R.string.admin_chat_citizen_label)
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isLocked) {
                            Text(
                                text = lStr(R.string.admin_chat_locked_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = AdminCrimsonUrgent
                            )
                        }
                    }
                    if (!isCommunity && ownerId.isNotBlank() && onStartCall != null) {
                        val calleeLabel = activeThread?.ownerName?.ifBlank { lStr(R.string.admin_chat_citizen_label) }
                            ?: lStr(R.string.admin_chat_citizen_label)
                        IconButton(
                            onClick = { onStartCall(ownerId, calleeLabel, com.example.model.CallType.VOICE) },
                            modifier = Modifier.testTag("admin_chat_voice_call_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = lStr(R.string.call_voice_btn),
                                tint = AdminEmeraldOps
                            )
                        }
                        IconButton(
                            onClick = { onStartCall(ownerId, calleeLabel, com.example.model.CallType.VIDEO) },
                            modifier = Modifier.testTag("admin_chat_video_call_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Videocam,
                                contentDescription = lStr(R.string.call_video_btn),
                                tint = AdminNavyPrimary
                            )
                        }
                    }
                    IconButton(
                        onClick = { onToggleThreadLock(selectedThreadId, !isLocked) },
                        modifier = Modifier.testTag("admin_chat_lock_toggle")
                    ) {
                        Icon(
                            imageVector = if (isLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                            contentDescription = lStr(if (isLocked) R.string.admin_chat_unlock_btn else R.string.admin_chat_lock_btn),
                            tint = if (isLocked) AdminEmeraldOps else AdminCrimsonUrgent
                        )
                    }
                    if (!isCommunity && ownerId.isNotBlank()) {
                        IconButton(
                            onClick = {
                                onSetUserBanned(
                                    ownerId,
                                    activeThread?.ownerName.orEmpty(),
                                    "Muted by supervisor",
                                    !isOwnerBanned
                                )
                            },
                            modifier = Modifier.testTag("admin_chat_mute_owner_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Block,
                                contentDescription = lStr(if (isOwnerBanned) R.string.admin_chat_unmute_btn else R.string.admin_chat_mute_user),
                                tint = if (isOwnerBanned) AdminEmeraldOps else AdminCrimsonUrgent
                            )
                        }
                    }
                    IconButton(
                        onClick = { onDeleteThread(selectedThreadId) },
                        modifier = Modifier.testTag("admin_chat_delete_thread_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = lStr(R.string.admin_chat_delete_thread),
                            tint = AdminCrimsonUrgent
                        )
                    }
                }
            }

            ChatThreadPanel(
                currentUserId = adminUserId,
                isAdminViewer = true,
                threadLocked = isLocked,
                isMutedUser = false,
                messagesState = selectedMessagesState,
                emptyMessage = lStr(R.string.admin_chat_empty_messages),
                onSendMessage = { msgType, text, photoData, voiceData, voiceDur, replyPreview, onDone ->
                    onSendAdminMessage(selectedThreadId, activeType, msgType, text, photoData, voiceData, voiceDur, replyPreview, onDone)
                },
                onReportMessage = null,
                onDeleteMessage = { msgId -> onDeleteMessage(selectedThreadId, msgId) },
                onMuteSender = { senderId, senderName ->
                    onSetUserBanned(senderId, senderName, "Muted by supervisor", true)
                },
                modifier = Modifier.weight(1f)
            )
        }
        return
    }

    var sectionIndex by rememberSaveable { mutableIntStateOf(0) }

    Column(modifier = modifier.fillMaxSize()) {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = sectionIndex == 0,
                onClick = { sectionIndex = 0 },
                label = { Text(lStr(R.string.admin_chat_filter_threads), maxLines = 2) },
                modifier = Modifier.testTag("admin_chat_filter_threads")
            )
            FilterChip(
                selected = sectionIndex == 1,
                onClick = { sectionIndex = 1 },
                label = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(lStr(R.string.admin_chat_filter_reported), maxLines = 2)
                        if (openReports.isNotEmpty()) {
                            Badge(containerColor = AdminCrimsonUrgent, contentColor = Color.White) {
                                Text("${openReports.size}")
                            }
                        }
                    }
                },
                modifier = Modifier.testTag("admin_chat_filter_reported")
            )
            FilterChip(
                selected = sectionIndex == 2,
                onClick = { sectionIndex = 2 },
                label = {
                    Text(
                        text = if (bans.isNotEmpty()) "${lStr(R.string.admin_chat_filter_muted)} (${bans.size})" else lStr(R.string.admin_chat_filter_muted),
                        maxLines = 2
                    )
                },
                modifier = Modifier.testTag("admin_chat_filter_muted")
            )
            FilterChip(
                selected = sectionIndex == 3,
                onClick = { sectionIndex = 3 },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Radio,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = {
                    Text(lStr(R.string.wt_tab_radio), maxLines = 2)
                },
                modifier = Modifier.testTag("admin_chat_filter_radio")
            )
        }

        when (sectionIndex) {
            3 -> {
                WalkieTalkieConsole(
                    currentUserId = adminUserId,
                    currentUserName = adminDisplayName,
                    currentUserWard = "Supervisor HQ",
                    currentZoneId = adminZoneId,
                    isAdmin = true,
                    isMutedUser = false,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            }
            0 -> {
                if (threadsState is UiState.Loading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    val ensuredCommunity = threads.any { it.id == ChatConstants.COMMUNITY_THREAD_ID }
                    val displayThreads = if (ensuredCommunity) {
                        threads
                    } else {
                        listOf(
                            ChatThread(
                                id = ChatConstants.COMMUNITY_THREAD_ID,
                                threadType = ChatThreadType.COMMUNITY.id,
                                ownerId = ChatConstants.COMMUNITY_THREAD_ID,
                                ownerName = lStr(R.string.chat_tab_community)
                            )
                        ) + threads
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(displayThreads, key = { it.id }) { thread ->
                            val isCommunity = thread.id == ChatConstants.COMMUNITY_THREAD_ID
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = if (thread.reportedCount > 0L) BorderStroke(1.dp, AdminCrimsonUrgent) else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectThread(thread.id) }
                                    .testTag("admin_thread_${thread.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isCommunity) AdminEmeraldOps.copy(alpha = 0.16f) else AdminNavyPrimary.copy(alpha = 0.14f),
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (isCommunity) Icons.Rounded.Forum else Icons.Rounded.Person,
                                                contentDescription = null,
                                                tint = if (isCommunity) AdminEmeraldOps else AdminNavyPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = if (isCommunity) lStr(R.string.chat_tab_community) else thread.ownerName.ifBlank { lStr(R.string.admin_chat_citizen_label) },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (thread.locked) {
                                                Icon(
                                                    Icons.Rounded.Lock,
                                                    contentDescription = null,
                                                    tint = AdminCrimsonUrgent,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = thread.lastMessagePreview.ifBlank { lStr(R.string.admin_chat_no_messages_yet) },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        if (thread.unreadByAdmin > 0L) {
                                            Badge(containerColor = AdminNavyPrimary, contentColor = Color.White) {
                                                Text("${thread.unreadByAdmin}")
                                            }
                                        }
                                        if (thread.reportedCount > 0L) {
                                            Badge(containerColor = AdminCrimsonUrgent, contentColor = Color.White) {
                                                Text("!")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                if (openReports.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = AdminEmeraldOps, modifier = Modifier.size(36.dp))
                            Text(lStr(R.string.admin_chat_no_reports), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(openReports, key = { it.id }) { report ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, AdminCrimsonUrgent.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Rounded.Flag, contentDescription = null, tint = AdminCrimsonUrgent, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = report.reason,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = AdminCrimsonUrgent,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Text(
                                        text = "${report.senderName}: ${report.messagePreview}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${lStr(R.string.admin_chat_reported_by)}: ${report.reporterName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Button(
                                            onClick = { onResolveReport(report, true) },
                                            contentPadding = SmallButtonDefaults.CompactPadding,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = AdminCrimsonUrgent,
                                                contentColor = Color.White
                                            ),
                                            modifier = Modifier.heightIn(min = SmallButtonDefaults.MinHeight)
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = lStr(R.string.admin_chat_remove_msg_btn),
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 2,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { onResolveReport(report, false) },
                                            contentPadding = SmallButtonDefaults.CompactPadding,
                                            modifier = Modifier.heightIn(min = SmallButtonDefaults.MinHeight)
                                        ) {
                                            Text(
                                                text = lStr(R.string.admin_chat_dismiss_btn),
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 2,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                onSetUserBanned(report.senderId, report.senderName, report.reason, true)
                                                onResolveReport(report, true)
                                            },
                                            contentPadding = SmallButtonDefaults.CompactPadding,
                                            modifier = Modifier.heightIn(min = SmallButtonDefaults.MinHeight)
                                        ) {
                                            Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(15.dp), tint = AdminCrimsonUrgent)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = lStr(R.string.admin_chat_mute_user),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AdminCrimsonUrgent,
                                                maxLines = 2,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                if (bans.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(lStr(R.string.admin_chat_no_muted_users), style = MaterialTheme.typography.bodyMedium)
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(bans, key = { it.userId.ifBlank { it.id } }) { ban ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ban.displayName.ifBlank { ban.userId },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (ban.reason.isNotBlank()) {
                                            Text(
                                                text = ban.reason,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { onSetUserBanned(ban.userId, ban.displayName, "", false) },
                                        contentPadding = SmallButtonDefaults.CompactPadding,
                                        modifier = Modifier.heightIn(min = SmallButtonDefaults.MinHeight)
                                    ) {
                                        Text(
                                            text = lStr(R.string.admin_chat_unmute_btn),
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 2,
                                            textAlign = TextAlign.Center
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
}
