package com.example.ui

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.example.model.DustbinStatus
import com.example.model.NearbyPlace
import com.example.model.NearbyPlaceCategory
import org.json.JSONArray
import org.json.JSONObject

private class LeafletMarkerBridge(
    private val onSelect: (String) -> Unit
) {
    @JavascriptInterface
    fun onMarkerClick(placeId: String) {
        onSelect(placeId)
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun NearbyLeafletMap(
    userLat: Double,
    userLng: Double,
    userLabel: String,
    places: List<NearbyPlace>,
    selectedPlaceId: String?,
    filterKey: String = "ALL",
    onMarkerSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnSelect by rememberUpdatedState(onMarkerSelected)
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var pageLoaded by remember { mutableStateOf(false) }

    val payloadJson = remember(userLat, userLng, userLabel, places, selectedPlaceId, filterKey) {
        JSONObject().apply {
            put("userLat", userLat)
            put("userLng", userLng)
            put("userLabel", userLabel)
            put("selectedId", selectedPlaceId.orEmpty())
            put("filterKey", filterKey)
            val markers = JSONArray()
            places.forEach { place ->
                val isOverflowing = place.category == NearbyPlaceCategory.PUBLIC_DUSTBIN &&
                    place.status == DustbinStatus.OVERFLOWING
                val color = when {
                    isOverflowing -> "#DC2626"
                    place.category == NearbyPlaceCategory.SCRAP_DEALER -> "#D97706"
                    place.category == NearbyPlaceCategory.PUBLIC_DUSTBIN -> "#15803D"
                    else -> "#0284C7"
                }
                markers.put(
                    JSONObject().apply {
                        put("id", place.id)
                        put("lat", place.latitude)
                        put("lng", place.longitude)
                        put("name", place.name)
                        put("color", color)
                        put("category", place.category.name)
                        put("overflowing", isOverflowing)
                        put("isCommunity", place.isCommunityAdded)
                        put("isOfficial", place.isOfficial)
                    }
                )
            }
            put("markers", markers)
        }.toString()
    }

    LaunchedEffect(pageLoaded, payloadJson) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (!pageLoaded) return@LaunchedEffect
        val escaped = JSONObject.quote(payloadJson)
        wv.evaluateJavascript(
            "if (window.updateMapData) { window.updateMapData($escaped); }",
            null
        )
    }

    // Re-invalidate map tile layout whenever the active filter/tab changes
    LaunchedEffect(pageLoaded, filterKey) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (!pageLoaded) return@LaunchedEffect
        wv.evaluateJavascript(
            "setTimeout(function() { if (window.forceInvalidateMap) window.forceInvalidateMap(); }, 200);",
            null
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                removeJavascriptInterface("NammaKuppaiBridge")
                destroy()
            }
            webViewRef = null
        }
    }

    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { context ->
            WebView(context).apply {
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    databaseEnabled = false
                    allowFileAccess = false
                    allowContentAccess = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    cacheMode = WebSettings.LOAD_DEFAULT
                    setSupportZoom(true)
                    builtInZoomControls = false
                    displayZoomControls = false
                    userAgentString = "NammaKuppaiAndroid/1.0 (Civic Waste App; +https://nammakuppai.app)"
                }

                addJavascriptInterface(
                    LeafletMarkerBridge { id ->
                        post { currentOnSelect(id) }
                    },
                    "NammaKuppaiBridge"
                )

                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        return true
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        pageLoaded = true
                        view?.postDelayed({
                            view.evaluateJavascript(
                                "if (window.forceInvalidateMap) window.forceInvalidateMap();",
                                null
                            )
                        }, 250L)
                    }
                }

                loadDataWithBaseURL(
                    "https://nammakuppai.app/",
                    buildLeafletHtml(userLat, userLng),
                    "text/html",
                    "UTF-8",
                    null
                )
                webViewRef = this
            }
        }
    )
}

private fun buildLeafletHtml(initialLat: Double, initialLng: Double): String = """
<!DOCTYPE html>
<html>
<head>
<meta charset="utf-8"/>
<meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no"/>
<link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" crossorigin="" onerror="var l=document.createElement('link');l.rel='stylesheet';l.href='https://cdn.jsdelivr.net/npm/leaflet@1.9.4/dist/leaflet.css';document.head.appendChild(l);"/>
<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js" crossorigin=""></script>
<script>
  if (typeof window.L === 'undefined') {
    document.write('<script src="https://cdn.jsdelivr.net/npm/leaflet@1.9.4/dist/leaflet.js"><\/script>');
  }
</script>
<style>
  html, body { height: 100%; width: 100%; margin: 0; padding: 0; background: #EAF0F6; font-family: system-ui, sans-serif; overflow: hidden; }
  #map { height: 100%; width: 100%; min-height: 240px; background: #EAF0F6; }
  .mk-user-dot {
    width: 18px; height: 18px; border-radius: 50%;
    background: #0284C7; border: 3px solid #FFFFFF;
    box-shadow: 0 0 0 6px rgba(2,132,199,0.28), 0 2px 6px rgba(0,0,0,0.35);
  }
  .mk-pin {
    display: flex; align-items: center; justify-content: center;
    width: 28px; height: 28px; border-radius: 50% 50% 50% 0;
    transform: rotate(-45deg);
    border: 2.5px solid #FFFFFF;
    box-shadow: 0 2px 6px rgba(0,0,0,0.32);
  }
  .mk-pin.overflowing {
    border: 2.5px solid #FEF2F2;
    box-shadow: 0 0 0 6px rgba(220,38,38,0.28), 0 3px 8px rgba(220,38,38,0.45);
    animation: mkPulse 1.6s infinite;
  }
  .mk-pin.selected {
    width: 34px; height: 34px;
    box-shadow: 0 0 0 5px rgba(13,59,46,0.35), 0 4px 10px rgba(0,0,0,0.42);
  }
  .mk-pin-inner {
    width: 10px; height: 10px; border-radius: 50%; background: #FFFFFF;
    transform: rotate(45deg);
  }
  @keyframes mkPulse {
    0% { box-shadow: 0 0 0 2px rgba(220,38,38,0.45), 0 3px 8px rgba(0,0,0,0.3); }
    70% { box-shadow: 0 0 0 10px rgba(220,38,38,0.0), 0 3px 8px rgba(0,0,0,0.3); }
    100% { box-shadow: 0 0 0 2px rgba(220,38,38,0.0), 0 3px 8px rgba(0,0,0,0.3); }
  }
  .leaflet-control-attribution { font-size: 9px; background: rgba(255,255,255,0.86) !important; color: #334155 !important; }
  .mk-map-fallback {
    position: absolute; inset: 0; display: flex; flex-direction: column;
    align-items: center; justify-content: center; text-align: center;
    padding: 18px; color: #334155; font-size: 13px; background: #EAF0F6;
  }
</style>
</head>
<body>
<div id="map"></div>
<script>
  var map = null;
  var userMarker = null;
  var markerLayer = null;
  var lastCenter = '';
  var pendingData = null;
  var osmFallbackAdded = false;

  function initMap(lat, lng) {
    if (map || typeof window.L === 'undefined') {
      if (typeof window.L === 'undefined') {
        var el = document.getElementById('map');
        if (el && !document.getElementById('mk-fb')) {
          el.innerHTML = '<div id="mk-fb" class="mk-map-fallback">Loading map tiles…</div>';
        }
      }
      return;
    }
    var container = document.getElementById('map');
    if (!container) return;
    if (container.clientWidth === 0 || container.clientHeight === 0) {
      setTimeout(function() { initMap(lat, lng); }, 180);
      return;
    }

    map = L.map('map', {
      zoomControl: true,
      attributionControl: true
    }).setView([lat, lng], 14);

    // Primary clean light tiles: CartoDB Voyager (reliable in Android WebView)
    var primaryTiles = L.tileLayer('https://{s}.basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}.png', {
      subdomains: 'abcd',
      maxZoom: 19,
      attribution: '&copy; OpenStreetMap &copy; CARTO'
    }).addTo(map);

    var errorCount = 0;
    primaryTiles.on('tileerror', function() {
      errorCount++;
      if (!osmFallbackAdded && errorCount >= 2) {
        osmFallbackAdded = true;
        L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
          subdomains: 'abc',
          maxZoom: 19,
          attribution: '&copy; OpenStreetMap'
        }).addTo(map);
      }
    });

    markerLayer = L.layerGroup().addTo(map);
    lastCenter = lat.toFixed(4) + ',' + lng.toFixed(4);

    setTimeout(function() { if (map) map.invalidateSize(true); }, 200);
    setTimeout(function() { if (map) map.invalidateSize(true); }, 650);
    window.addEventListener('resize', function() { if (map) map.invalidateSize(true); });

    if (typeof ResizeObserver !== 'undefined') {
      try {
        var ro = new ResizeObserver(function() {
          if (map) map.invalidateSize(true);
        });
        ro.observe(container);
      } catch (e) {}
    }

    if (pendingData) {
      var d = pendingData;
      pendingData = null;
      window.updateMapData(d);
    }
  }

  window.forceInvalidateMap = function() {
    if (!map) {
      initMap($initialLat, $initialLng);
      return;
    }
    map.invalidateSize(true);
  };

  window.updateMapData = function(rawJson) {
    if (!map) {
      pendingData = rawJson;
      initMap($initialLat, $initialLng);
      return;
    }
    var data;
    try { data = JSON.parse(rawJson); } catch (e) { return; }

    var centerKey = data.userLat.toFixed(4) + ',' + data.userLng.toFixed(4);
    if (lastCenter !== centerKey) {
      map.setView([data.userLat, data.userLng], 14);
      lastCenter = centerKey;
    }

    if (userMarker) { map.removeLayer(userMarker); }
    var userIcon = L.divIcon({
      className: '',
      html: '<div class="mk-user-dot" title="' + (data.userLabel || 'You are here') + '"></div>',
      iconSize: [18, 18],
      iconAnchor: [9, 9]
    });
    userMarker = L.marker([data.userLat, data.userLng], { icon: userIcon, zIndexOffset: 1000 })
      .addTo(map)
      .bindTooltip(data.userLabel || 'You are here', { direction: 'top', offset: [0, -10] });

    markerLayer.clearLayers();
    (data.markers || []).forEach(function(m) {
      var isSel = (m.id === data.selectedId);
      var size = isSel ? 34 : 28;
      var cls = 'mk-pin' + (m.overflowing ? ' overflowing' : '') + (isSel ? ' selected' : '');
      var icon = L.divIcon({
        className: '',
        html: '<div class="' + cls + '" style="background:' + m.color + ';"><div class="mk-pin-inner"></div></div>',
        iconSize: [size, size],
        iconAnchor: [size / 2, size]
      });
      var mk = L.marker([m.lat, m.lng], { icon: icon }).addTo(markerLayer);
      mk.on('click', function() {
        if (window.NammaKuppaiBridge && window.NammaKuppaiBridge.onMarkerClick) {
          window.NammaKuppaiBridge.onMarkerClick(m.id);
        }
      });
    });

    setTimeout(function() { if (map) map.invalidateSize(true); }, 200);
  };

  if (document.readyState === 'complete' || document.readyState === 'interactive') {
    initMap($initialLat, $initialLng);
  } else {
    document.addEventListener('DOMContentLoaded', function() {
      initMap($initialLat, $initialLng);
    });
  }
  setTimeout(function() { initMap($initialLat, $initialLng); }, 500);
</script>
</body>
</html>
""".trimIndent()
