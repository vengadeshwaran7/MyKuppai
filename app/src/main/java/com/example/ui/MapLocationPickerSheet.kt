package com.example.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.location.GpsFetchResult
import com.example.location.LocationHelper
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppResources
import com.example.ui.i18n.lStr
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DoorAddressInputSection(
    address: String,
    onAddressChange: (String) -> Unit,
    labelText: String,
    textFieldTestTag: String,
    modifier: Modifier = Modifier,
    gpsStatusMessage: String? = null,
    isGpsSuccess: Boolean = false,
    onGpsDetected: ((GpsFetchResult.Success) -> Unit)? = null,
    onOpenMapPickerFirst: Boolean = false,
    showMapPickerActions: Boolean = true,
    showGpsStatusText: Boolean = true
) {
    val context = LocalContext.current
    val appRes = LocalAppResources.current
    val currentLanguage = LocalAppLanguage.current
    val scope = rememberCoroutineScope()

    var showMapPicker by remember { mutableStateOf(false) }
    var isDetectingGps by remember { mutableStateOf(false) }
    var localGpsMessage by remember { mutableStateOf<String?>(null) }
    var localGpsOk by remember { mutableStateOf(false) }

    val extractedCoords = remember(address) { LocationHelper.extractCoordinates(address) }

    fun lockHighAccuracyGps() {
        isDetectingGps = true
        localGpsMessage = null
        scope.launch {
            when (val res = LocationHelper.fetchCurrentAddress(context, currentLanguage.code)) {
                is GpsFetchResult.Success -> {
                    onAddressChange(res.formattedAddress)
                    val accStr = res.accuracyLabel?.let { "$it • ${res.coordsText}" } ?: res.coordsText
                    localGpsMessage = appRes.getString(
                        R.string.gps_status_detected_coords,
                        res.streetAddress,
                        accStr
                    )
                    localGpsOk = true
                    onGpsDetected?.invoke(res)
                }
                GpsFetchResult.Unavailable -> {
                    localGpsMessage = appRes.getString(R.string.gps_status_unavailable)
                    localGpsOk = false
                }
                GpsFetchResult.PermissionMissing -> {
                    localGpsMessage = appRes.getString(R.string.gps_status_denied)
                    localGpsOk = false
                }
            }
            isDetectingGps = false
        }
    }

    val gpsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            lockHighAccuracyGps()
        } else {
            localGpsMessage = appRes.getString(R.string.gps_status_denied)
            localGpsOk = false
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = address,
            onValueChange = { onAddressChange(it.take(160)) },
            label = { Text(labelText) },
            maxLines = 2,
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            if (LocationHelper.hasLocationPermission(context)) {
                                lockHighAccuracyGps()
                            } else {
                                gpsPermissionLauncher.launch(LocationHelper.LOCATION_PERMISSIONS)
                            }
                        },
                        enabled = !isDetectingGps,
                        modifier = Modifier
                            .longPressHelp(lStr(R.string.help_lp_gps))
                            .testTag("${textFieldTestTag}_gps_btn")
                    ) {
                        if (isDetectingGps) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.MyLocation,
                                contentDescription = lStr(R.string.action_use_gps_location),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (showMapPickerActions) {
                        IconButton(
                            onClick = { showMapPicker = true },
                            modifier = Modifier.testTag("${textFieldTestTag}_map_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Map,
                                contentDescription = lStr(R.string.action_pick_on_maps),
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag(textFieldTestTag)
        )

        if (extractedCoords != null) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GpsFixed,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = lStr(
                            R.string.map_picker_coords_chip,
                            LocationHelper.formatCoords(extractedCoords.first, extractedCoords.second)
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        val effectiveStatus = localGpsMessage ?: gpsStatusMessage
        val effectiveOk = if (localGpsMessage != null) localGpsOk else isGpsSuccess
        if (isDetectingGps) {
            Text(
                text = lStr(R.string.gps_detecting),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        } else if (!effectiveStatus.isNullOrBlank() && (showGpsStatusText || !effectiveOk)) {
            Text(
                text = effectiveStatus,
                style = MaterialTheme.typography.bodySmall,
                color = if (effectiveOk) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }

        if (showMapPickerActions) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilledTonalButton(
                    onClick = { showMapPicker = true },
                    contentPadding = SmallButtonDefaults.ContentPadding,
                    modifier = Modifier.testTag("${textFieldTestTag}_pick_on_maps")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Map,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = lStr(R.string.action_pick_on_maps),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }

                OutlinedButton(
                    onClick = {
                        LocationHelper.openInGoogleMaps(
                            context = context,
                            latitude = extractedCoords?.first,
                            longitude = extractedCoords?.second,
                            queryAddress = address
                        )
                    },
                    contentPadding = SmallButtonDefaults.ContentPadding,
                    modifier = Modifier.testTag("${textFieldTestTag}_open_gmaps")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = lStr(R.string.action_open_google_maps),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    }

    if (showMapPicker) {
        MapLocationPickerSheet(
            initialAddress = address,
            onDismiss = { showMapPicker = false },
            onLocationSelected = { result ->
                onAddressChange(result.formattedAddress)
                val accStr = result.accuracyLabel?.let { "$it • ${result.coordsText}" } ?: result.coordsText
                localGpsMessage = appRes.getString(
                    R.string.gps_status_detected_coords,
                    result.streetAddress,
                    accStr
                )
                localGpsOk = true
                onGpsDetected?.invoke(result)
                showMapPicker = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MapLocationPickerSheet(
    initialAddress: String,
    onDismiss: () -> Unit,
    onLocationSelected: (GpsFetchResult.Success) -> Unit
) {
    val context = LocalContext.current
    val appRes = LocalAppResources.current
    val currentLanguage = LocalAppLanguage.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val initialCoords = remember(initialAddress) { LocationHelper.extractCoordinates(initialAddress) }
    var searchInput by remember(initialAddress) { mutableStateOf(initialAddress) }
    var selectedCandidate by remember(initialAddress) {
        mutableStateOf(
            initialCoords?.let { (lat, lng) ->
                val streetOnly = initialAddress
                    .replace(Regex("""\s*\(-?\d{1,2}\.\d{3,8}\s*,\s*-?\d{1,3}\.\d{3,8}\)\s*$"""), "")
                    .trim()
                    .ifBlank { LocationHelper.formatCoords(lat, lng) }
                GpsFetchResult.Success(
                    formattedAddress = LocationHelper.formatAddressWithCoords(streetOnly, lat, lng),
                    streetAddress = streetOnly,
                    latitude = lat,
                    longitude = lng,
                    accuracyMeters = null
                )
            }
        )
    }
    var searchResults by remember { mutableStateOf<List<GpsFetchResult.Success>>(emptyList()) }
    var isWorking by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    fun lockGps() {
        isWorking = true
        statusMessage = null
        scope.launch {
            when (val res = LocationHelper.fetchCurrentAddress(context, currentLanguage.code)) {
                is GpsFetchResult.Success -> {
                    selectedCandidate = res
                    searchInput = res.formattedAddress
                    searchResults = emptyList()
                    val accStr = res.accuracyLabel?.let { "$it • ${res.coordsText}" } ?: res.coordsText
                    statusMessage = appRes.getString(
                        R.string.gps_status_detected_coords,
                        res.streetAddress,
                        accStr
                    )
                }
                GpsFetchResult.Unavailable -> {
                    statusMessage = appRes.getString(R.string.gps_status_unavailable)
                }
                GpsFetchResult.PermissionMissing -> {
                    statusMessage = appRes.getString(R.string.gps_status_denied)
                }
            }
            isWorking = false
        }
    }

    val gpsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            lockGps()
        } else {
            statusMessage = appRes.getString(R.string.gps_status_denied)
        }
    }

    fun runSearch(rawQuery: String) {
        val clean = rawQuery.trim()
        if (clean.isBlank()) return
        isWorking = true
        statusMessage = null
        scope.launch {
            val matches = LocationHelper.searchAddressWithCoordinates(
                context = context,
                query = clean,
                languageCode = currentLanguage.code
            )
            searchResults = matches
            if (matches.isNotEmpty()) {
                selectedCandidate = matches.first()
                statusMessage = null
            } else {
                statusMessage = appRes.getString(R.string.map_picker_no_results)
            }
            isWorking = false
        }
    }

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
                text = lStr(R.string.map_picker_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = lStr(R.string.map_picker_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = {
                        LocationHelper.openInGoogleMaps(
                            context = context,
                            latitude = selectedCandidate?.latitude,
                            longitude = selectedCandidate?.longitude,
                            queryAddress = searchInput
                        )
                    },
                    contentPadding = SmallButtonDefaults.ContentPadding,
                    modifier = Modifier.testTag("map_picker_open_google_maps")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = lStr(R.string.map_picker_open_google_maps_btn),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }

                FilledTonalButton(
                    onClick = {
                        if (LocationHelper.hasLocationPermission(context)) {
                            lockGps()
                        } else {
                            gpsLauncher.launch(LocationHelper.LOCATION_PERMISSIONS)
                        }
                    },
                    enabled = !isWorking,
                    contentPadding = SmallButtonDefaults.ContentPadding,
                    modifier = Modifier
                        .longPressHelp(lStr(R.string.help_lp_gps))
                        .testTag("map_picker_lock_gps")
                ) {
                    if (isWorking) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.GpsFixed,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = lStr(R.string.map_picker_live_gps_btn),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = lStr(R.string.map_picker_open_maps_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }

            OutlinedTextField(
                value = searchInput,
                onValueChange = { value ->
                    searchInput = value.take(240)
                    val parsed = LocationHelper.extractCoordinates(value)
                    if (parsed != null) {
                        runSearch(value)
                    }
                },
                label = { Text(lStr(R.string.map_picker_search_label)) },
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("map_picker_search_input")
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilledTonalButton(
                    onClick = { runSearch(searchInput) },
                    enabled = !isWorking && searchInput.trim().length >= 2,
                    contentPadding = SmallButtonDefaults.ContentPadding,
                    modifier = Modifier.testTag("map_picker_find_button")
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = lStr(R.string.map_picker_search_btn),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }

                OutlinedButton(
                    onClick = {
                        val pasted = clipboard.getText()?.text?.trim().orEmpty()
                        if (pasted.isNotBlank()) {
                            searchInput = pasted.take(240)
                            runSearch(pasted)
                        }
                    },
                    enabled = !isWorking,
                    contentPadding = SmallButtonDefaults.ContentPadding,
                    modifier = Modifier.testTag("map_picker_paste_button")
                ) {
                    Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = lStr(R.string.map_picker_paste_clipboard_btn),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }

            if (!statusMessage.isNullOrBlank()) {
                Text(
                    text = statusMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selectedCandidate != null) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    }
                )
            }

            if (searchResults.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    searchResults.forEach { candidate ->
                        val isSelected = selectedCandidate?.coordsText == candidate.coordsText
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                            border = if (isSelected) {
                                BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                            } else {
                                null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedCandidate = candidate }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = candidate.streetAddress,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = lStr(R.string.map_picker_coords_chip, candidate.coordsText),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            selectedCandidate?.let { picked ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = lStr(R.string.map_picker_selected_preview),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = picked.formattedAddress,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        val accuracyNote = picked.accuracyLabel?.let { acc ->
                            lStr(R.string.gps_status_coords_accuracy, picked.coordsText, acc)
                        } ?: lStr(R.string.map_picker_coords_chip, picked.coordsText)
                        Text(
                            text = accuracyNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    contentPadding = SmallButtonDefaults.ContentPadding
                ) {
                    Text(
                        text = lStr(R.string.action_cancel),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        val toReturn = selectedCandidate ?: searchInput.trim().takeIf { it.length >= 3 }?.let { txt ->
                            val coords = LocationHelper.extractCoordinates(txt)
                            if (coords != null) {
                                GpsFetchResult.Success(
                                    formattedAddress = LocationHelper.formatAddressWithCoords(txt, coords.first, coords.second),
                                    streetAddress = txt,
                                    latitude = coords.first,
                                    longitude = coords.second,
                                    accuracyMeters = null
                                )
                            } else {
                                null
                            }
                        }
                        if (toReturn != null) {
                            onLocationSelected(toReturn)
                        }
                    },
                    enabled = selectedCandidate != null,
                    contentPadding = SmallButtonDefaults.ContentPadding,
                    modifier = Modifier.testTag("map_picker_confirm_button")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = lStr(R.string.map_picker_confirm_btn),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    }
}
