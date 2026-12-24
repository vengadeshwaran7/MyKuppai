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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Engineering
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.SuperAppExtendedStore
import com.example.ui.i18n.lStr

private data class EnvConsultant(val name: String, val specialty: String, val experience: String, val feeRange: String)
private data class WorldSaviour(val name: String, val country: String, val title: String, val impact: String, val url: String)

private val CONSULTANTS = listOf(
    EnvConsultant("Dr. Kavitha Raman", "EIA & TNPCB / CPCB Clearance", "16 yrs • Chennai", "₹25,000 / audit"),
    EnvConsultant("GreenLoop Advisory LLP", "ESG, Carbon Footprint & Green Credits", "12 yrs • South India", "₹15,000 / report"),
    EnvConsultant("Prakash Subramanian", "Zero-Waste Campus & Apartment Audits", "10 yrs • Coimbatore & Chennai", "₹5,000 / visit"),
    EnvConsultant("AquaPure ETP Engineers", "STP / ETP / ZLD Water Recycling Design", "18 yrs • Pan-India", "Custom proposal"),
    EnvConsultant("BioCycle Consultants", "GOBARdhan Biogas & BSF Compost Plants", "9 yrs • Madurai & Trichy", "₹10,000 / feasibility")
)

private val WORLD_SAVIOURS = listOf(
    WorldSaviour("Jadav Payeng", "India", "Forest Man of India", "Single-handedly planted a 1,360-acre forest (Molai forest) on a barren Assam sandbar.", "https://en.wikipedia.org/wiki/Jadav_Payeng"),
    WorldSaviour("Saalumarada Thimmakka", "India", "Tree Mother of Karnataka", "Planted and nurtured 385+ banyan trees along a 4.5 km highway plus 8,000 other trees.", "https://en.wikipedia.org/wiki/Saalumarada_Thimmakka"),
    WorldSaviour("Rajendra Singh", "India", "Waterman of India", "Revived over 12 rivers and built 8,600+ rainwater check dams across Rajasthan.", "https://en.wikipedia.org/wiki/Rajendra_Singh"),
    WorldSaviour("Afroz Shah", "India", "Ocean & Beach Cleanup Leader", "Led the world's largest beach cleanup at Versova, removing millions of kg of plastic.", "https://en.wikipedia.org/wiki/Afroz_Shah"),
    WorldSaviour("Wangari Maathai", "Kenya", "Nobel Laureate • Green Belt Movement", "Mobilized women to plant 51+ million trees across Africa to fight erosion & poverty.", "https://en.wikipedia.org/wiki/Wangari_Maathai"),
    WorldSaviour("Boyan Slat", "Netherlands", "The Ocean Cleanup Founder", "Invented massive solar-powered river & ocean systems removing plastic waste globally.", "https://theoceancleanup.com/"),
    WorldSaviour("Jane Goodall", "UK", "Primatologist & UN Messenger of Peace", "Transformed wildlife conservation and empowered youth through Roots & Shoots.", "https://janegoodall.org/"),
    WorldSaviour("Dr. Vandana Shiva", "India", "Seed Freedom & Agro-Ecology", "Champion of biodiversity, native seeds, and chemical-free sustainable farming.", "https://en.wikipedia.org/wiki/Vandana_Shiva")
)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ConsultantsAndSavioursScreen(
    onBack: () -> Unit,
    onOpenGretaHub: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val openUrl = LocalInAppBrowser.current
    val state by SuperAppExtendedStore.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { SuperAppExtendedStore.ensureLoaded(context) }

    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    var bookingTarget by remember { mutableStateOf<EnvConsultant?>(null) }
    val allSaviourIds = remember { WORLD_ECO_SAVIOURS_WITH_SOCIALS.map { it.id } }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 780.dp).fillMaxSize()) {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = lStr(R.string.action_cancel)) }
                Text(lStr(R.string.consultants_saviours_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            }

            PrimaryScrollableTabRow(selectedTabIndex = activeTab, edgePadding = 12.dp) {
                Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("Consultants") })
                Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("World Saviours (${state.followedSaviourIds.size})") })
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (activeTab == 0) {
                    items(CONSULTANTS, key = { it.name }) { c ->
                        Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, Color(0xFF104926).copy(alpha = 0.25f)), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.Engineering, null, tint = Color(0xFF104926))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(c.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(c.specialty, style = MaterialTheme.typography.bodySmall, color = Color(0xFF059669))
                                    }
                                    Icon(Icons.Rounded.Verified, contentDescription = "Verified", tint = Color(0xFF059669), modifier = Modifier.size(18.dp))
                                }
                                Text("${c.experience} • ${c.feeRange}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Button(
                                    onClick = { bookingTarget = c },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) { Text("Request Consultation") }
                            }
                        }
                    }
                    if (state.consultantBookings.isNotEmpty()) {
                        item { Text("Your Consultation Requests", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                        items(state.consultantBookings, key = { it.id }) { b ->
                            Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFF059669).copy(alpha = 0.1f), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("${b.consultantName} • ${b.status}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(b.requestNote, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                } else {
                    if (onOpenGretaHub != null) {
                        item {
                            Button(
                                onClick = onOpenGretaHub,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF104926)),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) { Text("Open Greta Thunberg & Climate Movements Hub") }
                        }
                    }
                    item {
                        Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.5.dp, Color(0xFF059669)), modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(lStr(R.string.saviours_autofollow_label), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${state.followedSaviourIds.size} / ${WORLD_ECO_SAVIOURS_WITH_SOCIALS.size} followed", style = MaterialTheme.typography.bodySmall, color = Color(0xFF059669))
                                }
                                Switch(
                                    checked = state.autoFollowAllSaviours,
                                    onCheckedChange = { SuperAppExtendedStore.setAutoFollowAllSaviours(context, it, allSaviourIds) }
                                )
                            }
                        }
                    }
                    items(WORLD_ECO_SAVIOURS_WITH_SOCIALS, key = { it.id }) { s ->
                        val isFollowed = state.followedSaviourIds.contains(s.id)
                        Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, Color(0xFF059669).copy(alpha = 0.3f)), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.Public, null, tint = Color(0xFF059669))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(s.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                                        Text("${s.roleTitle} • ${s.country}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF059669))
                                    }
                                    Button(
                                        onClick = { SuperAppExtendedStore.toggleFollowSaviour(context, s.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = if (isFollowed) Color(0xFF104926) else Color(0xFF059669)),
                                        modifier = Modifier.heightIn(min = 48.dp)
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
                                Text(s.bioImpact, style = MaterialTheme.typography.bodySmall)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { openUrl(s.facebookUrl, "${s.name} • Facebook") }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("FB") }
                                    OutlinedButton(onClick = { openUrl(s.instagramUrl, "${s.name} • Instagram") }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("IG") }
                                    OutlinedButton(onClick = { openUrl(s.twitterXUrl, "${s.name} • X") }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("X") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    bookingTarget?.let { c ->
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { bookingTarget = null },
            title = { Text("Book ${c.name}", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Describe your waste / ESG / audit need") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(onClick = {
                    SuperAppExtendedStore.bookConsultant(context, c.name, c.specialty, note.ifBlank { "Consultation request" })
                    bookingTarget = null
                }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Send Request") }
            },
            dismissButton = { TextButton(onClick = { bookingTarget = null }) { Text(lStr(R.string.action_cancel)) } }
        )
    }
}
