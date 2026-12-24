package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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

private data class GovtSchemeItem(
    val id: String,
    val title: String,
    val ministry: String,
    val category: String,
    val highlightTag: String,
    val summary: String,
    val benefits: String,
    val eligibility: String,
    val howToApply: String,
    val officialUrl: String
)

private val GOVT_SCHEMES = listOf(
    GovtSchemeItem(
        id = "waste_to_wealth",
        title = "Waste to Wealth Mission",
        ministry = "Office of PSA & MoEFCC / MoHUA",
        category = "Waste-to-Wealth",
        highlightTag = "FLAGSHIP",
        summary = "Identifies, develops and deploys proven technologies to convert urban, agricultural, plastic, and electronic waste into energy, fuel, compost, and wealth.",
        benefits = "Technology grants, decentralized biomethanation units, Swachhta Saarthi Fellowships for students/SHGs, and municipal pilot funding.",
        eligibility = "Urban Local Bodies (ULBs), startups, researchers, SHGs, NGOs, and community innovators.",
        howToApply = "Submit innovation proposals or Swachhta Saarthi applications via the Waste to Wealth portal.",
        officialUrl = "https://www.psa.gov.in/waste-to-wealth"
    ),
    GovtSchemeItem(
        id = "green_credit_programme",
        title = "Green Credit Programme (GCP)",
        ministry = "MoEFCC • LiFE Initiative",
        category = "MoEFCC",
        highlightTag = "NEW",
        summary = "Market-based incentive mechanism encouraging citizens, industries, and local bodies to earn tradable Green Credits for waste management, water conservation, and tree plantation.",
        benefits = "Tradable Green Credits, ESG recognition, and financial incentives for sustainable waste processing.",
        eligibility = "Individuals, communities, ULBs, private companies, and industries registered on the GCP portal.",
        howToApply = "Register an activity under waste management or eco-restoration on the Indian Council of Forestry Research (ICFRE) GCP portal.",
        officialUrl = "https://www.moefcc-gcp.in/"
    ),
    GovtSchemeItem(
        id = "sbm_urban_2",
        title = "Swachh Bharat Mission – Urban 2.0",
        ministry = "Ministry of Housing & Urban Affairs",
        category = "Urban",
        highlightTag = "CORE",
        summary = "Targets 'Garbage Free Cities' through 100% source segregation, Material Recovery Facilities (MRFs), door-to-door collection, and legacy dumpsite remediation.",
        benefits = "Central funding up to 50% for small ULBs, subsidies for composting plants, bio-remediation, and C&D recycling facilities.",
        eligibility = "All statutory towns and Urban Local Bodies across India, including Tamil Nadu corporations & municipalities.",
        howToApply = "Municipalities submit Detailed Project Reports (DPRs) on the SBM-Urban portal.",
        officialUrl = "https://sbmurban.org/"
    ),
    GovtSchemeItem(
        id = "gobardhan",
        title = "GOBARdhan Scheme",
        ministry = "Dept. of Drinking Water & Sanitation / MNRE",
        category = "Waste-to-Wealth",
        highlightTag = "BIOGAS",
        summary = "Galvanizing Organic Bio-Agro Resources Dhan converts cattle dung, wet kitchen waste, and agri-residue into compressed biogas (CBG) and organic slurry manure.",
        benefits = "Market Development Assistance (₹1,500/MT fermented organic manure), capital subsidies, and GST/excise support.",
        eligibility = "Gram Panchayats, cooperatives, FPOs, SHGs, private entrepreneurs, and waste-to-energy developers.",
        howToApply = "Register your biogas or CBG plant on the unified GOBARdhan portal for approvals and incentives.",
        officialUrl = "https://gobardhan.sbm.gov.in/"
    ),
    GovtSchemeItem(
        id = "epr_plastic_ewaste",
        title = "CPCB EPR Portal (Plastic, E-Waste, Battery, Tyre)",
        ministry = "MoEFCC & Central Pollution Control Board",
        category = "MoEFCC",
        highlightTag = "EPR",
        summary = "Extended Producer Responsibility mandates brands to recover and recycle plastic packaging, e-waste, batteries, and tyres through registered recyclers.",
        benefits = "Verified EPR certificates create guaranteed income for authorized local recyclers, kabadiwalas, and MRFs.",
        eligibility = "Producers, importers, brand owners, registered recyclers, and waste co-processors.",
        howToApply = "Register your recycling facility or producer entity on CPCB's centralized EPR portal.",
        officialUrl = "https://eprplastic.cpcb.gov.in/"
    ),
    GovtSchemeItem(
        id = "satat",
        title = "SATAT (Sustainable Alternative Towards Affordable Transportation)",
        ministry = "MoPNG & Waste-to-Energy Alliance",
        category = "Waste-to-Wealth",
        highlightTag = "ENERGY",
        summary = "Encourages entrepreneurs to build Compressed Biogas (CBG) plants from municipal wet waste and agri-residue with assured offtake by Oil Marketing Companies.",
        benefits = "Assured purchase agreements, priority sector lending from banks, and organic manure monetization.",
        eligibility = "Private entrepreneurs, cooperatives, municipalities, and joint ventures.",
        howToApply = "Respond to Expression of Interest (EoI) on the SATAT portal.",
        officialUrl = "https://satat.co.in/"
    ),
    GovtSchemeItem(
        id = "ncap",
        title = "National Clean Air Programme (NCAP)",
        ministry = "MoEFCC",
        category = "MoEFCC",
        highlightTag = "CLEAN AIR",
        summary = "Reduces PM2.5/PM10 air pollution by stopping open garbage burning, improving street sweeping, and recycling Construction & Demolition (C&D) dust waste.",
        benefits = "Performance-linked city grants for electric sweepers, anti-burning enforcement, and C&D recycling plants.",
        eligibility = "131 non-attainment cities including Chennai, Madurai, and Trichy.",
        howToApply = "Municipal corporations submit annual city action plans through the PRANA portal.",
        officialUrl = "https://prana.cpcb.gov.in/"
    )
)

@Composable
fun SchemesHubScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val snap by LocalSuperAppStore.state.collectAsStateWithLifecycle()
    val bookmarks = snap.bookmarkedSchemeIds

    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var expandedId by remember { mutableStateOf<String?>("waste_to_wealth") }

    val categories = remember { listOf("All", "Waste-to-Wealth", "MoEFCC", "Urban", "Saved") }

    val filtered = remember(query, selectedCategory, bookmarks) {
        GOVT_SCHEMES.filter { s ->
            val catOk = when (selectedCategory) {
                "All" -> true
                "Saved" -> bookmarks.contains(s.id)
                else -> s.category.equals(selectedCategory, ignoreCase = true)
            }
            val q = query.trim().lowercase()
            val qOk = q.isEmpty() || s.title.lowercase().contains(q) ||
                s.summary.lowercase().contains(q) || s.ministry.lowercase().contains(q)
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("schemes_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = lStr(R.string.action_cancel))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = lStr(R.string.schemes_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = lStr(R.string.schemes_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    placeholder = { Text(lStr(R.string.schemes_search_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("schemes_search_input")
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            items(filtered, key = { it.id }) { scheme ->
                val isExpanded = expandedId == scheme.id
                val isSaved = bookmarks.contains(scheme.id)
                val accent = if (scheme.category == "Waste-to-Wealth") Color(0xFF059669) else Color(0xFF104926)
                Card(
                    onClick = { expandedId = if (isExpanded) null else scheme.id },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth().testTag("scheme_card_${scheme.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = accent.copy(alpha = 0.12f),
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.AccountBalance, contentDescription = null, tint = accent)
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Surface(shape = RoundedCornerShape(6.dp), color = accent.copy(alpha = 0.14f)) {
                                        Text(
                                            text = scheme.highlightTag,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = scheme.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = scheme.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = scheme.ministry,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent
                                )
                            }
                            IconButton(
                                onClick = { LocalSuperAppStore.toggleSchemeBookmark(context, scheme.id) },
                                modifier = Modifier.testTag("scheme_bookmark_${scheme.id}")
                            ) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = if (isSaved) "Remove bookmark" else "Save scheme",
                                    tint = if (isSaved) accent else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Text(
                            text = scheme.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        AnimatedVisibility(visible = isExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                HorizontalDivider()
                                SchemeDetailRow(label = lStr(R.string.schemes_benefits_label), value = scheme.benefits)
                                SchemeDetailRow(label = lStr(R.string.schemes_eligibility_label), value = scheme.eligibility)
                                SchemeDetailRow(label = lStr(R.string.schemes_apply_label), value = scheme.howToApply)
                                val openInApp = LocalInAppBrowser.current
                                Button(
                                    onClick = {
                                        openInApp(scheme.officialUrl, scheme.title)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(lStr(R.string.schemes_open_portal))
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isExpanded) lStr(R.string.action_show_less) else lStr(R.string.schemes_view_details),
                                style = MaterialTheme.typography.labelMedium,
                                color = accent,
                                fontWeight = FontWeight.SemiBold
                            )
                            Icon(
                                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SchemeDetailRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        Text(text = value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
