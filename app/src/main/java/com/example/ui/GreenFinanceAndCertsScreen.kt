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
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun GreenFinanceAndCertsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val state by SuperAppExtendedStore.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { SuperAppExtendedStore.ensureLoaded(context) }

    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    var showMintDialog by remember { mutableStateOf(false) }
    var showContribDialog by remember { mutableStateOf(false) }

    val tabs = listOf("Certificates", "Green Bonds", "Social Bonds", "Society Impact")
    val greenBonds = state.bonds.filter { it.bondType == "GREEN_BOND" }
    val socialBonds = state.bonds.filter { it.bondType == "SOCIAL_BOND" }
    val totalInvested = state.bonds.sumOf { it.unitsHeld * it.unitPriceInr }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 780.dp).fillMaxSize()) {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = lStr(R.string.action_cancel)) }
                Column(modifier = Modifier.weight(1f)) {
                    Text(lStr(R.string.green_finance_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Text("Portfolio: ₹$totalInvested • ${state.certificates.count { it.ownedByMe }} certs owned", style = MaterialTheme.typography.labelSmall, color = Color(0xFF059669))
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
                                onClick = { showMintDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF104926)),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("mint_green_cert_btn")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Issue New Tradable Green Certificate")
                            }
                        }
                        items(state.certificates, key = { it.id }) { cert ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, if (cert.ownedByMe) Color(0xFF059669) else Color(0xFFD97706)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Rounded.Verified, contentDescription = null, tint = Color(0xFF059669), modifier = Modifier.size(20.dp))
                                        Text(cert.code, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = Color(0xFF104926), modifier = Modifier.weight(1f))
                                        Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFF059669).copy(alpha = 0.14f)) {
                                            Text(if (cert.ownedByMe) (if (cert.forTrade) "LISTED" else "OWNED") else "ON MARKET", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF059669), modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                        }
                                    }
                                    Text(cert.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("${cert.issuer} • ${cert.co2KgOffset.toInt()} kg CO₂ offset • ₹${cert.askPriceInr}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (cert.ownedByMe) {
                                        OutlinedButton(
                                            onClick = { SuperAppExtendedStore.toggleCertificateTrade(context, cert.id, !cert.forTrade) },
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(if (cert.forTrade) "Cancel Trade Listing" else "List Certificate for Trade")
                                        }
                                    } else {
                                        Button(
                                            onClick = { SuperAppExtendedStore.buyMarketCertificate(context, cert.id) },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                        ) {
                                            Text("Buy & Transfer Certificate (₹${cert.askPriceInr})")
                                        }
                                    }
                                }
                            }
                        }
                    }
                    1, 2 -> {
                        val list = if (activeTab == 1) greenBonds else socialBonds
                        val accent = if (activeTab == 1) Color(0xFF059669) else Color(0xFF0284C7)
                        item {
                            Surface(shape = RoundedCornerShape(12.dp), color = accent.copy(alpha = 0.1f), modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = if (activeTab == 1) "Green Bonds fund solar, biogas, composting & zero-landfill civic infrastructure." else "Social Bonds directly fund sanitation worker healthcare, PPE & SHG livelihoods.",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                        items(list, key = { it.id }) { bond ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(if (activeTab == 1) Icons.Rounded.AccountBalance else Icons.Rounded.Handshake, contentDescription = null, tint = accent)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(bond.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(bond.issuer, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Text("Yield: ${bond.annualYieldPct}% p.a. • Unit: ₹${bond.unitPriceInr} • Held: ${bond.unitsHeld} units", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = accent)
                                    Text("Impact: ${bond.impactMetric}", style = MaterialTheme.typography.bodySmall)
                                    Button(
                                        onClick = { SuperAppExtendedStore.investBond(context, bond.id, 1) },
                                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    ) {
                                        Text("Pledge 1 Bond Unit (₹${bond.unitPriceInr})")
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        item {
                            Button(
                                onClick = { showContribDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
                            ) {
                                Icon(Icons.Rounded.VolunteerActivism, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Log Society Contribution")
                            }
                        }
                        items(state.contributions, key = { it.id }) { sc ->
                            Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Rounded.VolunteerActivism, contentDescription = null, tint = Color(0xFF059669))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(sc.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${sc.category} • ${sc.quantityLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(sc.dateLabel, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMintDialog) {
        var title by remember { mutableStateOf("") }
        var co2 by remember { mutableStateOf("50") }
        var price by remember { mutableStateOf("350") }
        AlertDialog(
            onDismissRequest = { showMintDialog = false },
            title = { Text("Mint Green Certificate", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Activity / Achievement Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = co2, onValueChange = { co2 = it }, label = { Text("CO₂ Offset (kg)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("Trade Price (₹)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    SuperAppExtendedStore.mintCertificate(context, title, "Recycling", co2.toDoubleOrNull() ?: 50.0, price.toIntOrNull() ?: 350, "Me (Verified)")
                    showMintDialog = false
                }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Issue") }
            },
            dismissButton = { TextButton(onClick = { showMintDialog = false }) { Text(lStr(R.string.action_cancel)) } }
        )
    }

    if (showContribDialog) {
        var title by remember { mutableStateOf("") }
        var qty by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showContribDialog = false },
            title = { Text("Log Society Contribution", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Contribution Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text("Hours / Kg / ₹ / Households") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val date = SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date())
                    SuperAppExtendedStore.addContribution(context, title.ifBlank { "Community Drive" }, "Volunteer", qty.ifBlank { "2 hours" }, date)
                    showContribDialog = false
                }, modifier = Modifier.heightIn(min = 48.dp)) { Text(lStr(R.string.action_save)) }
            },
            dismissButton = { TextButton(onClick = { showContribDialog = false }) { Text(lStr(R.string.action_cancel)) } }
        )
    }
}
