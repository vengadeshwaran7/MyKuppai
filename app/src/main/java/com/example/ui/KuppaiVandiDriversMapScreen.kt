package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.KuppaiDriverItem
import com.example.data.local.SuperAppExtendedStore
import com.example.location.GpsFetchResult
import com.example.location.LocationHelper
import com.example.ui.i18n.lStr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val ROUTE_ANCHOR_POINTS = listOf(
    Offset(0.16f, 0.78f),
    Offset(0.34f, 0.56f),
    Offset(0.56f, 0.48f),
    Offset(0.76f, 0.28f),
    Offset(0.86f, 0.22f)
)

@Composable
fun KuppaiVandiDriversMapScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val state by SuperAppExtendedStore.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { SuperAppExtendedStore.ensureLoaded(context) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var selectedDriverId by rememberSaveable { mutableStateOf(state.kuppaiDrivers.firstOrNull()?.id ?: "") }
    val selectedDriver = state.kuppaiDrivers.firstOrNull { it.id == selectedDriverId } ?: state.kuppaiDrivers.firstOrNull()

    var isBroadcastingPhoneGps by rememberSaveable { mutableStateOf(false) }
    var userLatLng by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var showAddDriverDialog by remember { mutableStateOf(false) }

    val gpsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants.values.any { it }
        if (granted) {
            isBroadcastingPhoneGps = true
            scope.launch { snackbarHostState.showSnackbar("Phone GPS permission granted — broadcasting live location!") }
        } else {
            scope.launch { snackbarHostState.showSnackbar("Location permission required to broadcast driver phone GPS.") }
        }
    }

    // Real Phone GPS loop when broadcasting is enabled
    LaunchedEffect(isBroadcastingPhoneGps, selectedDriver?.id) {
        val targetId = selectedDriver?.id ?: return@LaunchedEffect
        while (isBroadcastingPhoneGps) {
            when (val res = LocationHelper.fetchCurrentAddress(context, "en")) {
                is GpsFetchResult.Success -> {
                    userLatLng = res.latitude to res.longitude
                    SuperAppExtendedStore.updateDriverLocation(
                        context = context,
                        driverId = targetId,
                        latitude = res.latitude,
                        longitude = res.longitude,
                        isLiveGps = true,
                        speedKmph = 20
                    )
                }
                is GpsFetchResult.PermissionMissing -> {
                    isBroadcastingPhoneGps = false
                    snackbarHostState.showSnackbar("Grant GPS permission to broadcast driver phone position.")
                }
                is GpsFetchResult.Unavailable -> {
                    snackbarHostState.showSnackbar("Waiting for GPS signal on device...")
                }
            }
            delay(6000L)
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 780.dp).fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("drivers_map_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = lStr(R.string.action_cancel))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(lStr(R.string.drivers_gps_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Text(lStr(R.string.drivers_gps_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = { showAddDriverDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF104926)),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("add_kuppai_driver_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Driver")
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Rapido-Style Live Movement Map
                item {
                    RapidoStyleLiveTrackMap(
                        drivers = state.kuppaiDrivers,
                        selectedDriver = selectedDriver,
                        userLatLng = userLatLng,
                        isBroadcastingPhoneGps = isBroadcastingPhoneGps,
                        onSelectDriver = { selectedDriverId = it.id }
                    )
                }

                // Selected Driver Rapido-Style Action Card + Phone GPS Broadcast
                selectedDriver?.let { drv ->
                    val distText = userLatLng?.let { (uLat, uLng) ->
                        val meters = LocationHelper.distanceMeters(uLat, uLng, drv.latitude, drv.longitude)
                        LocationHelper.formatDistance(meters)
                    } ?: "Live Ward Telemetry"
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF104926)),
                            modifier = Modifier.fillMaxWidth().testTag("rapido_driver_bottom_card")
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Surface(shape = CircleShape, color = Color(0xFFFACC15), modifier = Modifier.size(46.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.LocalShipping, contentDescription = null, tint = Color(0xFF104926))
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${drv.name} • ${drv.vehicleNumber}", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.ExtraBold)
                                        Text("${drv.ward} • ${drv.routeName}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF64E39B), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("GPS: ${LocationHelper.formatCoords(drv.latitude, drv.longitude)} • $distText", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                                    }
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            if (isBroadcastingPhoneGps) {
                                                isBroadcastingPhoneGps = false
                                            } else if (LocationHelper.hasLocationPermission(context)) {
                                                isBroadcastingPhoneGps = true
                                            } else {
                                                gpsPermissionLauncher.launch(LocationHelper.LOCATION_PERMISSIONS)
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isBroadcastingPhoneGps) Color(0xFFEF4444) else Color(0xFFFACC15),
                                            contentColor = if (isBroadcastingPhoneGps) Color.White else Color(0xFF111827)
                                        ),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("driver_broadcast_gps_btn")
                                    ) {
                                        Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (isBroadcastingPhoneGps) lStr(R.string.drivers_stop_gps) else lStr(R.string.drivers_broadcast_gps),
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            if (drv.phone.isNotBlank()) {
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${drv.phone}")))
                                                }
                                            }
                                        },
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("driver_call_btn")
                                    ) {
                                        Icon(Icons.Rounded.Call, contentDescription = lStr(R.string.action_call_now), modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(lStr(R.string.action_call_now))
                                    }
                                }
                            }
                        }
                    }
                }

                // Driver Roster List (switch active tracked driver or remove)
                item {
                    Text("Kuppai Vandi Drivers (${state.kuppaiDrivers.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                items(state.kuppaiDrivers, key = { it.id }) { drv ->
                    val isSelected = selectedDriver?.id == drv.id
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) Color(0xFF059669) else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().clickable { selectedDriverId = drv.id }.testTag("driver_row_${drv.id}")
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.GpsFixed, contentDescription = null, tint = if (drv.isLiveGps) Color(0xFF059669) else Color.Gray)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${drv.name} (${drv.vehicleNumber})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                                Text("${drv.ward} • ${drv.routeName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${drv.speedKmph} km/h • ${LocationHelper.formatCoords(drv.latitude, drv.longitude)}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF059669))
                            }
                            if (state.kuppaiDrivers.size > 1) {
                                IconButton(onClick = { SuperAppExtendedStore.deleteKuppaiDriver(context, drv.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = lStr(R.string.action_delete), tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }

    if (showAddDriverDialog) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var vehicle by remember { mutableStateOf("TN-01-NK-") }
        var ward by remember { mutableStateOf("Ward 14") }
        var route by remember { mutableStateOf("Main Market Loop") }
        AlertDialog(
            onDismissRequest = { showAddDriverDialog = false },
            title = { Text("Add Kuppai Vandi Driver", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Driver Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("driver_name_input"))
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Mobile Number (for GPS & Call) *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("driver_phone_input"))
                    OutlinedTextField(value = vehicle, onValueChange = { vehicle = it }, label = { Text("Vehicle Number *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("driver_vehicle_input"))
                    OutlinedTextField(value = ward, onValueChange = { ward = it }, label = { Text("Assigned Ward") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = route, onValueChange = { route = it }, label = { Text("Collection Route") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank() && vehicle.isNotBlank(),
                    onClick = {
                        SuperAppExtendedStore.addKuppaiDriver(
                            context = context,
                            name = name,
                            phone = phone,
                            vehicleNumber = vehicle,
                            ward = ward,
                            routeName = route,
                            latitude = userLatLng?.first ?: 13.0850,
                            longitude = userLatLng?.second ?: 80.2101
                        )
                        showAddDriverDialog = false
                        scope.launch { snackbarHostState.showSnackbar("Kuppai Vandi driver added to live map!") }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("save_kuppai_driver_btn")
                ) { Text("Save Driver") }
            },
            dismissButton = { TextButton(onClick = { showAddDriverDialog = false }) { Text(lStr(R.string.action_cancel)) } }
        )
    }
}

@Composable
private fun RapidoStyleLiveTrackMap(
    drivers: List<KuppaiDriverItem>,
    selectedDriver: KuppaiDriverItem?,
    userLatLng: Pair<Double, Double>?,
    isBroadcastingPhoneGps: Boolean,
    onSelectDriver: (KuppaiDriverItem) -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "rapidoBeacon")
    val pulseRadiusFactor by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 2.4f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "alpha"
    )

    val normCoords = remember(selectedDriver?.latitude, selectedDriver?.longitude) {
        if (selectedDriver == null) Offset(0.5f, 0.5f)
        else {
            val nx = (((selectedDriver.longitude - 80.17) / 0.14).toFloat()).coerceIn(0.12f, 0.88f)
            val ny = (1f - ((selectedDriver.latitude - 12.97) / 0.16).toFloat()).coerceIn(0.15f, 0.85f)
            Offset(nx, ny)
        }
    }
    val animX by animateFloatAsState(targetValue = normCoords.x, animationSpec = tween(850), label = "vanX")
    val animY by animateFloatAsState(targetValue = normCoords.y, animationSpec = tween(850), label = "vanY")

    Card(
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.5.dp, Color(0xFF059669)),
        modifier = Modifier.fillMaxWidth().height(310.dp).testTag("rapido_style_map_canvas")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Rapido dark emerald-charcoal street map surface
                drawRect(color = Color(0xFF0E1713))

                // City blocks
                val blockColor = Color(0xFF17261F)
                for (r in 0..4) {
                    for (c in 0..5) {
                        drawRoundRect(
                            color = blockColor,
                            topLeft = Offset(c * (w / 5.5f) + 12f, r * (h / 4.2f) + 14f),
                            size = Size(w / 7f, h / 5.5f),
                            cornerRadius = CornerRadius(14f, 14f)
                        )
                    }
                }

                // Arterial road grid
                val roadColor = Color(0xFF283E33)
                for (i in 1..4) {
                    drawLine(roadColor, Offset(0f, h * i / 5f), Offset(w, h * i / 5f), strokeWidth = 10f)
                    drawLine(roadColor, Offset(w * i / 5f, 0f), Offset(w * i / 5f, h), strokeWidth = 10f)
                }

                // Route polyline (Rapido yellow + glow)
                val path = Path().apply {
                    val first = ROUTE_ANCHOR_POINTS.first()
                    moveTo(first.x * w, first.y * h)
                    ROUTE_ANCHOR_POINTS.drop(1).forEach { pt ->
                        lineTo(pt.x * w, pt.y * h)
                    }
                }
                drawPath(path, color = Color(0xFFFACC15).copy(alpha = 0.28f), style = Stroke(width = 18f, cap = StrokeCap.Round))
                drawPath(
                    path,
                    color = Color(0xFFFACC15),
                    style = Stroke(width = 7f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 10f)))
                )

                // Pickup stops along route
                ROUTE_ANCHOR_POINTS.forEachIndexed { idx, pt ->
                    val px = pt.x * w
                    val py = pt.y * h
                    drawCircle(Color(0xFF64E39B), radius = 10f, center = Offset(px, py))
                    drawCircle(Color(0xFF0E1713), radius = 5f, center = Offset(px, py))
                }

                // User device pin if known
                userLatLng?.let { (uLat, uLng) ->
                    val ux = (((uLng - 80.17) / 0.14).toFloat()).coerceIn(0.1f, 0.9f) * w
                    val uy = (1f - ((uLat - 12.97) / 0.16).toFloat()).coerceIn(0.12f, 0.88f) * h
                    drawCircle(Color(0xFF38BDF8).copy(alpha = 0.28f), radius = 24f, center = Offset(ux, uy))
                    drawCircle(Color(0xFF38BDF8), radius = 10f, center = Offset(ux, uy))
                }

                // Other fleet dots
                drivers.filter { it.id != selectedDriver?.id }.forEach { other ->
                    val ox = (((other.longitude - 80.17) / 0.14).toFloat()).coerceIn(0.12f, 0.88f) * w
                    val oy = (1f - ((other.latitude - 12.97) / 0.16).toFloat()).coerceIn(0.15f, 0.85f) * h
                    drawCircle(Color(0xFF64E39B).copy(alpha = 0.7f), radius = 11f, center = Offset(ox, oy))
                }

                // Active animated Rapido-style vehicle marker + beacon
                val vx = animX * w
                val vy = animY * h
                drawCircle(
                    color = Color(0xFFFACC15).copy(alpha = pulseAlpha),
                    radius = 22f * pulseRadiusFactor,
                    center = Offset(vx, vy)
                )
                rotate(degrees = selectedDriver?.headingDeg ?: 45f, pivot = Offset(vx, vy)) {
                    drawRoundRect(
                        color = Color(0xFFFACC15),
                        topLeft = Offset(vx - 16f, vy - 24f),
                        size = Size(32f, 48f),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                    drawRoundRect(
                        color = Color(0xFF104926),
                        topLeft = Offset(vx - 10f, vy - 15f),
                        size = Size(20f, 16f),
                        cornerRadius = CornerRadius(5f, 5f)
                    )
                }
            }

            // Top Rapido-style Live Telemetry Pill
            selectedDriver?.let { drv ->
                val etaMin = ((4 + (drv.routeStepIndex % 3))).coerceIn(2, 12)
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xFF111827).copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, Color(0xFFFACC15)),
                    modifier = Modifier.align(Alignment.TopCenter).padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isBroadcastingPhoneGps || drv.isLiveGps) Color(0xFF22C55E) else Color(0xFFF59E0B),
                            modifier = Modifier.size(9.dp)
                        ) {}
                        Text(
                            text = if (isBroadcastingPhoneGps) "PHONE GPS LIVE • ${drv.vehicleNumber} • ${drv.speedKmph} km/h"
                            else "LIVE • ${drv.vehicleNumber} • ~$etaMin min • ${drv.speedKmph} km/h",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            // Bottom quick driver switch pills
            Row(
                modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                drivers.take(3).forEach { drv ->
                    val chosen = drv.id == selectedDriver?.id
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (chosen) Color(0xFFFACC15) else Color(0xFF111827).copy(alpha = 0.85f),
                        modifier = Modifier.clickable { onSelectDriver(drv) }
                    ) {
                        Text(
                            text = drv.name.substringBefore(" "),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (chosen) Color(0xFF111827) else Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}
