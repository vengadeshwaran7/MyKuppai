package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.location.LocationHelper
import com.example.media.CivicMediaHelper
import com.example.model.DustbinType
import com.example.model.NearbyPlace
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.lStr
import kotlinx.coroutines.launch

internal val DustbinGreenColor = Color(0xFF15803D)
internal val DustbinOverflowRed = Color(0xFFDC2626)
internal val DustbinDryBlue = Color(0xFF0284C7)

@Composable
fun DustbinPhotoCaptureSection(
    photoData: String,
    photoPreviewUri: String,
    isCompressing: Boolean,
    onCompressingChange: (Boolean) -> Unit,
    onPhotoChanged: (previewUri: String, encodedData: String) -> Unit,
    modifier: Modifier = Modifier,
    labelText: String = lStr(R.string.dustbin_photo_label)
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingCameraPath by rememberSaveable { mutableStateOf("") }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onCompressingChange(true)
            scope.launch {
                val saved = CivicMediaHelper.persistImageToAppStorage(context, uri)
                val encoded = CivicMediaHelper.compressPhotoToDataUri(context, saved.ifBlank { uri.toString() })
                onPhotoChanged(saved.ifBlank { uri.toString() }, encoded)
                onCompressingChange(false)
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && pendingCameraPath.isNotEmpty()) {
            val captured = pendingCameraPath
            onCompressingChange(true)
            scope.launch {
                val encoded = CivicMediaHelper.compressPhotoToDataUri(context, captured)
                onPhotoChanged(captured, encoded)
                onCompressingChange(false)
            }
        }
    }

    val previewModel = remember(photoData, photoPreviewUri) {
        CivicMediaHelper.decodePhotoModel(photoData, photoPreviewUri)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = labelText,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    val (contentUri, filePath) = CivicMediaHelper.createCameraPhotoTarget(context)
                    pendingCameraPath = filePath
                    cameraLauncher.launch(contentUri)
                },
                enabled = !isCompressing,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("dustbin_take_photo_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.CameraAlt,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(lStr(R.string.dustbin_take_photo_btn), maxLines = 2)
            }

            OutlinedButton(
                onClick = {
                    galleryLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                enabled = !isCompressing,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("dustbin_pick_gallery_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoLibrary,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(lStr(R.string.dustbin_pick_gallery_btn), maxLines = 2)
            }
        }

        if (isCompressing) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Text(
                    text = lStr(R.string.photo_preparing),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else if (previewModel != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                AsyncImage(
                    model = previewModel,
                    contentDescription = labelText,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                IconButton(
                    onClick = { onPhotoChanged("", "") },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                        .testTag("dustbin_clear_photo_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = lStr(R.string.action_cancel),
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddMissingDustbinSheet(
    latitude: Double,
    longitude: Double,
    areaLabel: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (binType: DustbinType, landmark: String, photoData: String) -> Unit
) {
    val language = LocalAppLanguage.current
    var selectedType by rememberSaveable { mutableStateOf(DustbinType.WET) }
    var landmark by rememberSaveable(areaLabel) { mutableStateOf(areaLabel.take(120)) }
    var photoPreviewUri by rememberSaveable { mutableStateOf("") }
    var photoData by rememberSaveable { mutableStateOf("") }
    var isCompressing by remember { mutableStateOf(false) }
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = lStr(R.string.map_add_dustbin_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = lStr(R.string.map_add_dustbin_sub),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Auto-locked GPS coordinates display
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, DustbinGreenColor.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GpsFixed,
                        contentDescription = null,
                        tint = DustbinGreenColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = LocationHelper.formatCoords(latitude, longitude),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Bin Type Selection
            Text(
                text = lStr(R.string.map_add_dustbin_type_label),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DustbinType.entries.forEach { bt ->
                    val chipColor = when (bt) {
                        DustbinType.WET -> DustbinGreenColor
                        DustbinType.DRY -> DustbinDryBlue
                        DustbinType.MIXED -> Color(0xFF6B7280)
                    }
                    val selected = selectedType == bt
                    FilterChip(
                        selected = selected,
                        onClick = { selectedType = bt },
                        label = {
                            Text(
                                text = if (language == AppLanguage.TAMIL) bt.labelTa else bt.labelEn,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = chipColor,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("dustbin_type_${bt.name.lowercase()}")
                    )
                }
            }

            // Live Camera / Gallery Photo Capture with Preview
            DustbinPhotoCaptureSection(
                photoData = photoData,
                photoPreviewUri = photoPreviewUri,
                isCompressing = isCompressing,
                onCompressingChange = { isCompressing = it },
                onPhotoChanged = { uri, encoded ->
                    photoPreviewUri = uri
                    photoData = encoded
                }
            )

            // Editable Street / Landmark label
            OutlinedTextField(
                value = landmark,
                onValueChange = { landmark = it.take(160) },
                label = { Text(lStr(R.string.dustbin_landmark_label)) },
                placeholder = { Text(lStr(R.string.map_add_dustbin_note_hint)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dustbin_note_input")
            )

            Button(
                onClick = { onSave(selectedType, landmark.trim(), photoData) },
                enabled = !isSaving && !isCompressing,
                shape = RoundedCornerShape(10.dp),
                contentPadding = SmallButtonDefaults.ContentPadding,
                colors = ButtonDefaults.buttonColors(
                    containerColor = DustbinGreenColor,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = SmallButtonDefaults.MinHeight)
                    .testTag("save_missing_dustbin_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                } else {
                    Icon(Icons.Rounded.AddLocationAlt, contentDescription = null, modifier = Modifier.size(SmallButtonDefaults.IconSize))
                }
                Spacer(modifier = Modifier.width(SmallButtonDefaults.IconSpacing))
                Text(
                    text = lStr(R.string.map_save_dustbin_btn),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportOverflowSheet(
    place: NearbyPlace,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (overflowPhotoData: String) -> Unit
) {
    var photoPreviewUri by rememberSaveable { mutableStateOf("") }
    var photoData by rememberSaveable { mutableStateOf("") }
    var isCompressing by remember { mutableStateOf(false) }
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = DustbinOverflowRed.copy(alpha = 0.14f),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = DustbinOverflowRed
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = lStr(R.string.dustbin_overflow_modal_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DustbinOverflowRed
                    )
                    Text(
                        text = place.name,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Text(
                text = lStr(R.string.dustbin_overflow_modal_sub),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (place.subtitle.isNotBlank()) {
                        Text(
                            text = place.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Text(
                        text = LocationHelper.formatCoords(place.latitude, place.longitude),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            DustbinPhotoCaptureSection(
                photoData = photoData,
                photoPreviewUri = photoPreviewUri,
                isCompressing = isCompressing,
                onCompressingChange = { isCompressing = it },
                onPhotoChanged = { uri, encoded ->
                    photoPreviewUri = uri
                    photoData = encoded
                }
            )

            Button(
                onClick = { onConfirm(photoData) },
                enabled = !isSubmitting && !isCompressing,
                shape = RoundedCornerShape(10.dp),
                contentPadding = SmallButtonDefaults.ContentPadding,
                colors = ButtonDefaults.buttonColors(
                    containerColor = DustbinOverflowRed,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = SmallButtonDefaults.MinHeight)
                    .testTag("confirm_overflow_report_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                } else {
                    Icon(Icons.Rounded.Warning, contentDescription = null, modifier = Modifier.size(SmallButtonDefaults.IconSize))
                }
                Spacer(modifier = Modifier.width(SmallButtonDefaults.IconSpacing))
                Text(
                    text = lStr(R.string.dustbin_overflow_submit_btn),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
        }
    }
}
