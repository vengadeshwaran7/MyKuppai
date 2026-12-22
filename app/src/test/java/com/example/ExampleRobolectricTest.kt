package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.DustbinLocalCache
import com.example.location.OverpassPlacesService
import com.example.model.DustbinStatus
import com.example.model.DustbinType
import com.example.model.PublicDustbin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun overpassParser_parsesAndSortsScrapDealersAndDustbins() {
    val sampleJson = """
      {
        "elements": [
          {
            "type": "node", "id": 1, "lat": 11.0300, "lon": 76.9558,
            "tags": { "shop": "scrap", "name": "Far Scrap Shop", "phone": "9876543210" }
          },
          {
            "type": "node", "id": 2, "lat": 11.0180, "lon": 76.9558,
            "tags": { "shop": "scrap", "name": "Near Scrap Shop" }
          },
          {
            "type": "node", "id": 3, "lat": 11.0172, "lon": 76.9558,
            "tags": { "amenity": "waste_basket", "waste": "organic" }
          },
          {
            "type": "way", "id": 4, "center": { "lat": 11.0190, "lon": 76.9560 },
            "tags": { "amenity": "recycling", "name": "Dry Recycling Hub", "recycling:paper": "yes" }
          }
        ]
      }
    """.trimIndent()

    val result = OverpassPlacesService.parseOverpassResponse(sampleJson, 11.0168, 76.9558)
    assertFalse(result.hadNetworkError)
    assertEquals(3, result.scrapDealers.size)
    assertEquals("Near Scrap Shop", result.scrapDealers.first().name)
    assertEquals("", result.scrapDealers.first().phone)
    assertEquals("919876543210", result.scrapDealers.last().whatsappDigits)

    assertEquals(2, result.publicDustbins.size)
    assertEquals(DustbinType.WET, result.publicDustbins.first().binType)
    assertEquals("Dry Recycling Hub", result.publicDustbins.last().name)
  }

  @Test
  fun dustbinLocalCache_roundTripsStatusPhotoAndOfficialFlag() {
    val bins = listOf(
      PublicDustbin(
        id = "bin_1",
        createdBy = "uid_admin",
        binType = DustbinType.WET.id,
        latitude = 11.0168,
        longitude = 76.9558,
        note = "Bus stand corner",
        areaLabel = "Ward 12",
        photoData = "data:image/jpeg;base64,AAAA",
        overflowPhotoData = "data:image/jpeg;base64,BBBB",
        status = DustbinStatus.OVERFLOWING.id,
        isOfficial = true,
        reportedBy = "uid_citizen"
      )
    )
    val encoded = DustbinLocalCache.encodeList(bins)
    val decoded = DustbinLocalCache.decodeList(encoded)
    assertEquals(1, decoded.size)
    assertEquals("bin_1", decoded[0].id)
    assertEquals(DustbinStatus.OVERFLOWING, DustbinStatus.fromRaw(decoded[0].status))
    assertEquals(DustbinStatus.NORMAL, DustbinStatus.fromRaw("UNKNOWN"))
    assertTrue(decoded[0].isOfficial)
    assertEquals("data:image/jpeg;base64,BBBB", decoded[0].overflowPhotoData)
  }

  @Test
  fun nativeMapMercator_roundTripsCoordinatesAccurately() {
    val lat = 11.0168
    val lon = 76.9558
    val zoom = 15.0
    val (wx, wy) = com.example.ui.latLngToWorldPx(lat, lon, zoom)
    val (outLat, outLon) = com.example.ui.worldPxToLatLng(wx, wy, zoom)
    assertEquals(lat, outLat, 0.0001)
    assertEquals(lon, outLon, 0.0001)
  }
}
