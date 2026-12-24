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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.Factory
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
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

private data class StreamGuide(val title: String, val howTo: String, val benefit: String)

private val FARM_GUIDES = listOf(
    StreamGuide("Paddy Straw & Stubble (Parali)", "Convert into mulch, biochar, biomass pellets, or mushroom beds instead of open burning.", "Earns ₹2,500–₹4,000/ton + prevents PM2.5 smog."),
    StreamGuide("Coconut Husk & Coir Pith", "Route to coir brick units for cocopeat blocks used in terrace gardening.", "Turns bulky husk into export-grade soil booster."),
    StreamGuide("Sugarcane Bagasse & Press Mud", "Supply to cogeneration boilers or bio-CNG / compost plants.", "High calorific renewable fuel & rich manure."),
    StreamGuide("Cattle Dung & Farm Slurry", "Feed into GOBARdhan biogas digesters for cooking gas & organic liquid fertilizer.", "Subsidy eligible + cuts LPG bill drastically."),
    StreamGuide("Banana Stems & Leaf Waste", "Extract natural fiber for eco-plates, paper, and biodegradable ropes.", "High income for rural women SHGs."),
    StreamGuide("Pesticide Bottles & Agri-Plastics", "Triple-rinse, puncture, and drop at block agricultural collection centers.", "Protects soil and groundwater from toxicity.")
)

private val HOME_GUIDES = listOf(
    StreamGuide("Wet Kitchen Waste (Green Bin)", "Separate vegetable peels, tea leaves & cooked leftovers daily for Khamba composting.", "Produces black gold compost in 40 days."),
    StreamGuide("Dry Recyclables (Blue Bin)", "Rinse milk packets, PET bottles & flatten cartons; keep completely dry.", "Higher kabadiwala value & zero landfill burden."),
    StreamGuide("Domestic Hazardous (Red Wrap)", "Wrap sanitary pads, diapers, expired meds & razor blades in marked newspaper.", "Protects sanitation worker health under SWM 2016."),
    StreamGuide("Greywater & RO Reject Water", "Redirect RO reject water to floor mopping, balcony plants & toilet flushing.", "Saves 60–90 liters of fresh water per day."),
    StreamGuide("Used Cooking Oil (UCO)", "Collect cool oil in a sealed bottle and hand over for biodiesel conversion.", "Never pour down sinks — stops drain blockages.")
)

private val INDUSTRIAL_GUIDES = listOf(
    StreamGuide("Construction & Demolition (C&D)", "Segregate concrete, brick, wood & steel; send concrete to recycled aggregate plants.", "Reduces dust pollution & mining demand."),
    StreamGuide("Textile & Dyeing Sludge (ETP)", "Ensure Zero Liquid Discharge (ZLD) recovery and co-processing in cement kilns.", "Mandatory under TNPCB / CPCB standards."),
    StreamGuide("Spent Oil & Industrial Lubricants", "Store in bunded drums and ship exclusively to CPCB-authorized re-refiners.", "Prevents severe groundwater contamination."),
    StreamGuide("Fly Ash & Foundry Sand", "Divert to fly-ash brick manufacturing and road embankment fills.", "100% utilization mandated by MoEFCC."),
    StreamGuide("EPR Packaging & Hazardous Manifest", "File Form-10 manifests and procure EPR recycling certificates on CPCB portal.", "Full ESG & regulatory audit compliance.")
)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun WasteStreamsHubScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val state by SuperAppExtendedStore.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { SuperAppExtendedStore.ensureLoaded(context) }

    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    var showLogDialog by remember { mutableStateOf(false) }

    val streamKey = when (activeTab) { 0 -> "FARM"; 1 -> "HOME"; else -> "INDUSTRIAL" }
    val streamAccent = when (activeTab) { 0 -> Color(0xFF15803D); 1 -> Color(0xFF059669); else -> Color(0xFF1E3A5F) }
    val guides = when (activeTab) { 0 -> FARM_GUIDES; 1 -> HOME_GUIDES; else -> INDUSTRIAL_GUIDES }
    val logs = state.wasteStreamLogs.filter { it.stream == streamKey }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 780.dp).fillMaxSize()) {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = lStr(R.string.action_cancel)) }
                Text(lStr(R.string.waste_streams_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            }

            PrimaryScrollableTabRow(selectedTabIndex = activeTab, edgePadding = 12.dp) {
                Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, icon = { Icon(Icons.Rounded.Agriculture, null) }, text = { Text("Farmers") })
                Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, icon = { Icon(Icons.Rounded.Home, null) }, text = { Text("Home Waste") })
                Tab(selected = activeTab == 2, onClick = { activeTab = 2 }, icon = { Icon(Icons.Rounded.Factory, null) }, text = { Text("Industrial") })
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Button(
                        onClick = { showLogDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = streamAccent),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Log $streamKey Waste Recovery")
                    }
                }

                items(guides, key = { it.title }) { g ->
                    Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, streamAccent.copy(alpha = 0.28f)), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(g.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = streamAccent)
                            Text(g.howTo, style = MaterialTheme.typography.bodySmall)
                            Text("Benefit: ${g.benefit}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = Color(0xFF059669))
                        }
                    }
                }

                if (logs.isNotEmpty()) {
                    item { Text("Your $streamKey Logs", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                    items(logs, key = { it.id }) { log ->
                        Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(log.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(log.actionTaken, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("${log.quantityKg} kg", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = streamAccent)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLogDialog) {
        var title by remember { mutableStateOf("") }
        var qty by remember { mutableStateOf("25") }
        var action by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showLogDialog = false },
            title = { Text("Log $streamKey Waste", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Material (e.g., Paddy straw, Scrap metal)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text("Quantity (kg)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = action, onValueChange = { action = it }, label = { Text("Action / Recycler / Compost") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    SuperAppExtendedStore.addWasteStreamLog(context, streamKey, title.ifBlank { "$streamKey Waste" }, qty.toDoubleOrNull() ?: 10.0, action.ifBlank { "Diverted from landfill" })
                    showLogDialog = false
                }, modifier = Modifier.heightIn(min = 48.dp)) { Text(lStr(R.string.action_save)) }
            },
            dismissButton = { TextButton(onClick = { showLogDialog = false }) { Text(lStr(R.string.action_cancel)) } }
        )
    }
}
