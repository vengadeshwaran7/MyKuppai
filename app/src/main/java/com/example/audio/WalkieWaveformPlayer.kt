package com.example.audio

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.i18n.lStr
import java.io.File
import kotlinx.coroutines.delay

@Composable
fun WalkieWaveformPlayer(
    voiceNoteData: String,
    durationSec: Int,
    waveformPeaks: List<Long>,
    playbackSpeed: Float,
    speakerphone: Boolean,
    isUrgent: Boolean = false,
    autoPlayTrigger: Boolean = false,
    playCueEnabled: Boolean = true,
    onAutoPlayConsumed: (() -> Unit)? = null,
    onPlaybackStarted: (() -> Unit)? = null,
    onPlaybackFinished: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val router = remember(context) { WalkieAudioRouter(context) }
    var isPlaying by remember(voiceNoteData) { mutableStateOf(false) }
    var progress by remember(voiceNoteData) { mutableFloatStateOf(0f) }
    var currentPosMs by remember(voiceNoteData) { mutableIntStateOf(0) }
    var totalDurMs by remember(voiceNoteData) { mutableIntStateOf((durationSec.coerceAtLeast(1)) * 1000) }
    var player by remember(voiceNoteData) { mutableStateOf<MediaPlayer?>(null) }

    // Use real captured microphone peaks from Firestore; if an older clip has none, render uniform flat level bars (no fake random waves)
    val bars = remember(waveformPeaks) {
        if (waveformPeaks.isNotEmpty()) {
            waveformPeaks.map { (it.toFloat() / 100f).coerceIn(0.12f, 1f) }
        } else {
            List(24) { 0.36f }
        }
    }

    val cachedFile = remember(voiceNoteData) {
        val bytes = VoiceNoteUtils.decodeAudioBytes(voiceNoteData)
        if (bytes != null && bytes.isNotEmpty()) {
            val file = File(context.cacheDir, "wt_play_${voiceNoteData.hashCode()}.m4a")
            runCatching {
                if (!file.exists() || file.length() != bytes.size.toLong()) {
                    file.writeBytes(bytes)
                }
            }
            file
        } else {
            null
        }
    }

    val applySpeedToPlayer: (MediaPlayer, Float) -> Unit = { mp, speed ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                mp.playbackParams = PlaybackParams().setSpeed(speed.coerceIn(0.75f, 2.0f))
            }
        }
    }

    val togglePlayback: () -> Unit = {
        val file = cachedFile
        val active = player
        if (file != null) {
            if (isPlaying && active != null) {
                runCatching { active.pause() }
                isPlaying = false
                router.abandonFocus()
            } else if (active != null) {
                router.requestTransientFocus()
                router.applyRouting(speakerphone)
                applySpeedToPlayer(active, playbackSpeed)
                runCatching { active.start() }
                isPlaying = true
                onPlaybackStarted?.invoke()
            } else {
                val mp = MediaPlayer()
                runCatching {
                    val attrs = AudioAttributes.Builder()
                        .setUsage(
                            if (speakerphone) AudioAttributes.USAGE_MEDIA
                            else AudioAttributes.USAGE_VOICE_COMMUNICATION
                        )
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                    mp.setAudioAttributes(attrs)
                    mp.setDataSource(file.absolutePath)
                    mp.prepare()
                    totalDurMs = mp.duration.takeIf { it > 0 } ?: (durationSec.coerceAtLeast(1) * 1000)
                    router.requestTransientFocus()
                    router.applyRouting(speakerphone)
                    applySpeedToPlayer(mp, playbackSpeed)
                    mp.setOnCompletionListener {
                        isPlaying = false
                        progress = 0f
                        currentPosMs = 0
                        router.abandonFocus()
                        onPlaybackFinished?.invoke()
                    }
                    mp.start()
                    player = mp
                    isPlaying = true
                    onPlaybackStarted?.invoke()
                }.onFailure {
                    runCatching { mp.release() }
                    router.abandonFocus()
                }
            }
        }
    }

    LaunchedEffect(playbackSpeed, player) {
        val mp = player ?: return@LaunchedEffect
        if (isPlaying) applySpeedToPlayer(mp, playbackSpeed)
    }

    LaunchedEffect(speakerphone, isPlaying) {
        if (isPlaying) router.applyRouting(speakerphone)
    }

    LaunchedEffect(autoPlayTrigger, cachedFile) {
        if (autoPlayTrigger && cachedFile != null && !isPlaying) {
            if (isUrgent) {
                WalkieSoundBank.playUrgentAlert(context, enabled = playCueEnabled, haptics = true)
                delay(280L)
            } else {
                WalkieSoundBank.playTxStart(context, enabled = playCueEnabled, haptics = false)
                delay(120L)
            }
            togglePlayback()
            onAutoPlayConsumed?.invoke()
        }
    }

    DisposableEffect(voiceNoteData) {
        onDispose {
            runCatching {
                player?.stop()
                player?.release()
            }
            player = null
            isPlaying = false
            router.abandonFocus()
        }
    }

    LaunchedEffect(isPlaying, player) {
        while (isPlaying && player != null) {
            val mp = player ?: break
            val dur = mp.duration.takeIf { it > 0 } ?: totalDurMs.coerceAtLeast(1)
            val cur = runCatching { mp.currentPosition }.getOrDefault(0)
            totalDurMs = dur
            currentPosMs = cur
            progress = (cur.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
            delay(80L)
        }
    }

    if (cachedFile == null) return

    val activeColor = if (isUrgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
    val inactiveColor = activeColor.copy(alpha = 0.28f)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IconButton(
            onClick = togglePlayback,
            modifier = Modifier.testTag("wt_wave_play_button")
        ) {
            Surface(
                shape = CircleShape,
                color = activeColor,
                modifier = Modifier.size(38.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = lStr(R.string.voice_note_play_cd),
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .pointerInput(player, totalDurMs) {
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            progress = frac
                            val targetMs = (totalDurMs * frac).toInt()
                            currentPosMs = targetMs
                            runCatching { player?.seekTo(targetMs) }
                        }
                    }
            ) {
                val count = bars.size
                val gap = 3.dp.toPx()
                val totalGap = gap * (count - 1)
                val barW = ((size.width - totalGap) / count).coerceAtLeast(2f)
                val maxH = size.height
                bars.forEachIndexed { idx, amp ->
                    val x = idx * (barW + gap)
                    val h = (maxH * amp).coerceAtLeast(4.dp.toPx())
                    val y = (maxH - h) / 2f
                    val barFrac = (idx + 0.5f) / count.toFloat()
                    drawRoundRect(
                        color = if (barFrac <= progress) activeColor else inactiveColor,
                        topLeft = Offset(x, y),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val displaySec = if (isPlaying || currentPosMs > 0) {
                    (currentPosMs / 1000).coerceAtLeast(0)
                } else {
                    durationSec.coerceAtLeast(1)
                }
                Text(
                    text = "${VoiceNoteUtils.formatDuration(displaySec)} / ${VoiceNoteUtils.formatDuration(durationSec.coerceAtLeast(1))}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (playbackSpeed == 1.0f) "1x" else "${playbackSpeed}x",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    fontWeight = FontWeight.Bold,
                    color = activeColor
                )
            }
        }
    }
}
