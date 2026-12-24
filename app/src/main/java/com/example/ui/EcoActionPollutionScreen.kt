package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Forest
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.SuperAppExtendedStore
import com.example.ui.i18n.lStr

private data class UnEcoItem(val title: String, val tag: String, val summary: String, val url: String)

private val UN_SDGS_AND_BODIES = listOf(
    UnEcoItem("SDG 6: Clean Water & Sanitation", "SDG", "Ensure availability and sustainable management of water and sanitation for all.", "https://sdgs.un.org/goals/goal6"),
    UnEcoItem("SDG 7: Affordable & Clean Energy", "SDG", "Promote solar, biogas, and waste-to-energy access across communities.", "https://sdgs.un.org/goals/goal7"),
    UnEcoItem("SDG 11: Sustainable Cities", "SDG", "Clean neighborhoods, zero landfills, smart dustbins & safe air quality.", "https://sdgs.un.org/goals/goal11"),
    UnEcoItem("SDG 12: Responsible Consumption", "SDG", "Halve food waste, cut plastic packaging, achieve 100% source segregation.", "https://sdgs.un.org/goals/goal12"),
    UnEcoItem("SDG 13: Climate Action", "SDG", "Cut methane from dumpsites, track carbon footprint & adapt to extreme weather.", "https://sdgs.un.org/goals/goal13"),
    UnEcoItem("SDG 14: Life Below Water", "SDG", "Stop marine plastics and industrial effluent reaching rivers & oceans.", "https://sdgs.un.org/goals/goal14"),
    UnEcoItem("SDG 15: Life on Land", "SDG", "Restore urban forests, plant native trees & halt land degradation.", "https://sdgs.un.org/goals/goal15"),
    UnEcoItem("UNEP (UN Environment Programme)", "UN Body", "Leading global environmental authority setting the climate & plastics agenda.", "https://www.unep.org/"),
    UnEcoItem("UNFCCC / COP Climate Summits", "UN Body", "Paris Agreement, Net Zero pledges, India's Panchamrit & Loss/Damage fund.", "https://unfccc.int/"),
    UnEcoItem("IPCC Climate Science Reports", "UN Body", "Global scientific assessments on warming, carbon budgets & adaptation.", "https://www.ipcc.ch/"),
    UnEcoItem("UN Global Plastics Treaty", "Treaty", "Legally binding international treaty to end plastic pollution across its lifecycle.", "https://www.unep.org/inc-plastic-pollution"),
    UnEcoItem("Basel, Rotterdam & Stockholm Conventions", "Treaty", "Controls cross-border hazardous waste, e-waste dumping & toxic chemicals.", "https://www.brsmeas.org/"),
    UnEcoItem("Ramsar Convention on Wetlands", "Treaty", "Protects wetlands like Pallikaranai Marsh, Point Calimere & mangroves.", "https://www.ramsar.org/")
)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun EcoActionPollutionScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val openUrl = LocalInAppBrowser.current
    val state by SuperAppExtendedStore.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { SuperAppExtendedStore.ensureLoaded(context) }

    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showTreeDialog by remember { mutableStateOf(false) }
    val tabs = listOf("Pollution", "Tree Planting", "UN & SDGs")

    val totalTrees = state.trees.sumOf { it.count }
    val totalTreeCo2 = state.trees.sumOf { it.estimatedCo2KgPerYear }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 780.dp).fillMaxSize()) {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = lStr(R.string.action_cancel)) }
                Column(modifier = Modifier.weight(1f)) {
                    Text(lStr(R.string.eco_pollution_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Text("$totalTrees trees planted • ${state.pollutionReports.size} pollution reports", style = MaterialTheme.typography.labelSmall, color = Color(0xFF059669))
                }
            }

            PrimaryScrollableTabRow(selectedTabIndex = activeTab, edgePadding = 12.dp) {
                tabs.forEachIndexed { idx, label ->
                    Tab(selected = activeTab == idx, onClick = { activeTab = idx }, text = { Text(label, fontWeight = if (activeTab == idx) FontWeight.Bold else FontWeight.Medium) })
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeTab) {
                    0 -> {
                        item {
                            Button(
                                onClick = { showReportDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("report_pollution_btn")
                            ) {
                                Icon(Icons.Rounded.ReportProblem, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Report Air / Water / Noise / Burning Pollution")
                            }
                        }
                        items(state.pollutionReports, key = { it.id }) { rep ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, Color(0xFFDC2626).copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Rounded.Air, contentDescription = null, tint = Color(0xFFDC2626))
                                        Text("${rep.type} Pollution", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFFDC2626).copy(alpha = 0.14f)) {
                                            Text(rep.severity, style = MaterialTheme.typography.labelSmall, color = Color(0xFFDC2626), fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                        }
                                    }
                                    Text(rep.location, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    Text(rep.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (rep.photoUri.isNotBlank()) Text("✓ Photo evidence attached", style = MaterialTheme.typography.labelSmall, color = Color(0xFF059669))
                                }
                            }
                        }
                    }
                    1 -> {
                        item {
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF104926)), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("$totalTrees Trees Planted", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                    Text("Estimated absorption: ${totalTreeCo2.toInt()} kg CO₂ per year", style = MaterialTheme.typography.bodySmall, color = Color(0xFF64E39B))
                                }
                            }
                        }
                        item {
                            Button(
                                onClick = { showTreeDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("log_tree_planting_btn")
                            ) {
                                Icon(Icons.Rounded.Forest, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Log New Tree Planting")
                            }
                        }
                        items(state.trees, key = { it.id }) { t ->
                            Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Rounded.Forest, contentDescription = null, tint = Color(0xFF15803D), modifier = Modifier.size(30.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${t.count}× ${t.species}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${t.location} • ${t.estimatedCo2KgPerYear.toInt()} kg CO₂/yr", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (t.note.isNotBlank()) Text(t.note, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        items(UN_SDGS_AND_BODIES, key = { it.title }) { item ->
                            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(if (item.tag == "SDG") Icons.Rounded.Public else Icons.Rounded.Language, contentDescription = null, tint = Color(0xFF0284C7))
                                        Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFF0284C7).copy(alpha = 0.14f)) {
                                            Text(item.tag, style = MaterialTheme.typography.labelSmall, color = Color(0xFF0284C7), fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                        }
                                    }
                                    Text(item.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    OutlinedButton(
                                        onClick = { openUrl(item.url, item.title) },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    ) {
                                        Text("Open Inside App Browser")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showReportDialog) {
        var type by remember { mutableStateOf("Air") }
        var loc by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var sev by remember { mutableStateOf("HIGH") }
        var photoUri by remember { mutableStateOf("") }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) photoUri = it.toString() }
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text("Report Pollution", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Air", "Water", "Noise", "Soil", "Open Burning").forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) })
                        }
                    }
                    OutlinedTextField(value = loc, onValueChange = { loc = it }, label = { Text("Location / Landmark") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("What did you notice?") }, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.PhotoCamera, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (photoUri.isNotBlank()) "✓ Photo Attached" else "Attach Photo Evidence")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    SuperAppExtendedStore.addPollutionReport(context, type, loc.ifBlank { "Local Ward" }, desc.ifBlank { "Reported pollution incident" }, sev, photoUri)
                    showReportDialog = false
                }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)), modifier = Modifier.heightIn(min = 48.dp)) { Text("Submit Report") }
            },
            dismissButton = { TextButton(onClick = { showReportDialog = false }) { Text(lStr(R.string.action_cancel)) } }
        )
    }

    if (showTreeDialog) {
        var species by remember { mutableStateOf("Neem (Vembu)") }
        var loc by remember { mutableStateOf("") }
        var count by remember { mutableStateOf("5") }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showTreeDialog = false },
            title = { Text("Log Tree Planting", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = species, onValueChange = { species = it }, label = { Text("Species (Neem, Pungam, Peepal…)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = loc, onValueChange = { loc = it }, label = { Text("Location / Park / Street") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = count, onValueChange = { count = it }, label = { Text("Number of Saplings") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Watering / Care Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    SuperAppExtendedStore.addTreePlanting(context, species, loc, count.toIntOrNull() ?: 1, "", note)
                    showTreeDialog = false
                }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)), modifier = Modifier.heightIn(min = 48.dp)) { Text(lStr(R.string.action_save)) }
            },
            dismissButton = { TextButton(onClick = { showTreeDialog = false }) { Text(lStr(R.string.action_cancel)) } }
        )
    }
}
