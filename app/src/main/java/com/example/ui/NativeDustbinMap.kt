package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Recycling
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.model.DustbinStatus
import com.example.model.HotspotZone
import com.example.model.NearbyPlace
import com.example.model.NearbyPlaceCategory
import com.example.model.VanLocation
import com.example.ui.i18n.lStr
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sinh
import kotlin.math.tan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

internal const val SLIPPY_TILE_SIZE = 256.0
internal const val MIN_MAP_ZOOM = 11f
internal const val MAX_MAP_ZOOM = 18f
private const val MAX_TILE_ZOOM = 16

private val MapGridBg = Color(0xFFE8EEF2)
private val MapGridLine = Color(0xFFD5E0E8)
private val UserLocationBlue = Color(0xFF2563EB)
private val ScrapPinOrange = Color(0xFFEA580C)
private val VanPinTeal = Color(0xFF0F766E)
private val HotspotRed = Color(0xFFDC2626)

internal fun latLngToWorldPx(lat: Double, lon: Double, zoom: Double): Pair<Double, Double> {
    val safeLat = lat.coerceIn(-85.05112878, 85.05112878)
    val scale = SLIPPY_TILE_SIZE * 2.0.pow(zoom)
    val x = (lon + 180.0) / 360.0 * scale
    val latRad = safeLat * PI / 180.0
    val y = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * scale
    return x to y
}

internal fun worldPxToLatLng(worldX: Double, worldY: Double, zoom: Double): Pair<Double, Double> {
    val scale = SLIPPY_TILE_SIZE * 2.0.pow(zoom)
    val lon = (worldX / scale) * 360.0 - 180.0
    val n = PI - 2.0 * PI * (worldY / scale)
    val lat = (180.0 / PI) * atan(sinh(n))
    return lat.coerceIn(-85.05112878, 85.05112878) to lon.coerceIn(-180.0, 180.0)
}

internal object SlippyTileLoader {
    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val memoryCache = object : LruCache<String, Bitmap>(120) {}

    private fun cacheDir(context: Context): File {
        return File(context.cacheDir, "map_tiles_v3").apply {
            if (!exists()) mkdirs()
        }
    }

    fun getMemoryCached(key: String): ImageBitmap? {
        return memoryCache.get(key)?.asImageBitmap()
    }

    private fun tileUrls(z: Int, x: Int, y: Int): List<String> = listOf(
        "https://tile.openstreetmap.org/$z/$x/$y.png",
        "https://a.tile.openstreetmap.fr/hot/$z/$x/$y.png",
        "https://b.tile.openstreetmap.fr/hot/$z/$x/$y.png",
        "https://c.tile.openstreetmap.fr/hot/$z/$x/$y.png"
    )

    suspend fun loadTile(context: Context, z: Int, x: Int, y: Int): ImageBitmap? {
        val key = "v3_${z}_${x}_${y}"
        memoryCache.get(key)?.let { return it.asImageBitmap() }

        return withContext(Dispatchers.IO) {
            val diskFile = File(cacheDir(context), "$key.png")
            if (diskFile.exists() && diskFile.length() > 100L) {
                runCatching {
                    BitmapFactory.decodeFile(diskFile.absolutePath)?.also { bmp ->
                        memoryCache.put(key, bmp)
                        return@withContext bmp.asImageBitmap()
                    }
                }
            }

            for (url in tileUrls(z, x, y)) {
                val bitmap = runCatching {
                    val req = Request.Builder()
                        .url(url)
                        .header("User-Agent", "NammaKuppaiCivicApp/1.0 (+https://nammakuppai.app)")
                        .build()
                    client.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) return@use null
                        val bytes = resp.body?.bytes() ?: return@use null
                        if (bytes.size < 100) return@use null
                        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@use null
                        runCatching { diskFile.writeBytes(bytes) }
                        memoryCache.put(key, decoded)
                        decoded
                    }
                }.getOrNull()
                if (bitmap != null) {
                    return@withContext bitmap.asImageBitmap()
                }
            }
            null
        }
    }
}

@Composable
fun NativeDustbinMap(
    userLat: Double,
    userLon: Double,
    places: List<NearbyPlace>,
    selectedPlaceId: String?,
    onMarkerSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    initialZoom: Float = 15f,
    activeVans: List<VanLocation> = emptyList(),
    hotspotZones: List<HotspotZone> = emptyList()
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var centerLat by remember { mutableDoubleStateOf(userLat) }
    var centerLon by remember { mutableDoubleStateOf(userLon) }
    var zoom by remember { mutableFloatStateOf(initialZoom.coerceIn(MIN_MAP_ZOOM, MAX_MAP_ZOOM)) }

    // Re-center smoothly only when user's GPS coordinate shifts significantly (e.g., first GPS lock or explicit refresh)
    LaunchedEffect(userLat, userLon) {
        val latDelta = kotlin.math.abs(centerLat - userLat)
        val lonDelta = kotlin.math.abs(centerLon - userLon)
        if (latDelta > 0.002 || lonDelta > 0.002) {
            centerLat = userLat
            centerLon = userLon
        }
    }

    val loadedTiles = remember { mutableStateMapOf<String, ImageBitmap>() }
    val requestedTileKeys = remember { mutableSetOf<String>() }

    val pulseTransition = rememberInfiniteTransition(label = "map_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_scale"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_alpha"
    )

    BoxWithConstraints(
        modifier = modifier
            .background(MapGridBg)
            .clipToBounds()
            .testTag("native_dustbin_map")
    ) {
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        val tileZoom = zoom.roundToInt().coerceIn(MIN_MAP_ZOOM.toInt(), MAX_TILE_ZOOM)
        val zoomScale = 2.0.pow(zoom.toDouble() - tileZoom.toDouble()).toFloat()
        val displayTileSizePx = (SLIPPY_TILE_SIZE.toFloat() * zoomScale).coerceAtLeast(64f)
        val maxTileIndex = (1 shl tileZoom) - 1

        val (centerWorldX, centerWorldY) = latLngToWorldPx(centerLat, centerLon, tileZoom.toDouble())
        val topLeftWorldX = centerWorldX - (widthPx / 2f) / zoomScale
        val topLeftWorldY = centerWorldY - (heightPx / 2f) / zoomScale

        val minTileX = floor(topLeftWorldX / SLIPPY_TILE_SIZE).toInt()
        val maxTileX = ceil((topLeftWorldX + widthPx / zoomScale) / SLIPPY_TILE_SIZE).toInt()
        val minTileY = floor(topLeftWorldY / SLIPPY_TILE_SIZE).toInt().coerceAtLeast(0)
        val maxTileY = ceil((topLeftWorldY + heightPx / zoomScale) / SLIPPY_TILE_SIZE).toInt().coerceAtMost(maxTileIndex)

        LaunchedEffect(tileZoom, minTileX, maxTileX, minTileY, maxTileY) {
            val totalTiles = 1 shl tileZoom
            for (ty in minTileY..maxTileY) {
                for (tx in minTileX..maxTileX) {
                    val wrappedX = ((tx % totalTiles) + totalTiles) % totalTiles
                    val key = "v3_${tileZoom}_${wrappedX}_${ty}"
                    if (loadedTiles.containsKey(key)) continue
                    SlippyTileLoader.getMemoryCached(key)?.let { cached ->
                        loadedTiles[key] = cached
                        continue
                    }
                    if (requestedTileKeys.add(key)) {
                        scope.launch {
                            val bmp = SlippyTileLoader.loadTile(context, tileZoom, wrappedX, ty)
                            if (bmp != null) {
                                loadedTiles[key] = bmp
                            } else {
                                requestedTileKeys.remove(key)
                            }
                        }
                    }
                }
            }
        }

        // Interactive tile canvas with pan + pinch zoom
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(tileZoom) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        val curZoom = zoom
                        val newZoom = (curZoom + (ln(gestureZoom.toDouble()).toFloat() / ln(2f)))
                            .coerceIn(MIN_MAP_ZOOM, MAX_MAP_ZOOM)
                        val (cx, cy) = latLngToWorldPx(centerLat, centerLon, curZoom.toDouble())
                        val nextWorldX = cx - pan.x
                        val nextWorldY = cy - pan.y
                        val (newLat, newLon) = worldPxToLatLng(nextWorldX, nextWorldY, curZoom.toDouble())
                        centerLat = newLat
                        centerLon = newLon
                        zoom = newZoom
                    }
                }
        ) {
            // Subtle street-grid backdrop while tiles load (never blank white)
            drawRect(color = MapGridBg)
            val gridStep = 48f
            var gx = ((-centerWorldX.toFloat() * zoomScale) % gridStep + gridStep) % gridStep
            while (gx < size.width) {
                drawLine(
                    color = MapGridLine,
                    start = Offset(gx, 0f),
                    end = Offset(gx, size.height),
                    strokeWidth = 1.2f
                )
                gx += gridStep
            }
            var gy = ((-centerWorldY.toFloat() * zoomScale) % gridStep + gridStep) % gridStep
            while (gy < size.height) {
                drawLine(
                    color = MapGridLine,
                    start = Offset(0f, gy),
                    end = Offset(size.width, gy),
                    strokeWidth = 1.2f
                )
                gy += gridStep
            }

            // Draw downloaded street map tiles
            val totalTiles = 1 shl tileZoom
            val tileDrawSize = ceil(displayTileSizePx).toInt() + 1
            for (ty in minTileY..maxTileY) {
                for (tx in minTileX..maxTileX) {
                    val wrappedX = ((tx % totalTiles) + totalTiles) % totalTiles
                    val key = "v3_${tileZoom}_${wrappedX}_${ty}"
                    val bmp = loadedTiles[key] ?: continue
                    val drawX = ((tx * SLIPPY_TILE_SIZE - topLeftWorldX) * zoomScale).roundToInt()
                    val drawY = ((ty * SLIPPY_TILE_SIZE - topLeftWorldY) * zoomScale).roundToInt()
                    drawImage(
                        image = bmp,
                        dstOffset = IntOffset(drawX, drawY),
                        dstSize = IntSize(tileDrawSize, tileDrawSize)
                    )
                }
            }
        }

        // Helper to project a lat/lon coordinate to viewport pixel offset
        fun projectToScreen(lat: Double, lon: Double): Pair<Float, Float> {
            val (wx, wy) = latLngToWorldPx(lat, lon, tileZoom.toDouble())
            val sx = ((wx - topLeftWorldX) * zoomScale).toFloat()
            val sy = ((wy - topLeftWorldY) * zoomScale).toFloat()
            return sx to sy
        }

        // Red translucent hotspot danger zone circles (3+ repeat dumping complaints within ~250m)
        if (hotspotZones.isNotEmpty()) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(1.5f)
            ) {
                val metersPerPx = (156543.03392 * cos(centerLat * PI / 180.0)) /
                    2.0.pow(zoom.toDouble())
                hotspotZones.forEach { zone ->
                    val (hx, hy) = projectToScreen(zone.centerLat, zone.centerLon)
                    val radiusPx = ((zone.radiusMeters / metersPerPx).toFloat()).coerceIn(28f, 140f)
                    if (hx in -radiusPx..(widthPx + radiusPx) && hy in -radiusPx..(heightPx + radiusPx)) {
                        drawCircle(
                            color = HotspotRed.copy(alpha = 0.22f),
                            radius = radiusPx,
                            center = Offset(hx, hy)
                        )
                        drawCircle(
                            color = HotspotRed.copy(alpha = 0.65f),
                            radius = radiusPx,
                            center = Offset(hx, hy),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f)
                        )
                    }
                }
            }
        }

        // Compute pixel-space spiderfy offsets so green dustbins NEVER swallow the blue GPS dot or overlap each other
        val (userSx, userSy) = projectToScreen(userLat, userLon)
        val minSepPx = with(density) { 40.dp.toPx() }
        val positionedPins = remember(places, centerLat, centerLon, zoom, widthPx, heightPx, userSx, userSy) {
            val occupied = mutableListOf<Offset>()
            if (userSx in -40f..(widthPx + 40f) && userSy in -40f..(heightPx + 40f)) {
                occupied += Offset(userSx, userSy)
            }
            places.mapNotNull { place ->
                val (rawX, rawY) = projectToScreen(place.latitude, place.longitude)
                if (rawX < -60f || rawX > widthPx + 60f || rawY < -60f || rawY > heightPx + 60f) {
                    return@mapNotNull null
                }
                var dispX = rawX
                var dispY = rawY
                val collides = occupied.any { other ->
                    kotlin.math.hypot(dispX - other.x, dispY - other.y) < minSepPx
                }
                if (collides) {
                    // Fan out radially around true coordinate until clear
                    var found = false
                    for (ring in 1..2) {
                        val radius = minSepPx * ring
                        for (step in 0 until 8) {
                            val angle = (step * 45.0 - 45.0) * PI / 180.0
                            val cx = rawX + (cos(angle) * radius).toFloat()
                            val cy = rawY + (kotlin.math.sin(angle) * radius).toFloat()
                            val clear = occupied.none { other ->
                                kotlin.math.hypot(cx - other.x, cy - other.y) < minSepPx * 0.85f
                            }
                            if (clear) {
                                dispX = cx
                                dispY = cy
                                found = true
                                break
                            }
                        }
                        if (found) break
                    }
                }
                occupied += Offset(dispX, dispY)
                Triple(place, Offset(rawX, rawY), Offset(dispX, dispY))
            }
        }

        // Draw subtle tether lines for spiderfied pins
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(1.8f)
        ) {
            positionedPins.forEach { (_, rawPos, dispPos) ->
                if (kotlin.math.hypot(dispPos.x - rawPos.x, dispPos.y - rawPos.y) > 4f) {
                    drawLine(
                        color = Color(0xFF334155).copy(alpha = 0.45f),
                        start = rawPos,
                        end = dispPos,
                        strokeWidth = 2.5f
                    )
                }
            }
        }

        // Interactive color-coded marker pins
        val pinTouchPx = with(density) { 48.dp.toPx() }
        positionedPins.forEach { (place, _, dispPos) ->
            val isSelected = place.id == selectedPlaceId
            val isOverflowing = place.category == NearbyPlaceCategory.PUBLIC_DUSTBIN &&
                place.status == DustbinStatus.OVERFLOWING
            val pinColor = when {
                isOverflowing -> DustbinOverflowRed
                place.category == NearbyPlaceCategory.SCRAP_DEALER -> ScrapPinOrange
                place.category == NearbyPlaceCategory.RECYCLING_CENTER -> DustbinDryBlue
                else -> DustbinGreenColor
            }
            val pinIcon = when {
                isOverflowing -> Icons.Rounded.Warning
                place.category == NearbyPlaceCategory.SCRAP_DEALER -> Icons.Rounded.Storefront
                place.category == NearbyPlaceCategory.RECYCLING_CENTER -> Icons.Rounded.Recycling
                else -> Icons.Rounded.Delete
            }
            val visualSize = if (isSelected) 36.dp else 30.dp

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (dispPos.x - pinTouchPx / 2f).roundToInt(),
                            (dispPos.y - pinTouchPx / 2f).roundToInt()
                        )
                    }
                    .size(48.dp)
                    .zIndex(if (isSelected) 6f else if (isOverflowing) 4f else 2f)
                    .clickable(onClick = { onMarkerSelected(place.id) })
                    .semantics { contentDescription = place.name }
                    .testTag("map_pin_${place.id}"),
                contentAlignment = Alignment.Center
            ) {
                if (isOverflowing) {
                    Canvas(modifier = Modifier.size(44.dp)) {
                        drawCircle(
                            color = DustbinOverflowRed.copy(alpha = pulseAlpha),
                            radius = (size.minDimension * 0.28f) * pulseScale
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(visualSize)
                        .shadow(elevation = if (isSelected) 6.dp else 3.dp, shape = CircleShape)
                        .clip(CircleShape)
                        .background(pinColor)
                        .border(
                            width = if (isSelected) 3.dp else 2.dp,
                            color = Color.White,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = pinIcon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(if (isSelected) 20.dp else 16.dp)
                    )
                }
            }
        }

        // Live garbage van markers
        activeVans.filter { it.active && it.latitude != 0.0 && it.longitude != 0.0 }.forEach { van ->
            val (vx, vy) = projectToScreen(van.latitude, van.longitude)
            if (vx in -48f..(widthPx + 48f) && vy in -48f..(heightPx + 48f)) {
                val vanSizePx = with(density) { 40.dp.toPx() }
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (vx - vanSizePx / 2f).roundToInt(),
                                (vy - vanSizePx / 2f).roundToInt()
                            )
                        }
                        .size(40.dp)
                        .zIndex(9f),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = VanPinTeal,
                        shadowElevation = 5.dp,
                        border = BorderStroke(2.dp, Color.White),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.LocalShipping,
                                contentDescription = van.vehicleLabel.ifBlank { "Garbage Van" },
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Pulsing "You are here" GPS blue marker ALWAYS on top of dustbin pins (zIndex 12f)
        if (userSx in -40f..(widthPx + 40f) && userSy in -40f..(heightPx + 40f)) {
            val dotContainerPx = with(density) { 48.dp.toPx() }
            Canvas(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (userSx - dotContainerPx / 2f).roundToInt(),
                            (userSy - dotContainerPx / 2f).roundToInt()
                        )
                    }
                    .size(48.dp)
                    .zIndex(12f)
            ) {
                val c = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    color = UserLocationBlue.copy(alpha = 0.14f),
                    radius = size.minDimension * 0.48f,
                    center = c
                )
                drawCircle(
                    color = UserLocationBlue.copy(alpha = pulseAlpha),
                    radius = (size.minDimension * 0.24f) * pulseScale,
                    center = c
                )
                drawCircle(color = Color.White, radius = size.minDimension * 0.22f, center = c)
                drawCircle(color = UserLocationBlue, radius = size.minDimension * 0.15f, center = c)
            }
        }

        // Attribution pill (bottom-left)
        Surface(
            color = Color.White.copy(alpha = 0.88f),
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp)
                .zIndex(5f)
        ) {
            Text(
                text = "© OpenStreetMap contributors",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = Color(0xFF334155),
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }

        // Floating zoom + re-center controls (bottom-right, 48.dp touch targets)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
                .zIndex(5f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MapFloatingControlButton(
                icon = Icons.Rounded.Add,
                contentDescription = lStr(R.string.map_zoom_in_cd),
                testTag = "map_zoom_in_btn",
                onClick = { zoom = (zoom + 1f).coerceIn(MIN_MAP_ZOOM, MAX_MAP_ZOOM) }
            )
            MapFloatingControlButton(
                icon = Icons.Rounded.Remove,
                contentDescription = lStr(R.string.map_zoom_out_cd),
                testTag = "map_zoom_out_btn",
                onClick = { zoom = (zoom - 1f).coerceIn(MIN_MAP_ZOOM, MAX_MAP_ZOOM) }
            )
            MapFloatingControlButton(
                icon = Icons.Rounded.MyLocation,
                contentDescription = lStr(R.string.map_recenter_cd),
                iconTint = UserLocationBlue,
                testTag = "map_recenter_btn",
                onClick = {
                    centerLat = userLat
                    centerLon = userLon
                    zoom = 15.5f
                }
            )
        }
    }
}

@Composable
private fun MapFloatingControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit,
    iconTint: Color = Color(0xFF1E293B)
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.96f),
        shadowElevation = 3.dp,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .semantics { this.contentDescription = contentDescription }
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
