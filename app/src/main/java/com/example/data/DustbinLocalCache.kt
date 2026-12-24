package com.example.data

import android.content.Context
import com.example.model.DustbinStatus
import com.example.model.DustbinType
import com.example.model.PublicDustbin
import org.json.JSONArray
import org.json.JSONObject

object DustbinLocalCache {
    private const val PREFS_NAME = "nammakuppai_dustbins_cache"
    private const val KEY_BINS_JSON = "cached_public_dustbins_v1"

    fun saveAll(context: Context, bins: List<PublicDustbin>) {
        runCatching {
            val json = encodeList(bins.take(150))
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_BINS_JSON, json)
                .apply()
        }
    }

    fun upsertOne(context: Context, bin: PublicDustbin) {
        val current = loadAll(context).toMutableList()
        val idx = current.indexOfFirst { it.id == bin.id && bin.id.isNotBlank() }
        if (idx >= 0) {
            current[idx] = bin
        } else {
            current.add(0, bin)
        }
        saveAll(context, current)
    }

    fun updateStatus(context: Context, binId: String, status: DustbinStatus, overflowPhotoData: String = "") {
        if (binId.isBlank()) return
        val current = loadAll(context).map { bin ->
            if (bin.id == binId) {
                bin.copy(
                    status = status.id,
                    overflowPhotoData = if (status == DustbinStatus.OVERFLOWING) {
                        overflowPhotoData.ifBlank { bin.overflowPhotoData }
                    } else {
                        ""
                    }
                )
            } else {
                bin
            }
        }
        saveAll(context, current)
    }

    fun loadAll(context: Context): List<PublicDustbin> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_BINS_JSON, null)
            .orEmpty()
        if (raw.isBlank()) return emptyList()
        return decodeList(raw)
    }

    internal fun encodeList(bins: List<PublicDustbin>): String {
        val arr = JSONArray()
        bins.forEach { bin ->
            arr.put(
                JSONObject().apply {
                    put("id", bin.id)
                    put("createdBy", bin.createdBy)
                    put("binType", bin.binType)
                    put("latitude", bin.latitude)
                    put("longitude", bin.longitude)
                    put("note", bin.note)
                    put("areaLabel", bin.areaLabel)
                    put("photoData", bin.photoData)
                    put("overflowPhotoData", bin.overflowPhotoData)
                    put("status", bin.status)
                    put("isOfficial", bin.isOfficial)
                    put("reportedBy", bin.reportedBy)
                }
            )
        }
        return arr.toString()
    }

    internal fun decodeList(rawJson: String): List<PublicDustbin> = runCatching {
        val arr = JSONArray(rawJson)
        val out = mutableListOf<PublicDustbin>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val lat = obj.optDouble("latitude", Double.NaN)
            val lng = obj.optDouble("longitude", Double.NaN)
            if (lat !in -90.0..90.0 || lng !in -180.0..180.0) continue
            out.add(
                PublicDustbin(
                    id = obj.optString("id"),
                    createdBy = obj.optString("createdBy"),
                    binType = DustbinType.fromRaw(obj.optString("binType")).id,
                    latitude = lat,
                    longitude = lng,
                    note = obj.optString("note"),
                    areaLabel = obj.optString("areaLabel"),
                    photoData = obj.optString("photoData"),
                    overflowPhotoData = obj.optString("overflowPhotoData"),
                    status = DustbinStatus.fromRaw(obj.optString("status")).id,
                    isOfficial = obj.optBoolean("isOfficial", false),
                    reportedBy = obj.optString("reportedBy")
                )
            )
        }
        out
    }.getOrDefault(emptyList())
}
