package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.audio.VoiceNotePlayer
import com.example.audio.VoiceRecorderControl
import com.example.media.CivicMediaHelper
import com.example.model.DispatchReport
import com.example.model.ReportIssueType
import com.example.model.ReportSeverity
import com.example.model.ReportStatus
import com.example.model.WasteReport
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppResources
import com.example.ui.i18n.lStr
import com.example.ui.theme.StreamCompostColor
import com.example.ui.theme.StreamEwasteColor
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportsScreen(
    defaultLocation: String,
    reportsState: UiState<List<WasteReport>>,
    dispatchReportsState: UiState<List<DispatchReport>>,
    onSubmitReport: (
        issueType: ReportIssueType,
        location: String,
        description: String,
        severity: ReportSeverity,
        anonymous: Boolean,
        beforePhotoUri: String,
        photoData: String,
        voiceNoteData: String,
        voiceNoteDurationSec: Int,
        onComplete: () -> Unit
    ) -> Unit,
    onDeleteReport: (String) -> Unit,
    feedbackMap: Map<String, Boolean> = emptyMap(),
    onSubmitReportFeedback: (reportId: String, satisfied: Boolean, rating: Int, reopenRequested: Boolean) -> Unit = { _, _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appRes = LocalAppResources.current
    val language = LocalAppLanguage.current
    val scope = rememberCoroutineScope()

    var formExpanded by rememberSaveable { mutableStateOf(true) }
    var issueType by rememberSaveable { mutableStateOf(ReportIssueType.OPEN_DUMPING) }
    var severity by rememberSaveable { mutableStateOf(ReportSeverity.MEDIUM) }
    var locationText by remember(defaultLocation) { mutableStateOf(defaultLocation) }
    var description by rememberSaveable { mutableStateOf("") }
    var anonymous by rememberSaveable { mutableStateOf(false) }
    var beforePhotoUri by rememberSaveable { mutableStateOf("") }
    var photoData by rememberSaveable { mutableStateOf("") }
    var voiceNoteData by rememberSaveable { mutableStateOf("") }
    var voiceNoteDurationSec by rememberSaveable { mutableIntStateOf(0) }
    var isCompressingPhoto by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var validationErrorRes by remember { mutableStateOf<Int?>(null) }

    var statusFilter by remember { mutableStateOf<ReportStatus?>(null) }
    var isParsingVoiceComplaint by remember { mutableStateOf(false) }

    val speechLocaleTag = when (language) {
        AppLanguage.TAMIL -> "ta-IN"
        AppLanguage.HINDI -> "hi-IN"
        else -> "en-IN"
    }
    val voiceComplaintLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = result.data
            ?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
            .orEmpty()
        if (spoken.isNotBlank()) {
            isParsingVoiceComplaint = true
            scope.launch {
                val parsed = com.example.ai.SwachhAiEngine.parseVoiceComplaint(spoken, language.code)
                issueType = parsed.issueType
                severity = parsed.severity
                description = parsed.description
                validationErrorRes = null
                isParsingVoiceComplaint = false
            }
        }
    }
    var pendingCameraPath by rememberSaveable { mutableStateOf("") }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            isCompressingPhoto = true
            scope.launch {
                val saved = CivicMediaHelper.persistImageToAppStorage(context, uri)
                val encoded = CivicMediaHelper.compressPhotoToDataUri(context, saved.ifBlank { uri.toString() })
                beforePhotoUri = saved
                photoData = encoded
                isCompressingPhoto = false
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && pendingCameraPath.isNotEmpty()) {
            val capturedPath = pendingCameraPath
            isCompressingPhoto = true
            scope.launch {
                val encoded = CivicMediaHelper.compressPhotoToDataUri(context, capturedPath)
                beforePhotoUri = capturedPath
                photoData = encoded
                isCompressingPhoto = false
            }
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_dumping_form_card"),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = lStr(R.string.report_dumping_heading),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = lStr(R.string.report_dumping_bilingual_sub),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                            IconButton(
                                onClick = { formExpanded = !formExpanded },
                                modifier = Modifier.testTag("toggle_report_form_button")
                            ) {
                                Icon(
                                    imageVector = if (formExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = lStr(R.string.report_dumping_heading)
                                )
                            }
                        }

                        AnimatedVisibility(visible = formExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                val voicePromptText = lStr(R.string.voice_complaint_prompt)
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
                                            voiceComplaintLauncher.launch(intent)
                                        }
                                    },
                                    enabled = !isParsingVoiceComplaint,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp)
                                        .testTag("report_voice_complaint_btn")
                                ) {
                                    if (isParsingVoiceComplaint) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(androidx.compose.material.icons.Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = lStr(R.string.voice_complaint_btn),
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Text(
                                    text = lStr(R.string.photo_upload_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                OutlinedCard(
                                    shape = MaterialTheme.shapes.medium,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    val previewModel = remember(photoData, beforePhotoUri) {
                                        CivicMediaHelper.decodePhotoModel(photoData, beforePhotoUri)
                                    }
                                    if (previewModel != null) {
                                        Box(modifier = Modifier.fillMaxWidth()) {
                                            AsyncImage(
                                                model = previewModel,
                                                contentDescription = lStr(R.string.photo_upload_title),
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(180.dp)
                                                    .clip(MaterialTheme.shapes.medium)
                                            )
                                            IconButton(
                                                onClick = {
                                                    beforePhotoUri = ""
                                                    photoData = ""
                                                },
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(6.dp)
                                                    .background(
                                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                                        CircleShape
                                                    )
                                                    .testTag("clear_before_photo_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = lStr(R.string.photo_remove)
                                                )
                                            }
                                        }
                                    } else {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            if (isCompressingPhoto) {
                                                CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                            } else {
                                                Text(
                                                    text = lStr(R.string.photo_upload_hint),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    textAlign = TextAlign.Center
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    FilledTonalButton(
                                                        onClick = {
                                                            val (contentUri, filePath) = CivicMediaHelper.createCameraPhotoTarget(context)
                                                            pendingCameraPath = filePath
                                                            cameraLauncher.launch(contentUri)
                                                        },
                                                        contentPadding = SmallButtonDefaults.CompactPadding,
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .heightIn(min = SmallButtonDefaults.MinHeight)
                                                            .longPressHelp(lStr(R.string.help_lp_camera))
                                                            .testTag("report_take_photo_button")
                                                    ) {
                                                        Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(
                                                            text = lStr(R.string.photo_take_camera),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 2,
                                                            textAlign = TextAlign.Center,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    OutlinedButton(
                                                        onClick = {
                                                            galleryLauncher.launch(
                                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                            )
                                                        },
                                                        contentPadding = SmallButtonDefaults.CompactPadding,
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .heightIn(min = SmallButtonDefaults.MinHeight)
                                                            .longPressHelp(lStr(R.string.help_lp_gallery))
                                                            .testTag("report_pick_gallery_button")
                                                    ) {
                                                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(
                                                            text = lStr(R.string.photo_pick_gallery),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 2,
                                                            textAlign = TextAlign.Center,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                DoorAddressInputSection(
                                    address = locationText,
                                    onAddressChange = { locationText = it; validationErrorRes = null },
                                    labelText = lStr(R.string.label_location_landmark),
                                    textFieldTestTag = "report_location_field",
                                    showMapPickerActions = false,
                                    showGpsStatusText = false
                                )

                                Text(
                                    text = lStr(R.string.label_dumping_category),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ReportIssueType.dumpingOptions.forEach { option ->
                                        FilterChip(
                                            selected = issueType == option,
                                            onClick = { issueType = option },
                                            label = { Text(if (language == AppLanguage.TAMIL) option.titleTa else option.titleEn) },
                                            modifier = Modifier.testTag("dumping_cat_${option.id}")
                                        )
                                    }
                                }

                                Text(
                                    text = lStr(R.string.label_urgency),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ReportSeverity.entries.forEach { sev ->
                                        FilterChip(
                                            selected = severity == sev,
                                            onClick = { severity = sev },
                                            label = { Text(lStr(sev.labelRes)) }
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = description,
                                    onValueChange = { description = it.take(400); validationErrorRes = null },
                                    label = { Text(lStr(R.string.label_describe_issue)) },
                                    minLines = 2,
                                    maxLines = 4,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("report_desc_field")
                                )

                                VoiceRecorderControl(
                                    voiceNoteData = voiceNoteData,
                                    voiceNoteDurationSec = voiceNoteDurationSec,
                                    onVoiceRecorded = { data, dur ->
                                        voiceNoteData = data
                                        voiceNoteDurationSec = dur
                                    },
                                    onClearVoice = {
                                        voiceNoteData = ""
                                        voiceNoteDurationSec = 0
                                    }
                                )

                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.VisibilityOff,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = lStr(R.string.label_anonymous_toggle),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Switch(
                                            checked = anonymous,
                                            onCheckedChange = { anonymous = it },
                                            modifier = Modifier.testTag("report_anonymous_switch")
                                        )
                                    }
                                }

                                if (validationErrorRes != null) {
                                    Text(
                                        text = lStr(validationErrorRes!!),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }

                                Button(
                                    onClick = {
                                        val cleanLoc = locationText.trim()
                                        val cleanDesc = description.trim().ifBlank {
                                            "${issueType.titleEn} reported near $cleanLoc"
                                        }
                                        when {
                                            cleanLoc.length < 3 -> validationErrorRes = R.string.err_report_location
                                            cleanDesc.length < 2 -> validationErrorRes = R.string.err_report_desc
                                            else -> {
                                                isSubmitting = true
                                                onSubmitReport(
                                                    issueType,
                                                    cleanLoc,
                                                    cleanDesc,
                                                    severity,
                                                    anonymous,
                                                    beforePhotoUri,
                                                    photoData,
                                                    voiceNoteData,
                                                    voiceNoteDurationSec
                                                ) {
                                                    isSubmitting = false
                                                    description = ""
                                                    beforePhotoUri = ""
                                                    photoData = ""
                                                    voiceNoteData = ""
                                                    voiceNoteDurationSec = 0
                                                    anonymous = false
                                                    formExpanded = false
                                                }
                                            }
                                        }
                                    },
                                    enabled = !isSubmitting && !isCompressingPhoto,
                                    contentPadding = SmallButtonDefaults.ContentPadding,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.tertiary,
                                        contentColor = MaterialTheme.colorScheme.onTertiary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = SmallButtonDefaults.MinHeight)
                                        .longPressHelp(lStr(R.string.help_lp_submit_report))
                                        .testTag("submit_dumping_report_button")
                                ) {
                                    if (isSubmitting) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            color = MaterialTheme.colorScheme.onTertiary,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(Icons.Rounded.ReportProblem, contentDescription = null, modifier = Modifier.size(SmallButtonDefaults.IconSize))
                                        Spacer(modifier = Modifier.width(SmallButtonDefaults.IconSpacing))
                                        Text(
                                            text = lStr(R.string.action_submit_report_pts),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = lStr(R.string.my_reports_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = statusFilter == null,
                                onClick = { statusFilter = null },
                                label = { Text(lStr(R.string.filter_all)) }
                            )
                        }
                        items(ReportStatus.filterOptions) { status ->
                            FilterChip(
                                selected = statusFilter == status,
                                onClick = {
                                    statusFilter = if (statusFilter == status) null else status
                                },
                                label = { Text(lStr(status.labelRes)) }
                            )
                        }
                    }
                }
            }

            when (reportsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is UiState.Error -> {
                    item { ErrorBannerCard(message = reportsState.message) }
                }
                is UiState.Success -> {
                    val filtered = reportsState.data.let { list ->
                        if (statusFilter == null) list
                        else list.filter { ReportStatus.fromRaw(it.status).normalized() == statusFilter }
                    }

                    if (filtered.isEmpty()) {
                        item {
                            OutlinedCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.large
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Text(
                                        text = lStr(R.string.empty_reports_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = lStr(R.string.empty_reports_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        val dispatchMap = ((dispatchReportsState as? UiState.Success)?.data.orEmpty())
                            .associateBy { it.id }
                        items(filtered, key = { it.id }) { report ->
                            DumpingReportCard(
                                report = report,
                                dispatchReport = dispatchMap[report.id],
                                isReopenRequested = feedbackMap[report.id] == true,
                                hasFeedback = report.id in feedbackMap,
                                onSatisfied = { onSubmitReportFeedback(report.id, true, 5, false) },
                                onReopen = { onSubmitReportFeedback(report.id, false, 2, true) },
                                onShareWhatsApp = {
                                    val shareText = appRes.getString(
                                        R.string.whatsapp_share_report_msg,
                                        ReportIssueType.fromRaw(report.issueType).titleEn,
                                        report.location
                                    )
                                    CivicMediaHelper.shareCivicTextToWhatsApp(context, shareText)
                                },
                                onDelete = { onDeleteReport(report.id) }
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(76.dp)) }
        }
    }
}

@Composable
private fun DumpingReportCard(
    report: WasteReport,
    dispatchReport: DispatchReport?,
    isReopenRequested: Boolean,
    hasFeedback: Boolean,
    onSatisfied: () -> Unit,
    onReopen: () -> Unit,
    onShareWhatsApp: () -> Unit,
    onDelete: () -> Unit
) {
    val language = LocalAppLanguage.current
    val issueType = ReportIssueType.fromRaw(report.issueType)
    val severity = ReportSeverity.fromRaw(report.severity)
    val status = ReportStatus.fromRaw(dispatchReport?.status ?: report.status).normalized()
    val ticketCode = remember(report.id) { ReportSlaHelper.ticketCode(report.id) }
    val createdMs = report.createdAt?.toDate()?.time ?: 0L
    val remainingHrs = remember(createdMs, issueType, severity) {
        ReportSlaHelper.remainingHours(createdMs, issueType, severity)
    }
    val overdue = status != ReportStatus.CLEANED && createdMs > 0L && remainingHrs < 0

    val (statusContainer, statusTextColor) = when (status) {
        ReportStatus.REPORTED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        ReportStatus.IN_PROGRESS -> StreamEwasteColor.copy(alpha = 0.16f) to StreamEwasteColor
        else -> StreamCompostColor.copy(alpha = 0.16f) to StreamCompostColor
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("report_card_${report.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = ticketCode,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (status != ReportStatus.CLEANED && createdMs > 0L) {
                            val slaColor = if (overdue) MaterialTheme.colorScheme.error else StreamEwasteColor
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = slaColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = if (overdue) {
                                        lStr(R.string.report_sla_overdue, -remainingHrs)
                                    } else {
                                        lStr(R.string.report_sla_remaining, remainingHrs.coerceAtLeast(1))
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = slaColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = if (language == AppLanguage.TAMIL) issueType.titleTa else issueType.titleEn,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (report.anonymous) {
                        Text(
                            text = lStr(R.string.label_anonymous_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = statusContainer
                ) {
                    Text(
                        text = lStr(status.labelRes),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = statusTextColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            val photoModel = remember(report.photoData, report.beforePhotoUri) {
                CivicMediaHelper.decodePhotoModel(report.photoData, report.beforePhotoUri)
            }
            if (photoModel != null) {
                AsyncImage(
                    model = photoModel,
                    contentDescription = issueType.titleEn,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(MaterialTheme.shapes.medium)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = report.location,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = report.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (report.voiceNoteData.isNotBlank()) {
                VoiceNotePlayer(
                    voiceNoteData = report.voiceNoteData,
                    durationSec = report.voiceNoteDurationSec.toInt()
                )
            }

            ReportPipelineSteps(status = status)

            if (dispatchReport != null && dispatchReport.resolutionNote.isNotBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = dispatchReport.resolutionNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            // Citizen Verify / Reopen Controls on Cleaned Reports
            if (status == ReportStatus.CLEANED) {
                if (hasFeedback) {
                    Text(
                        text = if (isReopenRequested) {
                            lStr(R.string.report_reopen_logged)
                        } else {
                            lStr(R.string.report_verified_thanks)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isReopenRequested) MaterialTheme.colorScheme.error else StreamCompostColor
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onSatisfied,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("report_satisfied_${report.id}")
                        ) {
                            Text(lStr(R.string.report_satisfied_btn), fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        androidx.compose.material3.OutlinedButton(
                            onClick = onReopen,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("report_reopen_${report.id}")
                        ) {
                            Text(lStr(R.string.report_reopen_btn), fontWeight = FontWeight.Bold, maxLines = 1, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = lStr(severity.labelRes),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = onShareWhatsApp,
                        contentPadding = SmallButtonDefaults.CompactPadding,
                        modifier = Modifier
                            .heightIn(min = SmallButtonDefaults.MinHeight)
                            .longPressHelp(lStr(R.string.help_lp_share_whatsapp))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            tint = StreamCompostColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = lStr(R.string.action_share_whatsapp),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 2,
                            textAlign = TextAlign.Center,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = lStr(R.string.action_remove)
                        )
                    }
                }
            }
        }
    }
}
