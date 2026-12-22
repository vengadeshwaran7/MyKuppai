package com.example

import com.example.admin.formatSupervisorWhatsAppMessage
import com.example.ai.AiTextFormatter
import com.example.audio.BrandSonoPlayer
import com.example.audio.VoiceNoteUtils
import com.example.location.LocationHelper
import com.example.model.CommunityTag
import com.example.model.CompostGuideCatalog
import com.example.model.DispatchReport
import com.example.model.ReportIssueType
import com.example.model.ReportStatus
import com.example.model.ScrapCatalog
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun brandSonoJingle_generatesCleanAudiblePcmBuffer() {
        val pcm = BrandSonoPlayer.generateJinglePcm()
        val expectedLength = (BrandSonoPlayer.SAMPLE_RATE * BrandSonoPlayer.DURATION_SECONDS).toInt()
        assertEquals(expectedLength, pcm.size)

        val peak = pcm.maxOf { abs(it.toInt()) }
        assertTrue("Expected audible peak amplitude (> 8000), got $peak", peak > 8000)

        // Smooth click-free start & end fades
        assertTrue("Expected near-zero start sample", abs(pcm.first().toInt()) < 50)
        assertTrue("Expected near-zero end sample", abs(pcm.last().toInt()) < 50)
    }

    @Test
    fun locationHelper_extractsCoordinatesFromMapsUrlsAndRawPairs() {
        val plain = LocationHelper.extractCoordinates("13.08270, 80.27070")
        assertNotNull(plain)
        assertEquals(13.08270, plain!!.first, 0.0001)
        assertEquals(80.27070, plain.second, 0.0001)

        val mapsAt = LocationHelper.extractCoordinates("https://www.google.com/maps/@13.0478,80.2089,17z")
        assertNotNull(mapsAt)
        assertEquals(13.0478, mapsAt!!.first, 0.0001)
        assertEquals(80.2089, mapsAt.second, 0.0001)

        val mapsQuery = LocationHelper.extractCoordinates("https://maps.google.com/?q=12.9716,77.5946")
        assertNotNull(mapsQuery)
        assertEquals(12.9716, mapsQuery!!.first, 0.0001)
        assertEquals(77.5946, mapsQuery.second, 0.0001)

        val formatted = LocationHelper.formatAddressWithCoords("14th Cross St, Anna Nagar", 13.0827, 80.2707)
        assertEquals("14th Cross St, Anna Nagar (13.08270, 80.27070)", formatted)
        assertTrue(formatted.length <= 160)
    }

    @Test
    fun locationHelper_distanceAndFormattingWorkAccurately() {
        val zero = LocationHelper.distanceMeters(11.0168, 76.9558, 11.0168, 76.9558)
        assertEquals(0.0, zero, 0.5)

        val nearby = LocationHelper.distanceMeters(11.0168, 76.9558, 11.0200, 76.9558)
        assertTrue("Expected ~356m, got $nearby", nearby in 340.0..375.0)

        assertEquals("450 m", LocationHelper.formatDistance(450.2))
        assertEquals("2.4 km", LocationHelper.formatDistance(2400.0))
    }

    @Test
    fun aiTextFormatter_sanitizesGreetingTyposStrayWordsAndBoldMarkdown() {
        val raw = "Vanakkam! **Theracol** goes into the **Blue Bin** for recycling atha."
        val sanitized = AiTextFormatter.sanitize(raw)
        assertFalse("Should strip Vanakkam greeting: $sanitized", sanitized.contains("Vanakkam", ignoreCase = true))
        assertTrue("Should fix Theracol -> Thermocol: $sanitized", sanitized.contains("Thermocol"))
        assertFalse("Should remove stray atha: $sanitized", sanitized.contains("atha", ignoreCase = true))

        val annotated = AiTextFormatter.parseBoldMarkdown(raw)
        assertFalse("Must not contain raw asterisks: ${annotated.text}", annotated.text.contains("*"))
        assertTrue("Should render bold spans", annotated.spanStyles.isNotEmpty())
        assertTrue(annotated.text.contains("Thermocol goes into the Blue Bin for recycling."))
    }

    @Test
    fun voiceNoteUtils_formatsDurationReliably() {
        assertEquals("0:00", VoiceNoteUtils.formatDuration(-3))
        assertEquals("0:05", VoiceNoteUtils.formatDuration(5))
        assertEquals("0:30", VoiceNoteUtils.formatDuration(30))
        assertEquals("1:05", VoiceNoteUtils.formatDuration(65))
    }

    @Test
    fun scrapAndCompostAndCommunityCatalogs_arePopulated() {
        val rateIds = ScrapCatalog.rateItems.map { it.id }
        assertTrue(rateIds.containsAll(listOf("paper", "plastic", "iron", "cardboard")))
        assertEquals(4, CompostGuideCatalog.steps.size)
        assertEquals(CommunityTag.CLEAN_STREET, CommunityTag.fromRaw("CleanStreet"))
    }

    @Test
    fun formatSupervisorWhatsAppMessage_includesMapsCoordsAndCategory() {
        val report = DispatchReport(
            id = "r1",
            issueType = ReportIssueType.OPEN_DUMPING.id,
            location = "14th Cross St, Anna Nagar (13.08270, 80.27070)",
            description = "Pile near corner transformer",
            status = ReportStatus.REPORTED.id
        )
        val msg = formatSupervisorWhatsAppMessage(report)
        assertTrue(msg.contains("Open Dumping"))
        assertTrue(msg.contains("14th Cross St, Anna Nagar"))
        assertTrue(msg.contains("https://maps.google.com/?q=13.08270,80.27070"))
        assertTrue(msg.contains("Pile near corner transformer"))
    }
}
