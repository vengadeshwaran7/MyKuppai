package com.example.location

import com.example.model.DustbinType
import com.example.model.NearbyPlace
import com.example.model.NearbyPlaceCategory
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

data class OverpassPlacesResult(
    val scrapDealers: List<NearbyPlace>,
    val publicDustbins: List<NearbyPlace>,
    val hadNetworkError: Boolean = false
)

object OverpassPlacesService {
    private const val SCRAP_RADIUS_METERS = 5000
    private const val DUSTBIN_RADIUS_METERS = 3000
    private const val CACHE_TTL_MS = 5 * 60 * 1000L
    private const val TOTAL_TIMEOUT_MS = 5000L

    private val ENDPOINTS = listOf(
        "https://overpass-api.de/api/interpreter",
        "https://overpass.kumi.systems/api/interpreter"
    )

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .writeTimeout(4, TimeUnit.SECONDS)
        .callTimeout(5, TimeUnit.SECONDS)
        .build()

    private data class CacheEntry(
        val key: String,
        val timestampMs: Long,
        val result: OverpassPlacesResult
    )

    @Volatile
    private var cachedEntry: CacheEntry? = null

    suspend fun fetchNearbyPlaces(
        latitude: Double,
        longitude: Double,
        forceRefresh: Boolean = false
    ): OverpassPlacesResult = withContext(Dispatchers.IO) {
        val cacheKey = String.format(Locale.US, "%.3f,%.3f", latitude, longitude)
        val now = System.currentTimeMillis()
        val cached = cachedEntry
        if (!forceRefresh && cached != null && cached.key == cacheKey && (now - cached.timestampMs) < CACHE_TTL_MS) {
            return@withContext cached.result
        }

        val query = buildOverpassQuery(latitude, longitude)
        val parsed = withTimeoutOrNull(TOTAL_TIMEOUT_MS) {
            for (endpoint in ENDPOINTS) {
                val rawJson = executeQuery(endpoint, query)
                if (rawJson != null) {
                    return@withTimeoutOrNull parseOverpassResponse(rawJson, latitude, longitude)
                }
            }
            null
        }

        if (parsed != null) {
            cachedEntry = CacheEntry(cacheKey, now, parsed)
            parsed
        } else {
            // Silent fallback: never block or show an error banner; citizen/admin dustbins always display
            OverpassPlacesResult(
                scrapDealers = emptyList(),
                publicDustbins = emptyList(),
                hadNetworkError = false
            )
        }
    }

    internal fun buildOverpassQuery(latitude: Double, longitude: Double): String {
        val lat = String.format(Locale.US, "%.6f", latitude)
        val lng = String.format(Locale.US, "%.6f", longitude)
        return """
            [out:json][timeout:15];
            (
              nwr["shop"="scrap"](around:$SCRAP_RADIUS_METERS,$lat,$lng);
              nwr["amenity"="recycling"](around:$SCRAP_RADIUS_METERS,$lat,$lng);
              nwr["amenity"="waste_basket"](around:$DUSTBIN_RADIUS_METERS,$lat,$lng);
              nwr["amenity"="waste_disposal"](around:$DUSTBIN_RADIUS_METERS,$lat,$lng);
            );
            out center tags;
        """.trimIndent()
    }

    private fun executeQuery(endpoint: String, query: String): String? {
        return try {
            val formBody = FormBody.Builder()
                .add("data", query)
                .build()
            val request = Request.Builder()
                .url(endpoint)
                .header("User-Agent", "NammaKuppaiAndroid/1.0 (civic waste & recycling app)")
                .post(formBody)
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                response.body?.string()?.takeIf { it.isNotBlank() }
            }
        } catch (_: Exception) {
            null
        }
    }

    fun parseOverpassResponse(
        jsonBody: String,
        userLat: Double,
        userLng: Double
    ): OverpassPlacesResult {
        val scrapDealers = mutableListOf<NearbyPlace>()
        val dustbins = mutableListOf<NearbyPlace>()
        val seenIds = mutableSetOf<String>()

        val root = try {
            JSONObject(jsonBody)
        } catch (_: Exception) {
            return OverpassPlacesResult(emptyList(), emptyList(), hadNetworkError = true)
        }

        val elements = root.optJSONArray("elements") ?: return OverpassPlacesResult(emptyList(), emptyList())

        for (i in 0 until elements.length()) {
            val el = elements.optJSONObject(i) ?: continue
            val osmType = el.optString("type", "node")
            val osmId = el.optLong("id", -1L)
            if (osmId <= 0L) continue
            val uniqueId = "osm_${osmType}_$osmId"
            if (!seenIds.add(uniqueId)) continue

            val (lat, lng) = extractCoords(el) ?: continue
            val tags = el.optJSONObject("tags") ?: JSONObject()
            val shopTag = tags.optString("shop", "")
            val amenityTag = tags.optString("amenity", "")

            val distance = LocationHelper.distanceMeters(userLat, userLng, lat, lng)
            val phoneRaw = tags.optString("contact:phone").ifBlank { tags.optString("phone") }.trim()
            val phoneDigits = normalizePhoneDigits(phoneRaw)
            val nameTag = tags.optString("name").ifBlank { tags.optString("operator") }.trim()

            val addressParts = listOfNotNull(
                tags.optString("addr:street").takeIf { it.isNotBlank() },
                tags.optString("addr:suburb").takeIf { it.isNotBlank() },
                tags.optString("addr:city").takeIf { it.isNotBlank() }
            ).distinct().joinToString(", ")

            val acceptsHint = extractAcceptedMaterials(tags)

            if (shopTag == "scrap" || amenityTag == "recycling") {
                val category = if (shopTag == "scrap") {
                    NearbyPlaceCategory.SCRAP_DEALER
                } else {
                    NearbyPlaceCategory.RECYCLING_CENTER
                }
                val displayName = nameTag.ifBlank {
                    if (category == NearbyPlaceCategory.SCRAP_DEALER) "Scrap Dealer" else "Recycling Point"
                }
                val subtitle = buildString {
                    if (addressParts.isNotBlank()) {
                        append(addressParts)
                    } else if (category == NearbyPlaceCategory.SCRAP_DEALER) {
                        append("Scrap Shop")
                    } else {
                        append("Dry Waste / Recycling")
                    }
                    append(" • ")
                    append(LocationHelper.formatDistance(distance))
                }
                if (distance <= SCRAP_RADIUS_METERS + 250.0) {
                    scrapDealers.add(
                        NearbyPlace(
                            id = uniqueId,
                            name = displayName,
                            category = category,
                            latitude = lat,
                            longitude = lng,
                            distanceMeters = distance,
                            subtitle = subtitle,
                            phone = phoneRaw,
                            whatsappDigits = phoneDigits,
                            acceptsLabel = acceptsHint
                        )
                    )
                }
            }

            if ((amenityTag == "waste_basket" || amenityTag == "waste_disposal" || amenityTag == "recycling") &&
                distance <= DUSTBIN_RADIUS_METERS + 150.0
            ) {
                val isRecyclingCenter = amenityTag == "recycling"
                val inferredBinType = inferDustbinType(tags, isRecyclingCenter)
                val binName = when {
                    nameTag.isNotBlank() -> nameTag
                    amenityTag == "waste_basket" -> "Public Dustbin"
                    amenityTag == "waste_disposal" -> "Waste Disposal Point"
                    else -> "Recycling Drop-off"
                }
                val subtitle = buildString {
                    append(if (isRecyclingCenter) "Dry / Recycling" else inferredBinType.labelEn)
                    if (addressParts.isNotBlank()) append(" • $addressParts")
                    append(" • ${LocationHelper.formatDistance(distance)}")
                }
                dustbins.add(
                    NearbyPlace(
                        id = uniqueId,
                        name = binName,
                        category = if (isRecyclingCenter) {
                            NearbyPlaceCategory.RECYCLING_CENTER
                        } else {
                            NearbyPlaceCategory.PUBLIC_DUSTBIN
                        },
                        latitude = lat,
                        longitude = lng,
                        distanceMeters = distance,
                        subtitle = subtitle,
                        phone = phoneRaw,
                        whatsappDigits = phoneDigits,
                        acceptsLabel = acceptsHint,
                        binType = inferredBinType
                    )
                )
            }
        }

        return OverpassPlacesResult(
            scrapDealers = scrapDealers.sortedBy { it.distanceMeters },
            publicDustbins = dustbins.sortedBy { it.distanceMeters },
            hadNetworkError = false
        )
    }

    private fun extractCoords(el: JSONObject): Pair<Double, Double>? {
        if (el.has("lat") && el.has("lon")) {
            val lat = el.optDouble("lat", Double.NaN)
            val lng = el.optDouble("lon", Double.NaN)
            if (lat in -90.0..90.0 && lng in -180.0..180.0) return lat to lng
        }
        val center = el.optJSONObject("center")
        if (center != null && center.has("lat") && center.has("lon")) {
            val lat = center.optDouble("lat", Double.NaN)
            val lng = center.optDouble("lon", Double.NaN)
            if (lat in -90.0..90.0 && lng in -180.0..180.0) return lat to lng
        }
        return null
    }

    private fun extractAcceptedMaterials(tags: JSONObject): String {
        val known = listOf(
            "recycling:paper" to "Paper",
            "recycling:cardboard" to "Cardboard",
            "recycling:plastic" to "Plastic",
            "recycling:scrap_metal" to "Metal",
            "recycling:cans" to "Metal",
            "recycling:glass" to "Glass",
            "recycling:electronics" to "E-Waste"
        )
        val accepted = known.mapNotNull { (key, label) ->
            if (tags.optString(key).equals("yes", ignoreCase = true)) label else null
        }.distinct()
        return if (accepted.isNotEmpty()) accepted.joinToString(", ") else "Paper, Plastic, Metal & Dry Waste"
    }

    private fun inferDustbinType(tags: JSONObject, isRecycling: Boolean): DustbinType {
        if (isRecycling) return DustbinType.DRY
        val wasteTag = tags.optString("waste").lowercase(Locale.US)
        return when {
            wasteTag.contains("organic") || wasteTag.contains("wet") || wasteTag.contains("compost") -> DustbinType.WET
            wasteTag.contains("recycl") || wasteTag.contains("paper") || wasteTag.contains("plastic") || wasteTag.contains("dry") -> DustbinType.DRY
            else -> DustbinType.MIXED
        }
    }

    private fun normalizePhoneDigits(rawPhone: String): String {
        val digits = rawPhone.filter { it.isDigit() }
        return when {
            digits.length == 10 -> "91$digits"
            digits.length >= 11 -> digits
            else -> ""
        }
    }
}
