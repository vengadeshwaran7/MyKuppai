package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.example.model.OfflineQueueItem
import com.example.model.OfflineQueueType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

class OfflineSyncQueue(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val _isOnline = MutableStateFlow(checkCurrentlyOnline())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _pendingItems = MutableStateFlow(loadQueue())
    val pendingItems: StateFlow<List<OfflineQueueItem>> = _pendingItems.asStateFlow()

    private var callbackRegistered = false
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _isOnline.value = true
        }

        override fun onLost(network: Network) {
            _isOnline.value = checkCurrentlyOnline()
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            val connected = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            _isOnline.value = connected
        }
    }

    fun startMonitoring() {
        if (callbackRegistered) return
        val cm = connectivityManager ?: return
        runCatching {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(request, networkCallback)
            callbackRegistered = true
        }
        _isOnline.value = checkCurrentlyOnline()
    }

    fun stopMonitoring() {
        if (!callbackRegistered) return
        runCatching {
            connectivityManager?.unregisterNetworkCallback(networkCallback)
        }
        callbackRegistered = false
    }

    fun checkCurrentlyOnline(): Boolean {
        val cm = connectivityManager ?: return true
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun enqueue(item: OfflineQueueItem) {
        val next = _pendingItems.value + item
        persistQueue(next)
        _pendingItems.value = next
    }

    fun remove(id: String) {
        val next = _pendingItems.value.filterNot { it.id == id }
        persistQueue(next)
        _pendingItems.value = next
    }

    private fun loadQueue(): List<OfflineQueueItem> {
        val raw = prefs.getString(KEY_QUEUE_JSON, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        OfflineQueueItem(
                            id = obj.optString("id"),
                            type = OfflineQueueType.fromRaw(obj.optString("type")),
                            issueType = obj.optString("issueType"),
                            location = obj.optString("location"),
                            description = obj.optString("description"),
                            severity = obj.optString("severity"),
                            anonymous = obj.optBoolean("anonymous", false),
                            photoData = obj.optString("photoData"),
                            binType = obj.optString("binType"),
                            latitude = obj.optDouble("latitude", 0.0),
                            longitude = obj.optDouble("longitude", 0.0),
                            neighborhoodZone = obj.optString("neighborhoodZone"),
                            createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun persistQueue(items: List<OfflineQueueItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("type", item.type.id)
                    put("issueType", item.issueType)
                    put("location", item.location)
                    put("description", item.description)
                    put("severity", item.severity)
                    put("anonymous", item.anonymous)
                    put("photoData", item.photoData)
                    put("binType", item.binType)
                    put("latitude", item.latitude)
                    put("longitude", item.longitude)
                    put("neighborhoodZone", item.neighborhoodZone)
                    put("createdAtMs", item.createdAtMs)
                }
            )
        }
        prefs.edit().putString(KEY_QUEUE_JSON, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "nammakuppai_offline_queue"
        private const val KEY_QUEUE_JSON = "pending_items_v1"
    }
}
