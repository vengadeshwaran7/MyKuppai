package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.HeadsetMic
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.audio.VoiceNoteRecorder
import com.example.audio.VoiceNoteUtils
import com.example.audio.WalkieAudioRouter
import com.example.audio.WalkieSettingsStore
import com.example.audio.WalkieSoundBank
import com.example.audio.WalkieWaveformPlayer
import com.example.data.WalkieRepository
import com.example.location.GpsFetchResult
import com.example.location.LocationHelper
import com.example.model.WalkieChannel
import com.example.model.WalkieConstants
import com.example.model.WalkieListenerPresence
import com.example.model.WalkiePresenceStatus
import com.example.model.WalkieTransmission
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.lStr
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun WalkieTalkieConsole(
    currentUserId: String,
    currentUserName: String,
    currentUserWard: String,
    currentZoneId: String,
    isAdmin: Boolean,
    isMutedUser: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val langCode = LocalAppLanguage.current.code
    val scope = rememberCoroutineScope()
    val repository = remember(context) { WalkieRepository(context.applicationContext) }
    val recorder = remember(context) { VoiceNoteRecorder(context.applicationContext) }
    val audioRouter = remember(context) { WalkieAudioRouter(context.applicationContext) }

    var settings by remember { mutableStateOf(WalkieSettingsStore.load(context)) }
    val updateSettings: (com.example.model.WalkieSettings) -> Unit = { updated ->
        settings = updated
        WalkieSettingsStore.save(context, updated)
    }

    val channels by repository.observeChannels().collectAsStateWithLifecycle(initialValue = emptyList())
    var selectedChannelId by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(channels) {
        if (channels.isNotEmpty() && channels.none { it.id == selectedChannelId }) {
            selectedChannelId = channels.firstOrNull { it.zoneId == currentZoneId }?.id
                ?: channels.first().id
        } else if (channels.isEmpty()) {
            selectedChannelId = null
        }
    }

    val activeChannel = channels.firstOrNull { it.id == selectedChannelId }
    val transmissionsFlow = remember(activeChannel?.id) {
        activeChannel?.id?.let { repository.observeTransmissions(it) }
    }
    val transmissions by (transmissionsFlow?.collectAsStateWithLifecycle(initialValue = emptyList())
        ?: remember { mutableStateOf(emptyList()) })

    val presenceFlow = remember(activeChannel?.id) {
        activeChannel?.id?.let { repository.observePresence(it) }
    }
    val rawPresence by (presenceFlow?.collectAsStateWithLifecycle(initialValue = emptyList())
        ?: remember { mutableStateOf(emptyList()) })

    var presenceClockTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000L)
            presenceClockTick += 1
        }
    }
    val onlineListeners = remember(rawPresence, presenceClockTick) {
        val now = System.currentTimeMillis()
        rawPresence.filter { it.isOnline(now, WalkieConstants.PRESENCE_ONLINE_WINDOW_MS) }
    }

    // Recording & live VU metering state (real MediaRecorder.maxAmplitude!)
    var isRecording by remember { mutableStateOf(false) }
    var isCancelingSlide by remember { mutableStateOf(false) }
    var isSending by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    val liveVuLevels = remember { mutableStateListOf<Float>().apply { repeat(20) { add(0.08f) } } }
    var statusBannerError by remember { mutableStateOf<String?>(null) }

    // Practical extras
    var captionDraft by rememberSaveable { mutableStateOf("") }
    var showCaptionInput by rememberSaveable { mutableStateOf(false) }
    var isUrgentTx by rememberSaveable { mutableStateOf(false) }
    var replyTarget by remember { mutableStateOf<WalkieTransmission?>(null) }
    var attachedLat by remember { mutableStateOf(0.0) }
    var attachedLng by remember { mutableStateOf(0.0) }
    var attachedLocLabel by remember { mutableStateOf("") }
    var isFetchingGps by remember { mutableStateOf(false) }

    // Modals
    var showCreateChannel by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showListenersSheet by remember { mutableStateOf(false) }
    var pendingBroadcast by remember { mutableStateOf<Triple<String, Int, List<Long>>?>(null) }
    var broadcastModeArmed by remember { mutableStateOf(false) }

    // Sequential auto-play queue
    val seenTxIds = remember(activeChannel?.id) { mutableStateOf<Set<String>>(emptySet()) }
    var initializedTxIds by remember(activeChannel?.id) { mutableStateOf(false) }
    val autoPlayQueue = remember(activeChannel?.id) { mutableStateListOf<String>() }
    var currentlyAutoPlayingId by remember(activeChannel?.id) { mutableStateOf<String?>(null) }
    var manualReplayTxId by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    val isSpeakingLive = activeChannel?.hasActiveSpeaker(System.currentTimeMillis()) == true
    val otherSpeakerName = activeChannel?.takeIf {
        it.hasActiveSpeaker(System.currentTimeMillis()) && it.activeSpeakerId != currentUserId
    }?.activeSpeakerName.orEmpty()
    val channelLockedForMe = activeChannel?.locked == true && !isAdmin
    val canTransmit = activeChannel != null && !channelLockedForMe && !isMutedUser && (otherSpeakerName.isBlank() || isAdmin)

    // Presence heartbeat + cleanup
    LaunchedEffect(activeChannel?.id, isRecording, currentlyAutoPlayingId) {
        val chId = activeChannel?.id ?: return@LaunchedEffect
        val presenceStatus = when {
            isRecording -> WalkiePresenceStatus.TALKING
            currentlyAutoPlayingId != null -> WalkiePresenceStatus.PLAYING
            else -> WalkiePresenceStatus.LISTENING
        }
        while (true) {
            repository.updatePresence(
                channelId = chId,
                displayName = currentUserName,
                isAdmin = isAdmin,
                wardOrStreet = currentUserWard,
                status = presenceStatus
            )
            delay(WalkieConstants.PRESENCE_HEARTBEAT_MS)
        }
    }

    DisposableEffect(activeChannel?.id) {
        val chId = activeChannel?.id
        onDispose {
            if (chId != null) {
                scope.launch {
                    repository.releaseFloor(chId, forceAdmin = false)
                    repository.removePresence(chId)
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            recorder.release()
            audioRouter.clearRouting()
        }
    }

    // Track incoming transmissions for auto-play queue & auto-scroll
    LaunchedEffect(transmissions, settings.autoPlayQueue) {
        if (transmissions.isNotEmpty()) {
            listState.animateScrollToItem(transmissions.lastIndex)
        }
        if (!initializedTxIds) {
            seenTxIds.value = transmissions.map { it.id }.toSet()
            initializedTxIds = true
            return@LaunchedEffect
        }
        val newlyArrived = transmissions.filter {
            it.id.isNotBlank() && it.id !in seenTxIds.value && it.senderId != currentUserId
        }
        seenTxIds.value = seenTxIds.value + transmissions.map { it.id }
        if (newlyArrived.isNotEmpty()) {
            if (newlyArrived.any { it.isUrgent } && settings.urgentAlertSound) {
                WalkieSoundBank.playUrgentAlert(context, enabled = true, haptics = settings.hapticsEnabled)
            }
            if (settings.autoPlayQueue) {
                newlyArrived.forEach { tx ->
                    if (tx.id !in autoPlayQueue && currentlyAutoPlayingId != tx.id) {
                        autoPlayQueue.add(tx.id)
                    }
                }
                if (currentlyAutoPlayingId == null && autoPlayQueue.isNotEmpty()) {
                    currentlyAutoPlayingId = autoPlayQueue.removeAt(0)
                }
            }
        }
    }

    // Sample REAL microphone amplitude every 120ms while recording
    LaunchedEffect(isRecording) {
        if (!isRecording) return@LaunchedEffect
        var subTicks = 0
        while (isRecording) {
            val amp = recorder.sampleNormalizedAmplitude() / 100f
            liveVuLevels.removeAt(0)
            liveVuLevels.add(amp.coerceIn(0.06f, 1f))
            delay(120L)
            subTicks += 1
            if (subTicks >= 8) {
                subTicks = 0
                elapsedSec += 1
            }
            if (elapsedSec >= VoiceNoteUtils.MAX_DURATION_SECONDS) {
                val (data, dur, peaks) = recorder.stopAndEncodeWithPeaks(32)
                WalkieSoundBank.playRogerBeep(context, settings.rogerBeepEnabled, settings.hapticsEnabled)
                isRecording = false
                isCancelingSlide = false
                val ch = activeChannel
                if (data.isNotBlank() && ch != null) {
                    if (broadcastModeArmed && isAdmin) {
                        pendingBroadcast = Triple(data, dur, peaks)
                    } else {
                        isSending = true
                        scope.launch {
                            repository.sendTransmission(
                                channelId = ch.id,
                                senderName = currentUserName,
                                senderIsAdmin = isAdmin,
                                senderWard = currentUserWard,
                                voiceNoteData = data,
                                durationSec = dur,
                                waveformPeaks = peaks,
                                caption = captionDraft,
                                isUrgent = isUrgentTx,
                                latitude = attachedLat,
                                longitude = attachedLng,
                                locationLabel = attachedLocLabel,
                                replyToId = replyTarget?.id.orEmpty(),
                                replyToSpeaker = replyTarget?.senderName.orEmpty()
                            ).onSuccess {
                                captionDraft = ""
                                replyTarget = null
                                isUrgentTx = false
                            }.onFailure { err ->
                                statusBannerError = err.localizedMessage
                            }
                            isSending = false
                        }
                    }
                }
            }
        }
    }

    val gpsPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            isFetchingGps = true
            scope.launch {
                when (val res = LocationHelper.fetchCurrentAddress(context, langCode)) {
                    is GpsFetchResult.Success -> {
                        attachedLat = res.latitude
                        attachedLng = res.longitude
                        attachedLocLabel = res.streetAddress
                        updateSettings(settings.copy(attachGpsLocation = true))
                    }
                    else -> statusBannerError = context.getString(R.string.wt_gps_unavailable)
                }
                isFetchingGps = false
            }
        } else {
            statusBannerError = context.getString(R.string.gps_status_denied)
        }
    }

    val fetchAndToggleGps: () -> Unit = {
        if (attachedLocLabel.isNotBlank() || attachedLat != 0.0) {
            attachedLat = 0.0
            attachedLng = 0.0
            attachedLocLabel = ""
            updateSettings(settings.copy(attachGpsLocation = false))
        } else if (LocationHelper.hasLocationPermission(context)) {
            isFetchingGps = true
            scope.launch {
                when (val res = LocationHelper.fetchCurrentAddress(context, langCode)) {
                    is GpsFetchResult.Success -> {
                        attachedLat = res.latitude
                        attachedLng = res.longitude
                        attachedLocLabel = res.streetAddress
                        updateSettings(settings.copy(attachGpsLocation = true))
                    }
                    else -> statusBannerError = context.getString(R.string.wt_gps_unavailable)
                }
                isFetchingGps = false
            }
        } else {
            gpsPermLauncher.launch(LocationHelper.LOCATION_PERMISSIONS)
        }
    }

    LaunchedEffect(activeChannel?.id, settings.attachGpsLocation) {
        if (settings.attachGpsLocation && attachedLat == 0.0 && LocationHelper.hasLocationPermission(context)) {
            isFetchingGps = true
            when (val res = LocationHelper.fetchCurrentAddress(context, langCode)) {
                is GpsFetchResult.Success -> {
                    attachedLat = res.latitude
                    attachedLng = res.longitude
                    attachedLocLabel = res.streetAddress
                }
                else -> Unit
            }
            isFetchingGps = false
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            statusBannerError = context.getString(R.string.voice_mic_denied)
        }
    }

    val finishAndSendTransmission: (Boolean) -> Unit = { canceled ->
        val ch = activeChannel
        if (canceled) {
            recorder.release()
            WalkieSoundBank.playChannelClick(context, settings.rogerBeepEnabled, settings.hapticsEnabled)
            if (ch != null) {
                scope.launch { repository.releaseFloor(ch.id, forceAdmin = false) }
            }
        } else {
            val (data, dur, peaks) = recorder.stopAndEncodeWithPeaks(32)
            WalkieSoundBank.playRogerBeep(context, settings.rogerBeepEnabled, settings.hapticsEnabled)
            if (data.isBlank()) {
                statusBannerError = context.getString(R.string.wt_hold_longer_hint)
                if (ch != null) scope.launch { repository.releaseFloor(ch.id, forceAdmin = false) }
            } else if (broadcastModeArmed && isAdmin) {
                pendingBroadcast = Triple(data, dur, peaks)
                if (ch != null) scope.launch { repository.releaseFloor(ch.id, forceAdmin = false) }
            } else if (ch != null) {
                isSending = true
                scope.launch {
                    repository.sendTransmission(
                        channelId = ch.id,
                        senderName = currentUserName,
                        senderIsAdmin = isAdmin,
                        senderWard = currentUserWard,
                        voiceNoteData = data,
                        durationSec = dur,
                        waveformPeaks = peaks,
                        caption = captionDraft,
                        isUrgent = isUrgentTx,
                        latitude = attachedLat,
                        longitude = attachedLng,
                        locationLabel = attachedLocLabel,
                        replyToId = replyTarget?.id.orEmpty(),
                        replyToSpeaker = replyTarget?.senderName.orEmpty()
                    ).onSuccess {
                        captionDraft = ""
                        replyTarget = null
                        isUrgentTx = false
                    }.onFailure { err ->
                        statusBannerError = err.localizedMessage
                    }
                    isSending = false
                }
            }
        }
        isRecording = false
        isCancelingSlide = false
        liveVuLevels.indices.forEach { liveVuLevels[it] = 0.08f }
    }

    val startTransmission: () -> Unit = {
        val ch = activeChannel
        if (ch != null) {
            val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            if (!hasMic) {
                micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
            } else if (!canTransmit) {
                statusBannerError = if (otherSpeakerName.isNotBlank()) {
                    context.getString(R.string.wt_channel_busy_toast, otherSpeakerName)
                } else {
                    context.getString(R.string.chat_thread_locked_banner)
                }
            } else {
                statusBannerError = null
                elapsedSec = 0
                isCancelingSlide = false
                scope.launch {
                    val floorRes = repository.acquireFloor(ch.id, currentUserName, isAdmin)
                    if (floorRes.isFailure) {
                        statusBannerError = floorRes.exceptionOrNull()?.localizedMessage
                            ?: context.getString(R.string.wt_floor_denied)
                        return@launch
                    }
                    if (recorder.startRecording()) {
                        WalkieSoundBank.playTxStart(context, settings.rogerBeepEnabled, settings.hapticsEnabled)
                        isRecording = true
                    } else {
                        repository.releaseFloor(ch.id, forceAdmin = false)
                        statusBannerError = context.getString(R.string.wt_record_failed)
                    }
                }
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // 1. Tactical Radio Status Header Deck
        WalkieRadioStatusDeck(
            activeChannel = activeChannel,
            isRecording = isRecording,
            otherSpeakerName = otherSpeakerName,
            onlineCount = onlineListeners.size,
            isAdmin = isAdmin,
            isSpeakingLive = isSpeakingLive,
            onOpenListeners = { showListenersSheet = true },
            onOpenSettings = { showSettingsSheet = true },
            onToggleLock = {
                activeChannel?.let { ch ->
                    scope.launch { repository.setChannelLocked(ch.id, !ch.locked) }
                }
            },
            onForceReleaseFloor = {
                activeChannel?.let { ch ->
                    scope.launch { repository.releaseFloor(ch.id, forceAdmin = true) }
                }
            },
            onDeleteChannel = {
                activeChannel?.let { ch ->
                    scope.launch { repository.deleteChannel(ch.id) }
                }
            }
        )

        // 2. Dynamic Firestore Channel Strip (+ New Channel)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            channels.forEach { ch ->
                val selected = ch.id == activeChannel?.id
                val busy = ch.hasActiveSpeaker(System.currentTimeMillis())
                FilterChip(
                    selected = selected,
                    onClick = {
                        if (!isRecording && selectedChannelId != ch.id) {
                            selectedChannelId = ch.id
                            broadcastModeArmed = false
                            WalkieSoundBank.playChannelClick(context, settings.rogerBeepEnabled, settings.hapticsEnabled)
                        }
                    },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(
                                    color = when {
                                        ch.isEmergency -> Color(0xFFEF4444)
                                        busy -> Color(0xFFF59E0B)
                                        selected -> Color(0xFF16A34A)
                                        else -> MaterialTheme.colorScheme.outline
                                    },
                                    shape = CircleShape
                                )
                        )
                    },
                    label = {
                        Text(
                            text = if (ch.channelCode.isNotBlank()) "${ch.channelCode} · ${ch.name}" else ch.name,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = if (ch.isEmergency) {
                        FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer
                        )
                    } else FilterChipDefaults.filterChipColors(),
                    modifier = Modifier.testTag("wt_channel_chip_${ch.id}")
                )
            }
            OutlinedButton(
                onClick = { showCreateChannel = true },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier
                    .heightIn(min = 38.dp)
                    .longPressHelp(lStr(R.string.wt_create_channel_title))
                    .testTag("wt_add_channel_btn")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = lStr(R.string.wt_new_channel_short),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }

        // Error / status strip
        AnimatedVisibility(visible = !statusBannerError.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 2.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                    Text(
                        text = statusBannerError.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { statusBannerError = null }) {
                        Icon(Icons.Rounded.Close, contentDescription = lStr(R.string.action_cancel), modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // 3. Channel Feed / Empty State
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (activeChannel == null) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Radio,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    Text(
                        text = lStr(R.string.wt_no_channels_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = lStr(R.string.wt_no_channels_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = { showCreateChannel = true },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("wt_empty_create_channel_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(lStr(R.string.wt_create_first_channel_btn))
                    }
                }
            } else if (transmissions.isEmpty()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Hearing,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f),
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = lStr(R.string.wt_channel_empty_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = lStr(R.string.wt_channel_empty_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(transmissions, key = { it.id.ifBlank { "${it.senderId}_${it.createdAt}" } }) { tx ->
                        val autoTrigger = (tx.id == currentlyAutoPlayingId) || (tx.id == manualReplayTxId)
                        WalkieTransmissionCard(
                            tx = tx,
                            isMine = tx.senderId == currentUserId,
                            canDelete = isAdmin || tx.senderId == currentUserId,
                            playbackSpeed = settings.playbackSpeed,
                            speakerphone = settings.speakerphoneEnabled,
                            autoPlayTrigger = autoTrigger,
                            playCueEnabled = settings.rogerBeepEnabled,
                            onAutoPlayConsumed = {
                                if (manualReplayTxId == tx.id) manualReplayTxId = null
                            },
                            onPlaybackFinished = {
                                if (currentlyAutoPlayingId == tx.id) {
                                    currentlyAutoPlayingId = if (autoPlayQueue.isNotEmpty()) {
                                        autoPlayQueue.removeAt(0)
                                    } else {
                                        null
                                    }
                                }
                            },
                            onReply = {
                                replyTarget = tx
                                showCaptionInput = true
                            },
                            onOpenMap = {
                                LocationHelper.openInGoogleMaps(
                                    context = context,
                                    latitude = tx.latitude,
                                    longitude = tx.longitude,
                                    queryAddress = tx.locationLabel
                                )
                            },
                            onDelete = {
                                scope.launch {
                                    repository.deleteTransmission(activeChannel.id, tx.id)
                                }
                            }
                        )
                    }
                }
            }
        }

        // 4. Tactile Walkie-Talkie PTT Transceiver Deck
        if (activeChannel != null) {
            WalkieTransceiverDeck(
                isRecording = isRecording,
                isCancelingSlide = isCancelingSlide,
                isSending = isSending,
                elapsedSec = elapsedSec,
                liveVuLevels = liveVuLevels,
                canTransmit = canTransmit,
                isMutedUser = isMutedUser,
                channelLockedForMe = channelLockedForMe,
                otherSpeakerName = otherSpeakerName,
                settings = settings,
                isAdmin = isAdmin,
                channelCount = channels.size,
                broadcastModeArmed = broadcastModeArmed,
                isUrgentTx = isUrgentTx,
                attachedLocLabel = attachedLocLabel,
                attachedHasCoords = attachedLat != 0.0 || attachedLng != 0.0,
                isFetchingGps = isFetchingGps,
                captionDraft = captionDraft,
                showCaptionInput = showCaptionInput,
                replyTarget = replyTarget,
                hasIncomingToReplay = transmissions.any { it.senderId != currentUserId },
                onToggleSpeaker = {
                    val next = !settings.speakerphoneEnabled
                    updateSettings(settings.copy(speakerphoneEnabled = next))
                    audioRouter.applyRouting(next)
                },
                onToggleUrgent = { isUrgentTx = !isUrgentTx },
                onToggleGps = fetchAndToggleGps,
                onCycleSpeed = {
                    val speeds = listOf(1.0f, 1.25f, 1.5f, 2.0f)
                    val curIdx = speeds.indexOf(settings.playbackSpeed).takeIf { it >= 0 } ?: 0
                    val nextSpeed = speeds[(curIdx + 1) % speeds.size]
                    updateSettings(settings.copy(playbackSpeed = nextSpeed))
                },
                onToggleLatchMode = {
                    updateSettings(settings.copy(latchModeEnabled = !settings.latchModeEnabled))
                },
                onToggleBroadcastMode = {
                    broadcastModeArmed = !broadcastModeArmed
                    if (broadcastModeArmed) isUrgentTx = true
                },
                onReplayLast = {
                    val lastIncoming = transmissions.lastOrNull { it.senderId != currentUserId }
                        ?: transmissions.lastOrNull()
                    if (lastIncoming != null) {
                        manualReplayTxId = lastIncoming.id
                    } else {
                        Toast.makeText(context, context.getString(R.string.wt_channel_empty_title), Toast.LENGTH_SHORT).show()
                    }
                },
                onCaptionChange = { if (it.length <= 200) captionDraft = it },
                onToggleCaptionInput = { showCaptionInput = !showCaptionInput },
                onClearReply = { replyTarget = null },
                onStartTx = startTransmission,
                onFinishTx = finishAndSendTransmission,
                onCancelSlideChange = { isCancelingSlide = it }
            )
        }
    }

    if (showCreateChannel) {
        CreateWalkieChannelDialog(
            isAdmin = isAdmin,
            defaultZoneId = currentZoneId,
            existingCount = channels.size,
            onDismiss = { showCreateChannel = false },
            onCreate = { name, desc, zoneId, code, isOfficial, isEmergency ->
                scope.launch {
                    repository.createChannel(
                        name = name,
                        description = desc,
                        zoneId = zoneId,
                        channelCode = code,
                        isOfficial = isOfficial,
                        isEmergency = isEmergency,
                        creatorName = currentUserName
                    ).onSuccess { created ->
                        selectedChannelId = created.id
                        showCreateChannel = false
                    }.onFailure { err ->
                        statusBannerError = err.localizedMessage
                    }
                }
            }
        )
    }

    if (showSettingsSheet) {
        WalkieSettingsSheet(
            settings = settings,
            onUpdate = updateSettings,
            onDismiss = { showSettingsSheet = false }
        )
    }

    if (showListenersSheet && activeChannel != null) {
        WalkieListenersSheet(
            channelName = activeChannel.name,
            onlineListeners = onlineListeners,
            onDismiss = { showListenersSheet = false }
        )
    }

    pendingBroadcast?.let { (data, dur, peaks) ->
        WalkieBroadcastConfirmDialog(
            channelCount = channels.size,
            durationSec = dur,
            caption = captionDraft,
            isUrgent = isUrgentTx,
            onDismiss = { pendingBroadcast = null },
            onConfirm = {
                pendingBroadcast = null
                broadcastModeArmed = false
                isSending = true
                scope.launch {
                    repository.broadcastToAllChannels(
                        channels = channels,
                        senderName = currentUserName,
                        senderWard = currentUserWard,
                        voiceNoteData = data,
                        durationSec = dur,
                        waveformPeaks = peaks,
                        caption = captionDraft,
                        isUrgent = isUrgentTx
                    ).onSuccess { count ->
                        Toast.makeText(
                            context,
                            context.getString(R.string.wt_broadcast_sent_toast, count),
                            Toast.LENGTH_SHORT
                        ).show()
                        captionDraft = ""
                        isUrgentTx = false
                    }.onFailure { err ->
                        statusBannerError = err.localizedMessage
                    }
                    isSending = false
                }
            }
        )
    }
}

@Composable
private fun WalkieRadioStatusDeck(
    activeChannel: WalkieChannel?,
    isRecording: Boolean,
    otherSpeakerName: String,
    onlineCount: Int,
    isAdmin: Boolean,
    isSpeakingLive: Boolean,
    onOpenListeners: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleLock: () -> Unit,
    onForceReleaseFloor: () -> Unit,
    onDeleteChannel: () -> Unit
) {
    val ledTransition = rememberInfiniteTransition(label = "wt_led")
    val ledAlpha by ledTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "wt_led_alpha"
    )

    val ledColor = when {
        isRecording -> Color(0xFFEF4444)
        otherSpeakerName.isNotBlank() -> Color(0xFFF59E0B)
        activeChannel?.locked == true -> Color(0xFF94A3B8)
        activeChannel?.isEmergency == true -> Color(0xFFDC2626)
        else -> Color(0xFF22C55E)
    }

    val statusLabel = when {
        isRecording -> lStr(R.string.wt_state_transmitting)
        otherSpeakerName.isNotBlank() -> lStr(R.string.wt_state_busy, otherSpeakerName)
        activeChannel?.locked == true -> lStr(R.string.wt_state_locked)
        activeChannel == null -> lStr(R.string.wt_state_no_channel)
        else -> lStr(R.string.wt_state_ready)
    }

    Surface(
        color = Color(0xFF0F172A),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF0F3D3E))
                    )
                )
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(
                            color = ledColor.copy(alpha = if (isRecording || otherSpeakerName.isNotBlank()) ledAlpha else 1f),
                            shape = CircleShape
                        )
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeChannel?.let {
                            if (it.channelCode.isNotBlank()) "${it.channelCode} · ${it.name}" else it.name
                        } ?: lStr(R.string.wt_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = ledColor,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (activeChannel != null) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onOpenListeners)
                            .longPressHelp(lStr(R.string.wt_help_listeners))
                            .testTag("wt_listeners_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Group, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Text(
                                text = "$onlineCount",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (isAdmin && activeChannel != null) {
                    if (isSpeakingLive) {
                        IconButton(onClick = onForceReleaseFloor) {
                            Icon(Icons.Rounded.Stop, contentDescription = lStr(R.string.wt_admin_force_stop), tint = Color(0xFFF59E0B), modifier = Modifier.size(18.dp))
                        }
                    }
                    IconButton(onClick = onToggleLock) {
                        Icon(
                            imageVector = if (activeChannel.locked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                            contentDescription = lStr(if (activeChannel.locked) R.string.admin_chat_unlock_btn else R.string.admin_chat_lock_btn),
                            tint = if (activeChannel.locked) Color(0xFF4ADE80) else Color(0xFFF87171),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDeleteChannel) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = lStr(R.string.action_delete), tint = Color(0xFFF87171), modifier = Modifier.size(18.dp))
                    }
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("wt_settings_button")
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = lStr(R.string.wt_settings_title), tint = Color.White, modifier = Modifier.size(19.dp))
                }
            }
        }
    }
}

@Composable
private fun WalkieTransmissionCard(
    tx: WalkieTransmission,
    isMine: Boolean,
    canDelete: Boolean,
    playbackSpeed: Float,
    speakerphone: Boolean,
    autoPlayTrigger: Boolean,
    playCueEnabled: Boolean,
    onAutoPlayConsumed: () -> Unit,
    onPlaybackFinished: () -> Unit,
    onReply: () -> Unit,
    onOpenMap: () -> Unit,
    onDelete: () -> Unit
) {
    val timeText = remember(tx.createdAt) {
        tx.createdAt?.toDate()?.let {
            SimpleDateFormat("hh:mm a", Locale.US).format(it)
        }.orEmpty()
    }

    val containerColor = when {
        tx.isUrgent -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
        tx.senderIsAdmin -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
        isMine -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
        else -> MaterialTheme.colorScheme.surface
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = when {
            tx.isUrgent -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.error)
            else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = tx.senderName.ifBlank { lStr(R.string.wt_role_citizen) },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (tx.senderIsAdmin) {
                    Icon(Icons.Rounded.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(14.dp))
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)) {
                        Text(
                            text = lStr(R.string.wt_role_admin),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
                if (tx.isUrgent) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.error) {
                        Text(
                            text = lStr(R.string.wt_urgent_badge),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                if (timeText.isNotBlank()) {
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (tx.replyToSpeaker.isNotBlank()) {
                Text(
                    text = lStr(R.string.wt_replying_to, tx.replyToSpeaker),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            WalkieWaveformPlayer(
                voiceNoteData = tx.voiceNoteData,
                durationSec = tx.voiceNoteDurationSec.toInt().coerceAtLeast(1),
                waveformPeaks = tx.waveformPeaks,
                playbackSpeed = playbackSpeed,
                speakerphone = speakerphone,
                isUrgent = tx.isUrgent,
                autoPlayTrigger = autoPlayTrigger,
                playCueEnabled = playCueEnabled,
                onAutoPlayConsumed = onAutoPlayConsumed,
                onPlaybackFinished = onPlaybackFinished
            )

            if (tx.caption.isNotBlank()) {
                Text(
                    text = tx.caption,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (tx.hasLocation() || tx.locationLabel.isNotBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        modifier = Modifier.clickable(onClick = onOpenMap)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                            Text(
                                text = tx.locationLabel.ifBlank { LocationHelper.formatCoords(tx.latitude, tx.longitude) },
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else if (tx.senderWard.isNotBlank()) {
                    Text(
                        text = tx.senderWard,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = onReply) {
                    Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = lStr(R.string.chat_action_reply), modifier = Modifier.size(18.dp))
                }
                if (canDelete) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = lStr(R.string.chat_action_delete),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WalkieTransceiverDeck(
    isRecording: Boolean,
    isCancelingSlide: Boolean,
    isSending: Boolean,
    elapsedSec: Int,
    liveVuLevels: List<Float>,
    canTransmit: Boolean,
    isMutedUser: Boolean,
    channelLockedForMe: Boolean,
    otherSpeakerName: String,
    settings: com.example.model.WalkieSettings,
    isAdmin: Boolean,
    channelCount: Int,
    broadcastModeArmed: Boolean,
    isUrgentTx: Boolean,
    attachedLocLabel: String,
    attachedHasCoords: Boolean,
    isFetchingGps: Boolean,
    captionDraft: String,
    showCaptionInput: Boolean,
    replyTarget: WalkieTransmission?,
    hasIncomingToReplay: Boolean,
    onToggleSpeaker: () -> Unit,
    onToggleUrgent: () -> Unit,
    onToggleGps: () -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleLatchMode: () -> Unit,
    onToggleBroadcastMode: () -> Unit,
    onReplayLast: () -> Unit,
    onCaptionChange: (String) -> Unit,
    onToggleCaptionInput: () -> Unit,
    onClearReply: () -> Unit,
    onStartTx: () -> Unit,
    onFinishTx: (Boolean) -> Unit,
    onCancelSlideChange: (Boolean) -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "wt_deck_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "wt_ptt_scale"
    )

    Surface(
        tonalElevation = 6.dp,
        shadowElevation = 6.dp,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (replyTarget != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = lStr(R.string.wt_replying_to, replyTarget.senderName),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onClearReply) {
                            Icon(Icons.Rounded.Close, contentDescription = lStr(R.string.action_cancel), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            AnimatedVisibility(visible = showCaptionInput) {
                OutlinedTextField(
                    value = captionDraft,
                    onValueChange = onCaptionChange,
                    placeholder = { Text(lStr(R.string.wt_caption_hint), style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Real-time Microphone VU Meter & Waveform (powered by MediaRecorder.maxAmplitude)
            if (isRecording) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isCancelingSlide) {
                            lStr(R.string.wt_release_to_cancel)
                        } else {
                            "${lStr(R.string.wt_state_transmitting)} · ${VoiceNoteUtils.formatDuration(elapsedSec)} / ${VoiceNoteUtils.formatDuration(VoiceNoteUtils.MAX_DURATION_SECONDS)}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isCancelingSlide) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                    )
                    if (!settings.latchModeEnabled && !isCancelingSlide) {
                        Text(
                            text = lStr(R.string.wt_slide_cancel_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                ) {
                    liveVuLevels.forEach { level ->
                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .height((34f * level).dp.coerceAtLeast(4.dp))
                                .clip(CircleShape)
                                .background(
                                    if (isCancelingSlide) MaterialTheme.colorScheme.outline
                                    else MaterialTheme.colorScheme.error
                                )
                        )
                    }
                }
            }

            // Quick Practical Toggle Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DeckTogglePill(
                    icon = if (settings.speakerphoneEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.HeadsetMic,
                    label = lStr(if (settings.speakerphoneEnabled) R.string.wt_speaker_on else R.string.wt_earpiece_on),
                    active = settings.speakerphoneEnabled,
                    activeColor = MaterialTheme.colorScheme.secondary,
                    onClick = onToggleSpeaker
                )
                DeckTogglePill(
                    icon = Icons.Rounded.TouchApp,
                    label = lStr(if (settings.latchModeEnabled) R.string.wt_latch_on else R.string.wt_hold_mode),
                    active = settings.latchModeEnabled,
                    activeColor = MaterialTheme.colorScheme.primary,
                    onClick = onToggleLatchMode
                )
                DeckTogglePill(
                    icon = Icons.Rounded.PriorityHigh,
                    label = lStr(R.string.wt_urgent_short),
                    active = isUrgentTx,
                    activeColor = MaterialTheme.colorScheme.error,
                    onClick = onToggleUrgent
                )
                DeckTogglePill(
                    icon = if (attachedHasCoords) Icons.Rounded.GpsFixed else Icons.Rounded.MyLocation,
                    label = when {
                        isFetchingGps -> lStr(R.string.wt_gps_finding)
                        attachedLocLabel.isNotBlank() -> attachedLocLabel.take(14)
                        else -> lStr(R.string.wt_attach_gps)
                    },
                    active = attachedHasCoords,
                    activeColor = Color(0xFF0F766E),
                    onClick = onToggleGps
                )
                DeckTogglePill(
                    icon = Icons.Rounded.Replay,
                    label = lStr(R.string.wt_replay_last),
                    active = hasIncomingToReplay,
                    activeColor = MaterialTheme.colorScheme.primary,
                    onClick = onReplayLast
                )
                DeckTogglePill(
                    icon = Icons.Rounded.Mic,
                    label = if (settings.playbackSpeed == 1.0f) "1x" else "${settings.playbackSpeed}x",
                    active = settings.playbackSpeed > 1.0f,
                    activeColor = MaterialTheme.colorScheme.secondary,
                    onClick = onCycleSpeed
                )
                DeckTogglePill(
                    icon = Icons.AutoMirrored.Rounded.Reply,
                    label = lStr(R.string.wt_note_short),
                    active = showCaptionInput || captionDraft.isNotBlank(),
                    activeColor = MaterialTheme.colorScheme.primary,
                    onClick = onToggleCaptionInput
                )
                if (isAdmin && channelCount > 1) {
                    DeckTogglePill(
                        icon = Icons.Rounded.Campaign,
                        label = lStr(R.string.wt_broadcast_all_btn, channelCount),
                        active = broadcastModeArmed,
                        activeColor = MaterialTheme.colorScheme.error,
                        onClick = onToggleBroadcastMode
                    )
                }
            }

            // Big Central Tactile PTT Button
            val pttBg = when {
                !canTransmit -> MaterialTheme.colorScheme.surfaceVariant
                isCancelingSlide -> MaterialTheme.colorScheme.outline
                isRecording -> MaterialTheme.colorScheme.error
                broadcastModeArmed -> Color(0xFFB91C1C)
                isUrgentTx -> Color(0xFFDC2626)
                else -> MaterialTheme.colorScheme.secondary
            }

            val pttLabel = when {
                isSending -> lStr(R.string.wt_sending)
                isMutedUser -> lStr(R.string.chat_muted_banner)
                channelLockedForMe -> lStr(R.string.wt_state_locked)
                otherSpeakerName.isNotBlank() && !isAdmin -> lStr(R.string.wt_state_busy, otherSpeakerName)
                isRecording && isCancelingSlide -> lStr(R.string.wt_release_to_cancel)
                isRecording && settings.latchModeEnabled -> lStr(R.string.wt_tap_to_send)
                isRecording -> lStr(R.string.wt_release_to_send)
                broadcastModeArmed -> lStr(R.string.wt_hold_to_broadcast)
                settings.latchModeEnabled -> lStr(R.string.wt_tap_to_talk)
                else -> lStr(R.string.wt_hold_to_talk)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (isRecording && settings.latchModeEnabled) {
                    OutlinedButton(
                        onClick = { onFinishTx(true) },
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(lStr(R.string.action_cancel))
                    }
                }

                val basePttModifier = Modifier
                    .fillMaxWidth(if (isRecording && settings.latchModeEnabled) 0.72f else 0.92f)
                    .heightIn(min = 58.dp)
                    .scale(if (isRecording && !isCancelingSlide) pulseScale else 1f)
                    .testTag("wt_main_ptt_button")

                val gestureModifier = if (settings.latchModeEnabled) {
                    basePttModifier.clickable(enabled = canTransmit && !isSending) {
                        if (isRecording) onFinishTx(false) else onStartTx()
                    }
                } else {
                    basePttModifier.pointerInput(canTransmit, isSending) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            if (!canTransmit || isSending) {
                                waitForUpOrCancellation()
                                return@awaitEachGesture
                            }
                            onStartTx()
                            val startX = down.position.x
                            var canceled = false
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change == null || !change.pressed) break
                                canceled = (startX - change.position.x) > 130f
                                onCancelSlideChange(canceled)
                            }
                            onFinishTx(canceled)
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = pttBg,
                    shadowElevation = if (isRecording) 8.dp else 4.dp,
                    modifier = gestureModifier
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                    ) {
                        when {
                            isSending -> CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(22.dp)
                            )
                            !canTransmit -> Icon(
                                imageVector = Icons.Rounded.MicOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(24.dp)
                            )
                            else -> Icon(
                                imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = pttLabel,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = pttLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (canTransmit) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeckTogglePill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = if (active) activeColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = if (active) BorderStroke(1.dp, activeColor.copy(alpha = 0.5f)) else null,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = if (active) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
