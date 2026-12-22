package com.example.ui

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationSearching
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Recycling
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.location.GpsFetchResult
import com.example.location.LocationHelper
import com.example.location.OverpassPlacesResult
import com.example.media.CivicMediaHelper
import com.example.model.DustbinRequest
import com.example.model.DustbinRequestStatus
import com.example.model.DustbinStatus
import com.example.model.DustbinType
import com.example.model.HotspotZone
import com.example.model.NearbyPlace
import com.example.model.NearbyPlaceCategory
import com.example.model.PublicDustbin
import com.example.model.VanLocation
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppResources
import com.example.ui.i18n.lStr
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class DustbinsFilter(val labelRes: Int) {
    ALL(R.string.dustbins_filter_all),
    OVERFLOWING(R.string.dustbins_filter_overflowing),
    RECYCLING(R.string.dustbins_filter_recycling)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DustbinsScreen(
    defaultAddress: String,
    nearbyPlacesState: UiState<OverpassPlacesResult>,
    publicDustbinsState: UiState<List<PublicDustbin>>,
    onRefreshNearbyPlaces: (latitude: Double, longitude: Double, forceRefresh: Boolean) -> Unit,
    onUpdateLocalAddress: (String) -> Unit,
    onAddMissingDustbin: (
        binType: DustbinType,
        latitude: Double,
        longitude: Double,
        note: String,
        areaLabel: String,
        photoData: String,
        onComplete: () -> Unit
    ) -> Unit,
    onReportOverflow: (
        place: NearbyPlace,
        overflowPhotoData: String,
        onComplete: () -> Unit
    ) -> Unit,
    modifier: Modifier = Modifier,
    activeVans: List<VanLocation> = emptyList(),
    hotspotZones: List<HotspotZone> = emptyList(),
    myDustbinRequests: List<DustbinRequest> = emptyList(),
    onRateDustbin: (binId: String, stars: Int) -> Unit = { _, _ -> },
    onSubmitDustbinRequest: (
        streetOrWard: String,
        binType: DustbinType,
        reason: String,
        latitude: Double,
        longitude: Double,
        photoData: String,
        onDone: () -> Unit
    ) -> Unit = { _, _, _, _, _, _, done -> done() },
    onMissedPickupAlert: (latitude: Double, longitude: Double, areaLabel: String) -> Unit = { _, _, _ -> },
    onQuickReportDump: () -> Unit = {},
    onQuickOpenWalkie: () -> Unit = {}
) {
    val context = LocalContext.current
    val appRes = LocalAppResources.current
    val language = LocalAppLanguage.current
    val scope = rememberCoroutineScope()

    var address by rememberSaveable(defaultAddress) { mutableStateOf(defaultAddress) }
    var activeFilter by rememberSaveable { mutableStateOf(DustbinsFilter.ALL) }
    var selectedPlaceId by rememberSaveable { mutableStateOf<String?>(null) }
    var showAddDustbinSheet by rememberSaveable { mutableStateOf(false) }
    var showRequestDustbinSheet by rememberSaveable { mutableStateOf(false) }
    var overflowTargetPlace by remember { mutableStateOf<NearbyPlace?>(null) }
    var isFetchingGps by remember { mutableStateOf(false) }
    var isSavingDustbin by remember { mutableStateOf(false) }
    var isReportingOverflow by remember { mutableStateOf(false) }

    val userCoords = remember(address, defaultAddress) {
        LocationHelper.extractCoordinates(address)
            ?: LocationHelper.extractCoordinates(defaultAddress)
    }

    LaunchedEffect(userCoords) {
        val coords = userCoords ?: return@LaunchedEffect
        onRefreshNearbyPlaces(coords.first, coords.second, false)
    }

    fun detectGpsNow() {
        isFetchingGps = true
        scope.launch {
            when (val res = LocationHelper.fetchCurrentAddress(context, language.code)) {
                is GpsFetchResult.Success -> {
                    address = res.formattedAddress
                    onUpdateLocalAddress(res.formattedAddress)
                    onRefreshNearbyPlaces(res.latitude, res.longitude, true)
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
        if (granted) {
            detectGpsNow()
        } else {
            Toast.makeText(context, appRes.getString(R.string.gps_status_denied), Toast.LENGTH_SHORT).show()
        }
    }

    fun requestGps() {
        if (LocationHelper.hasLocationPermission(context)) {
            detectGpsNow()
        } else {
            gpsLauncher.launch(LocationHelper.LOCATION_PERMISSIONS)
        }
    }

    val overpassDustbins = (nearbyPlacesState as? UiState.Success)?.data?.publicDustbins.orEmpty()
    val sharedDustbins = (publicDustbinsState as? UiState.Success)?.data.orEmpty()

    val communityDustbinPlaces = remember(sharedDustbins, userCoords, language) {
        sharedDustbins.mapNotNull { bin ->
            if (bin.latitude !in -90.0..90.0 || bin.longitude !in -180.0..180.0) return@mapNotNull null
            val distance = userCoords?.let {
                LocationHelper.distanceMeters(it.first, it.second, bin.latitude, bin.longitude)
            } ?: 0.0
            val binType = DustbinType.fromRaw(bin.binType)
            val title = if (language == AppLanguage.TAMIL) binType.labelTa else binType.labelEn
            val subtitle = buildString {
                if (bin.note.isNotBlank()) append(bin.note)
                else if (bin.areaLabel.isNotBlank()) append(bin.areaLabel)
                else append(appRes.getString(R.string.map_community_pin_badge))
                if (userCoords != null) {
                    append(" • ")
                    append(LocationHelper.formatDistance(distance))
                }
            }
            NearbyPlace(
                id = "fb_bin_${bin.id}",
                name = title,
                category = NearbyPlaceCategory.PUBLIC_DUSTBIN,
                latitude = bin.latitude,
                longitude = bin.longitude,
                distanceMeters = distance,
                subtitle = subtitle,
                binType = binType,
                isCommunityAdded = true,
                dustbinDocId = bin.id,
                status = DustbinStatus.fromRaw(bin.status),
                photoData = bin.photoData,
                overflowPhotoData = bin.overflowPhotoData,
                isOfficial = bin.isOfficial,
                ratingSum = bin.ratingSum,
                ratingCount = bin.ratingCount
            )
        }
    }

    val allDustbins = remember(overpassDustbins, communityDustbinPlaces, userCoords) {
        (communityDustbinPlaces + overpassDustbins)
            .filter { userCoords == null || it.distanceMeters <= 3200.0 || it.isCommunityAdded }
            .sortedBy { it.distanceMeters }
    }

    val filteredDustbins = remember(activeFilter, allDustbins) {
        when (activeFilter) {
            DustbinsFilter.ALL -> allDustbins
            DustbinsFilter.OVERFLOWING -> allDustbins.filter {
                it.category == NearbyPlaceCategory.PUBLIC_DUSTBIN &&
                    it.status == DustbinStatus.OVERFLOWING
            }
            DustbinsFilter.RECYCLING -> allDustbins.filter {
                it.category == NearbyPlaceCategory.RECYCLING_CENTER ||
                    it.binType == DustbinType.DRY
            }
        }
    }

    val selectedPlace = remember(selectedPlaceId, filteredDustbins) {
        filteredDustbins.firstOrNull { it.id == selectedPlaceId }
    }

    val nearestActiveVan = remember(activeVans, userCoords) {
        val live = activeVans.filter { it.active && it.latitude != 0.0 && it.longitude != 0.0 }
        if (live.isEmpty()) null
        else if (userCoords == null) live.first() to null
        else live.map { van ->
            van to LocationHelper.distanceMeters(userCoords.first, userCoords.second, van.latitude, van.longitude)
        }.minByOrNull { it.second }
    }

    val cleanAreaLabel = remember(address) {
        address
            .replace(Regex("""\s*\(-?\d{1,2}\.\d{3,8}\s*,\s*-?\d{1,3}\.\d{3,8}\)\s*$"""), "")
            .trim()
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Zero-Scroll Quick Action Strip
            item(key = "quick_action_strip") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuickStripChip(
                        icon = Icons.Rounded.ReportProblem,
                        label = lStr(R.string.quick_strip_report),
                        tint = Color(0xFFDC2626),
                        onClick = onQuickReportDump,
                        testTag = "quick_strip_report_btn",
                        modifier = Modifier.weight(1f)
                    )
                    QuickStripChip(
                        icon = Icons.Rounded.NearMe,
                        label = lStr(R.string.quick_strip_nearest),
                        tint = DustbinGreenColor,
                        onClick = {
                            val nearest = filteredDustbins.firstOrNull()
                            if (nearest != null) {
                                selectedPlaceId = nearest.id
                            } else {
                                requestGps()
                            }
                        },
                        testTag = "quick_strip_nearest_btn",
                        modifier = Modifier.weight(1f)
                    )
                    QuickStripChip(
                        icon = Icons.Rounded.Radio,
                        label = lStr(R.string.quick_strip_van_walkie),
                        tint = Color(0xFF0F766E),
                        onClick = onQuickOpenWalkie,
                        testTag = "quick_strip_walkie_btn",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Live Garbage Van Tracker Banner + One-Tap Missed Pickup Alert
            item(key = "live_van_tracker") {
                LiveVanBannerCard(
                    vanInfo = nearestActiveVan,
                    onMissedPickup = {
                        val lat = userCoords?.first ?: 0.0
                        val lon = userCoords?.second ?: 0.0
                        onMissedPickupAlert(lat, lon, cleanAreaLabel.ifBlank { "Current Ward" })
                    }
                )
            }

            // Compact GPS Status Bar
            item(key = "gps_bar") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GpsFixed,
                            contentDescription = null,
                            tint = if (userCoords != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = cleanAreaLabel.ifBlank { lStr(R.string.map_gps_required_title) },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { requestGps() },
                            enabled = !isFetchingGps,
                            modifier = Modifier.testTag("dustbins_refresh_gps_button")
                        ) {
                            if (isFetchingGps) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = lStr(R.string.map_refresh_cd),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // Filter Chips
            item(key = "filters") {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DustbinsFilter.entries.forEach { filter ->
                        val selected = activeFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = {
                                activeFilter = filter
                                selectedPlaceId = null
                            },
                            label = {
                                Text(
                                    text = lStr(filter.labelRes),
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (filter == DustbinsFilter.OVERFLOWING) {
                                    DustbinOverflowRed
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                selectedLabelColor = if (filter == DustbinsFilter.OVERFLOWING) {
                                    Color.White
                                } else {
                                    MaterialTheme.colorScheme.onPrimary
                                }
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("dustbins_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            // Native Interactive Slippy Map (blue GPS dot above pins + spiderfy + vans + hotspots)
            item(key = "map_card") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (userCoords == null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationSearching,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(38.dp)
                            )
                            Text(
                                text = lStr(R.string.map_gps_required_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = lStr(R.string.map_gps_required_sub),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = { requestGps() },
                                enabled = !isFetchingGps,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("dustbins_use_gps_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GpsFixed,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(lStr(R.string.map_use_gps_btn), fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(250.dp)
                            ) {
                                NativeDustbinMap(
                                    userLat = userCoords.first,
                                    userLon = userCoords.second,
                                    places = filteredDustbins,
                                    selectedPlaceId = selectedPlaceId,
                                    onMarkerSelected = { id -> selectedPlaceId = id },
                                    activeVans = activeVans,
                                    hotspotZones = hotspotZones,
                                    modifier = Modifier.fillMaxSize()
                                )

                                if (nearbyPlacesState is UiState.Loading) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .padding(top = 8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            CircularProgressIndicator(modifier = Modifier.size(13.dp), strokeWidth = 2.dp)
                                            Text(
                                                text = lStr(R.string.map_loading_places),
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    }
                                }
                            }

                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                DustbinLegendDot(color = Color(0xFF2563EB), label = lStr(R.string.map_legend_you))
                                DustbinLegendDot(color = DustbinGreenColor, label = lStr(R.string.map_legend_dustbin))
                                DustbinLegendDot(color = DustbinOverflowRed, label = lStr(R.string.dustbin_status_overflowing))
                                DustbinLegendDot(color = Color(0xFF0F766E), label = lStr(R.string.map_legend_van))
                            }
                        }
                    }
                }
            }

            // Selected Pin Popup Card
            if (selectedPlace != null) {
                item(key = "popup_${selectedPlace.id}") {
                    DustbinPinPopupCard(
                        place = selectedPlace,
                        onDirections = {
                            LocationHelper.openGoogleMapsDirections(
                                context,
                                selectedPlace.latitude,
                                selectedPlace.longitude
                            )
                        },
                        onReportOverflow = if (selectedPlace.category == NearbyPlaceCategory.PUBLIC_DUSTBIN) {
                            { overflowTargetPlace = selectedPlace }
                        } else null,
                        onRate = if (selectedPlace.dustbinDocId.isNotBlank()) {
                            { stars -> onRateDustbin(selectedPlace.dustbinDocId, stars) }
                        } else null,
                        onDismiss = { selectedPlaceId = null }
                    )
                }
            }

            // Side-by-side "+ Add Dustbin Here" & "Request Dustbin" buttons
            item(key = "add_or_request_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (userCoords == null) {
                                Toast.makeText(
                                    context,
                                    appRes.getString(R.string.map_dustbin_gps_needed),
                                    Toast.LENGTH_SHORT
                                ).show()
                                requestGps()
                            } else {
                                showAddDustbinSheet = true
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = SmallButtonDefaults.CompactPadding,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DustbinGreenColor,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("dustbin_add_here_btn")
                    ) {
                        Icon(Icons.Rounded.AddLocationAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = lStr(R.string.dustbin_add_here_btn),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }

                    FilledTonalButton(
                        onClick = { showRequestDustbinSheet = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = SmallButtonDefaults.CompactPadding,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("dustbin_request_btn")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = lStr(R.string.dustbin_request_btn),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }
            }

            // My Dustbin Requests status list (synced from Firestore)
            if (myDustbinRequests.isNotEmpty()) {
                item(key = "my_requests_header") {
                    Text(
                        text = lStr(R.string.dustbin_my_requests_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(myDustbinRequests.take(5), key = { "req_${it.id}" }) { req ->
                    DustbinRequestStatusCard(request = req)
                }
            }

            item(key = "dustbins_heading") {
                Text(
                    text = lStr(R.string.map_dustbins_heading),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (filteredDustbins.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = lStr(R.string.map_no_dustbins_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(filteredDustbins.take(30), key = { it.id }) { bin ->
                    DustbinListCard(
                        place = bin,
                        onSelect = { selectedPlaceId = bin.id },
                        onDirections = {
                            LocationHelper.openGoogleMapsDirections(context, bin.latitude, bin.longitude)
                        },
                        onReportOverflow = if (bin.category == NearbyPlaceCategory.PUBLIC_DUSTBIN) {
                            { overflowTargetPlace = bin }
                        } else null,
                        onRate = if (bin.dustbinDocId.isNotBlank()) {
                            { stars -> onRateDustbin(bin.dustbinDocId, stars) }
                        } else null
                    )
                }
            }
        }
    }

    if (showAddDustbinSheet && userCoords != null) {
        val cleanArea = cleanAreaLabel.take(120)
        AddMissingDustbinSheet(
            latitude = userCoords.first,
            longitude = userCoords.second,
            areaLabel = cleanArea,
            isSaving = isSavingDustbin,
            onDismiss = { showAddDustbinSheet = false },
            onSave = { binType, landmark, photoData ->
                isSavingDustbin = true
                onAddMissingDustbin(
                    binType,
                    userCoords.first,
                    userCoords.second,
                    landmark,
                    landmark.ifBlank { cleanArea },
                    photoData
                ) {
                    isSavingDustbin = false
                    showAddDustbinSheet = false
                    activeFilter = DustbinsFilter.ALL
                }
            }
        )
    }

    if (showRequestDustbinSheet) {
        RequestDustbinSheet(
            initialAddress = cleanAreaLabel,
            initialLat = userCoords?.first ?: 0.0,
            initialLon = userCoords?.second ?: 0.0,
            onDismiss = { showRequestDustbinSheet = false },
            onSubmit = { street, binType, reason, lat, lon, photo, done ->
                onSubmitDustbinRequest(street, binType, reason, lat, lon, photo) {
                    done()
                    showRequestDustbinSheet = false
                }
            }
        )
    }

    overflowTargetPlace?.let { targetPlace ->
        ReportOverflowSheet(
            place = targetPlace,
            isSubmitting = isReportingOverflow,
            onDismiss = { if (!isReportingOverflow) overflowTargetPlace = null },
            onConfirm = { overflowPhotoData ->
                isReportingOverflow = true
                onReportOverflow(targetPlace, overflowPhotoData) {
                    isReportingOverflow = false
                    overflowTargetPlace = null
                }
            }
        )
    }
}

@Composable
private fun QuickStripChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = tint.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LiveVanBannerCard(
    vanInfo: Pair<VanLocation, Double?>?,
    onMissedPickup: () -> Unit
) {
    val active = vanInfo != null
    val accent = if (active) Color(0xFF0F766E) else MaterialTheme.colorScheme.outline
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (active) Color(0xFF0F766E).copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_van_tracker_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.LocalShipping,
                contentDescription = null,
                tint = if (active) Color(0xFF0F766E) else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (active) {
                        val van = vanInfo!!.first
                        val tag = if (van.isDemoRoute) " (${lStr(R.string.van_demo_route_tag)})" else ""
                        "${van.vehicleLabel.ifBlank { lStr(R.string.van_live_label) }}$tag"
                    } else {
                        lStr(R.string.van_standby_title)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (active) {
                        val dist = vanInfo!!.second
                        if (dist != null) {
                            val etaMin = (dist / 250.0).toInt().coerceAtLeast(1)
                            lStr(R.string.van_eta_fmt, LocationHelper.formatDistance(dist), etaMin)
                        } else {
                            lStr(R.string.van_active_broadcasting)
                        }
                    } else {
                        lStr(R.string.van_standby_sub)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
            OutlinedButton(
                onClick = onMissedPickup,
                shape = RoundedCornerShape(10.dp),
                contentPadding = SmallButtonDefaults.CompactPadding,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("missed_pickup_btn")
            ) {
                Text(
                    text = lStr(R.string.missed_pickup_btn),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun DustbinStarRatingRow(
    avgRating: Float,
    ratingCount: Long,
    onRate: ((Int) -> Unit)?
) {
    val context = LocalContext.current
    val appRes = LocalAppResources.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        (1..5).forEach { star ->
            val filled = star <= avgRating.toInt()
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(28.dp)
                    .clickable(enabled = onRate != null) {
                        onRate?.invoke(star)
                        Toast.makeText(
                            context,
                            appRes.getString(R.string.dustbin_rated_toast, star),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    .testTag("dustbin_star_$star"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (filled) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = "$star stars",
                    tint = if (filled) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = if (ratingCount > 0L) {
                String.format(Locale.US, "%.1f (%d)", avgRating, ratingCount)
            } else {
                lStr(R.string.dustbin_rate_prompt)
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DustbinRequestStatusCard(request: DustbinRequest) {
    val status = DustbinRequestStatus.fromRaw(request.status)
    val badgeColor = when (status) {
        DustbinRequestStatus.INSTALLED -> DustbinGreenColor
        DustbinRequestStatus.APPROVED -> Color(0xFF0284C7)
        DustbinRequestStatus.REJECTED -> DustbinOverflowRed
        DustbinRequestStatus.PENDING -> Color(0xFFD97706)
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = request.streetOrWard,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${request.binType} • ${request.reason}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
            Surface(shape = RoundedCornerShape(8.dp), color = badgeColor.copy(alpha = 0.16f)) {
                Text(
                    text = status.id,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = badgeColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun RequestDustbinSheet(
    initialAddress: String,
    initialLat: Double,
    initialLon: Double,
    onDismiss: () -> Unit,
    onSubmit: (
        streetOrWard: String,
        binType: DustbinType,
        reason: String,
        latitude: Double,
        longitude: Double,
        photoData: String,
        onDone: () -> Unit
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var street by rememberSaveable { mutableStateOf(initialAddress) }
    var binType by rememberSaveable { mutableStateOf(DustbinType.WET) }
    var reason by rememberSaveable { mutableStateOf("") }
    var photoData by rememberSaveable { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    CivicMediaHelper.compressPhotoToDataUri(context, uri.toString())
                }
                if (encoded.length <= 195_000) photoData = encoded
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = lStr(R.string.dustbin_request_sheet_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = street,
                onValueChange = { street = it.take(160) },
                label = { Text(lStr(R.string.dustbin_request_street_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = lStr(R.string.dustbin_type_label),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DustbinType.entries.forEach { type ->
                    FilterChip(
                        selected = binType == type,
                        onClick = { binType = type },
                        label = { Text(type.id) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it.take(280) },
                label = { Text(lStr(R.string.dustbin_request_reason_label)) },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedButton(
                onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (photoData.isBlank()) lStr(R.string.dustbin_request_attach_photo)
                    else lStr(R.string.dustbin_request_photo_ready)
                )
            }
            Button(
                onClick = {
                    if (street.trim().length < 2) return@Button
                    isSaving = true
                    onSubmit(
                        street.trim(),
                        binType,
                        reason.trim().ifBlank { "Needed for street cleanliness" },
                        initialLat,
                        initialLon,
                        photoData
                    ) { isSaving = false }
                },
                enabled = !isSaving && street.trim().length >= 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("dustbin_request_submit_btn")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(lStr(R.string.dustbin_request_submit_btn), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun DustbinLegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DustbinPinPopupCard(
    place: NearbyPlace,
    onDirections: () -> Unit,
    onReportOverflow: (() -> Unit)?,
    onRate: ((Int) -> Unit)?,
    onDismiss: () -> Unit
) {
    val language = LocalAppLanguage.current
    val isOverflowing = place.category == NearbyPlaceCategory.PUBLIC_DUSTBIN &&
        place.status == DustbinStatus.OVERFLOWING
    val solidAccent = when {
        isOverflowing -> DustbinOverflowRed
        place.category == NearbyPlaceCategory.RECYCLING_CENTER -> DustbinDryBlue
        else -> DustbinGreenColor
    }
    val textAccent = when {
        isOverflowing -> MaterialTheme.colorScheme.error
        place.category == NearbyPlaceCategory.RECYCLING_CENTER -> Color(0xFF38BDF8)
        else -> MaterialTheme.colorScheme.primary
    }
    val typeText = when (place.category) {
        NearbyPlaceCategory.RECYCLING_CENTER -> lStr(R.string.map_legend_recycling)
        NearbyPlaceCategory.SCRAP_DEALER -> lStr(R.string.map_legend_dealer)
        NearbyPlaceCategory.PUBLIC_DUSTBIN -> {
            val bt = place.binType ?: DustbinType.MIXED
            if (language == AppLanguage.TAMIL) bt.labelTa else bt.labelEn
        }
    }
    val photoModel = remember(place.overflowPhotoData, place.photoData) {
        CivicMediaHelper.decodePhotoModel(place.overflowPhotoData.ifBlank { place.photoData }, "")
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, textAccent),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dustbin_pin_popup_card")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (photoModel != null) {
                    AsyncImage(
                        model = photoModel,
                        contentDescription = place.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(color = textAccent.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                            Text(
                                text = "$typeText • ${LocationHelper.formatDistance(place.distanceMeters)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = textAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        if (place.isOfficial) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = lStr(R.string.dustbin_official_badge),
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = place.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (place.subtitle.isNotBlank()) {
                        Text(
                            text = place.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = lStr(R.string.action_cancel))
                }
            }
            if (place.category == NearbyPlaceCategory.PUBLIC_DUSTBIN) {
                DustbinStarRatingRow(
                    avgRating = place.averageRating(),
                    ratingCount = place.ratingCount,
                    onRate = onRate
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onDirections,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = SmallButtonDefaults.CompactPadding,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = solidAccent,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("dustbin_popup_directions_btn")
                ) {
                    Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = lStr(R.string.map_directions_btn),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                }
                if (onReportOverflow != null) {
                    OutlinedButton(
                        onClick = onReportOverflow,
                        enabled = !isOverflowing,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = SmallButtonDefaults.CompactPadding,
                        border = BorderStroke(
                            1.dp,
                            if (isOverflowing) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.error
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("dustbin_popup_overflow_btn")
                    ) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = lStr(
                                if (isOverflowing) R.string.dustbin_status_overflowing
                                else R.string.dustbin_report_overflow_short
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DustbinListCard(
    place: NearbyPlace,
    onSelect: () -> Unit,
    onDirections: () -> Unit,
    onReportOverflow: (() -> Unit)?,
    onRate: ((Int) -> Unit)?
) {
    val isOverflowing = place.category == NearbyPlaceCategory.PUBLIC_DUSTBIN &&
        place.status == DustbinStatus.OVERFLOWING
    val textAccent = when {
        isOverflowing -> MaterialTheme.colorScheme.error
        place.category == NearbyPlaceCategory.RECYCLING_CENTER -> Color(0xFF38BDF8)
        else -> MaterialTheme.colorScheme.primary
    }
    val photoModel = remember(place.overflowPhotoData, place.photoData) {
        CivicMediaHelper.decodePhotoModel(place.overflowPhotoData.ifBlank { place.photoData }, "")
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = if (isOverflowing) 1.5.dp else 1.dp,
            color = if (isOverflowing) MaterialTheme.colorScheme.error.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outlineVariant
        ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .testTag("dustbin_card_${place.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (photoModel != null) {
                    AsyncImage(
                        model = photoModel,
                        contentDescription = place.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = textAccent.copy(alpha = 0.16f),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (place.category == NearbyPlaceCategory.RECYCLING_CENTER) {
                                    Icons.Rounded.Recycling
                                } else {
                                    Icons.Rounded.DeleteOutline
                                },
                                contentDescription = null,
                                tint = textAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = place.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (place.isOfficial) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = lStr(R.string.dustbin_official_badge),
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = place.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (place.category == NearbyPlaceCategory.PUBLIC_DUSTBIN) {
                DustbinStarRatingRow(
                    avgRating = place.averageRating(),
                    ratingCount = place.ratingCount,
                    onRate = onRate
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onDirections,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = SmallButtonDefaults.CompactPadding,
                    border = BorderStroke(1.dp, textAccent.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = textAccent),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("dustbin_directions_${place.id}")
                ) {
                    Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = lStr(R.string.map_directions_btn),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 2,
                        textAlign = TextAlign.Center
                    )
                }
                if (onReportOverflow != null) {
                    OutlinedButton(
                        onClick = onReportOverflow,
                        enabled = !isOverflowing,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = SmallButtonDefaults.CompactPadding,
                        border = BorderStroke(
                            1.dp,
                            if (isOverflowing) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.error
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("dustbin_overflow_btn_${place.id}")
                    ) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = lStr(
                                if (isOverflowing) R.string.dustbin_status_overflowing
                                else R.string.dustbin_report_overflow_short
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 2,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
