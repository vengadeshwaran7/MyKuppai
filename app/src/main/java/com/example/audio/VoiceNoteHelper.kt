package com.example.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.ToneGenerator
import android.os.Build
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ui.i18n.lStr
import com.example.ui.longPressHelp
import java.io.File
import kotlinx.coroutines.delay

object VoiceNoteUtils {
    const val MAX_DURATION_SECONDS = 30
    private const val MAX_AUDIO_DATA_URI_CHARS = 240_000

    fun formatDuration(seconds: Int): String {
        val clamped = seconds.coerceAtLeast(0)
        val mins = clamped / 60
        val secs = clamped % 60
        return "%d:%02d".format(mins, secs)
    }

    fun decodeAudioBytes(voiceNoteData: String): ByteArray? {
        if (!voiceNoteData.contains("base64,")) return null
        val b64 = voiceNoteData.substringAfter("base64,", "")
        if (b64.isBlank()) return null
        return runCatching { Base64.decode(b64, Base64.DEFAULT) }.getOrNull()
    }

    fun encodeFileToDataUri(file: File): String {
        if (!file.exists()) return ""
        val bytes = runCatching { file.readBytes() }.getOrNull() ?: return ""
        if (bytes.isEmpty()) return ""
        val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
        val dataUri = "data:audio/mp4;base64,$encoded"
        return if (dataUri.length <= MAX_AUDIO_DATA_URI_CHARS) dataUri else ""
    }
}

class VoiceNoteRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startedAtMs: Long = 0L
    private val collectedPeaks = mutableListOf<Int>()

    fun startRecording(): Boolean {
        release()
        collectedPeaks.clear()
        return try {
            val file = File(context.cacheDir, "voice_rec_${System.currentTimeMillis()}.m4a")
            outputFile = file
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioSamplingRate(16000)
            mr.setAudioEncodingBitRate(24000)
            mr.setMaxDuration(VoiceNoteUtils.MAX_DURATION_SECONDS * 1000)
            mr.setOutputFile(file.absolutePath)
            mr.prepare()
            mr.start()
            recorder = mr
            startedAtMs = System.currentTimeMillis()
            true
        } catch (_: Exception) {
            release()
            false
        }
    }

    /**
     * Reads real-time microphone amplitude from MediaRecorder (0..100 normalized).
     * Never returns synthetic/hardcoded wave values.
     */
    fun sampleNormalizedAmplitude(): Int {
        val raw = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0).coerceAtLeast(0)
        // Perceptual curve so soft speech is clearly visible while loud peaks stay inside 100
        val normalized = if (raw <= 0) 6 else {
            val ratio = (raw.toDouble() / 22_000.0).coerceIn(0.0, 1.0)
            (kotlin.math.sqrt(ratio) * 94.0 + 6.0).toInt().coerceIn(6, 100)
        }
        collectedPeaks.add(normalized)
        return normalized
    }

    fun getCapturedPeaks(targetBars: Int = 32): List<Long> {
        if (collectedPeaks.isEmpty()) return emptyList()
        if (collectedPeaks.size <= targetBars) {
            return collectedPeaks.map { it.toLong() }
        }
        val bucketSize = collectedPeaks.size.toDouble() / targetBars.toDouble()
        return List(targetBars) { idx ->
            val start = (idx * bucketSize).toInt().coerceIn(0, collectedPeaks.lastIndex)
            val end = (((idx + 1) * bucketSize).toInt()).coerceIn(start + 1, collectedPeaks.size)
            val maxInBucket = collectedPeaks.subList(start, end).maxOrNull() ?: 6
            maxInBucket.toLong()
        }
    }

    fun stopAndEncode(): Pair<String, Int> {
        val (data, dur, _) = stopAndEncodeWithPeaks()
        return data to dur
    }

    fun stopAndEncodeWithPeaks(targetBars: Int = 32): Triple<String, Int, List<Long>> {
        val elapsedSec = ((System.currentTimeMillis() - startedAtMs) / 1000L)
            .toInt()
            .coerceIn(1, VoiceNoteUtils.MAX_DURATION_SECONDS)
        val peaks = getCapturedPeaks(targetBars)
        runCatching { recorder?.stop() }
        runCatching { recorder?.reset() }
        runCatching { recorder?.release() }
        recorder = null

        val file = outputFile
        val dataUri = if (file != null) VoiceNoteUtils.encodeFileToDataUri(file) else ""
        runCatching { file?.delete() }
        outputFile = null
        collectedPeaks.clear()
        return Triple(dataUri, if (dataUri.isNotBlank()) elapsedSec else 0, peaks)
    }

    fun release() {
        runCatching { recorder?.stop() }
        runCatching { recorder?.reset() }
        runCatching { recorder?.release() }
        recorder = null
        runCatching { outputFile?.delete() }
        outputFile = null
        collectedPeaks.clear()
    }
}

object WalkieTalkieChirp {
    fun playStartBeep() {
        runCatching {
            val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 65)
            tg.startTone(ToneGenerator.TONE_PROP_BEEP, 90)
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                runCatching { tg.release() }
            }, 220L)
        }
    }

    fun playReleaseChirp() {
        runCatching {
            val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 60)
            tg.startTone(ToneGenerator.TONE_PROP_ACK, 110)
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                runCatching { tg.release() }
            }, 240L)
        }
    }
}

@Composable
fun VoiceNotePlayer(
    voiceNoteData: String,
    durationSec: Int,
    autoPlayTrigger: Boolean = false,
    onAutoPlayConsumed: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isPlaying by remember(voiceNoteData) { mutableStateOf(false) }
    var progress by remember(voiceNoteData) { mutableFloatStateOf(0f) }
    var player by remember(voiceNoteData) { mutableStateOf<MediaPlayer?>(null) }

    val cachedFile = remember(voiceNoteData) {
        val bytes = VoiceNoteUtils.decodeAudioBytes(voiceNoteData)
        if (bytes != null && bytes.isNotEmpty()) {
            val file = File(context.cacheDir, "voice_play_${voiceNoteData.hashCode()}.m4a")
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

    val startPlayback: () -> Unit = {
        val file = cachedFile
        val active = player
        if (file != null) {
            if (isPlaying && active != null) {
                runCatching { active.pause() }
                isPlaying = false
            } else if (active != null) {
                runCatching { active.start() }
                isPlaying = true
            } else {
                val newMp = MediaPlayer()
                runCatching {
                    newMp.setDataSource(file.absolutePath)
                    newMp.prepare()
                    newMp.setOnCompletionListener {
                        isPlaying = false
                        progress = 0f
                    }
                    newMp.start()
                    player = newMp
                    isPlaying = true
                }.onFailure {
                    runCatching { newMp.release() }
                }
            }
        }
    }

    LaunchedEffect(autoPlayTrigger, cachedFile) {
        if (autoPlayTrigger && cachedFile != null && !isPlaying) {
            WalkieTalkieChirp.playStartBeep()
            delay(120L)
            startPlayback()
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
        }
    }

    LaunchedEffect(isPlaying, player) {
        while (isPlaying && player != null) {
            val mp = player ?: break
            val duration = mp.duration.takeIf { it > 0 } ?: 1
            val current = runCatching { mp.currentPosition }.getOrDefault(0)
            progress = (current.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
            delay(150L)
        }
    }

    if (cachedFile == null) return

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = startPlayback,
                modifier = Modifier
                    .longPressHelp(lStr(R.string.help_lp_play_voice))
                    .testTag("voice_play_toggle_button")
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(36.dp)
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

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = lStr(R.string.voice_note_attached_label),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = VoiceNoteUtils.formatDuration(durationSec.coerceAtLeast(1)),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.surface
                )
            }
        }
    }
}

@Composable
fun VoiceRecorderControl(
    voiceNoteData: String,
    voiceNoteDurationSec: Int,
    onVoiceRecorded: (String, Int) -> Unit,
    onClearVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val recorder = remember(context) { VoiceNoteRecorder(context) }
    var isRecording by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var micDeniedMessage by remember { mutableStateOf(false) }

    val startRecordingAction = {
        micDeniedMessage = false
        elapsedSec = 0
        if (recorder.startRecording()) {
            isRecording = true
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startRecordingAction()
        } else {
            micDeniedMessage = true
        }
    }

    DisposableEffect(recorder) {
        onDispose { recorder.release() }
    }

    LaunchedEffect(isRecording) {
        if (!isRecording) return@LaunchedEffect
        while (isRecording) {
            delay(1000L)
            elapsedSec += 1
            if (elapsedSec >= VoiceNoteUtils.MAX_DURATION_SECONDS) {
                val (data, dur) = recorder.stopAndEncode()
                isRecording = false
                if (data.isNotBlank()) onVoiceRecorded(data, dur)
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        when {
            isRecording -> {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = "${lStr(R.string.voice_recording_now)} ${VoiceNoteUtils.formatDuration(elapsedSec)} / 0:30",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        Button(
                            onClick = {
                                val (data, dur) = recorder.stopAndEncode()
                                isRecording = false
                                if (data.isNotBlank()) onVoiceRecorded(data, dur)
                            },
                            contentPadding = com.example.ui.SmallButtonDefaults.CompactPadding,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .heightIn(min = com.example.ui.SmallButtonDefaults.MinHeight)
                                .longPressHelp(lStr(R.string.help_lp_stop_voice))
                                .testTag("voice_stop_button")
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = lStr(R.string.voice_stop_btn),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            voiceNoteData.isNotBlank() -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VoiceNotePlayer(
                        voiceNoteData = voiceNoteData,
                        durationSec = voiceNoteDurationSec,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onClearVoice,
                        modifier = Modifier
                            .longPressHelp(lStr(R.string.help_lp_delete_voice))
                            .testTag("voice_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = lStr(R.string.voice_delete_cd),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            else -> {
                FilledTonalButton(
                    onClick = {
                        val hasPerm = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPerm) {
                            startRecordingAction()
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    contentPadding = com.example.ui.SmallButtonDefaults.ContentPadding,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = com.example.ui.SmallButtonDefaults.MinHeight)
                        .longPressHelp(lStr(R.string.help_lp_record_voice))
                        .testTag("voice_record_button")
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(com.example.ui.SmallButtonDefaults.IconSize))
                    Spacer(modifier = Modifier.width(com.example.ui.SmallButtonDefaults.IconSpacing))
                    Text(
                        text = lStr(R.string.voice_record_btn),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (micDeniedMessage) {
            Text(
                text = lStr(R.string.voice_mic_denied),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}
