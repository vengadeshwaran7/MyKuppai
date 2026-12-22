package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.R
import com.example.calls.ActiveCallUiState
import com.example.calls.CallPhase
import com.example.calls.WebRtcCallManager
import com.example.model.CallRoom
import com.example.model.CallType
import com.example.ui.i18n.lStr
import org.webrtc.RendererCommon
import org.webrtc.SurfaceViewRenderer

@Composable
fun rememberCallPermissionLauncher(
    onReady: (CallType) -> Unit,
    onDenied: () -> Unit
): (CallType) -> Unit {
    val context = LocalContext.current
    var pendingType by remember { mutableStateOf<CallType?>(null) }
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val type = pendingType ?: return@rememberLauncherForActivityResult
        pendingType = null
        val micOk = result[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        val camOk = type == CallType.VOICE ||
            result[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (micOk && camOk) {
            onReady(type)
        } else {
            onDenied()
        }
    }
    return { callType ->
        val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        val camGranted = callType == CallType.VOICE ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (micGranted && camGranted) {
            onReady(callType)
        } else {
            pendingType = callType
            val req = if (callType == CallType.VIDEO) {
                arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
            } else {
                arrayOf(Manifest.permission.RECORD_AUDIO)
            }
            launcher.launch(req)
        }
    }
}

@Composable
fun IncomingCallBanner(
    room: CallRoom,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isVideo = CallType.fromRaw(room.callType) == CallType.VIDEO
    Surface(
        color = Color(0xFF0E2A22),
        border = BorderStroke(1.5.dp, Color(0xFF2E9E75)),
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("incoming_call_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xFF1E8460),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isVideo) Icons.Rounded.Videocam else Icons.Rounded.Call,
                        contentDescription = null,
                        tint = Color.White
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = room.callerName.ifBlank { lStr(R.string.call_unknown_caller) },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = lStr(if (isVideo) R.string.call_incoming_video else R.string.call_incoming_voice),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF8BE2BF)
                )
            }
            IconButton(
                onClick = onDecline,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFC62828))
                    .testTag("incoming_call_decline")
            ) {
                Icon(Icons.Rounded.CallEnd, contentDescription = lStr(R.string.call_decline), tint = Color.White)
            }
            IconButton(
                onClick = onAccept,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF2E7D32))
                    .testTag("incoming_call_accept")
            ) {
                Icon(
                    imageVector = if (isVideo) Icons.Rounded.Videocam else Icons.Rounded.Call,
                    contentDescription = lStr(R.string.call_answer),
                    tint = Color.White
                )
            }
        }
    }
}

@Composable
fun ActiveCallDialog(
    state: ActiveCallUiState,
    callManager: WebRtcCallManager,
    onEndCall: () -> Unit
) {
    if (state.phase == CallPhase.IDLE || state.phase == CallPhase.INCOMING_RINGING) return

    val isVideo = state.callType == CallType.VIDEO
    val mins = state.elapsedSeconds / 60
    val secs = state.elapsedSeconds % 60
    val timerText = String.format("%02d:%02d", mins, secs)

    val phaseLabel = when (state.phase) {
        CallPhase.OUTGOING_RINGING -> lStr(R.string.call_status_ringing)
        CallPhase.CONNECTING -> lStr(R.string.call_status_connecting)
        CallPhase.CONNECTED -> timerText
        CallPhase.ERROR -> state.statusNote.ifBlank { lStr(R.string.call_status_failed) }
        else -> lStr(R.string.call_status_ended)
    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0A241D), Color(0xFF0E1715), Color(0xFF081411))
                    )
                )
                .testTag("active_call_screen")
        ) {
            if (isVideo) {
                AndroidView(
                    factory = { ctx ->
                        SurfaceViewRenderer(ctx).apply {
                            init(callManager.eglBase.eglBaseContext, null)
                            setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
                            setEnableHardwareScaler(true)
                            setZOrderMediaOverlay(false)
                            callManager.attachRemoteRenderer(this)
                        }
                    },
                    update = { view ->
                        callManager.attachRemoteRenderer(view)
                    },
                    onRelease = { view ->
                        callManager.attachRemoteRenderer(null)
                        runCatching { view.release() }
                    },
                    modifier = Modifier.fillMaxSize()
                )
                // PiP local preview
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.55f)),
                    color = Color.Black,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 56.dp, end = 16.dp)
                        .size(width = 108.dp, height = 148.dp)
                ) {
                    AndroidView(
                        factory = { ctx ->
                            SurfaceViewRenderer(ctx).apply {
                                init(callManager.eglBase.eglBaseContext, null)
                                setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
                                setMirror(true)
                                setZOrderMediaOverlay(true)
                                callManager.attachLocalRenderer(this)
                            }
                        },
                        update = { view ->
                            callManager.attachLocalRenderer(view)
                        },
                        onRelease = { view ->
                            callManager.attachLocalRenderer(null)
                            runCatching { view.release() }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Header peer info
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(if (isVideo) Alignment.TopStart else Alignment.Center)
                    .padding(horizontal = 24.dp, vertical = if (isVideo) 56.dp else 0.dp)
            ) {
                if (!isVideo) {
                    val pulse = rememberInfiniteTransition(label = "callPulse")
                    val scale by pulse.animateFloat(
                        initialValue = 1f,
                        targetValue = 1.12f,
                        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
                        label = "scale"
                    )
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF1D6E52).copy(alpha = 0.35f),
                        modifier = Modifier
                            .size(120.dp)
                            .scale(if (state.phase == CallPhase.OUTGOING_RINGING || state.phase == CallPhase.CONNECTING) scale else 1f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF1E8460),
                                modifier = Modifier.size(88.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(48.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }
                Text(
                    text = state.peerName.ifBlank { lStr(R.string.call_unknown_caller) },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = phaseLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFF9DE8C9)
                )
                if (state.phase == CallPhase.ERROR) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onEndCall,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828))
                    ) {
                        Text(lStr(R.string.call_close_btn))
                    }
                }
            }

            // Bottom control bar (48.dp+ touch targets, well spaced)
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = Color.Black.copy(alpha = 0.65f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 32.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CallControlIcon(
                        active = state.isMuted,
                        icon = if (state.isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                        label = lStr(R.string.call_mute),
                        activeColor = Color(0xFFD32F2F),
                        onClick = { callManager.toggleMute() },
                        testTag = "call_mute_btn"
                    )
                    CallControlIcon(
                        active = state.isSpeakerOn,
                        icon = if (state.isSpeakerOn) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                        label = lStr(R.string.call_speaker),
                        activeColor = Color(0xFF1E8460),
                        onClick = { callManager.toggleSpeaker() },
                        testTag = "call_speaker_btn"
                    )
                    if (isVideo) {
                        CallControlIcon(
                            active = !state.isVideoEnabled,
                            icon = if (state.isVideoEnabled) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                            label = lStr(R.string.call_video_toggle),
                            activeColor = Color(0xFFD32F2F),
                            onClick = { callManager.toggleVideo() },
                            testTag = "call_video_toggle_btn"
                        )
                        CallControlIcon(
                            active = false,
                            icon = Icons.Rounded.Cameraswitch,
                            label = lStr(R.string.call_flip_camera),
                            activeColor = Color(0xFF1E8460),
                            onClick = { callManager.switchCamera() },
                            testTag = "call_flip_cam_btn"
                        )
                    }
                    IconButton(
                        onClick = onEndCall,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFC62828))
                            .testTag("call_end_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CallEnd,
                            contentDescription = lStr(R.string.call_end),
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CallControlIcon(
    active: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    activeColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (active) activeColor else Color.White.copy(alpha = 0.16f))
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(22.dp)
        )
    }
}
