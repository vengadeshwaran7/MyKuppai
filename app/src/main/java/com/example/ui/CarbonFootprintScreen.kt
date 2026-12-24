package com.example.ui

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.PrecisionManufacturing
import androidx.compose.material.icons.rounded.Sms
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
import com.example.data.local.CarbonEmissionFactors
import com.example.data.local.CarbonTransactionItem
import com.example.data.local.SuperAppExtendedStore
import com.example.ui.i18n.lStr
import java.util.Locale

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun CarbonFootprintScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val state by SuperAppExtendedStore.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { SuperAppExtendedStore.ensureLoaded(context) }

    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    var showMachineDialog by remember { mutableStateOf(false) }
    var smsInput by remember { mutableStateOf("") }
    var parseMessage by remember { mutableStateOf<String?>(null) }

    val machineCo2 = state.machines.sumOf { it.co2KgPerMonth }
    val txCo2 = state.carbonTransactions.sumOf { it.co2Kg }
    val treeOffsetMonthly = state.trees.sumOf { it.estimatedCo2KgPerYear } / 12.0
    val netCo2 = (machineCo2 + txCo2 - treeOffsetMonthly).coerceAtLeast(0.0)

    val tabs = listOf("Overview", "Machines", "SMS / Email Parser", "Fuel Log")

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 780.dp).fillMaxSize()) {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = lStr(R.string.action_cancel)) }
                Text(lStr(R.string.carbon_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            }

            PrimaryScrollableTabRow(selectedTabIndex = activeTab, edgePadding = 12.dp) {
                tabs.forEachIndexed { idx, label ->
                    Tab(selected = activeTab == idx, onClick = { activeTab = idx }, text = { Text(label) })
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
                            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF104926)), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Net Monthly Footprint", style = MaterialTheme.typography.labelLarge, color = Color(0xFF64E39B))
                                    Text(String.format(Locale.US, "%.1f kg CO₂e", netCo2), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                    Text(
                                        text = String.format(Locale.US, "Machines: %.1f kg • Fuel/Flights/EB: %.1f kg • Tree Offset: -%.1f kg", machineCo2, txCo2, treeOffsetMonthly),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(onClick = { activeTab = 1 }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                    Icon(Icons.Rounded.PrecisionManufacturing, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Machines")
                                }
                                Button(onClick = { activeTab = 2 }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                    Icon(Icons.Rounded.Sms, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Parse Alert")
                                }
                            }
                        }
                        items(state.carbonTransactions.take(8), key = { it.id }) { tx ->
                            Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(if (tx.category == "Flight") Icons.Rounded.Flight else Icons.Rounded.LocalGasStation, null, tint = Color(0xFF059669))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${tx.category} • ${tx.unitsLabel}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(tx.rawSnippet, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    }
                                    Text(String.format(Locale.US, "%.1f kg", tx.co2Kg), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = Color(0xFFDC2626))
                                }
                            }
                        }
                    }
                    1 -> {
                        item {
                            Button(
                                onClick = { showMachineDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF104926)),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("register_carbon_machine_btn")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Register Machine / Vehicle / Generator")
                            }
                        }
                        items(state.machines, key = { it.id }) { m ->
                            Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, Color(0xFF104926).copy(alpha = 0.28f)), modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(m.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${m.category} • ${m.fuelType} • ${m.ratePerHour}/hr × ${m.hoursPerWeek} hrs/wk", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(String.format(Locale.US, "Est. %.1f kg CO₂e / month", m.co2KgPerMonth), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFFDC2626))
                                    }
                                    IconButton(onClick = { SuperAppExtendedStore.deleteCarbonMachine(context, m.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove machine", tint = Color(0xFFDC2626))
                                    }
                                }
                            }
                        }
                    }
                    2 -> {
                        item {
                            Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFF059669).copy(alpha = 0.1f), modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Privacy-First Auto-Tracker: Paste any bank SMS, fuel receipt, flight ticket email, EB bill, or Uber alert below. No risky SMS inbox permissions required!",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                        item {
                            OutlinedTextField(
                                value = smsInput,
                                onValueChange = { smsInput = it; parseMessage = null },
                                label = { Text("Paste SMS / Email Alert (e.g. 'Rs 2500 spent at IndianOil Diesel' or 'IndiGo MAA-DEL Rs 5400')") },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth().testTag("carbon_sms_input")
                            )
                        }
                        item {
                            Button(
                                onClick = {
                                    val parsed = CarbonEmissionFactors.parseTransactionText(smsInput)
                                    if (parsed != null) {
                                        SuperAppExtendedStore.addCarbonTransaction(context, parsed)
                                        parseMessage = String.format(Locale.US, "✓ Logged %s (%s) = %.1f kg CO₂e", parsed.category, parsed.unitsLabel, parsed.co2Kg)
                                        smsInput = ""
                                    } else {
                                        parseMessage = "Could not detect fuel, flight, EB, LPG, or ride keywords. Try mentioning 'petrol', 'diesel', 'flight', 'kWh', 'LPG', or 'train'."
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("carbon_parse_submit_btn")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, null)
                                Spacer(Modifier.width(8.dp))
                                Text("Extract & Log Carbon Footprint")
                            }
                        }
                        if (parseMessage != null) {
                            item {
                                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
                                    Text(parseMessage!!, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                                }
                            }
                        }
                        item {
                            Text("Quick Test Formats", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    "Fuel SMS" to "Rs 1850 spent on Petrol at BPCL IndianOil station",
                                    "Flight Email" to "IndiGo Flight PNR confirmed MAA to DEL Rs 6200",
                                    "EB Bill" to "TANGEDCO electricity bill 420 kWh Rs 2800",
                                    "LPG" to "Indane LPG 14.2kg cylinder delivered Rs 820"
                                ).forEach { (label, sample) ->
                                    FilterChip(selected = false, onClick = { smsInput = sample }, label = { Text(label) })
                                }
                            }
                        }
                    }
                    else -> {
                        item {
                            var fuelType by remember { mutableStateOf("Petrol") }
                            var qty by remember { mutableStateOf("10") }
                            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Quick Manual Fuel / Energy Entry", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("Petrol", "Diesel", "LPG", "CNG", "Electricity").forEach { f ->
                                            FilterChip(selected = fuelType == f, onClick = { fuelType = f }, label = { Text(f) })
                                        }
                                    }
                                    OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text(if (fuelType == "Electricity") "kWh units" else "Liters / kg") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Button(
                                        onClick = {
                                            val amount = qty.toDoubleOrNull() ?: 1.0
                                            val co2 = amount * CarbonEmissionFactors.fuelFactor(fuelType)
                                            SuperAppExtendedStore.addCarbonTransaction(
                                                context,
                                                CarbonTransactionItem(
                                                    id = "man_${System.currentTimeMillis()}",
                                                    source = "Manual",
                                                    category = if (fuelType == "Electricity") "Electricity" else "Fuel",
                                                    rawSnippet = "Manual $fuelType entry",
                                                    amountInr = 0.0,
                                                    unitsLabel = "$amount ${if (fuelType == "Electricity") "kWh" else "L/kg"} $fuelType",
                                                    co2Kg = co2
                                                )
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    ) { Text("Add to Footprint") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMachineDialog) {
        var name by remember { mutableStateOf("") }
        var cat by remember { mutableStateOf("Generator") }
        var fuel by remember { mutableStateOf("Diesel") }
        var rate by remember { mutableStateOf("3.0") }
        var hrs by remember { mutableStateOf("5.0") }
        AlertDialog(
            onDismissRequest = { showMachineDialog = false },
            title = { Text("Register Carbon Machine", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Machine Name (e.g. Honda DG, Bike)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Diesel", "Petrol", "Electricity", "LPG", "CNG").forEach { f ->
                            FilterChip(selected = fuel == f, onClick = { fuel = f }, label = { Text(f) })
                        }
                    }
                    OutlinedTextField(value = rate, onValueChange = { rate = it }, label = { Text("Consumption / hour (L or kWh)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = hrs, onValueChange = { hrs = it }, label = { Text("Hours run per week") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    SuperAppExtendedStore.addCarbonMachine(context, name.ifBlank { "$fuel Machine" }, cat, fuel, rate.toDoubleOrNull() ?: 1.0, hrs.toDoubleOrNull() ?: 1.0)
                    showMachineDialog = false
                }, modifier = Modifier.heightIn(min = 48.dp)) { Text(lStr(R.string.action_save)) }
            },
            dismissButton = { TextButton(onClick = { showMachineDialog = false }) { Text(lStr(R.string.action_cancel)) } }
        )
    }
}
