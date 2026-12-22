package com.example.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

sealed interface GpsFetchResult {
    data class Success(
        val formattedAddress: String,
        val streetAddress: String,
        val latitude: Double,
        val longitude: Double,
        val accuracyMeters: Float? = null
    ) : GpsFetchResult {
        val coordsText: String
            get() = LocationHelper.formatCoords(latitude, longitude)

        val accuracyLabel: String?
            get() = accuracyMeters?.let { "±${it.roundToInt().coerceAtLeast(1)}m" }
    }

    data object Unavailable : GpsFetchResult
    data object PermissionMissing : GpsFetchResult
}

object LocationHelper {

    val LOCATION_PERMISSIONS = arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )

    private val MAP_AT_REGEX = Regex("""@(-?\d+(?:\.\d+)?),\s*(-?\d+(?:\.\d+)?)""")
    private val MAP_QUERY_REGEX = Regex("""(?:[?&](?:q|query|ll|center)=|geo:|!3d)(-?\d+(?:\.\d+)?)(?:,|!4d)(-?\d+(?:\.\d+)?)""")
    private val PLAIN_COORDS_REGEX = Regex("""(-?\d{1,2}\.\d{3,8})\s*[,\s]\s*(-?\d{1,3}\.\d{3,8})""")

    fun hasLocationPermission(context: Context): Boolean {
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return coarse || fine
    }

    fun formatCoords(latitude: Double, longitude: Double): String =
        String.format(Locale.US, "%.5f, %.5f", latitude, longitude)

    fun formatAddressWithCoords(
        streetAddress: String,
        latitude: Double,
        longitude: Double
    ): String {
        val coords = formatCoords(latitude, longitude)
        val cleanStreet = streetAddress.trim()
        if (cleanStreet.isBlank() || cleanStreet.equals(coords, ignoreCase = true)) {
            return "GPS ($coords)".take(160)
        }
        // Strip duplicate trailing coordinates if already present
        val withoutOldCoords = cleanStreet
            .replace(Regex("""\s*\(-?\d{1,2}\.\d{3,8}\s*,\s*-?\d{1,3}\.\d{3,8}\)\s*$"""), "")
            .trim()
        val maxStreetLen = (160 - coords.length - 3).coerceAtLeast(24)
        val clippedStreet = withoutOldCoords.take(maxStreetLen)
        return "$clippedStreet ($coords)".take(160)
    }

    fun extractCoordinates(input: String): Pair<Double, Double>? {
        val text = input.trim()
        if (text.isBlank()) return null

        val candidateMatch = MAP_QUERY_REGEX.find(text)
            ?: MAP_AT_REGEX.find(text)
            ?: PLAIN_COORDS_REGEX.find(text)
            ?: return null

        val lat = candidateMatch.groupValues.getOrNull(1)?.toDoubleOrNull() ?: return null
        val lng = candidateMatch.groupValues.getOrNull(2)?.toDoubleOrNull() ?: return null
        return if (lat in -90.0..90.0 && lng in -180.0..180.0) lat to lng else null
    }

    fun distanceMeters(
        lat1: Double,
        lng1: Double,
        lat2: Double,
        lng2: Double
    ): Double {
        val earthRadiusMeters = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2.0) * sin(dLat / 2.0) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLng / 2.0) * sin(dLng / 2.0)
        val c = 2.0 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
        return earthRadiusMeters * c
    }

    fun formatDistance(meters: Double): String {
        val safe = meters.coerceAtLeast(0.0)
        return if (safe < 1000.0) {
            "${safe.roundToInt()} m"
        } else {
            String.format(Locale.US, "%.1f km", safe / 1000.0)
        }
    }

    fun openGoogleMapsDirections(
        context: Context,
        latitude: Double,
        longitude: Double
    ): Boolean {
        val navUri = Uri.parse("google.navigation:q=$latitude,$longitude")
        val webUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$latitude,$longitude")
        val mapsIntent = Intent(Intent.ACTION_VIEW, navUri).apply {
            setPackage("com.google.android.apps.maps")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            if (mapsIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(mapsIntent)
                return true
            }
        } catch (_: Exception) {
            // Fall through to web directions URI
        }
        return try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, webUri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openGoogleMapsSearchNear(
        context: Context,
        query: String,
        latitude: Double? = null,
        longitude: Double? = null
    ): Boolean {
        val encoded = Uri.encode(query.trim())
        val geoUri = if (latitude != null && longitude != null) {
            Uri.parse("geo:$latitude,$longitude?q=$encoded")
        } else {
            Uri.parse("geo:0,0?q=$encoded")
        }
        val webUri = if (latitude != null && longitude != null) {
            Uri.parse("https://www.google.com/maps/search/$encoded/@$latitude,$longitude,14z")
        } else {
            Uri.parse("https://www.google.com/maps/search/?api=1&query=$encoded")
        }
        val mapsIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
            setPackage("com.google.android.apps.maps")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            if (mapsIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(mapsIntent)
                return true
            }
        } catch (_: Exception) {
            // Fall through
        }
        return try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, webUri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openInGoogleMaps(
        context: Context,
        latitude: Double? = null,
        longitude: Double? = null,
        queryAddress: String = ""
    ): Boolean {
        val parsed = if (latitude != null && longitude != null) {
            latitude to longitude
        } else {
            extractCoordinates(queryAddress)
        }

        val cleanQuery = queryAddress
            .replace(Regex("""\s*\(-?\d{1,2}\.\d{3,8}\s*,\s*-?\d{1,3}\.\d{3,8}\)\s*$"""), "")
            .trim()

        val geoUri = when {
            parsed != null -> {
                val (lat, lng) = parsed
                val label = cleanQuery.ifBlank { formatCoords(lat, lng) }
                Uri.parse("geo:$lat,$lng?q=$lat,$lng(${Uri.encode(label)})")
            }
            cleanQuery.isNotBlank() -> {
                Uri.parse("geo:0,0?q=${Uri.encode(cleanQuery)}")
            }
            else -> {
                Uri.parse("geo:13.0827,80.2707?z=15")
            }
        }

        val webUri = when {
            parsed != null -> {
                val (lat, lng) = parsed
                Uri.parse("https://www.google.com/maps/search/?api=1&query=$lat,$lng")
            }
            cleanQuery.isNotBlank() -> {
                Uri.parse("https://www.google.com/maps/search/?api=1&query=${Uri.encode(cleanQuery)}")
            }
            else -> {
                Uri.parse("https://www.google.com/maps/@13.0827,80.2707,15z")
            }
        }

        val mapsAppIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
            setPackage("com.google.android.apps.maps")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            if (mapsAppIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(mapsAppIntent)
                return true
            }
        } catch (_: ActivityNotFoundException) {
            // Fall through to generic geo / web browser intent
        } catch (_: Exception) {
            // Fall through
        }

        val genericGeoIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            if (genericGeoIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(genericGeoIntent)
                return true
            }
        } catch (_: Exception) {
            // Fall through to browser URI
        }

        return try {
            val webIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(webIntent)
            true
        } catch (_: Exception) {
            false
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentAddress(
        context: Context,
        languageCode: String
    ): GpsFetchResult {
        if (!hasLocationPermission(context)) {
            return GpsFetchResult.PermissionMissing
        }

        val location = resolveBestLocation(context) ?: return GpsFetchResult.Unavailable
        val accuracy = if (location.hasAccuracy()) location.accuracy else null
        return reverseGeocodeToResult(
            context = context,
            latitude = location.latitude,
            longitude = location.longitude,
            accuracyMeters = accuracy,
            languageCode = languageCode
        )
    }

    suspend fun reverseGeocodeToResult(
        context: Context,
        latitude: Double,
        longitude: Double,
        accuracyMeters: Float?,
        languageCode: String
    ): GpsFetchResult.Success {
        val street = reverseGeocodeStreet(context, latitude, longitude, languageCode)
        val formatted = formatAddressWithCoords(street, latitude, longitude)
        return GpsFetchResult.Success(
            formattedAddress = formatted,
            streetAddress = street,
            latitude = latitude,
            longitude = longitude,
            accuracyMeters = accuracyMeters
        )
    }

    suspend fun searchAddressWithCoordinates(
        context: Context,
        query: String,
        languageCode: String
    ): List<GpsFetchResult.Success> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()

        extractCoordinates(clean)?.let { (lat, lng) ->
            return@withContext listOf(
                reverseGeocodeToResult(
                    context = context,
                    latitude = lat,
                    longitude = lng,
                    accuracyMeters = null,
                    languageCode = languageCode
                )
            )
        }

        if (!Geocoder.isPresent()) return@withContext emptyList()
        val geocoder = Geocoder(context, Locale.forLanguageTag(languageCode))
        val results: List<Address> = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                withTimeoutOrNull(4500L) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocationName(clean, 5) { list ->
                            if (cont.isActive) cont.resume(list)
                        }
                    }
                }.orEmpty()
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocationName(clean, 5).orEmpty()
            }
        } catch (_: Exception) {
            emptyList()
        }

        results.mapNotNull { addr ->
            if (!addr.hasLatitude() || !addr.hasLongitude()) return@mapNotNull null
            val street = formatAddressParts(addr, addr.latitude, addr.longitude)
            val formatted = formatAddressWithCoords(street, addr.latitude, addr.longitude)
            GpsFetchResult.Success(
                formattedAddress = formatted,
                streetAddress = street,
                latitude = addr.latitude,
                longitude = addr.longitude,
                accuracyMeters = null
            )
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun resolveBestLocation(context: Context): Location? {
        val fused = LocationServices.getFusedLocationProviderClient(context)
        val tokenSource = CancellationTokenSource()
        val current = try {
            withTimeoutOrNull(8000L) {
                fused.getCurrentLocation(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    tokenSource.token
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        } finally {
            tokenSource.cancel()
        }
        if (current != null) return current

        val lastFused = try {
            fused.lastLocation.await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        if (lastFused != null) return lastFused

        return try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                ?: return null
            val providers = listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
            )
            providers.mapNotNull { provider ->
                try {
                    if (lm.isProviderEnabled(provider)) lm.getLastKnownLocation(provider) else null
                } catch (_: Exception) {
                    null
                }
            }.maxByOrNull { it.time }
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun reverseGeocodeStreet(
        context: Context,
        latitude: Double,
        longitude: Double,
        languageCode: String
    ): String = withContext(Dispatchers.IO) {
        val coordsFallback = formatCoords(latitude, longitude)
        if (!Geocoder.isPresent()) return@withContext coordsFallback

        val geocoder = Geocoder(context, Locale.forLanguageTag(languageCode))
        val addressObj: Address? = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                withTimeoutOrNull(4500L) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocation(latitude, longitude, 1) { list ->
                            if (cont.isActive) cont.resume(list.firstOrNull())
                        }
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
            }
        } catch (_: Exception) {
            null
        }

        if (addressObj == null) return@withContext coordsFallback
        formatAddressParts(addressObj, latitude, longitude)
    }

    private fun formatAddressParts(
        addressObj: Address,
        latitude: Double,
        longitude: Double
    ): String {
        val streetLine = listOfNotNull(
            addressObj.subThoroughfare?.takeIf { it.isNotBlank() },
            addressObj.thoroughfare?.takeIf { it.isNotBlank() }
        ).joinToString(" ").takeIf { it.isNotBlank() }

        val parts = listOfNotNull(
            streetLine,
            addressObj.subLocality?.takeIf { it.isNotBlank() && it != streetLine },
            addressObj.locality?.takeIf { it.isNotBlank() },
            addressObj.adminArea?.takeIf { it.isNotBlank() && it != addressObj.locality }
        ).distinct()

        return if (parts.isNotEmpty()) {
            parts.joinToString(", ").take(125)
        } else {
            addressObj.getAddressLine(0)?.takeIf { it.isNotBlank() }?.take(125)
                ?: formatCoords(latitude, longitude)
        }
    }
}
