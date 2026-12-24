package com.example.ai

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.audio.VoiceRecorderControl
import com.example.media.CivicMediaHelper
import com.example.ui.i18n.lStr
import com.example.ui.longPressHelp
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NammaKuppaiAiSheet(
    onDismiss: () -> Unit,
    aiViewModel: NammaKuppaiAiViewModel = viewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by aiViewModel.uiState.collectAsStateWithLifecycle()

    var selectedMode by rememberSaveable { mutableIntStateOf(0) }
    var questionText by rememberSaveable { mutableStateOf("") }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pendingCameraPath by rememberSaveable { mutableStateOf("") }
    var recordedVoiceData by rememberSaveable { mutableStateOf("") }
    var recordedVoiceDur by rememberSaveable { mutableIntStateOf(0) }
    val activeLang = com.example.ui.i18n.LocalAppLanguage.current
    val speechLocaleTag = when (activeLang.code) {
        "ta" -> "ta-IN"
        "hi" -> "hi-IN"
        else -> "en-IN"
    }
    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = result.data?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            questionText = spoken.take(240)
            aiViewModel.askTextQuestion(spoken)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { saved ->
        if (saved && pendingCameraPath.isNotBlank()) {
            val capturedPath = pendingCameraPath
            scope.launch {
                val bmp = CivicMediaHelper.decodeBitmapForAi(context, capturedPath)
                if (bmp != null) {
                    previewBitmap = bmp
                    aiViewModel.analyzeWastePhoto(bmp)
                }
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = CivicMediaHelper.decodeBitmapForAi(context, uri.toString())
                if (bmp != null) {
                    previewBitmap = bmp
                    aiViewModel.analyzeWastePhoto(bmp)
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Column {
                        Text(
                            text = lStr(R.string.ai_helper_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = lStr(R.string.ai_helper_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = lStr(R.string.action_cancel))
                }
            }

            PrimaryTabRow(selectedTabIndex = selectedMode) {
                Tab(
                    selected = selectedMode == 0,
                    onClick = { selectedMode = 0 },
                    text = { Text(lStr(R.string.ai_tab_photo), fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("ai_tab_photo_check")
                )
                Tab(
                    selected = selectedMode == 1,
                    onClick = { selectedMode = 1 },
                    text = { Text(lStr(R.string.ai_tab_qa), fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("ai_tab_text_voice_qa")
                )
            }

            if (selectedMode == 0) {
                Text(
                    text = lStr(R.string.ai_photo_prompt_hint),
                    style = MaterialTheme.typography.bodyMedium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val (contentUri, filePath) = CivicMediaHelper.createCameraPhotoTarget(context)
                            pendingCameraPath = filePath
                            cameraLauncher.launch(contentUri)
                        },
                        contentPadding = com.example.ui.SmallButtonDefaults.CompactPadding,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = com.example.ui.SmallButtonDefaults.MinHeight)
                            .longPressHelp(lStr(R.string.help_lp_camera))
                            .testTag("ai_camera_button")
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = lStr(R.string.photo_take_camera),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }

                    FilledTonalButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        contentPadding = com.example.ui.SmallButtonDefaults.CompactPadding,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = com.example.ui.SmallButtonDefaults.MinHeight)
                            .longPressHelp(lStr(R.string.help_lp_gallery))
                            .testTag("ai_gallery_button")
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = lStr(R.string.photo_pick_gallery),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }

                previewBitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = lStr(R.string.ai_tab_photo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(MaterialTheme.shapes.large)
                    )
                }
            } else {
                val quickChips = listOf(
                    lStr(R.string.ai_chip_thermocol),
                    lStr(R.string.ai_chip_battery),
                    lStr(R.string.ai_chip_milk)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    quickChips.forEach { chip ->
                        FilterChip(
                            selected = questionText == chip,
                            onClick = {
                                questionText = chip
                                aiViewModel.askTextQuestion(chip)
                            },
                            label = {
                                Text(
                                    text = chip,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        )
                    }
                }

                OutlinedTextField(
                    value = questionText,
                    onValueChange = { questionText = it.take(240) },
                    label = { Text(lStr(R.string.ai_question_hint)) },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_question_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { aiViewModel.askTextQuestion(questionText) },
                        enabled = questionText.trim().isNotBlank() && uiState !is AiHelperUiState.Loading,
                        contentPadding = com.example.ui.SmallButtonDefaults.ContentPadding,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .longPressHelp(lStr(R.string.help_lp_ask_ai))
                            .testTag("ai_send_question_button")
                    ) {
                        Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = lStr(R.string.ai_ask_send_btn),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                    val voicePromptText = lStr(R.string.ai_voice_speak_prompt)
                    FilledTonalButton(
                        onClick = {
                            runCatching {
                                val intent = android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(
                                        android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                        android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                    )
                                    putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, speechLocaleTag)
                                    putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT, voicePromptText)
                                }
                                speechLauncher.launch(intent)
                            }
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("ai_voice_mic_btn")
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = voicePromptText, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(lStr(R.string.ai_voice_btn_label), style = MaterialTheme.typography.labelMedium)
                    }
                }

                VoiceRecorderControl(
                    voiceNoteData = recordedVoiceData,
                    voiceNoteDurationSec = recordedVoiceDur,
                    onVoiceRecorded = { data, dur ->
                        recordedVoiceData = data
                        recordedVoiceDur = dur
                        aiViewModel.askVoiceQuestion(data)
                    },
                    onClearVoice = {
                        recordedVoiceData = ""
                        recordedVoiceDur = 0
                    }
                )
            }

            // Streaming / Success / Error Output Panel
            when (val state = uiState) {
                AiHelperUiState.Idle -> Unit
                AiHelperUiState.Loading -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                            Text(
                                text = if (selectedMode == 0) lStr(R.string.ai_checking_photo) else lStr(R.string.ai_thinking_label),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                is AiHelperUiState.Streaming -> {
                    AiAnswerCard(text = state.text, isStreaming = true)
                }
                is AiHelperUiState.Success -> {
                    AiAnswerCard(text = state.text, isStreaming = false)
                }
                is AiHelperUiState.Error -> {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth().testTag("ai_error_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                            FilledTonalButton(
                                onClick = {
                                    if (selectedMode == 0 && previewBitmap != null) {
                                        aiViewModel.analyzeWastePhoto(previewBitmap!!)
                                    } else if (questionText.isNotBlank()) {
                                        aiViewModel.askTextQuestion(questionText)
                                    } else if (recordedVoiceData.isNotBlank()) {
                                        aiViewModel.askVoiceQuestion(recordedVoiceData)
                                    } else {
                                        aiViewModel.reset()
                                    }
                                }
                            ) {
                                Text(lStr(R.string.ai_retry_btn), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiAnswerCard(text: String, isStreaming: Boolean) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_answer_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = lStr(R.string.ai_answer_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isStreaming) {
                    Spacer(modifier = Modifier.width(6.dp))
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                }
            }
            Text(
                text = AiTextFormatter.parseBoldMarkdown(text),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
