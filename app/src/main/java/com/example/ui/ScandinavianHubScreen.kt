package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.LocalSuperAppStore
import com.example.ui.i18n.lStr

private data class ScandResource(
    val id: String,
    val title: String,
    val country: String,
    val format: String, // Video, Article, Blog
    val source: String,
    val durationOrRead: String,
    val summary: String,
    val tamilNaduTakeaway: String,
    val url: String
)

private val SCAND_RESOURCES = listOf(
    ScandResource(
        id = "se_pant_video",
        title = "How Sweden Recycles Nearly 99% of Household Waste",
        country = "Sweden",
        format = "Video",
        source = "YouTube • DW / Sustainability Explainers",
        durationOrRead = "10 min watch",
        summary = "Inside Sweden's legendary source-sorting stations, Pant bottle-deposit machines, and district heating waste-to-energy plants.",
        tamilNaduTakeaway = "Deploy ₹2–₹5 bottle deposit machines near Chennai MRTS stations, markets, and colleges to eliminate PET litter.",
        url = "https://www.youtube.com/results?search_query=sweden+recycling+99+percent+waste+management"
    ),
    ScandResource(
        id = "dk_copenhill_video",
        title = "CopenHill: Turning Waste into Power & a Ski Slope",
        country = "Denmark",
        format = "Video",
        source = "YouTube • Amager Bakke Documentary",
        durationOrRead = "12 min watch",
        summary = "Copenhagen's ultra-clean waste-to-energy plant supplies electricity and district heating while serving as a public rooftop park.",
        tamilNaduTakeaway = "Modern emissions-monitored plants near industrial hubs can win public trust by combining clean tech with green civic spaces.",
        url = "https://www.youtube.com/results?search_query=copenhill+waste+to+energy+copenhagen"
    ),
    ScandResource(
        id = "no_infinitum_article",
        title = "Norway's Infinitum Bottle Return Hits 92%+ Recovery",
        country = "Norway",
        format = "Article",
        source = "Infinitum Official Guide",
        durationOrRead = "5 min read",
        summary = "How Norway built an industry-owned deposit return scheme funded by producers with barcodes tracking every plastic bottle and can.",
        tamilNaduTakeaway = "Link EPR rules with kirana/supermarket reverse vending points so citizens earn instant UPI or Green Credit refunds.",
        url = "https://infinitum.no/en/"
    ),
    ScandResource(
        id = "se_hammarby_article",
        title = "Hammarby Sjöstad: Closed-Loop Neighborhood Design",
        country = "Sweden",
        format = "Article",
        source = "Swedish Institute • Circular Cities",
        durationOrRead = "6 min read",
        summary = "Stockholm's eco-district links vacuum waste tubes, sewage biogas, and solar heat so one building's waste becomes another's energy.",
        tamilNaduTakeaway = "New TNHB & apartment townships can mandate in-house composting and greywater loops right at the building approval stage.",
        url = "https://sweden.se/climate/sustainability/swedish-recycling-and-beyond"
    ),
    ScandResource(
        id = "fi_sitra_blog",
        title = "Finland's National Circular Economy Roadmap",
        country = "Finland",
        format = "Blog",
        source = "Sitra • Finnish Innovation Fund",
        durationOrRead = "7 min read",
        summary = "Deep-dive blog on how Finland pioneered a nationwide circular economy roadmap combining repair cafés, textile loops, and bio-packaging.",
        tamilNaduTakeaway = "Launch ward-level repair & reuse corners alongside textile recycling hubs to slash landfill tonnage.",
        url = "https://www.sitra.fi/en/topics/a-circular-economy/"
    ),
    ScandResource(
        id = "no_oslo_biogas_blog",
        title = "Oslo's Food Waste to City Bus Fuel Story",
        country = "Norway",
        format = "Blog",
        source = "Oslo Climate Agency",
        durationOrRead = "4 min read",
        summary = "Oslo residents sort food scraps in green bags that get fermented into clean biogas powering hundreds of public buses.",
        tamilNaduTakeaway = "Separate wet waste from hotels, weddings, and Koyambedu-style markets to fuel local CNG/CBG city fleets.",
        url = "https://www.klimaoslo.no/en/"
    ),
    ScandResource(
        id = "dk_sorting_blog",
        title = "Copenhagen's 10-Fraction Household Sorting System",
        country = "Denmark",
        format = "Blog",
        source = "State of Green Denmark",
        durationOrRead = "5 min read",
        summary = "How color-coded icons on every bin — simple enough for kids and elders — boosted Copenhagen's recycling purity dramatically.",
        tamilNaduTakeaway = "Pair Tamil, Hindi, and English pictograms on apartment bins with color cues for instant, mistake-free sorting.",
        url = "https://stateofgreen.com/en/solutions/?tags=circular-economy"
    )
)

@Composable
fun ScandinavianHubScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val snap by LocalSuperAppStore.state.collectAsStateWithLifecycle()
    val bookmarks = snap.bookmarkedScandIds

    var formatFilter by remember { mutableStateOf("All") }
    var countryFilter by remember { mutableStateOf("All") }

    val formats = remember { listOf("All", "Video", "Article", "Blog", "Saved") }
    val countries = remember { listOf("All", "Sweden", "Norway", "Denmark", "Finland") }

    val filtered = remember(formatFilter, countryFilter, bookmarks) {
        SCAND_RESOURCES.filter { item ->
            val fOk = when (formatFilter) {
                "All" -> true
                "Saved" -> bookmarks.contains(item.id)
                else -> item.format == formatFilter
            }
            val cOk = countryFilter == "All" || item.country == countryFilter
            fOk && cOk
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 780.dp).fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("scand_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = lStr(R.string.action_cancel))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = lStr(R.string.scand_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = lStr(R.string.scand_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Rounded.Public, contentDescription = null, tint = Color(0xFF059669))
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    formats.forEach { f ->
                        FilterChip(
                            selected = formatFilter == f,
                            onClick = { formatFilter = f },
                            label = { Text(f) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    countries.forEach { c ->
                        FilterChip(
                            selected = countryFilter == c,
                            onClick = { countryFilter = c },
                            label = { Text(c) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            items(filtered, key = { it.id }) { item ->
                val isSaved = bookmarks.contains(item.id)
                val (badgeIcon, badgeColor) = when (item.format) {
                    "Video" -> Icons.Rounded.PlayCircle to Color(0xFFDC2626)
                    "Article" -> Icons.AutoMirrored.Rounded.Article to Color(0xFF0284C7)
                    else -> Icons.Rounded.RssFeed to Color(0xFF059669)
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.24f)),
                    modifier = Modifier.fillMaxWidth().testTag("scand_card_${item.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(shape = RoundedCornerShape(8.dp), color = badgeColor.copy(alpha = 0.12f)) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(badgeIcon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(16.dp))
                                    Text(item.format, style = MaterialTheme.typography.labelSmall, color = badgeColor, fontWeight = FontWeight.Bold)
                                }
                            }
                            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                Text(
                                    text = "${item.country} • ${item.durationOrRead}",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            IconButton(onClick = { LocalSuperAppStore.toggleScandBookmark(context, item.id) }) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = if (isSaved) "Remove bookmark" else "Save resource",
                                    tint = if (isSaved) Color(0xFF059669) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = item.source,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = item.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF059669).copy(alpha = 0.10f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = lStr(R.string.scand_takeaway_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF104926)
                                )
                                Text(
                                    text = item.tamilNaduTakeaway,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        val openInApp = LocalInAppBrowser.current
                        OutlinedButton(
                            onClick = {
                                openInApp(item.url, item.title)
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (item.format == "Video") lStr(R.string.scand_watch_video) else lStr(R.string.scand_read_more))
                        }
                    }
                }
            }
        }
    }
}
