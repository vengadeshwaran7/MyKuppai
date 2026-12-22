package com.example.admin

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.location.GpsFetchResult
import com.example.location.LocationHelper
import com.example.media.CivicMediaHelper
import com.example.model.DustbinStatus
import com.example.model.DustbinType
import com.example.model.PublicDustbin
import com.example.ui.DustbinPhotoCaptureSection
import com.example.ui.UiState
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppResources
import com.example.ui.i18n.lStr
import kotlinx.coroutines.launch

private enum class AdminDustbinFilter { ALL, OVERFLOWING }

@Composable
fun AdminDustbinsScreen(
    dustbinsState: UiState<List<PublicDustbin>>,
    onAddOfficialDustbin: (
        binType: DustbinType,
        latitude: Double,
        longitude: Double,
        note: String,
        areaLabel: String,
        photoData: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onMarkResolved: (String) -> Unit,
    onDeleteDustbin: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var filter by rememberSaveable { mutableStateOf(AdminDustbinFilter.ALL) }
    var showAddSheet by rememberSaveable { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    val allBins = (dustbinsState as? UiState.Success)?.data.orEmpty()
    val overflowingCount = remember(allBins) {
        allBins.count { DustbinStatus.fromRaw(it.status) == DustbinStatus.OVERFLOWING }
    }
    val visibleBins = remember(allBins, filter) {
        when (filter) {
            AdminDustbinFilter.ALL -> allBins
            AdminDustbinFilter.OVERFLOWING -> allBins.filter {
                DustbinStatus.fromRaw(it.status) == DustbinStatus.OVERFLOWING
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = lStr(R.string.admin_dustbins_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { showAddSheet = true },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = com.example.ui.SmallButtonDefaults.CompactPadding,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AdminEmeraldOps,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .heightIn(min = com.example.ui.SmallButtonDefaults.MinHeight)
                                .testTag("admin_add_official_dustbin_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddLocationAlt,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = lStr(R.string.admin_dustbins_add_btn),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = filter == AdminDustbinFilter.ALL,
                            onClick = { filter = AdminDustbinFilter.ALL },
                            label = { Text("${lStr(R.string.admin_dustbins_filter_all)} (${allBins.size})") },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("admin_dustbins_filter_all")
                        )
                        FilterChip(
                            selected = filter == AdminDustbinFilter.OVERFLOWING,
                            onClick = { filter = AdminDustbinFilter.OVERFLOWING },
                            label = {
                                Text(
                                    "${lStr(R.string.admin_dustbins_filter_overflow)} ($overflowingCount)",
                                    fontWeight = if (overflowingCount > 0) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AdminCrimsonUrgent,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("admin_dustbins_filter_overflow")
                        )
                    }
                }
            }

            when (dustbinsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = dustbinsState.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
                is UiState.Success -> {
                    if (visibleBins.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = lStr(R.string.admin_dustbins_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(20.dp)
                                )
                            }
                        }
                    } else {
                        items(visibleBins, key = { it.id }) { bin ->
                            AdminDustbinCard(
                                bin = bin,
                                onOpenMaps = {
                                    LocationHelper.openGoogleMapsDirections(context, bin.latitude, bin.longitude)
                                },
                                onMarkResolved = { onMarkResolved(bin.id) },
                                onDelete = { onDeleteDustbin(bin.id) }
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(76.dp)) }
        }
    }

    if (showAddSheet) {
        AdminAddOfficialDustbinSheet(
            isSaving = isSaving,
            onDismiss = { if (!isSaving) showAddSheet = false },
            onSave = { binType, lat, lng, landmark, photoData ->
                isSaving = true
                onAddOfficialDustbin(binType, lat, lng, landmark, landmark, photoData) {
                    isSaving = false
                    showAddSheet = false
                }
            }
        )
    }
}

@Composable
private fun AdminDustbinCard(
    bin: PublicDustbin,
    onOpenMaps: () -> Unit,
    onMarkResolved: () -> Unit,
    onDelete: () -> Unit
) {
    val language = LocalAppLanguage.current
    val binType = DustbinType.fromRaw(bin.binType)
    val isOverflowing = DustbinStatus.fromRaw(bin.status) == DustbinStatus.OVERFLOWING
    val accent = if (isOverflowing) AdminCrimsonUrgent else AdminEmeraldOps
    val photoModel = remember(bin.overflowPhotoData, bin.photoData) {
        CivicMediaHelper.decodePhotoModel(bin.overflowPhotoData.ifBlank { bin.photoData }, "")
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = if (isOverflowing) 2.dp else 1.dp,
            color = if (isOverflowing) AdminCrimsonUrgent else MaterialTheme.colorScheme.outlineVariant
        ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_dustbin_card_${bin.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (photoModel != null) {
                    AsyncImage(
                        model = photoModel,
                        contentDescription = bin.areaLabel,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accent.copy(alpha = 0.14f),
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isOverflowing) Icons.Rounded.Warning else Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = accent.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = lStr(
                                    if (isOverflowing) R.string.dustbin_status_overflowing
                                    else R.string.dustbin_status_normal
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        if (bin.isOfficial) {
                            Surface(
                                color = AdminTealAccent.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = null,
                                        tint = AdminTealAccent,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = lStr(R.string.dustbin_official_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = AdminTealAccent
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = if (language == AppLanguage.TAMIL) binType.labelTa else binType.labelEn,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    val landmarkText = bin.note.ifBlank { bin.areaLabel }
                    if (landmarkText.isNotBlank()) {
                        Text(
                            text = landmarkText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = LocationHelper.formatCoords(bin.latitude, bin.longitude),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("admin_delete_dustbin_${bin.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = lStr(R.string.admin_dustbin_delete_cd),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenMaps,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = com.example.ui.SmallButtonDefaults.CompactPadding,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = com.example.ui.SmallButtonDefaults.MinHeight)
                        .testTag("admin_dustbin_maps_${bin.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Directions,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = lStr(R.string.map_directions_btn),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 2,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isOverflowing) {
                    Button(
                        onClick = onMarkResolved,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = com.example.ui.SmallButtonDefaults.CompactPadding,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AdminEmeraldOps,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = com.example.ui.SmallButtonDefaults.MinHeight)
                            .testTag("admin_mark_resolved_${bin.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = lStr(R.string.admin_dustbins_mark_resolved),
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
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AdminAddOfficialDustbinSheet(
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        binType: DustbinType,
        latitude: Double,
        longitude: Double,
        landmark: String,
        photoData: String
    ) -> Unit
) {
    val context = LocalContext.current
    val appRes = LocalAppResources.current
    val language = LocalAppLanguage.current
    val scope = rememberCoroutineScope()

    var selectedType by rememberSaveable { mutableStateOf(DustbinType.WET) }
    var coordsInput by rememberSaveable { mutableStateOf("") }
    var landmark by rememberSaveable { mutableStateOf("") }
    var photoPreviewUri by rememberSaveable { mutableStateOf("") }
    var photoData by rememberSaveable { mutableStateOf("") }
    var isCompressing by remember { mutableStateOf(false) }
    var isFetchingGps by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    fun fetchGps() {
        isFetchingGps = true
        errorText = null
        scope.launch {
            when (val res = LocationHelper.fetchCurrentAddress(context, language.code)) {
                is GpsFetchResult.Success -> {
                    coordsInput = LocationHelper.formatCoords(res.latitude, res.longitude)
                    if (landmark.isBlank()) {
                        landmark = res.formattedAddress
                            .replace(Regex("""\s*\(-?\d{1,2}\.\d{3,8}\s*,\s*-?\d{1,3}\.\d{3,8}\)\s*$"""), "")
                            .trim()
                            .take(120)
                    }
                }
                GpsFetchResult.Unavailable -> {
                    Toast.makeText(context, appRes.getString(R.string.gps_status_unavailable), Toast.LENGTH_SHORT).show()
                }
                GpsFetchResult.PermissionMissing -> {
                    Toast.makeText(context, appRes.getString(R.string.gps_status_denied), Toast.LENGTH_SHORT).show()
                }
            }
            isFetchingGps = false
        }
    }

    val gpsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) fetchGps()
    }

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
            Text(
                text = lStr(R.string.admin_add_dustbin_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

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
                    val selected = selectedType == bt
                    FilterChip(
                        selected = selected,
                        onClick = { selectedType = bt },
                        label = { Text(if (language == AppLanguage.TAMIL) bt.labelTa else bt.labelEn) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AdminEmeraldOps,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = coordsInput,
                    onValueChange = {
                        coordsInput = it
                        errorText = null
                    },
                    label = { Text(lStr(R.string.admin_dustbin_coords_label)) },
                    placeholder = { Text("13.0827, 80.2707") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_dustbin_coords_input")
                )
                IconButton(
                    onClick = {
                        if (LocationHelper.hasLocationPermission(context)) {
                            fetchGps()
                        } else {
                            gpsLauncher.launch(LocationHelper.LOCATION_PERMISSIONS)
                        }
                    },
                    enabled = !isFetchingGps,
                    modifier = Modifier.testTag("admin_dustbin_detect_gps_button")
                ) {
                    if (isFetchingGps) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.GpsFixed,
                            contentDescription = lStr(R.string.map_use_gps_btn),
                            tint = AdminEmeraldOps
                        )
                    }
                }
            }

            OutlinedTextField(
                value = landmark,
                onValueChange = { landmark = it.take(160) },
                label = { Text(lStr(R.string.dustbin_landmark_label)) },
                placeholder = { Text(lStr(R.string.map_add_dustbin_note_hint)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_dustbin_landmark_input")
            )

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

            errorText?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = AdminCrimsonUrgent
                )
            }

            Button(
                onClick = {
                    val parsed = LocationHelper.extractCoordinates("($coordsInput)")
                        ?: LocationHelper.extractCoordinates(coordsInput)
                    if (parsed == null) {
                        errorText = appRes.getString(R.string.map_dustbin_gps_needed)
                        return@Button
                    }
                    onSave(selectedType, parsed.first, parsed.second, landmark.trim(), photoData)
                },
                enabled = !isSaving && !isCompressing,
                shape = RoundedCornerShape(10.dp),
                contentPadding = com.example.ui.SmallButtonDefaults.ContentPadding,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AdminEmeraldOps,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = com.example.ui.SmallButtonDefaults.MinHeight)
                    .testTag("admin_save_official_dustbin_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                } else {
                    Icon(Icons.Rounded.AddLocationAlt, contentDescription = null, modifier = Modifier.size(com.example.ui.SmallButtonDefaults.IconSize))
                }
                Spacer(modifier = Modifier.width(com.example.ui.SmallButtonDefaults.IconSpacing))
                Text(
                    text = lStr(R.string.admin_dustbin_save_btn),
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
