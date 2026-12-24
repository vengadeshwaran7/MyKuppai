package com.example.data

import android.content.Context
import com.example.model.PublicDustbin
import org.json.JSONArray
import org.json.JSONObject

object OfflineDustbinCache {
    private const val PREFS_NAME = "nammakuppai_offline_cache"
    private const val KEY_DUSTBINS = "public_dustbins_json"

    fun saveDustbins(context: Context, bins: List<PublicDustbin>) {
        if (bins.isEmpty()) return
        val arr = JSONArray()
        bins.take(150).forEach { bin ->
            arr.put(
                JSONObject().apply {
                    put("id", bin.id)
                    put("areaLabel", bin.areaLabel)
                    put("note", bin.note)
                    put("binType", bin.binType)
                    put("status", bin.status)
                    put("latitude", bin.latitude)
                    put("longitude", bin.longitude)
                    put("isOfficial", bin.isOfficial)
                    put("ratingSum", bin.ratingSum)
                    put("ratingCount", bin.ratingCount)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DUSTBINS, arr.toString())
            .apply()
    }

    fun loadDustbins(context: Context): List<PublicDustbin> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_DUSTBINS, null)
            .orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        PublicDustbin(
                            id = obj.optString("id"),
                            areaLabel = obj.optString("areaLabel"),
                            note = obj.optString("note"),
                            binType = obj.optString("binType"),
                            status = obj.optString("status"),
                            latitude = obj.optDouble("latitude", 0.0),
                            longitude = obj.optDouble("longitude", 0.0),
                            isOfficial = obj.optBoolean("isOfficial", false),
                            ratingSum = obj.optLong("ratingSum", 0L),
                            ratingCount = obj.optLong("ratingCount", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
