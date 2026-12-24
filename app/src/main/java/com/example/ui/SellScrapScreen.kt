package com.example.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.core.content.ContextCompat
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Whatsapp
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.style.TextAlign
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.location.GpsFetchResult
import com.example.location.LocationHelper
import com.example.location.OverpassPlacesResult
import com.example.media.CivicMediaHelper
import com.example.model.ScrapBagSize
import com.example.model.ScrapCatalog
import com.example.model.ScrapDealer
import com.example.model.ScrapPickupRequest
import com.example.model.ScrapVerificationRequest
import com.example.model.ScrapVerificationStatus
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppResources
import com.example.ui.i18n.lStr
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val ScrapDealerOrange = Color(0xFFD97706)
private val WhatsAppGreen = Color(0xFF15803D)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SellScrapScreen(
    defaultAddress: String,
    scrapRequestsState: UiState<List<ScrapPickupRequest>>,
    scrapVerificationsState: UiState<List<ScrapVerificationRequest>>,
    nearbyPlacesState: UiState<OverpassPlacesResult>,
    onRefreshNearbyPlaces: (latitude: Double, longitude: Double, forceRefresh: Boolean) -> Unit,
    onUpdateLocalAddress: (String) -> Unit,
    onRequestPickup: (
        itemsSummary: String,
        bagSize: ScrapBagSize,
        address: String,
        dealer: ScrapDealer,
        photoData: String,
        onComplete: () -> Unit,
        onError: () -> Unit
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appRes = LocalAppResources.current
    val language = LocalAppLanguage.current
    val scope = rememberCoroutineScope()

    var selectedItems by rememberSaveable { mutableStateOf(listOf("Paper")) }
    var selectedBagSize by rememberSaveable { mutableStateOf(ScrapBagSize.MEDIUM) }
    var address by rememberSaveable(defaultAddress) { mutableStateOf(defaultAddress) }
    var selectedDealerId by rememberSaveable { mutableStateOf("") }
    var isFetchingGps by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var isPreparingPhoto by remember { mutableStateOf(false) }
    var scrapPhotoData by rememberSaveable { mutableStateOf("") }
    var pendingCameraPath by remember { mutableStateOf<String?>(null) }

    val scrapPhotoBitmap: ImageBitmap? = remember(scrapPhotoData) {
        decodeScrapPhotoPreview(scrapPhotoData)
    }

    fun compressPickedPhoto(uriOrPath: String) {
        isPreparingPhoto = true
        scope.launch {
            val encoded = withContext(Dispatchers.IO) {
                CivicMediaHelper.compressPhotoToDataUri(context, uriOrPath)
            }
            if (encoded.length in 100..200_000) {
                scrapPhotoData = encoded
            } else {
                Toast.makeText(
                    context,
                    appRes.getString(R.string.scrap_photo_required_error),
                    Toast.LENGTH_SHORT
                ).show()
            }
            isPreparingPhoto = false
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { saved ->
        val path = pendingCameraPath
        pendingCameraPath = null
        if (saved && !path.isNullOrBlank()) {
            compressPickedPhoto(path)
        }
    }

    fun launchCameraCapture() {
        try {
            val (uri, rawPath) = CivicMediaHelper.createCameraPhotoTarget(context)
            pendingCameraPath = rawPath
            takePictureLauncher.launch(uri)
        } catch (_: Exception) {
            Toast.makeText(
                context,
                appRes.getString(R.string.scrap_photo_required_error),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCameraCapture()
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            compressPickedPhoto(uri.toString())
        }
    }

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

    val overpassDealers = (nearbyPlacesState as? UiState.Success)?.data?.scrapDealers.orEmpty()
    val dynamicDealers = remember(overpassDealers) {
        overpassDealers.map { it.toScrapDealer() }
    }
    val activeDealer = dynamicDealers.firstOrNull { it.id == selectedDealerId }
        ?: dynamicDealers.firstOrNull()
    val recentRequests = (scrapRequestsState as? UiState.Success)?.data.orEmpty()
    val verifications = (scrapVerificationsState as? UiState.Success)?.data.orEmpty()
    val hasPendingVerification = remember(verifications) {
        verifications.any { ScrapVerificationStatus.fromRaw(it.status) == ScrapVerificationStatus.PENDING }
    }
    val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val todaySubmittedCount = remember(verifications, todayKey) {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        verifications.count { req ->
            val d = req.createdAt?.toDate() ?: return@count false
            fmt.format(d) == todayKey
        }
    }
    val dailyLimitReached = todaySubmittedCount >= 2

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Compact Today's Approx. Rates
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = lStr(R.string.scrap_rates_heading),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ScrapCatalog.rateItems.forEach { item ->
                            val isSelected = selectedItems.contains(item.nameEn)
                            val label = if (language == AppLanguage.TAMIL) item.nameTa else item.nameEn
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        selectedItems = if (isSelected) {
                                            selectedItems.filterNot { it == item.nameEn }
                                        } else {
                                            selectedItems + item.nameEn
                                        }
                                    }
                                    .testTag("scrap_rate_${item.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = item.ratePerKgLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Dynamic Nearby Scrap Dealers Section (no map or dustbins here)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = lStr(R.string.scrap_dealers_heading),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (userCoords != null) {
                                onRefreshNearbyPlaces(userCoords.first, userCoords.second, true)
                            } else {
                                requestGps()
                            }
                        },
                        enabled = !isFetchingGps,
                        modifier = Modifier.testTag("scrap_dealers_refresh_button")
                    ) {
                        if (isFetchingGps || nearbyPlacesState is UiState.Loading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = if (userCoords != null) Icons.Rounded.Refresh else Icons.Rounded.GpsFixed,
                                contentDescription = lStr(R.string.map_refresh_cd),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            if (dynamicDealers.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scrap_dealers_empty_state")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = lStr(
                                    if (userCoords == null) R.string.map_gps_required_title
                                    else R.string.map_no_dealers_title
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = lStr(
                                    if (userCoords == null) R.string.map_gps_required_sub
                                    else R.string.map_no_dealers_sub
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (userCoords == null) {
                                    Button(
                                        onClick = { requestGps() },
                                        enabled = !isFetchingGps,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("scrap_use_gps_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.GpsFixed,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(lStr(R.string.map_use_gps_btn), fontWeight = FontWeight.Bold)
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        LocationHelper.openGoogleMapsSearchNear(
                                            context = context,
                                            query = "scrap dealer near me",
                                            latitude = userCoords?.first,
                                            longitude = userCoords?.second
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("search_dealers_google_maps_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(lStr(R.string.map_search_google_maps_btn), fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            } else {
                items(dynamicDealers, key = { it.id }) { dealer ->
                    val isSelected = activeDealer?.id == dealer.id
                    ScrapDealerCard(
                        dealer = dealer,
                        selected = isSelected,
                        onSelect = { selectedDealerId = dealer.id },
                        onDirections = if (dealer.latitude != null && dealer.longitude != null) {
                            {
                                LocationHelper.openGoogleMapsDirections(
                                    context,
                                    dealer.latitude,
                                    dealer.longitude
                                )
                            }
                        } else null,
                        onCall = if (dealer.phone.isNotBlank()) {
                            {
                                context.startActivity(
                                    Intent(Intent.ACTION_DIAL, Uri.parse("tel:${dealer.phone}"))
                                )
                            }
                        } else null,
                        onWhatsApp = if (dealer.whatsappDigits.isNotBlank()) {
                            {
                                val msg = buildWhatsAppScrapMessage(
                                    dealerName = dealer.name,
                                    itemsSummary = selectedItems.joinToString(", ").ifBlank { "Dry Scrap" },
                                    bagSize = appRes.getString(selectedBagSize.labelRes),
                                    address = address
                                )
                                val url = "https://wa.me/${dealer.whatsappDigits}?text=${Uri.encode(msg)}"
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                        } else null
                    )
                }
            }

            // Pickup Request Builder Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = lStr(R.string.scrap_select_items),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ScrapCatalog.rateItems.forEach { item ->
                                val selected = selectedItems.contains(item.nameEn)
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        selectedItems = if (selected) {
                                            selectedItems.filterNot { it == item.nameEn }
                                        } else {
                                            selectedItems + item.nameEn
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = if (language == AppLanguage.TAMIL) item.nameTa else item.nameEn,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }

                        Text(
                            text = lStr(R.string.scrap_bag_size_label),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ScrapBagSize.entries.forEach { size ->
                                FilterChip(
                                    selected = selectedBagSize == size,
                                    onClick = { selectedBagSize = size },
                                    label = { Text(lStr(size.labelRes)) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }

                        DoorAddressInputSection(
                            address = address,
                            onAddressChange = { address = it },
                            labelText = lStr(R.string.label_gps_or_address),
                            textFieldTestTag = "scrap_address_input",
                            showMapPickerActions = false
                        )

                        // Scrap Bundle Photo Proof Section (Mandatory for verification)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = lStr(R.string.scrap_photo_proof_heading),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = lStr(R.string.scrap_photo_proof_sub),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                if (scrapPhotoBitmap != null) {
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        Image(
                                            bitmap = scrapPhotoBitmap,
                                            contentDescription = lStr(R.string.scrap_photo_proof_cd),
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(150.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(8.dp)
                                        ) {
                                            IconButton(
                                                onClick = { scrapPhotoData = "" },
                                                modifier = Modifier.testTag("scrap_photo_remove_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = lStr(R.string.action_delete),
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            val granted = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.CAMERA
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (granted) launchCameraCapture()
                                            else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                        },
                                        enabled = !isPreparingPhoto,
                                        contentPadding = SmallButtonDefaults.ContentPadding,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = SmallButtonDefaults.MinHeight)
                                            .longPressHelp(lStr(R.string.dustbin_take_photo_btn))
                                            .testTag("scrap_take_photo_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CameraAlt,
                                            contentDescription = null,
                                            modifier = Modifier.size(SmallButtonDefaults.IconSize)
                                        )
                                        Spacer(modifier = Modifier.width(SmallButtonDefaults.IconSpacing))
                                        Text(
                                            text = lStr(R.string.dustbin_take_photo_btn),
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 2,
                                            textAlign = TextAlign.Center,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        enabled = !isPreparingPhoto,
                                        contentPadding = SmallButtonDefaults.ContentPadding,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = SmallButtonDefaults.MinHeight)
                                            .longPressHelp(lStr(R.string.dustbin_pick_gallery_btn))
                                            .testTag("scrap_pick_gallery_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PhotoLibrary,
                                            contentDescription = null,
                                            modifier = Modifier.size(SmallButtonDefaults.IconSize)
                                        )
                                        Spacer(modifier = Modifier.width(SmallButtonDefaults.IconSpacing))
                                        Text(
                                            text = lStr(R.string.dustbin_pick_gallery_btn),
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 2,
                                            textAlign = TextAlign.Center,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (isPreparingPhoto) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        Text(
                                            text = lStr(R.string.photo_preparing),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }
                        }

                        if (hasPendingVerification || dailyLimitReached) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFFEF3C7),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.HourglassTop,
                                        contentDescription = null,
                                        tint = Color(0xFF92400E),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = lStr(
                                            if (hasPendingVerification) R.string.scrap_limit_pending_error
                                            else R.string.scrap_limit_daily_error
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF92400E),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        val dealerToUse = activeDealer ?: ScrapDealer(
                            id = "local_unlisted",
                            name = appRes.getString(R.string.scrap_generic_dealer),
                            areaLabel = address.take(60),
                            phone = "",
                            whatsappDigits = "",
                            acceptsLabel = "Dry Scrap"
                        )
                        val hasDealerPhone = dealerToUse.whatsappDigits.isNotBlank()

                        Button(
                            onClick = {
                                if (selectedItems.isEmpty()) {
                                    Toast.makeText(
                                        context,
                                        appRes.getString(R.string.scrap_select_item_err),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    return@Button
                                }
                                if (address.trim().length < 3) {
                                    Toast.makeText(
                                        context,
                                        appRes.getString(R.string.err_pickup_address),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    return@Button
                                }
                                if (scrapPhotoData.length < 100) {
                                    Toast.makeText(
                                        context,
                                        appRes.getString(R.string.scrap_photo_required_error),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    return@Button
                                }
                                if (hasPendingVerification) {
                                    Toast.makeText(
                                        context,
                                        appRes.getString(R.string.scrap_limit_pending_error),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    return@Button
                                }
                                if (dailyLimitReached) {
                                    Toast.makeText(
                                        context,
                                        appRes.getString(R.string.scrap_limit_daily_error),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    return@Button
                                }
                                isSubmitting = true
                                val summary = selectedItems.joinToString(", ")
                                val photoSnapshot = scrapPhotoData
                                onRequestPickup(
                                    summary,
                                    selectedBagSize,
                                    address.trim(),
                                    dealerToUse,
                                    photoSnapshot,
                                    {
                                        isSubmitting = false
                                        scrapPhotoData = ""
                                        if (hasDealerPhone) {
                                            val waMessage = buildWhatsAppScrapMessage(
                                                dealerName = dealerToUse.name,
                                                itemsSummary = summary,
                                                bagSize = appRes.getString(selectedBagSize.labelRes),
                                                address = address.trim()
                                            )
                                            val url = "https://wa.me/${dealerToUse.whatsappDigits}?text=${Uri.encode(waMessage)}"
                                            try {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                            } catch (_: Exception) {
                                            }
                                        }
                                    },
                                    {
                                        isSubmitting = false
                                    }
                                )
                            },
                            enabled = !isSubmitting && !isPreparingPhoto && !hasPendingVerification && !dailyLimitReached,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = SmallButtonDefaults.ContentPadding,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = SmallButtonDefaults.MinHeight)
                                .longPressHelp(lStr(R.string.help_lp_scrap_request))
                                .testTag("scrap_request_pickup_button")
                        ) {
                            Icon(
                                imageVector = if (hasDealerPhone) Icons.Rounded.Whatsapp else Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                modifier = Modifier.size(SmallButtonDefaults.IconSize)
                            )
                            Spacer(modifier = Modifier.width(SmallButtonDefaults.IconSpacing))
                            Text(
                                text = lStr(R.string.scrap_submit_verify_btn),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (verifications.isNotEmpty()) {
                item {
                    Text(
                        text = lStr(R.string.scrap_verif_history_heading),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(verifications.take(8), key = { "verif_${it.id}" }) { verif ->
                    val status = ScrapVerificationStatus.fromRaw(verif.status)
                    val (badgeBg, badgeFg, badgeIcon) = when (status) {
                        ScrapVerificationStatus.PENDING -> Triple(
                            Color(0xFFFEF3C7),
                            Color(0xFF92400E),
                            Icons.Rounded.HourglassTop
                        )
                        ScrapVerificationStatus.VERIFIED -> Triple(
                            Color(0xFFDCFCE7),
                            Color(0xFF166534),
                            Icons.Rounded.CheckCircle
                        )
                        ScrapVerificationStatus.REJECTED -> Triple(
                            Color(0xFFFEE2E2),
                            Color(0xFF991B1B),
                            Icons.Rounded.Close
                        )
                    }
                    val badgeLabel = when (status) {
                        ScrapVerificationStatus.VERIFIED -> lStr(R.string.scrap_verif_verified_pts)
                        else -> lStr(status.labelRes)
                    }
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scrap_verif_card_${verif.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = verif.itemsSummary,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = badgeBg
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = badgeIcon,
                                            contentDescription = null,
                                            tint = badgeFg,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = badgeLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = badgeFg
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "${verif.dealerName} • ${lStr(ScrapBagSize.fromRaw(verif.bagSize).labelRes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (verif.adminNote.isNotBlank()) {
                                Text(
                                    text = lStr(R.string.scrap_verif_admin_note, verif.adminNote),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (status == ScrapVerificationStatus.REJECTED) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (recentRequests.isNotEmpty()) {
                item {
                    Text(
                        text = lStr(R.string.scrap_recent_requests),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(recentRequests.take(5), key = { it.id }) { req ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalShipping,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = req.itemsSummary,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${req.dealerName} • ${lStr(ScrapBagSize.fromRaw(req.bagSize).labelRes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(76.dp)) }
        }
    }
}

@Composable
private fun ScrapDealerCard(
    dealer: ScrapDealer,
    selected: Boolean,
    onSelect: () -> Unit,
    onDirections: (() -> Unit)?,
    onCall: (() -> Unit)?,
    onWhatsApp: (() -> Unit)?
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) ScrapDealerOrange else MaterialTheme.colorScheme.outlineVariant
        ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .testTag("scrap_dealer_card_${dealer.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ScrapDealerOrange.copy(alpha = 0.14f),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Storefront,
                            contentDescription = null,
                            tint = ScrapDealerOrange
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = dealer.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = dealer.areaLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (dealer.phone.isNotBlank()) dealer.acceptsLabel
                        else lStr(R.string.scrap_unlisted_phone),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (dealer.phone.isNotBlank()) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = ScrapDealerOrange
                    )
                }
            }
            if (onDirections != null || onCall != null || onWhatsApp != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onDirections != null) {
                        OutlinedButton(
                            onClick = onDirections,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("dealer_directions_${dealer.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Directions,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(lStr(R.string.map_directions_btn), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (onCall != null) {
                        OutlinedButton(
                            onClick = onCall,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .longPressHelp(lStr(R.string.help_lp_scrap_call))
                                .testTag("dealer_call_${dealer.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(lStr(R.string.scrap_call_dealer), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (onWhatsApp != null) {
                        Button(
                            onClick = onWhatsApp,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WhatsAppGreen,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .longPressHelp(lStr(R.string.help_lp_scrap_wa))
                                .testTag("dealer_whatsapp_${dealer.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Whatsapp,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(lStr(R.string.scrap_whatsapp_dealer), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

private fun buildWhatsAppScrapMessage(
    dealerName: String,
    itemsSummary: String,
    bagSize: String,
    address: String
): String = buildString {
    append("Hello $dealerName,")
    append("\nI want to sell dry scrap via NammaKuppai.")
    append("\nItems: $itemsSummary")
    append("\nBundle size: $bagSize")
    append("\nPickup Address: $address")
    LocationHelper.extractCoordinates(address)?.let { (lat, lng) ->
        append("\nMap: https://maps.google.com/?q=$lat,$lng")
    }
}

private fun decodeScrapPhotoPreview(photoData: String): ImageBitmap? {
    if (photoData.isBlank()) return null
    return try {
        val base64Part = photoData.substringAfter("base64,", photoData).trim()
        val bytes = Base64.decode(base64Part, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}
