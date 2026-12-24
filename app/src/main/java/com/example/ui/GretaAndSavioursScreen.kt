package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.data.local.SuperAppExtendedStore
import com.example.ui.i18n.lStr
import kotlinx.coroutines.launch

data class SaviourSocialProfile(
    val id: String,
    val name: String,
    val country: String,
    val roleTitle: String,
    val bioImpact: String,
    val facebookUrl: String,
    val instagramUrl: String,
    val twitterXUrl: String,
    val wikiUrl: String
)

val WORLD_ECO_SAVIOURS_WITH_SOCIALS = listOf(
    SaviourSocialProfile(
        id = "sav_greta",
        name = "Greta Thunberg",
        country = "Sweden",
        roleTitle = "Climate Activist • Fridays For Future",
        bioImpact = "Started Skolstrejk för klimatet outside Sweden's parliament at age 15, sparking a global youth climate strike across 150+ countries.",
        facebookUrl = "https://www.facebook.com/gretathunbergsweden/",
        instagramUrl = "https://www.instagram.com/gretathunberg/",
        twitterXUrl = "https://x.com/GretaThunberg",
        wikiUrl = "https://en.wikipedia.org/wiki/Greta_Thunberg"
    ),
    SaviourSocialProfile(
        id = "sav_vanessa",
        name = "Vanessa Nakate",
        country = "Uganda",
        roleTitle = "Founder, Rise Up Movement",
        bioImpact = "Advocates for African climate resilience, green schools, and clean cookstoves across East Africa.",
        facebookUrl = "https://www.facebook.com/vanessanakate1/",
        instagramUrl = "https://www.instagram.com/vanessanakate1/",
        twitterXUrl = "https://x.com/vanessa_vash",
        wikiUrl = "https://en.wikipedia.org/wiki/Vanessa_Nakate"
    ),
    SaviourSocialProfile(
        id = "sav_afroz",
        name = "Afroz Shah",
        country = "India",
        roleTitle = "UN Champion of the Earth • Ocean Cleanup",
        bioImpact = "Led the world's largest citizen beach cleanup at Versova Beach, Mumbai, removing millions of kg of marine plastic.",
        facebookUrl = "https://www.facebook.com/AfrozShahOfficial/",
        instagramUrl = "https://www.instagram.com/afrozshah_/",
        twitterXUrl = "https://x.com/AfrozShah1",
        wikiUrl = "https://en.wikipedia.org/wiki/Afroz_Shah"
    ),
    SaviourSocialProfile(
        id = "sav_boyan",
        name = "Boyan Slat",
        country = "Netherlands",
        roleTitle = "Founder & CEO, The Ocean Cleanup",
        bioImpact = "Engineered solar-powered river Interceptors & ocean plastic extraction arrays catching debris before it enters oceans.",
        facebookUrl = "https://www.facebook.com/TheOceanCleanup/",
        instagramUrl = "https://www.instagram.com/boyanslat/",
        twitterXUrl = "https://x.com/BoyanSlat",
        wikiUrl = "https://theoceancleanup.com/"
    ),
    SaviourSocialProfile(
        id = "sav_licypriya",
        name = "Licypriya Kangujam",
        country = "India",
        roleTitle = "Youth Climate Activist • The Child Movement",
        bioImpact = "Campaigns for plastic bans, clean air legislation, and mandatory climate literacy in Indian schools.",
        facebookUrl = "https://www.facebook.com/LicypriyaKangujam/",
        instagramUrl = "https://www.instagram.com/licypriyakangujam/",
        twitterXUrl = "https://x.com/LicypriyaK",
        wikiUrl = "https://en.wikipedia.org/wiki/Licypriya_Kangujam"
    ),
    SaviourSocialProfile(
        id = "sav_jadav",
        name = "Jadav Payeng",
        country = "India",
        roleTitle = "Forest Man of India (Padma Shri)",
        bioImpact = "Single-handedly planted the 1,360-acre Molai Forest on a barren Brahmaputra sandbar in Assam.",
        facebookUrl = "https://www.facebook.com/ForestManOfIndia/",
        instagramUrl = "https://www.instagram.com/jadav.payeng/",
        twitterXUrl = "https://x.com/JadavPayeng_",
        wikiUrl = "https://en.wikipedia.org/wiki/Jadav_Payeng"
    ),
    SaviourSocialProfile(
        id = "sav_jane",
        name = "Dr. Jane Goodall",
        country = "United Kingdom",
        roleTitle = "UN Messenger of Peace • Roots & Shoots",
        bioImpact = "Transformed conservation science and mobilized youth in 65+ countries through Roots & Shoots.",
        facebookUrl = "https://www.facebook.com/janegoodall/",
        instagramUrl = "https://www.instagram.com/janegoodallinst/",
        twitterXUrl = "https://x.com/JaneGoodallInst",
        wikiUrl = "https://janegoodall.org/"
    ),
    SaviourSocialProfile(
        id = "sav_vandana",
        name = "Dr. Vandana Shiva",
        country = "India",
        roleTitle = "Navdanya • Seed Freedom & Agro-Ecology",
        bioImpact = "Defends native biodiversity, community seed banks, and chemical-free regenerative farming.",
        facebookUrl = "https://www.facebook.com/NavdanyaBijaVidyaPeeth/",
        instagramUrl = "https://www.instagram.com/drvandanashiva/",
        twitterXUrl = "https://x.com/drvandanashiva",
        wikiUrl = "https://en.wikipedia.org/wiki/Vandana_Shiva"
    )
)

private data class GretaMovementSpec(
    val title: String,
    val year: String,
    val summary: String,
    val url: String
)

private val GRETA_MOVEMENTS = listOf(
    GretaMovementSpec(
        "Skolstrejk för klimatet (School Strike for Climate)",
        "Aug 2018 • Stockholm",
        "Every Friday sit-in outside the Swedish Riksdag demanding strict adherence to the 1.5°C Paris Agreement carbon budget.",
        "https://en.wikipedia.org/wiki/School_Strike_for_Climate"
    ),
    GretaMovementSpec(
        "Fridays For Future (Global Climate Movement)",
        "2018 – Present • 150+ Countries",
        "Decentralized youth climate strikes organizing coordinated marches, online campaigns, and municipal net-zero pledges.",
        "https://fridaysforfuture.org/"
    ),
    GretaMovementSpec(
        "UN Climate Action Summit & 'How Dare You' Address",
        "Sept 2019 • New York",
        "Addressed world leaders urging science-based immediate emissions cuts, transparent carbon accounting, and fossil subsidy phase-out.",
        "https://en.wikipedia.org/wiki/Greta_Thunberg"
    ),
    GretaMovementSpec(
        "The Climate Book & System Change Coalition",
        "2022 – Present • Global",
        "Brought together 100+ climate scientists, indigenous leaders, and economists to connect climate, biodiversity, and zero-waste.",
        "https://fridaysforfuture.org/what-we-do/"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GretaAndSavioursScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val openUrl = LocalInAppBrowser.current
    val state by SuperAppExtendedStore.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { SuperAppExtendedStore.ensureLoaded(context) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    val allIds = remember { WORLD_ECO_SAVIOURS_WITH_SOCIALS.map { it.id } }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 780.dp).fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("greta_hub_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = lStr(R.string.action_cancel))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(lStr(R.string.greta_hub_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Text(lStr(R.string.greta_hub_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            PrimaryTabRow(selectedTabIndex = activeTab) {
                Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, modifier = Modifier.testTag("greta_tab_movements"), text = { Text("Greta & Movements") })
                Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, modifier = Modifier.testTag("greta_tab_saviours"), text = { Text("Auto-Follow Saviours (${state.followedSaviourIds.size})") })
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (activeTab == 0) {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF104926)),
                            modifier = Modifier.fillMaxWidth().testTag("greta_hero_card")
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("GRETA THUNBERG • CLIMATE MOVEMENTS", style = MaterialTheme.typography.labelMedium, color = Color(0xFF64E39B), fontWeight = FontWeight.Bold)
                                Text("Skolstrejk för klimatet & Fridays For Future", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.ExtraBold)
                                Text(
                                    "Follow Greta's climate strikes, science-based fossil phase-out demands, and youth mobilizations across Facebook, Instagram, and X.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { openUrl("https://www.facebook.com/gretathunbergsweden/", "Greta Thunberg • Facebook") },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1877F2)),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("greta_follow_fb_btn")
                                    ) { Text("FB") }
                                    Button(
                                        onClick = { openUrl("https://www.instagram.com/gretathunberg/", "Greta Thunberg • Instagram") },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE1306C)),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("greta_follow_ig_btn")
                                    ) { Text("IG") }
                                    Button(
                                        onClick = { openUrl("https://x.com/GretaThunberg", "Greta Thunberg • X") },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF111827)),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("greta_follow_x_btn")
                                    ) { Text("X") }
                                }
                            }
                        }
                    }

                    items(GRETA_MOVEMENTS, key = { it.title }) { mov ->
                        Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, Color(0xFF059669).copy(alpha = 0.3f)), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.Campaign, contentDescription = null, tint = Color(0xFF059669))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(mov.year, style = MaterialTheme.typography.labelSmall, color = Color(0xFF059669), fontWeight = FontWeight.Bold)
                                        Text(mov.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                                Text(mov.summary, style = MaterialTheme.typography.bodySmall)
                                OutlinedButton(onClick = { openUrl(mov.url, mov.title) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                    Text("Explore Movement in App Browser")
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF059669).copy(alpha = 0.12f)),
                            border = BorderStroke(1.5.dp, Color(0xFF059669)),
                            modifier = Modifier.fillMaxWidth().testTag("auto_follow_all_card")
                        ) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(lStr(R.string.saviours_autofollow_label), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                                    Text(
                                        "${state.followedSaviourIds.size} / ${WORLD_ECO_SAVIOURS_WITH_SOCIALS.size} eco-saviours synced across FB, IG & X",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF059669)
                                    )
                                }
                                Switch(
                                    checked = state.autoFollowAllSaviours,
                                    onCheckedChange = { enabled ->
                                        SuperAppExtendedStore.setAutoFollowAllSaviours(context, enabled, allIds)
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (enabled) "Auto-following all ${allIds.size} Environment Saviours!"
                                                else "Auto-follow all paused."
                                            )
                                        }
                                    },
                                    modifier = Modifier.testTag("auto_follow_all_saviours_switch")
                                )
                            }
                        }
                    }

                    items(WORLD_ECO_SAVIOURS_WITH_SOCIALS, key = { it.id }) { sav ->
                        val isFollowed = state.followedSaviourIds.contains(sav.id)
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, if (isFollowed) Color(0xFF059669) else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth().testTag("saviour_card_${sav.id}")
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.Public, contentDescription = null, tint = Color(0xFF104926))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(sav.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                                        Text("${sav.roleTitle} • ${sav.country}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF059669))
                                    }
                                    Button(
                                        onClick = { SuperAppExtendedStore.toggleFollowSaviour(context, sav.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = if (isFollowed) Color(0xFF104926) else Color(0xFF059669)),
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("follow_saviour_${sav.id}")
                                    ) {
                                        if (isFollowed) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Following")
                                        } else {
                                            Text("Follow")
                                        }
                                    }
                                }
                                Text(sav.bioImpact, style = MaterialTheme.typography.bodySmall)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { openUrl(sav.facebookUrl, "${sav.name} • Facebook") },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("saviour_${sav.id}_fb")
                                    ) { Text("FB") }
                                    OutlinedButton(
                                        onClick = { openUrl(sav.instagramUrl, "${sav.name} • Instagram") },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("saviour_${sav.id}_ig")
                                    ) { Text("IG") }
                                    OutlinedButton(
                                        onClick = { openUrl(sav.twitterXUrl, "${sav.name} • X") },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("saviour_${sav.id}_x")
                                    ) { Text("X") }
                                }
                            }
                        }
                    }
                }
            }
        }
        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }
}
