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
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Recycling
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.R
import com.example.ui.i18n.lStr

private data class RecyclerGuy(
    val id: String,
    val name: String,
    val category: String,
    val area: String,
    val accepts: String,
    val rateGuide: String,
    val phone: String,
    val verified: Boolean = true
)

private val ALL_RECYCLING_GUYS = listOf(
    RecyclerGuy("rg_1", "Murugesan Dry Waste & Kabadiwala", "Kabadiwala", "Anna Nagar & Kilpauk", "Newspapers, cardboard, iron, glass bottles", "Paper ₹14/kg • Iron ₹28/kg", "+91 98401 11223"),
    RecyclerGuy("rg_2", "GreenTN CPCB E-Waste Recyclers", "E-Waste", "Guindy & All Chennai Wards", "Laptops, mobiles, chargers, PCBs, batteries", "Mobile ₹50–₹400 • PCB ₹180/kg", "+91 98401 33400"),
    RecyclerGuy("rg_3", "Kaveri Plastics MRF & Aggregator", "Plastic MRF", "Ambattur Industrial Estate", "PET #1, HDPE #2, clean MLP pouches, PP tubs", "PET ₹22/kg • HDPE ₹32/kg", "+91 98404 55661"),
    RecyclerGuy("rg_4", "South Chennai Metal & Copper Scrap", "Metal", "T. Nagar & Kodambakkam", "Aluminium cans, copper wires, brass, steel", "Alu ₹115/kg • Copper ₹650/kg", "+91 98402 88910"),
    RecyclerGuy("rg_5", "Velachery Paper Pulp Collective", "Paper", "Velachery & Adyar", "Books, office paper, corrugated cartons", "Carton ₹11/kg • White ₹16/kg", "+91 98406 44320"),
    RecyclerGuy("rg_6", "BioGold Organic & Compost Processors", "Organic", "Sholinganallur & Perungudi", "Hotel food waste, flower waste, coconut shells", "Free bulk pickup (>100 kg)", "+91 98407 11220"),
    RecyclerGuy("rg_7", "Tamil Nadu Used Cooking Oil Biodiesel", "Oil & Grease", "Chennai, Coimbatore, Madurai", "Restaurant used cooking oil (UCO), fat traps", "UCO ₹35–₹45/Ltr", "+91 98409 77880"),
    RecyclerGuy("rg_8", "SafeMed Biomedical & Hazardous Handler", "Hazardous", "TNPCB Authorized Zones", "Expired medicines, chemical drums, tube lights", "Authorized manifest pickup", "+91 44 2250 1890"),
    RecyclerGuy("rg_9", "Tiruppur Textile & Cotton Scrap Network", "Textiles", "Tiruppur & Chennai Drop-Off", "Old cotton sarees, jeans, factory cutting waste", "Cotton ₹12–₹18/kg", "+91 94430 66210"),
    RecyclerGuy("rg_10", "Chennai Glass Bottle Reuse Yard", "Glass", "Royapuram & North Chennai", "Beer/soda bottles, sauce jars, unbroken glass", "₹2–₹4 per intact bottle", "+91 98405 90112")
)

@Composable
fun RecyclersDirectoryScreen(
    onOpenMap: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf("All") }

    val categories = remember {
        listOf("All", "Kabadiwala", "E-Waste", "Plastic MRF", "Metal", "Paper", "Organic", "Oil & Grease", "Textiles", "Glass", "Hazardous")
    }

    val filtered = remember(query, selectedCat) {
        ALL_RECYCLING_GUYS.filter { g ->
            val catOk = selectedCat == "All" || g.category == selectedCat
            val q = query.trim().lowercase()
            val qOk = q.isEmpty() || g.name.lowercase().contains(q) || g.accepts.lowercase().contains(q) || g.area.lowercase().contains(q)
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
                    IconButton(onClick = onBack, modifier = Modifier.testTag("recycling_guys_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = lStr(R.string.action_cancel))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(lStr(R.string.recyclers_directory_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                        Text("${ALL_RECYCLING_GUYS.size} verified recyclers & buyers ready", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(onClick = onOpenMap, modifier = Modifier.heightIn(min = 48.dp).testTag("open_recyclers_map_btn")) {
                        Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Map")
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    placeholder = { Text("Search copper, e-waste, oil, newspaper…") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCat == cat,
                            onClick = { selectedCat = cat },
                            label = { Text(cat) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            items(filtered, key = { it.id }) { guy ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, Color(0xFF059669).copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth().testTag("recycler_guy_${guy.id}")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Recycling, contentDescription = null, tint = Color(0xFF059669), modifier = Modifier.size(26.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(guy.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                    if (guy.verified) Icon(Icons.Rounded.Verified, contentDescription = "Verified", tint = Color(0xFF059669), modifier = Modifier.size(16.dp))
                                }
                                Text("${guy.category} • ${guy.area}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF059669))
                            }
                        }
                        Text("Accepts: ${guy.accepts}", style = MaterialTheme.typography.bodySmall)
                        Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFF104926).copy(alpha = 0.08f)) {
                            Text("Rate Guide: ${guy.rateGuide}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF104926), modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${guy.phone}"))) }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Call Now")
                            }
                            OutlinedButton(
                                onClick = {
                                    val digits = guy.phone.filter { it.isDigit() }
                                    val msg = Uri.encode("Hello ${guy.name}, I found you on Namma Kuppai and want to recycle waste.")
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits?text=$msg"))) }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Text("WhatsApp")
                            }
                        }
                    }
                }
            }
        }
    }
}
