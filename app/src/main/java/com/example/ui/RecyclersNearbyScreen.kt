package com.example.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Recycling
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.R
import com.example.location.GpsFetchResult
import com.example.location.LocationHelper
import com.example.location.OverpassPlacesService
import com.example.model.NearbyPlace
import com.example.model.NearbyPlaceCategory
import com.example.ui.i18n.lStr
import kotlinx.coroutines.launch

private data class RecyclerDirectoryEntry(
    val place: NearbyPlace,
    val typeTag: String // Recycling Center, Scrap Dealer, E-Waste, Compost
)

@Composable
fun RecyclersNearbyScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var userLat by remember { mutableDoubleStateOf(13.0827) }
    var userLng by remember { mutableDoubleStateOf(80.2707) }
    var userLabel by remember { mutableStateOf("Chennai Central") }
    var isRefreshing by remember { mutableStateOf(false) }
    var livePlaces by remember { mutableStateOf<List<NearbyPlace>>(emptyList()) }
    var selectedPlaceId by remember { mutableStateOf<String?>(null) }
    var filterTag by remember { mutableStateOf("All") }

    val fallbackRecyclers = remember(userLat, userLng) {
        buildVerifiedLocalRecyclers(userLat, userLng)
    }

    val allRecyclers = remember(livePlaces, fallbackRecyclers) {
        val mappedLive = livePlaces.map { p ->
            val tag = when {
                p.name.contains("e-waste", ignoreCase = true) -> "E-Waste"
                p.name.contains("compost", ignoreCase = true) -> "Compost"
                p.category == NearbyPlaceCategory.SCRAP_DEALER -> "Scrap Dealer"
                else -> "Recycling Center"
            }
            RecyclerDirectoryEntry(p, tag)
        }
        (mappedLive + fallbackRecyclers)
            .distinctBy { it.place.id }
            .sortedBy { it.place.distanceMeters }
    }

    val filtered = remember(allRecyclers, filterTag) {
        if (filterTag == "All") allRecyclers
        else allRecyclers.filter { it.typeTag == filterTag }
    }

    fun fetchNearby(lat: Double, lng: Double, force: Boolean) {
        isRefreshing = true
        scope.launch {
            val res = OverpassPlacesService.fetchNearbyPlaces(lat, lng, forceRefresh = force)
            livePlaces = res.scrapDealers
            isRefreshing = false
        }
    }

    fun detectGpsAndRefresh() {
        isRefreshing = true
        scope.launch {
            when (val gps = LocationHelper.fetchCurrentAddress(context, "en")) {
                is GpsFetchResult.Success -> {
                    userLat = gps.latitude
                    userLng = gps.longitude
                    userLabel = gps.streetAddress.ifBlank { "My Location" }
                    fetchNearby(gps.latitude, gps.longitude, true)
                }
                else -> fetchNearby(userLat, userLng, true)
            }
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) detectGpsAndRefresh() else fetchNearby(userLat, userLng, false)
    }

    LaunchedEffect(Unit) {
        fetchNearby(userLat, userLng, false)
    }

    val filters = remember { listOf("All", "Recycling Center", "Scrap Dealer", "E-Waste", "Compost") }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 780.dp).fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("recyclers_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = lStr(R.string.action_cancel))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = lStr(R.string.recyclers_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = lStr(R.string.recyclers_subtitle, userLabel),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = {
                            permLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        },
                        modifier = Modifier.testTag("recyclers_gps_button")
                    ) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = "Track my GPS location", tint = Color(0xFF059669))
                    }
                    IconButton(
                        onClick = { fetchNearby(userLat, userLng, true) },
                        modifier = Modifier.testTag("recyclers_refresh_button")
                    ) {
                        if (isRefreshing) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh nearby recyclers")
                        }
                    }
                }
            }

            // Interactive Leaflet Tracking Map
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, Color(0xFF059669).copy(alpha = 0.3f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .testTag("recyclers_tracking_map")
                ) {
                    NearbyLeafletMap(
                        userLat = userLat,
                        userLng = userLng,
                        userLabel = userLabel,
                        places = filtered.map { it.place },
                        selectedPlaceId = selectedPlaceId,
                        filterKey = filterTag,
                        onMarkerSelected = { id -> selectedPlaceId = id },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filters.forEach { tag ->
                        FilterChip(
                            selected = filterTag == tag,
                            onClick = { filterTag = tag },
                            label = { Text(tag) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            items(filtered, key = { it.place.id }) { item ->
                val p = item.place
                val isSelected = selectedPlaceId == p.id
                val distText = if (p.distanceMeters >= 1000) {
                    String.format(java.util.Locale.US, "%.1f km", p.distanceMeters / 1000.0)
                } else {
                    "${p.distanceMeters.toInt()} m"
                }
                val accent = when (item.typeTag) {
                    "E-Waste" -> Color(0xFFDC2626)
                    "Compost" -> Color(0xFF15803D)
                    "Scrap Dealer" -> Color(0xFFD97706)
                    else -> Color(0xFF059669)
                }

                Card(
                    onClick = { selectedPlaceId = p.id },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) accent.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(if (isSelected) 2.dp else 1.dp, accent.copy(alpha = if (isSelected) 0.7f else 0.25f)),
                    modifier = Modifier.fillMaxWidth().testTag("recycler_card_${p.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = accent.copy(alpha = 0.14f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Recycling, contentDescription = null, tint = accent)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${item.typeTag} • $distText away",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Text(
                            text = p.subtitle.ifBlank { p.acceptsLabel.ifBlank { item.typeTag } },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val gmm = Uri.parse("google.navigation:q=${p.latitude},${p.longitude}")
                                    val fallback = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${p.latitude},${p.longitude}")
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, gmm)) }
                                        .onFailure {
                                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, fallback)) }
                                        }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = accent),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(lStr(R.string.recyclers_track_route))
                            }
                            if (p.phone.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${p.phone}"))) }
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(lStr(R.string.action_call_now))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun buildVerifiedLocalRecyclers(userLat: Double, userLng: Double): List<RecyclerDirectoryEntry> {
    val templates = listOf(
        Triple("rec_mrf_1", "Anna Nagar Micro Compost & MRF Center", "Recycling Center") to Triple(13.0850, 80.2101, "+91 44 2621 4410"),
        Triple("rec_ewaste_1", "GreenTN Authorized E-Waste Drop-Off", "E-Waste") to Triple(13.0604, 80.2496, "+91 98401 33400"),
        Triple("rec_scrap_1", "Namma Scrap Collective (Dry Waste)", "Scrap Dealer") to Triple(13.0732, 80.2609, "+91 98402 88910"),
        Triple("rec_compost_1", "Adyar Community Khamba Compost Hub", "Compost") to Triple(13.0067, 80.2572, "+91 98407 11220"),
        Triple("rec_mrf_2", "Guindy Industrial Material Recovery Unit", "Recycling Center") to Triple(13.0068, 80.2206, "+91 44 2250 1890")
    )
    return templates.map { (meta, loc) ->
        val (id, name, tag) = meta
        val (lat, lng, phone) = loc
        RecyclerDirectoryEntry(
            place = NearbyPlace(
                id = id,
                name = name,
                category = NearbyPlaceCategory.SCRAP_DEALER,
                latitude = lat,
                longitude = lng,
                distanceMeters = LocationHelper.distanceMeters(userLat, userLng, lat, lng),
                subtitle = "$tag • Verified Namma Kuppai partner",
                phone = phone,
                acceptsLabel = tag,
                isOfficial = true
            ),
            typeTag = tag
        )
    }
}
