package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.audio.VoiceNotePlayer
import com.example.audio.VoiceNoteRecorder
import com.example.audio.VoiceNoteUtils
import com.example.media.CivicMediaHelper
import com.example.model.ChatBan
import com.example.model.ChatConstants
import com.example.model.ChatMessage
import com.example.model.ChatMessageType
import com.example.model.ChatThread
import com.example.model.ChatThreadType
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.material.icons.rounded.HeadsetMic
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.Switch
import androidx.compose.ui.draw.scale
import androidx.compose.ui.input.pointer.pointerInput
import com.example.audio.WalkieTalkieChirp
import com.example.ui.i18n.lStr
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CitizenChatScreen(
    currentUserId: String,
    currentUserName: String = "Citizen",
    currentUserWard: String = "",
    currentZoneId: String = "ALL",
    initialTab: Int = 0,
    communityThread: ChatThread?,
    communityMessagesState: UiState<List<ChatMessage>>,
    supportThread: ChatThread?,
    supportMessagesState: UiState<List<ChatMessage>>,
    myBan: ChatBan?,
    onBack: () -> Unit,
    onMarkSupportRead: () -> Unit,
    onSendMessage: (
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
    onReportMessage: (threadId: String, message: ChatMessage, reason: String, onSuccess: () -> Unit) -> Unit,
    onDeleteMessage: (threadId: String, messageId: String) -> Unit,
    onStartVoiceCall: (() -> Unit)? = null,
    onStartVideoCall: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var selectedTab by rememberSaveable { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    val supportUnread = (supportThread?.unreadByOwner ?: 0L).toInt()

    LaunchedEffect(initialTab) {
        if (initialTab in 0..2) {
            selectedTab = initialTab
        }
    }

    LaunchedEffect(selectedTab, supportUnread) {
        if (selectedTab == 1 && supportUnread > 0) {
            onMarkSupportRead()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("chat_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = lStr(R.string.action_cancel)
                )
            }
            Text(
                text = lStr(R.string.chat_screen_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (onStartVoiceCall != null) {
                IconButton(
                    onClick = onStartVoiceCall,
                    modifier = Modifier.testTag("chat_voice_call_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = lStr(R.string.call_voice_btn),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (onStartVideoCall != null) {
                IconButton(
                    onClick = onStartVideoCall,
                    modifier = Modifier.testTag("chat_video_call_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Videocam,
                        contentDescription = lStr(R.string.call_video_btn),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = {
                    Text(
                        text = lStr(R.string.chat_tab_community),
                        fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                modifier = Modifier.testTag("chat_tab_community")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = lStr(R.string.chat_tab_support),
                            fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 2,
                            textAlign = TextAlign.Center,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (supportUnread > 0) {
                            Badge(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = Color.White
                            ) {
                                Text("$supportUnread")
                            }
                        }
                    }
                },
                modifier = Modifier.testTag("chat_tab_support")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = {
                    Text(
                        text = lStr(R.string.wt_tab_radio),
                        fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                modifier = Modifier.testTag("chat_tab_walkie")
            )
        }

        if (selectedTab == 2) {
            WalkieTalkieConsole(
                currentUserId = currentUserId,
                currentUserName = currentUserName,
                currentUserWard = currentUserWard,
                currentZoneId = currentZoneId,
                isAdmin = false,
                isMutedUser = myBan != null,
                modifier = Modifier.weight(1f)
            )
        } else {
            val isCommunity = selectedTab == 0
            val activeThreadId = if (isCommunity) {
                ChatConstants.COMMUNITY_THREAD_ID
            } else {
                ChatConstants.directThreadId(currentUserId)
            }
            val activeThreadType = if (isCommunity) ChatThreadType.COMMUNITY else ChatThreadType.DIRECT
            val activeThread = if (isCommunity) communityThread else supportThread
            val activeMessagesState = if (isCommunity) communityMessagesState else supportMessagesState

            ChatThreadPanel(
                currentUserId = currentUserId,
                isAdminViewer = false,
                threadLocked = activeThread?.locked == true,
                isMutedUser = myBan != null,
                muteReason = myBan?.reason.orEmpty(),
                messagesState = activeMessagesState,
                emptyMessage = if (isCommunity) lStr(R.string.chat_empty_community) else lStr(R.string.chat_empty_support),
                onSendMessage = { msgType, text, photoData, voiceData, voiceDur, replyPreview, onDone ->
                    onSendMessage(activeThreadId, activeThreadType, msgType, text, photoData, voiceData, voiceDur, replyPreview, onDone)
                },
                onReportMessage = { msg, reason, onDone ->
                    onReportMessage(activeThreadId, msg, reason, onDone)
                },
                onDeleteMessage = { msgId -> onDeleteMessage(activeThreadId, msgId) },
                onMuteSender = null,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun ChatThreadPanel(
    currentUserId: String,
    isAdminViewer: Boolean,
    threadLocked: Boolean,
    isMutedUser: Boolean,
    muteReason: String = "",
    messagesState: UiState<List<ChatMessage>>,
    emptyMessage: String,
    onSendMessage: (
        messageType: ChatMessageType,
        text: String,
        photoData: String,
        voiceNoteData: String,
        voiceNoteDurationSec: Int,
        replyToPreview: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onReportMessage: ((message: ChatMessage, reason: String, onSuccess: () -> Unit) -> Unit)? = null,
    onDeleteMessage: (messageId: String) -> Unit,
    onMuteSender: ((senderId: String, senderName: String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var draftText by rememberSaveable { mutableStateOf("") }
    var pendingPhotoData by rememberSaveable { mutableStateOf("") }
    var pendingVoiceData by rememberSaveable { mutableStateOf("") }
    var pendingVoiceSec by rememberSaveable { mutableIntStateOf(0) }
    var pendingCameraUri by remember { mutableStateOf<String?>(null) }
    var isCompressingPhoto by remember { mutableStateOf(false) }
    var isSending by remember { mutableStateOf(false) }

    var replyToMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var reportTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var previewPhotoData by remember { mutableStateOf<String?>(null) }
    var walkieAutoPlay by rememberSaveable { mutableStateOf(false) }
    var autoPlayMessageId by remember { mutableStateOf<String?>(null) }
    val seenVoiceIds = remember { mutableStateOf<Set<String>>(emptySet()) }
    var initializedVoiceIds by remember { mutableStateOf(false) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && !uri.isNullOrBlank()) {
            isCompressingPhoto = true
            scope.launch {
                val compressed = CivicMediaHelper.compressPhotoToDataUri(context, uri)
                pendingPhotoData = compressed
                isCompressingPhoto = false
            }
        }
        pendingCameraUri = null
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isCompressingPhoto = true
            scope.launch {
                val localUri = CivicMediaHelper.persistImageToAppStorage(context, uri)
                val compressed = CivicMediaHelper.compressPhotoToDataUri(context, localUri)
                pendingPhotoData = compressed
                isCompressingPhoto = false
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val (contentUri, fileUri) = CivicMediaHelper.createCameraPhotoTarget(context)
            pendingCameraUri = fileUri
            cameraLauncher.launch(contentUri)
        }
    }

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    LaunchedEffect(messages, walkieAutoPlay) {
        val voiceMsgs = messages.filter { it.id.isNotBlank() && it.voiceNoteData.isNotBlank() }
        if (!initializedVoiceIds && messagesState is UiState.Success) {
            seenVoiceIds.value = voiceMsgs.map { it.id }.toSet()
            initializedVoiceIds = true
            return@LaunchedEffect
        }
        val unseenIncoming = voiceMsgs.lastOrNull {
            it.id !in seenVoiceIds.value && it.senderId != currentUserId
        }
        seenVoiceIds.value = seenVoiceIds.value + voiceMsgs.map { it.id }
        if (walkieAutoPlay && unseenIncoming != null) {
            autoPlayMessageId = unseenIncoming.id
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Walkie-Talkie Hands-Free Auto-Play Mode Bar
        Surface(
            color = if (walkieAutoPlay) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (walkieAutoPlay) Icons.Rounded.RecordVoiceOver else Icons.Rounded.HeadsetMic,
                    contentDescription = null,
                    tint = if (walkieAutoPlay) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (walkieAutoPlay) lStr(R.string.wt_mode_on_label) else lStr(R.string.wt_mode_off_label),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (walkieAutoPlay) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = lStr(R.string.wt_autoplay_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Switch(
                    checked = walkieAutoPlay,
                    onCheckedChange = { enabled ->
                        walkieAutoPlay = enabled
                        if (enabled) WalkieTalkieChirp.playStartBeep()
                    },
                    modifier = Modifier
                        .longPressHelp(lStr(R.string.help_lp_wt_autoplay))
                        .testTag("walkie_autoplay_switch")
                )
            }
        }
        if (threadLocked) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isAdminViewer) {
                            lStr(R.string.admin_chat_locked_hint)
                        } else {
                            lStr(R.string.chat_thread_locked_banner)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        if (!isAdminViewer && isMutedUser) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (muteReason.isNotBlank()) {
                            "${lStr(R.string.chat_muted_banner)} ($muteReason)"
                        } else {
                            lStr(R.string.chat_muted_banner)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (messagesState) {
                is UiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                is UiState.Error -> {
                    Text(
                        text = messagesState.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                    )
                }
                is UiState.Success -> {
                    if (messages.isEmpty()) {
                        Text(
                            text = emptyMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(24.dp)
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(messages, key = { it.id.ifBlank { "${it.senderId}_${it.createdAt}" } }) { msg ->
                                ChatMessageBubble(
                                    message = msg,
                                    isMine = msg.senderId == currentUserId,
                                    canDelete = isAdminViewer || msg.senderId == currentUserId,
                                    canReport = onReportMessage != null && msg.senderId != currentUserId,
                                    canMuteSender = isAdminViewer && onMuteSender != null && !msg.senderIsAdmin && msg.senderId != currentUserId,
                                    autoPlayVoice = msg.id.isNotBlank() && msg.id == autoPlayMessageId,
                                    onAutoPlayConsumed = {
                                        if (autoPlayMessageId == msg.id) autoPlayMessageId = null
                                    },
                                    onReply = { replyToMessage = msg },
                                    onReport = { reportTarget = msg },
                                    onDelete = { onDeleteMessage(msg.id) },
                                    onMuteSender = { onMuteSender?.invoke(msg.senderId, msg.senderName) },
                                    onOpenPhoto = { previewPhotoData = it }
                                )
                            }
                        }
                    }
                }
            }
        }

        val canCompose = isAdminViewer || (!threadLocked && !isMutedUser)
        if (canCompose) {
            val photoLabel = lStr(R.string.chat_photo_label)
            val voiceLabel = lStr(R.string.chat_voice_label)
            ChatComposerBar(
                draftText = draftText,
                onDraftChange = { draftText = it },
                pendingPhotoData = pendingPhotoData,
                isCompressingPhoto = isCompressingPhoto,
                pendingVoiceData = pendingVoiceData,
                pendingVoiceDurationSec = pendingVoiceSec,
                replyToMessage = replyToMessage,
                isSending = isSending,
                onClearReply = { replyToMessage = null },
                onClearPhoto = { pendingPhotoData = "" },
                onClearVoice = {
                    pendingVoiceData = ""
                    pendingVoiceSec = 0
                },
                onPickGallery = {
                    galleryLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onCaptureCamera = {
                    val hasCam = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasCam) {
                        val (contentUri, fileUri) = CivicMediaHelper.createCameraPhotoTarget(context)
                        pendingCameraUri = fileUri
                        cameraLauncher.launch(contentUri)
                    } else {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                },
                onVoiceRecorded = { data, dur ->
                    pendingVoiceData = data
                    pendingVoiceSec = dur
                },
                onInstantSendVoice = { data, dur ->
                    if (data.isNotBlank() && !isSending) {
                        val replyPreview = replyToMessage?.let {
                            val body = when (ChatMessageType.fromRaw(it.messageType)) {
                                ChatMessageType.IMAGE -> photoLabel
                                ChatMessageType.VOICE -> voiceLabel
                                ChatMessageType.TEXT -> it.text
                            }
                            "${it.senderName}: $body".take(120)
                        }.orEmpty()
                        isSending = true
                        onSendMessage(
                            ChatMessageType.VOICE,
                            "",
                            "",
                            data,
                            dur,
                            replyPreview
                        ) {
                            replyToMessage = null
                            isSending = false
                        }
                    }
                },
                onSend = {
                    val msgType = when {
                        pendingVoiceData.isNotBlank() -> ChatMessageType.VOICE
                        pendingPhotoData.isNotBlank() -> ChatMessageType.IMAGE
                        else -> ChatMessageType.TEXT
                    }
                    val canSend = (msgType == ChatMessageType.TEXT && draftText.isNotBlank()) ||
                        (msgType == ChatMessageType.IMAGE && pendingPhotoData.isNotBlank()) ||
                        (msgType == ChatMessageType.VOICE && pendingVoiceData.isNotBlank())
                    if (!canSend || isSending) return@ChatComposerBar

                    val replyPreview = replyToMessage?.let {
                        val body = when (ChatMessageType.fromRaw(it.messageType)) {
                            ChatMessageType.IMAGE -> photoLabel
                            ChatMessageType.VOICE -> voiceLabel
                            ChatMessageType.TEXT -> it.text
                        }
                        "${it.senderName}: $body".take(120)
                    }.orEmpty()

                    isSending = true
                    onSendMessage(
                        msgType,
                        draftText.trim(),
                        pendingPhotoData,
                        pendingVoiceData,
                        pendingVoiceSec,
                        replyPreview
                    ) {
                        draftText = ""
                        pendingPhotoData = ""
                        pendingVoiceData = ""
                        pendingVoiceSec = 0
                        replyToMessage = null
                        isSending = false
                    }
                }
            )
        }
    }

    reportTarget?.let { target ->
        ChatReportDialog(
            message = target,
            onDismiss = { reportTarget = null },
            onSubmit = { reason ->
                onReportMessage?.invoke(target, reason) {
                    reportTarget = null
                }
            }
        )
    }

    previewPhotoData?.let { dataUri ->
        Dialog(
            onDismissRequest = { previewPhotoData = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .clickable { previewPhotoData = null }
            ) {
                AsyncImage(
                    model = CivicMediaHelper.decodePhotoModel(dataUri, ""),
                    contentDescription = lStr(R.string.chat_photo_label),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                )
                IconButton(
                    onClick = { previewPhotoData = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = lStr(R.string.action_cancel),
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    isMine: Boolean,
    canDelete: Boolean,
    canReport: Boolean,
    canMuteSender: Boolean,
    autoPlayVoice: Boolean = false,
    onAutoPlayConsumed: () -> Unit = {},
    onReply: () -> Unit,
    onReport: () -> Unit,
    onDelete: () -> Unit,
    onMuteSender: () -> Unit,
    onOpenPhoto: (String) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val timeText = remember(message.createdAt) {
        message.createdAt?.toDate()?.let {
            SimpleDateFormat("hh:mm a", Locale.US).format(it)
        }.orEmpty()
    }

    val bubbleColor = when {
        message.reported -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
        message.senderIsAdmin -> MaterialTheme.colorScheme.secondaryContainer
        isMine -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val bubbleShape = RoundedCornerShape(
        topStart = 14.dp,
        topEnd = 14.dp,
        bottomStart = if (isMine) 14.dp else 4.dp,
        bottomEnd = if (isMine) 4.dp else 14.dp
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        Box {
            Surface(
                shape = bubbleShape,
                color = bubbleColor,
                border = if (message.reported) BorderStroke(1.dp, MaterialTheme.colorScheme.error) else null,
                modifier = Modifier
                    .widthIn(min = 110.dp, max = 300.dp)
                    .combinedClickable(
                        onClick = {},
                        onLongClick = { menuExpanded = true }
                    )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = message.senderName.ifBlank { "Resident" },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (message.senderIsAdmin) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (message.senderIsAdmin) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = lStr(R.string.chat_admin_badge),
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(13.dp)
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = lStr(R.string.wt_role_admin),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = lStr(R.string.wt_role_citizen),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier
                                .size(24.dp)
                                .testTag("chat_msg_menu_${message.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = lStr(R.string.menu_more_options),
                                modifier = Modifier.size(15.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (message.replyToPreview.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = message.replyToPreview,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (message.photoData.isNotBlank()) {
                        AsyncImage(
                            model = CivicMediaHelper.decodePhotoModel(message.photoData, ""),
                            contentDescription = lStr(R.string.chat_photo_label),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 120.dp, max = 210.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onOpenPhoto(message.photoData) }
                        )
                    }

                    if (message.voiceNoteData.isNotBlank()) {
                        VoiceNotePlayer(
                            voiceNoteData = message.voiceNoteData,
                            durationSec = message.voiceNoteDurationSec.toInt().coerceAtLeast(1),
                            autoPlayTrigger = autoPlayVoice,
                            onAutoPlayConsumed = onAutoPlayConsumed
                        )
                    }

                    if (message.text.isNotBlank()) {
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (message.reported) {
                            Text(
                                text = lStr(R.string.chat_flagged_badge),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                        } else {
                            Spacer(modifier = Modifier.width(1.dp))
                        }
                        if (timeText.isNotBlank()) {
                            Text(
                                text = timeText,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text(lStr(R.string.chat_action_reply)) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onReply()
                    }
                )
                if (canReport) {
                    DropdownMenuItem(
                        text = { Text(lStr(R.string.chat_action_report)) },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Flag,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onReport()
                        }
                    )
                }
                if (canMuteSender) {
                    DropdownMenuItem(
                        text = { Text(lStr(R.string.admin_chat_mute_user)) },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Block,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onMuteSender()
                        }
                    )
                }
                if (canDelete) {
                    DropdownMenuItem(
                        text = { Text(lStr(R.string.chat_action_delete)) },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatComposerBar(
    draftText: String,
    onDraftChange: (String) -> Unit,
    pendingPhotoData: String,
    isCompressingPhoto: Boolean,
    pendingVoiceData: String,
    pendingVoiceDurationSec: Int,
    replyToMessage: ChatMessage?,
    isSending: Boolean,
    onClearReply: () -> Unit,
    onClearPhoto: () -> Unit,
    onClearVoice: () -> Unit,
    onPickGallery: () -> Unit,
    onCaptureCamera: () -> Unit,
    onVoiceRecorded: (String, Int) -> Unit,
    onInstantSendVoice: (String, Int) -> Unit,
    onSend: () -> Unit
) {
    val context = LocalContext.current
    val recorder = remember(context) { VoiceNoteRecorder(context) }
    var isRecording by remember { mutableStateOf(false) }
    var isPttHolding by remember { mutableStateOf(false) }
    var isCancelingSlide by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var voiceError by remember { mutableStateOf<String?>(null) }
    val liveBarLevels = remember { mutableStateListOf<Float>().apply { repeat(10) { add(0.12f) } } }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceError = null
            elapsedSec = 0
            if (recorder.startRecording()) {
                WalkieTalkieChirp.playStartBeep()
                isRecording = true
            } else {
                voiceError = context.getString(R.string.wt_record_failed)
            }
        } else {
            voiceError = context.getString(R.string.voice_mic_denied)
        }
    }

    DisposableEffect(recorder) {
        onDispose { recorder.release() }
    }

    LaunchedEffect(isRecording) {
        if (!isRecording) {
            for (i in liveBarLevels.indices) liveBarLevels[i] = 0.12f
            return@LaunchedEffect
        }
        var ticks = 0
        while (isRecording) {
            delay(120L)
            val amp = (recorder.sampleNormalizedAmplitude() / 100f).coerceIn(0.08f, 1f)
            if (liveBarLevels.isNotEmpty()) {
                liveBarLevels.removeAt(0)
                liveBarLevels.add(amp)
            }
            ticks += 1
            if (ticks % 8 == 0) {
                elapsedSec += 1
                if (elapsedSec >= VoiceNoteUtils.MAX_DURATION_SECONDS) {
                    val (data, dur) = recorder.stopAndEncode()
                    WalkieTalkieChirp.playReleaseChirp()
                    isRecording = false
                    isPttHolding = false
                    isCancelingSlide = false
                    if (data.isNotBlank()) onInstantSendVoice(data, dur)
                }
            }
        }
    }

    Surface(
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (replyToMessage != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Reply,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${replyToMessage.senderName}: ${replyToMessage.text.ifBlank { lStr(R.string.chat_photo_label) }}",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onClearReply, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = lStr(R.string.action_cancel), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            if (pendingPhotoData.isNotBlank() || isCompressingPhoto) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isCompressingPhoto) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                        Text(lStr(R.string.photo_preparing), style = MaterialTheme.typography.labelSmall)
                    } else {
                        AsyncImage(
                            model = CivicMediaHelper.decodePhotoModel(pendingPhotoData, ""),
                            contentDescription = lStr(R.string.chat_photo_label),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Text(
                            text = lStr(R.string.chat_photo_ready),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = onClearPhoto,
                            contentPadding = SmallButtonDefaults.CompactPadding,
                            modifier = Modifier.heightIn(min = SmallButtonDefaults.MinHeight)
                        ) {
                            Text(
                                text = lStr(R.string.action_cancel),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 2,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            if (pendingVoiceData.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    VoiceNotePlayer(
                        voiceNoteData = pendingVoiceData,
                        durationSec = pendingVoiceDurationSec.coerceAtLeast(1),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onClearVoice) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = lStr(R.string.voice_delete_cd),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            if (voiceError != null) {
                Text(
                    text = voiceError.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            if (isRecording) {
                val pulseTransition = rememberInfiniteTransition(label = "wt_pulse")
                val pulseScale by pulseTransition.animateFloat(
                    initialValue = 0.92f,
                    targetValue = 1.15f,
                    animationSpec = infiniteRepeatable(tween(450), RepeatMode.Reverse),
                    label = "wt_scale"
                )
                val barAnim by pulseTransition.animateFloat(
                    initialValue = 0.35f,
                    targetValue = 1.0f,
                    animationSpec = infiniteRepeatable(tween(380), RepeatMode.Reverse),
                    label = "wt_wave"
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isCancelingSlide) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.5.dp, if (isCancelingSlide) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .scale(if (isCancelingSlide) 1f else pulseScale)
                                .background(
                                    color = if (isCancelingSlide) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.error,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (isCancelingSlide) {
                                        lStr(R.string.wt_release_to_cancel)
                                    } else {
                                        "${lStr(R.string.voice_recording_now)} ${VoiceNoteUtils.formatDuration(elapsedSec)} / ${VoiceNoteUtils.formatDuration(VoiceNoteUtils.MAX_DURATION_SECONDS)}"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCancelingSlide) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                            if (!isCancelingSlide) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.height(14.dp)
                                ) {
                                    liveBarLevels.forEach { level ->
                                        Box(
                                            modifier = Modifier
                                                .width(4.dp)
                                                .height((14f * level).dp.coerceAtLeast(3.dp))
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.error)
                                        )
                                    }
                                    if (isPttHolding) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = lStr(R.string.wt_slide_cancel_hint),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        IconButton(
                            onClick = {
                                recorder.release()
                                WalkieTalkieChirp.playReleaseChirp()
                                isRecording = false
                                isPttHolding = false
                                isCancelingSlide = false
                                elapsedSec = 0
                            },
                            modifier = Modifier.testTag("chat_voice_cancel_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = lStr(R.string.action_cancel),
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (!isPttHolding) {
                            Button(
                                onClick = {
                                    val (data, dur) = recorder.stopAndEncode()
                                    WalkieTalkieChirp.playReleaseChirp()
                                    isRecording = false
                                    if (data.isNotBlank()) onVoiceRecorded(data, dur)
                                },
                                contentPadding = SmallButtonDefaults.CompactPadding,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .heightIn(min = SmallButtonDefaults.MinHeight)
                                    .testTag("chat_voice_stop_button")
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = lStr(R.string.voice_stop_btn),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 2,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onCaptureCamera,
                        modifier = Modifier.testTag("chat_camera_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoCamera,
                            contentDescription = lStr(R.string.chat_cd_camera),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    IconButton(
                        onClick = onPickGallery,
                        modifier = Modifier.testTag("chat_gallery_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = lStr(R.string.chat_cd_gallery),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    OutlinedTextField(
                        value = draftText,
                        onValueChange = { if (it.length <= 500) onDraftChange(it) },
                        placeholder = {
                            Text(
                                text = lStr(R.string.chat_input_hint),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        maxLines = 3,
                        textStyle = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_message_input")
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val hasTypedOrAttached = draftText.isNotBlank() || pendingPhotoData.isNotBlank() || pendingVoiceData.isNotBlank()
                        if (hasTypedOrAttached) {
                            Button(
                                onClick = onSend,
                                enabled = !isSending,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("chat_send_button")
                            ) {
                                if (isSending) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = lStr(R.string.chat_send_btn),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        // Walkie-Talkie Hold-to-Talk (or quick tap for hands-free with Cancel + Stop buttons)
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.secondary,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .pointerInput(context) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        val hasMic = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (!hasMic) {
                                            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            waitForUpOrCancellation()
                                            return@awaitEachGesture
                                        }
                                        voiceError = null
                                        elapsedSec = 0
                                        isCancelingSlide = false
                                        val started = recorder.startRecording()
                                        if (!started) {
                                            voiceError = context.getString(R.string.wt_record_failed)
                                            waitForUpOrCancellation()
                                            return@awaitEachGesture
                                        }
                                        WalkieTalkieChirp.playStartBeep()
                                        val downTimeMs = System.currentTimeMillis()
                                        isPttHolding = true
                                        isRecording = true

                                        val startX = down.position.x
                                        var canceled = false
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == down.id }
                                            if (change == null || !change.pressed) {
                                                break
                                            }
                                            val dx = startX - change.position.x
                                            canceled = dx > 120f
                                            isCancelingSlide = canceled
                                        }
                                        val heldMs = System.currentTimeMillis() - downTimeMs
                                        if (canceled) {
                                            recorder.release()
                                            WalkieTalkieChirp.playReleaseChirp()
                                            isRecording = false
                                            isPttHolding = false
                                            isCancelingSlide = false
                                        } else if (heldMs < 600L) {
                                            // Switch smoothly into hands-free mode with visible Cancel & Stop buttons
                                            isPttHolding = false
                                            isCancelingSlide = false
                                        } else {
                                            val (data, dur) = recorder.stopAndEncode()
                                            WalkieTalkieChirp.playReleaseChirp()
                                            if (data.isNotBlank()) {
                                                onInstantSendVoice(data, dur)
                                            } else {
                                                voiceError = context.getString(R.string.wt_hold_longer_hint)
                                            }
                                            isRecording = false
                                            isPttHolding = false
                                            isCancelingSlide = false
                                        }
                                    }
                                }
                                .longPressHelp(lStr(R.string.wt_hold_to_talk))
                                .testTag("chat_mic_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = lStr(R.string.wt_hold_to_talk),
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                if (!hasTypedOrAttached) {
                                    Text(
                                        text = lStr(R.string.wt_ptt_short),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatReportDialog(
    message: ChatMessage,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    val reasonOptions = listOf(
        lStr(R.string.chat_report_reason_spam),
        lStr(R.string.chat_report_reason_abuse),
        lStr(R.string.chat_report_reason_fake),
        lStr(R.string.chat_report_reason_other)
    )
    var selectedReason by remember { mutableStateOf(reasonOptions.first()) }
    var extraNote by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = lStr(R.string.chat_report_dialog_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = message.text.ifBlank { lStr(R.string.chat_photo_label) },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    reasonOptions.forEach { reason ->
                        FilterChip(
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason },
                            label = {
                                Text(
                                    text = reason,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 2
                                )
                            }
                        )
                    }
                }
                OutlinedTextField(
                    value = extraNote,
                    onValueChange = { if (it.length <= 150) extraNote = it },
                    label = { Text(lStr(R.string.chat_report_note_hint)) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val combined = if (extraNote.isNotBlank()) "$selectedReason: ${extraNote.trim()}" else selectedReason
                    onSubmit(combined)
                },
                contentPadding = SmallButtonDefaults.ContentPadding,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .heightIn(min = SmallButtonDefaults.MinHeight)
                    .testTag("chat_report_submit_button")
            ) {
                Text(
                    text = lStr(R.string.chat_action_report),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 2,
                    textAlign = TextAlign.Center
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(lStr(R.string.action_cancel), maxLines = 2)
            }
        }
    )
}
