package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Recycling
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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

private data class RecyclingWikiEntry(
    val id: String,
    val title: String,
    val category: String,
    val codeBadge: String,
    val binColor: String,
    val accepted: String,
    val avoid: String,
    val prepSteps: String,
    val localTip: String
)

private val RECYCLING_WIKI_ITEMS = listOf(
    RecyclingWikiEntry(
        id = "pet_1",
        title = "PET Plastic Bottles (Code #1)",
        category = "Plastics",
        codeBadge = "♻ 1 PET",
        binColor = "Blue Dry Bin",
        accepted = "Water bottles, soda bottles, clear food jars.",
        avoid = "Motor oil bottles, heavily food-stained containers.",
        prepSteps = "Empty completely, quick rinse, crush flat, screw cap back on.",
        localTip = "Fetches good value at local kabadiwala / MRF centers — turned into polyester fiber."
    ),
    RecyclingWikiEntry(
        id = "hdpe_2",
        title = "HDPE Milk & Shampoo Jugs (Code #2)",
        category = "Plastics",
        codeBadge = "♻ 2 HDPE",
        binColor = "Blue Dry Bin",
        accepted = "Milk cans, detergent bottles, shampoo bottles, buckets.",
        avoid = "Pesticide/chemical containers (hand over as hazardous waste).",
        prepSteps = "Rinse out soap/milk residue and air dry before dropping in dry bin.",
        localTip = "One of the easiest, highest-value plastics to recycle in Tamil Nadu."
    ),
    RecyclingWikiEntry(
        id = "mlp_7",
        title = "Multi-Layer Chips & Biscuit Pouches (#7)",
        category = "Plastics",
        codeBadge = "♻ 7 MLP",
        binColor = "Clean Dry Pouch",
        accepted = "Snack wrappers, coffee sachets, noodle packets.",
        avoid = "Wet/greasy leftover masala inside.",
        prepSteps = "Wipe clean, dry, and collect inside a single plastic bottle (Eco-Brick) or cement co-processing bag.",
        localTip = "Municipal MRFs route clean MLP to cement kilns & plastic road laying."
    ),
    RecyclingWikiEntry(
        id = "paper_cardboard",
        title = "Paper, Newspapers & Cardboard",
        category = "Paper",
        codeBadge = "PAPER",
        binColor = "Blue Dry Bin",
        accepted = "Newspapers, notebooks, cartons, egg trays, magazines.",
        avoid = "Oil-soaked pizza boxes, wet tissues, thermal receipts.",
        prepSteps = "Keep bone dry, flatten cardboard boxes, tie into neat bundles.",
        localTip = "Wet paper ruins an entire bale — keep separate from kitchen scraps!"
    ),
    RecyclingWikiEntry(
        id = "glass",
        title = "Glass Bottles & Jars",
        category = "Glass",
        codeBadge = "GLASS",
        binColor = "Dry Bin (Wrapped)",
        accepted = "Jam jars, sauce bottles, beverage bottles.",
        avoid = "Tube lights (mercury), window panes, mirrors, broken ceramic.",
        prepSteps = "Rinse clean; wrap broken glass inside thick newspaper and label clearly for worker safety.",
        localTip = "Glass can be recycled endlessly without losing quality."
    ),
    RecyclingWikiEntry(
        id = "metals",
        title = "Aluminium Cans, Steel & Tin",
        category = "Metal",
        codeBadge = "METAL",
        binColor = "Blue Dry Bin",
        accepted = "Soft drink cans, clean tin cans, steel utensils, copper wires.",
        avoid = "Pressurized aerosol spray cans with remaining gas.",
        prepSteps = "Rinse food tins, fold sharp lids inward to protect sanitation workers.",
        localTip = "Recycling aluminium saves 95% of the energy needed to make new metal."
    ),
    RecyclingWikiEntry(
        id = "ewaste",
        title = "E-Waste & Batteries",
        category = "E-Waste",
        codeBadge = "E-WASTE",
        binColor = "Authorized Drop-Off",
        accepted = "Old phones, chargers, laptops, LED bulbs, AA/lithium batteries.",
        avoid = "Never throw in wet/dry household bins or burn wires!",
        prepSteps = "Tape battery terminals with clear tape; wipe personal data before donating electronics.",
        localTip = "Use the Recyclers Nearby map to find certified CPCB e-waste centers."
    ),
    RecyclingWikiEntry(
        id = "organic",
        title = "Kitchen & Garden Organic Waste",
        category = "Organic",
        codeBadge = "COMPOST",
        binColor = "Green Wet Bin",
        accepted = "Vegetable peels, fruit skins, coffee grounds, tea leaves, dry leaves.",
        avoid = "Plastic bags, milk packets, diapers, glass shards.",
        prepSteps = "Drain excess liquid; mix wet greens with dry leaves/cocopeat for odour-free home compost.",
        localTip = "Makes rich potting soil in 35–45 days using a terracotta Khamba pot."
    ),
    RecyclingWikiEntry(
        id = "textiles",
        title = "Clothes, Footwear & Textiles",
        category = "Textiles",
        codeBadge = "REUSE",
        binColor = "Reuse Corner / MRF",
        accepted = "Clean wearable clothes, torn cotton rags, old bedsheets, bags.",
        avoid = "Wet/mouldy fabric or paint-soaked rags.",
        prepSteps = "Wash & dry; donate wearable items via Reuse Corner or hand torn cotton to recycling drives.",
        localTip = "Worn cotton sarees & t-shirts can be repurposed into cleaning rags or yarn."
    ),
    RecyclingWikiEntry(
        id = "sanitary_cd",
        title = "Sanitary & Biomedical Waste",
        category = "Hazardous",
        codeBadge = "DOMESTIC HAZ",
        binColor = "Red / Yellow Wrap",
        accepted = "Pads, diapers, expired medicines, bandages, syringes (capped).",
        avoid = "Never leave unwrapped or mix into compost/recycling bins.",
        prepSteps = "Wrap securely in newspaper, mark with a red dot/cross, and hand over separately to Kuppai Vandi.",
        localTip = "Mandatory under SWM Rules 2016 to protect sanitation worker health."
    )
)

@Composable
fun RecyclingWikiScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val snap by LocalSuperAppStore.state.collectAsStateWithLifecycle()
    val bookmarks = snap.bookmarkedWikiIds

    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("All") }
    val categories = remember { listOf("All", "Plastics", "Paper", "Metal", "Glass", "E-Waste", "Organic", "Textiles", "Hazardous", "Saved") }

    val filtered = remember(query, category, bookmarks) {
        RECYCLING_WIKI_ITEMS.filter { entry ->
            val catOk = when (category) {
                "All" -> true
                "Saved" -> bookmarks.contains(entry.id)
                else -> entry.category.equals(category, ignoreCase = true)
            }
            val q = query.trim().lowercase()
            val qOk = q.isEmpty() || entry.title.lowercase().contains(q) ||
                entry.accepted.lowercase().contains(q) || entry.codeBadge.lowercase().contains(q)
            catOk && qOk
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
                    IconButton(onClick = onBack, modifier = Modifier.testTag("recycling_wiki_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = lStr(R.string.action_cancel))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = lStr(R.string.recycling_wiki_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = lStr(R.string.recycling_wiki_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Rounded.Recycling, contentDescription = null, tint = Color(0xFF059669))
                }
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    placeholder = { Text(lStr(R.string.recycling_wiki_search)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("recycling_wiki_search")
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            items(filtered, key = { it.id }) { entry ->
                val isSaved = bookmarks.contains(entry.id)
                val accent = when (entry.category) {
                    "Organic" -> Color(0xFF15803D)
                    "E-Waste", "Hazardous" -> Color(0xFFDC2626)
                    "Plastics", "Paper", "Metal" -> Color(0xFF0284C7)
                    else -> Color(0xFF059669)
                }
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth().testTag("wiki_entry_${entry.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(shape = RoundedCornerShape(6.dp), color = accent.copy(alpha = 0.14f)) {
                                Text(
                                    text = entry.codeBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = entry.binColor,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { LocalSuperAppStore.toggleWikiBookmark(context, entry.id) }) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = if (isSaved) "Remove bookmark" else "Bookmark guide",
                                    tint = if (isSaved) accent else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Text(entry.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("✓ Accepted: ${entry.accepted}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF15803D))
                        Text("✕ Avoid: ${entry.avoid}", style = MaterialTheme.typography.bodySmall, color = Color(0xFFB91C1C))
                        Text("Prep: ${entry.prepSteps}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = accent.copy(alpha = 0.08f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                Text(entry.localTip, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }
        }
    }
}
